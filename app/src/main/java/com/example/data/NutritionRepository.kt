package com.example.data

import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.domain.ComputedDietPlan
import com.example.domain.CustomRecipeRecord
import com.example.domain.FoodCatalogItem
import com.example.domain.FoodCategory
import com.example.domain.FoodLogEntry
import com.example.domain.MealPlanDocument
import com.example.domain.MealSlot
import com.example.domain.NutrientEngine
import com.example.domain.NutrientKey
import com.example.domain.XpSource
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.roundToInt

class NutritionRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun currentDateKey(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    fun pastSevenDateKeys(): List<String> {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val cal = Calendar.getInstance()
        return (6 downTo 0).map { offset ->
            val copy = cal.clone() as Calendar
            copy.add(Calendar.DAY_OF_YEAR, -offset)
            fmt.format(copy.time)
        }
    }

    fun observeFoodLogs(userId: String): Flow<List<FoodLogEntry>> =
        db.collection("users").document(userId)
            .collection("food_logs")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(150)
            .snapshots()
            .map { snap ->
                snap.toObjects(FoodLogEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }

    fun observeCustomRecipes(userId: String): Flow<List<CustomRecipeRecord>> =
        db.collection("users").document(userId)
            .collection("custom_recipes")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(50)
            .snapshots()
            .map { snap ->
                snap.toObjects(CustomRecipeRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }

    fun observeActiveMealPlan(userId: String): Flow<MealPlanDocument?> =
        db.collection("users").document(userId)
            .collection("meal_plans").document("active")
            .snapshots()
            .map { snap ->
                if (!snap.exists()) null
                else snap.toObject(MealPlanDocument::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }

    suspend fun addFoodLogEntry(
        userId: String,
        dateKey: String,
        mealSlot: MealSlot,
        food: FoodCatalogItem,
        portionGrams: Double,
        measureLabel: String,
        measureQuantity: Double
    ): Result<Int> {
        val logId = "food_${UUID.randomUUID().toString().take(12)}"
        val path = "users/$userId/food_logs/$logId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val safeGrams = portionGrams.coerceIn(1.0, 5000.0)
            val scaled = NutrientEngine.scalePer100g(food.nutrientsPer100g, safeGrams)

            val entry = FoodLogEntry(
                id = logId,
                userId = uid,
                dateKey = dateKey,
                mealSlot = mealSlot.name,
                foodId = food.foodId,
                foodName = food.name,
                sourceType = food.sourceType.name,
                category = food.category.name,
                portionGrams = safeGrams,
                measureLabel = measureLabel,
                measureQuantity = measureQuantity,
                calories = (scaled[NutrientKey.CALORIES.key]?.roundToInt() ?: 0),
                proteinG = scaled[NutrientKey.PROTEIN.key] ?: 0.0,
                carbsG = scaled[NutrientKey.CARBS.key] ?: 0.0,
                fatG = scaled[NutrientKey.TOTAL_FAT.key] ?: 0.0,
                fiberG = scaled[NutrientKey.DIETARY_FIBER.key] ?: 0.0,
                nutrientsPer100g = food.nutrientsPer100g,
                scaledNutrients = scaled
            )

            val userRef = db.collection("users").document(uid)
            val logRef = userRef.collection("food_logs").document(logId)
            val xpAward = 15

            val batch = db.batch()
            batch.set(logRef, entry.toCreateMap(uid))
            batch.update(
                userRef,
                mapOf(
                    "totalXp" to FieldValue.increment(xpAward.toLong()),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val eventId = "flog_${UUID.randomUUID().toString().take(10)}"
            batch.set(
                userRef.collection("xp_events").document(eventId),
                mapOf(
                    "userId" to uid,
                    "source" to XpSource.FOOD_LOG.name,
                    "title" to "Logged ${food.name.take(36)} (${safeGrams.roundToInt()} g)",
                    "xpDelta" to xpAward,
                    "dateKey" to dateKey,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(xpAward)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateFoodLogPortion(
        userId: String,
        existingEntry: FoodLogEntry,
        newPortionGrams: Double,
        newMeasureLabel: String,
        newMeasureQuantity: Double,
        newMealSlot: MealSlot
    ): Result<Unit> {
        val path = "users/$userId/food_logs/${existingEntry.id}"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val safeGrams = newPortionGrams.coerceIn(1.0, 5000.0)
            val updated = existingEntry.copy(
                mealSlot = newMealSlot.name,
                portionGrams = safeGrams,
                measureLabel = newMeasureLabel,
                measureQuantity = newMeasureQuantity
            )
            db.collection("users").document(uid)
                .collection("food_logs").document(existingEntry.id)
                .update(updated.toUpdateMap())
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteFoodLogEntry(userId: String, logId: String): Result<Unit> {
        val path = "users/$userId/food_logs/$logId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            db.collection("users").document(uid)
                .collection("food_logs").document(logId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveCustomRecipeOrFood(
        userId: String,
        name: String,
        isRecipe: Boolean,
        isVegetarian: Boolean,
        servingLabel: String,
        servingGrams: Double,
        totalBatchGrams: Double,
        ingredientSummary: List<String>,
        nutrientsPer100g: Map<String, Double>
    ): Result<Int> {
        val recipeId = "rec_${UUID.randomUUID().toString().take(12)}"
        val path = "users/$userId/custom_recipes/$recipeId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val record = CustomRecipeRecord(
                id = recipeId,
                userId = uid,
                name = name,
                category = if (isRecipe) FoodCategory.HOMEMADE_RECIPE.name else FoodCategory.CUSTOM.name,
                isRecipe = isRecipe,
                isVegetarian = isVegetarian,
                servingLabel = servingLabel,
                servingGrams = servingGrams,
                totalBatchGrams = totalBatchGrams,
                ingredientSummary = ingredientSummary,
                nutrientsPer100g = nutrientsPer100g
            )
            val userRef = db.collection("users").document(uid)
            val recipeRef = userRef.collection("custom_recipes").document(recipeId)
            val xpAward = 25

            val batch = db.batch()
            batch.set(recipeRef, record.toCreateMap(uid))
            batch.update(
                userRef,
                mapOf(
                    "totalXp" to FieldValue.increment(xpAward.toLong()),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val eventId = "recxp_${UUID.randomUUID().toString().take(10)}"
            batch.set(
                userRef.collection("xp_events").document(eventId),
                mapOf(
                    "userId" to uid,
                    "source" to XpSource.RECIPE_CREATE.name,
                    "title" to "Created ${if (isRecipe) "Recipe" else "Custom Food"}: ${name.take(36)}",
                    "xpDelta" to xpAward,
                    "dateKey" to currentDateKey(),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(xpAward)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCustomRecipe(userId: String, recipeId: String): Result<Unit> {
        val path = "users/$userId/custom_recipes/$recipeId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            db.collection("users").document(uid)
                .collection("custom_recipes").document(recipeId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveActiveMealPlan(
        userId: String,
        plan: ComputedDietPlan
    ): Result<Unit> {
        val path = "users/$userId/meal_plans/active"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val doc = MealPlanDocument(
                id = "active",
                userId = uid,
                planMode = plan.planMode.name,
                focusPreset = plan.focusPreset.name,
                safeDailyCalorieTarget = plan.safeDailyCalorieTarget,
                aiCoachSummary = plan.aiCoachSummary,
                safetyNotice = plan.safetyNotice,
                planJson = plan.toPlanJsonString()
            )
            val ref = db.collection("users").document(uid)
                .collection("meal_plans").document("active")
            val snap = ref.get().await()
            if (!snap.exists()) {
                ref.set(doc.toCreateMap(uid)).await()
            } else {
                ref.update(doc.toUpdateMap()).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }
}
