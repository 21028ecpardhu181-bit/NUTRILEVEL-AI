package com.example.data

import android.content.Context
import com.example.R
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.domain.ActivityLevel
import com.example.domain.BiologicalSex
import com.example.domain.ClinicalProfile
import com.example.domain.DailyCheckin
import com.example.domain.DietType
import com.example.domain.FitnessLevel
import com.example.domain.HealthGoalOption
import com.example.domain.LifestyleProfile
import com.example.domain.NutritionCalculator
import com.example.domain.PlayerProfile
import com.example.domain.PrimaryGoal
import com.example.domain.UnitSystem
import com.example.domain.WorkoutSetting
import com.example.domain.XpEvent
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
import java.util.Date
import java.util.Locale
import java.util.UUID

data class OnboardingSubmission(
    val displayName: String,
    val age: Int,
    val biologicalSex: BiologicalSex,
    val heightCm: Double,
    val weightKg: Double,
    val country: String,
    val unitSystem: UnitSystem,
    val healthGoals: List<HealthGoalOption>,
    val dietType: DietType,
    val allergies: List<String>,
    val intolerances: List<String>,
    val dislikedIngredients: List<String>,
    val regionalCuisine: String,
    val dailyFoodBudget: String,
    val fitnessLevel: FitnessLevel,
    val workoutSetting: WorkoutSetting,
    val availableEquipment: List<String>,
    val weeklyWorkoutDays: Int,
    val physicalLimitations: String,
    val hairConcerns: List<String>,
    val hairPhotoRefs: List<String>,
    val dermatologistDiagnosis: String,
    val labResultsSummary: String,
    val confirmedDeficiencies: List<String>,
    val existingSupplements: List<String>,
    val prescribedMedications: List<String>,
    val dietaryRestrictions: List<String>,
    val medicalContext: String,
    val onboardingStep: Int,
    val markCompleted: Boolean,
    val reducedMotion: Boolean
)

class PlayerRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun currentDateKey(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    fun observeProfile(userId: String): Flow<PlayerProfile?> =
        db.collection("users").document(userId)
            .snapshots()
            .map { snapshot ->
                if (!snapshot.exists()) null
                else snapshot.toObject(PlayerProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }

    fun observeLifestyleProfile(userId: String): Flow<LifestyleProfile> =
        db.collection("users").document(userId)
            .collection("health_profile").document("lifestyle")
            .snapshots()
            .map { snapshot ->
                if (!snapshot.exists()) LifestyleProfile(userId = userId)
                else snapshot.toObject(LifestyleProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: LifestyleProfile(userId = userId)
            }

    fun observeClinicalProfile(userId: String): Flow<ClinicalProfile> =
        db.collection("users").document(userId)
            .collection("health_profile").document("clinical")
            .snapshots()
            .map { snapshot ->
                if (!snapshot.exists()) ClinicalProfile(userId = userId)
                else snapshot.toObject(ClinicalProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: ClinicalProfile(userId = userId)
            }

    fun observeDailyCheckin(userId: String, dateKey: String): Flow<DailyCheckin?> =
        db.collection("users").document(userId)
            .collection("daily_checkins").document(dateKey)
            .snapshots()
            .map { snapshot ->
                if (!snapshot.exists()) null
                else snapshot.toObject(DailyCheckin::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }

    fun observeXpEvents(userId: String): Flow<List<XpEvent>> =
        db.collection("users").document(userId)
            .collection("xp_events")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(25)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(XpEvent::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }

    suspend fun ensureInitialProfile(userId: String, fallbackDisplayName: String, reducedMotion: Boolean): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val userRef = db.collection("users").document(uid)
            val lifestyleRef = userRef.collection("health_profile").document("lifestyle")
            val clinicalRef = userRef.collection("health_profile").document("clinical")

            val snap = userRef.get().await()
            if (!snap.exists()) {
                val safeName = fallbackDisplayName.trim().take(50).ifEmpty { "Awakened Player" }
                val defaultTargets = NutritionCalculator.leanAestheticSixPackTargets()
                val initial = PlayerProfile(
                    userId = uid,
                    displayName = safeName,
                    reducedMotion = reducedMotion,
                    calibrated = false,
                    onboardingStep = 1,
                    totalXp = 0,
                    primaryGoal = PrimaryGoal.LEAN_RECOMP.name,
                    healthGoals = listOf(HealthGoalOption.FAT_LOSS.name, HealthGoalOption.LEAN_MUSCLE.name),
                    targetCalories = defaultTargets.calories,
                    targetProteinG = defaultTargets.proteinG,
                    targetCarbsG = defaultTargets.carbsG,
                    targetFatG = defaultTargets.fatG,
                    targetFiberG = defaultTargets.fiberG,
                    targetWaterMl = defaultTargets.waterMl,
                    targetIronMg = defaultTargets.ironMg,
                    targetZincMg = defaultTargets.zincMg,
                    targetVitaminDIu = defaultTargets.vitaminDIu,
                    targetBiotinMcg = defaultTargets.biotinMcg
                )
                val lifestyle = LifestyleProfile(userId = uid)
                val clinical = ClinicalProfile(userId = uid)
                val batch = db.batch()
                batch.set(userRef, initial.toCreateMap(uid))
                batch.set(lifestyleRef, lifestyle.toCreateMap(uid))
                batch.set(clinicalRef, clinical.toCreateMap(uid))
                batch.commit().await()
            } else {
                // Migrate legacy Phase 1 documents that lack Phase 2 fields or subdocuments
                val lifestyleSnap = lifestyleRef.get().await()
                val clinicalSnap = clinicalRef.get().await()
                val coreUpdates = mutableMapOf<String, Any>()
                if (!snap.contains("country") || (snap.getString("country").isNullOrBlank())) {
                    coreUpdates["country"] = "India"
                }
                if (!snap.contains("unitSystem")) {
                    coreUpdates["unitSystem"] = UnitSystem.METRIC.name
                }
                if (!snap.contains("healthGoals")) {
                    val primary = PrimaryGoal.fromRaw(snap.getString("primaryGoal") ?: "")
                    val mappedGoals = when (primary) {
                        PrimaryGoal.SAFE_FAT_LOSS -> listOf(HealthGoalOption.FAT_LOSS.name)
                        PrimaryGoal.MUSCLE_GAIN -> listOf(HealthGoalOption.LEAN_MUSCLE.name)
                        PrimaryGoal.HAIR_VITALITY -> listOf(HealthGoalOption.HAIR_HEALTH.name)
                        PrimaryGoal.LEAN_RECOMP -> listOf(HealthGoalOption.GENERAL_HEALTH.name)
                    }
                    coreUpdates["healthGoals"] = mappedGoals
                }
                if (!snap.contains("onboardingStep")) {
                    val isCalibrated = snap.getBoolean("calibrated") == true
                    coreUpdates["onboardingStep"] = if (isCalibrated) 7 else 1
                }

                if (coreUpdates.isNotEmpty() || !lifestyleSnap.exists() || !clinicalSnap.exists()) {
                    val batch = db.batch()
                    if (coreUpdates.isNotEmpty()) {
                        coreUpdates["updatedAt"] = FieldValue.serverTimestamp()
                        batch.update(userRef, coreUpdates)
                    }
                    if (!lifestyleSnap.exists()) {
                        val legacyDiet = DietType.fromRaw(snap.getString("dietType") ?: "").name
                        @Suppress("UNCHECKED_CAST")
                        val legacyAllergies = (snap.get("allergies") as? List<*>)
                            ?.filterIsInstance<String>().orEmpty()
                        val lifestyle = LifestyleProfile(
                            userId = uid,
                            dietType = legacyDiet,
                            allergies = legacyAllergies
                        )
                        batch.set(lifestyleRef, lifestyle.toCreateMap(uid))
                    }
                    if (!clinicalSnap.exists()) {
                        @Suppress("UNCHECKED_CAST")
                        val legacyDeficiencies = (snap.get("confirmedDeficiencies") as? List<*>)
                            ?.filterIsInstance<String>().orEmpty()
                        val legacyMedical = snap.getString("medicalContext").orEmpty()
                        val clinical = ClinicalProfile(
                            userId = uid,
                            confirmedDeficiencies = legacyDeficiencies,
                            medicalContext = legacyMedical
                        )
                        batch.set(clinicalRef, clinical.toCreateMap(uid))
                    }
                    batch.commit().await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveOnboardingProfile(
        userId: String,
        existingProfile: PlayerProfile?,
        submission: OnboardingSubmission
    ): Result<Boolean> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }

            val effectiveGoals = submission.healthGoals.ifEmpty { listOf(HealthGoalOption.GENERAL_HEALTH) }
            val derivedActivity = NutritionCalculator.deriveActivityLevel(submission.weeklyWorkoutDays)
            val derivedPrimaryGoal = NutritionCalculator.derivePrimaryGoal(effectiveGoals)

            val targets = NutritionCalculator.calculateTargets(
                age = submission.age,
                sex = submission.biologicalSex,
                heightCm = submission.heightCm,
                weightKg = submission.weightKg,
                activityLevel = derivedActivity,
                goal = derivedPrimaryGoal,
                dietType = submission.dietType,
                confirmedDeficiencies = submission.confirmedDeficiencies,
                healthGoals = effectiveGoals
            )

            val wasCalibrated = existingProfile?.calibrated == true
            val isNowCalibrated = wasCalibrated || submission.markCompleted
            val awardXp = if (!wasCalibrated && submission.markCompleted) 100 else 0
            val newTotalXp = (existingProfile?.totalXp ?: 0) + awardXp

            val coreProfile = PlayerProfile(
                userId = uid,
                displayName = submission.displayName.trim().take(50).ifEmpty { "Awakened Player" },
                age = submission.age.coerceIn(13, 110),
                biologicalSex = submission.biologicalSex.name,
                heightCm = submission.heightCm.coerceIn(100.0, 250.0),
                weightKg = submission.weightKg.coerceIn(30.0, 300.0),
                country = submission.country.trim().take(60).ifEmpty { "India" },
                unitSystem = submission.unitSystem.name,
                activityLevel = derivedActivity.name,
                primaryGoal = derivedPrimaryGoal.name,
                healthGoals = effectiveGoals.map { it.name },
                onboardingStep = if (isNowCalibrated) 7 else submission.onboardingStep.coerceIn(1, 7),
                reducedMotion = submission.reducedMotion,
                calibrated = isNowCalibrated,
                totalXp = newTotalXp,
                targetCalories = targets.calories,
                targetProteinG = targets.proteinG,
                targetCarbsG = targets.carbsG,
                targetFatG = targets.fatG,
                targetFiberG = targets.fiberG,
                targetWaterMl = targets.waterMl,
                targetIronMg = targets.ironMg,
                targetZincMg = targets.zincMg,
                targetVitaminDIu = targets.vitaminDIu,
                targetBiotinMcg = targets.biotinMcg
            )

            val lifestyleProfile = LifestyleProfile(
                userId = uid,
                dietType = submission.dietType.name,
                allergies = submission.allergies,
                intolerances = submission.intolerances,
                dislikedIngredients = submission.dislikedIngredients,
                regionalCuisine = submission.regionalCuisine,
                dailyFoodBudget = submission.dailyFoodBudget,
                fitnessLevel = submission.fitnessLevel.name,
                workoutSetting = submission.workoutSetting.name,
                availableEquipment = submission.availableEquipment,
                weeklyWorkoutDays = submission.weeklyWorkoutDays,
                physicalLimitations = submission.physicalLimitations
            )

            val clinicalProfile = ClinicalProfile(
                userId = uid,
                hairConcerns = submission.hairConcerns,
                hairPhotoRefs = submission.hairPhotoRefs,
                dermatologistDiagnosis = submission.dermatologistDiagnosis,
                labResultsSummary = submission.labResultsSummary,
                confirmedDeficiencies = submission.confirmedDeficiencies,
                existingSupplements = submission.existingSupplements,
                prescribedMedications = submission.prescribedMedications,
                dietaryRestrictions = submission.dietaryRestrictions,
                medicalContext = submission.medicalContext
            )

            val userRef = db.collection("users").document(uid)
            val lifestyleRef = userRef.collection("health_profile").document("lifestyle")
            val clinicalRef = userRef.collection("health_profile").document("clinical")

            val userSnap = userRef.get().await()
            val lifestyleSnap = lifestyleRef.get().await()
            val clinicalSnap = clinicalRef.get().await()

            val batch = db.batch()
            if (!userSnap.exists()) {
                batch.set(userRef, coreProfile.toCreateMap(uid))
            } else {
                batch.update(userRef, coreProfile.toUpdateMap(newTotalXp))
            }

            if (!lifestyleSnap.exists()) {
                batch.set(lifestyleRef, lifestyleProfile.toCreateMap(uid))
            } else {
                batch.update(lifestyleRef, lifestyleProfile.toUpdateMap())
            }

            if (!clinicalSnap.exists()) {
                batch.set(clinicalRef, clinicalProfile.toCreateMap(uid))
            } else {
                batch.update(clinicalRef, clinicalProfile.toUpdateMap())
            }

            if (awardXp > 0) {
                val eventId = "cal_${UUID.randomUUID().toString().take(12)}"
                val eventRef = userRef.collection("xp_events").document(eventId)
                batch.set(
                    eventRef,
                    mapOf(
                        "userId" to uid,
                        "source" to XpSource.CALIBRATION.name,
                        "title" to "7-Step Health Onboarding Completed",
                        "xpDelta" to awardXp,
                        "dateKey" to currentDateKey(),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(awardXp > 0)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun setReducedMotion(userId: String, enabled: Boolean): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            db.collection("users").document(uid).update(
                mapOf(
                    "reducedMotion" to enabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateNutritionTargets(
        userId: String,
        targetCalories: Int,
        targetProteinG: Int,
        targetFatG: Int,
        targetCarbsG: Int,
        targetFiberG: Int,
        primaryGoal: PrimaryGoal = PrimaryGoal.LEAN_RECOMP,
        dailyFoodBudgetLabel: String? = null
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val safeCalories = targetCalories.coerceIn(1200, 6000)
            val safeProtein = targetProteinG.coerceIn(45, 350)
            val safeFat = targetFatG.coerceIn(30, 220)
            val safeCarbs = targetCarbsG.coerceIn(40, 750)
            val safeFiber = targetFiberG.coerceIn(20, 70)

            val userRef = db.collection("users").document(uid)
            val batch = db.batch()
            batch.update(
                userRef,
                mapOf(
                    "primaryGoal" to primaryGoal.name,
                    "targetCalories" to safeCalories,
                    "targetProteinG" to safeProtein,
                    "targetFatG" to safeFat,
                    "targetCarbsG" to safeCarbs,
                    "targetFiberG" to safeFiber,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (!dailyFoodBudgetLabel.isNullOrBlank()) {
                val lifestyleRef = userRef.collection("health_profile").document("lifestyle")
                val lifestyleSnap = lifestyleRef.get().await()
                if (lifestyleSnap.exists()) {
                    batch.update(
                        lifestyleRef,
                        mapOf(
                            "dailyFoodBudget" to dailyFoodBudgetLabel.trim().take(40),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun logWater(
        userId: String,
        dateKey: String,
        deltaMl: Int,
        targetWaterMl: Int
    ): Result<Int> {
        val path = "users/$userId/daily_checkins/$dateKey"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val userRef = db.collection("users").document(uid)
            val checkinRef = userRef.collection("daily_checkins").document(dateKey)
            val snap = checkinRef.get().await()
            val existing = if (snap.exists()) {
                snap.toObject(DailyCheckin::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            } else null

            val currentWater = existing?.waterMl ?: 0
            val newWater = (currentWater + deltaMl).coerceIn(0, 10000)
            val alreadyDone = existing?.hydrationQuestDone == true
            val newlyCompleted = !alreadyDone && newWater >= targetWaterMl
            val xpAward = if (newlyCompleted) 50 else 0
            val newXpToday = (existing?.xpEarnedToday ?: 0) + xpAward

            val batch = db.batch()
            if (existing == null) {
                val created = DailyCheckin(
                    userId = uid,
                    dateKey = dateKey,
                    waterMl = newWater,
                    hydrationQuestDone = newlyCompleted,
                    xpEarnedToday = newXpToday
                )
                batch.set(checkinRef, created.toCreateMap(uid, dateKey))
            } else {
                batch.update(
                    checkinRef,
                    mapOf(
                        "waterMl" to newWater,
                        "hydrationQuestDone" to (alreadyDone || newlyCompleted),
                        "xpEarnedToday" to newXpToday,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            if (xpAward > 0) {
                batch.update(
                    userRef,
                    mapOf(
                        "totalXp" to FieldValue.increment(xpAward.toLong()),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                val eventId = "hyd_${dateKey}_${UUID.randomUUID().toString().take(8)}"
                batch.set(
                    userRef.collection("xp_events").document(eventId),
                    mapOf(
                        "userId" to uid,
                        "source" to XpSource.HYDRATION_QUEST.name,
                        "title" to "Hydration Target Reached (${newWater} ml)",
                        "xpDelta" to xpAward,
                        "dateKey" to dateKey,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(xpAward)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun completeReadinessQuest(
        userId: String,
        dateKey: String,
        sleepHours: Double,
        energyScore: Int
    ): Result<Int> {
        val path = "users/$userId/daily_checkins/$dateKey"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val safeSleep = sleepHours.coerceIn(0.0, 24.0)
            val safeEnergy = energyScore.coerceIn(1, 10)
            val userRef = db.collection("users").document(uid)
            val checkinRef = userRef.collection("daily_checkins").document(dateKey)
            val snap = checkinRef.get().await()
            val existing = if (snap.exists()) {
                snap.toObject(DailyCheckin::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            } else null

            val alreadyDone = existing?.readinessQuestDone == true
            val xpAward = if (!alreadyDone) 40 else 0
            val newXpToday = (existing?.xpEarnedToday ?: 0) + xpAward

            val batch = db.batch()
            if (existing == null) {
                val created = DailyCheckin(
                    userId = uid,
                    dateKey = dateKey,
                    readinessQuestDone = true,
                    sleepHours = safeSleep,
                    energyScore = safeEnergy,
                    xpEarnedToday = newXpToday
                )
                batch.set(checkinRef, created.toCreateMap(uid, dateKey))
            } else {
                batch.update(
                    checkinRef,
                    mapOf(
                        "readinessQuestDone" to true,
                        "sleepHours" to safeSleep,
                        "energyScore" to safeEnergy,
                        "xpEarnedToday" to newXpToday,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            if (xpAward > 0) {
                batch.update(
                    userRef,
                    mapOf(
                        "totalXp" to FieldValue.increment(xpAward.toLong()),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                val eventId = "rdy_${dateKey}_${UUID.randomUUID().toString().take(8)}"
                batch.set(
                    userRef.collection("xp_events").document(eventId),
                    mapOf(
                        "userId" to uid,
                        "source" to XpSource.READINESS_QUEST.name,
                        "title" to "Logged Daily Readiness (${safeSleep}h sleep)",
                        "xpDelta" to xpAward,
                        "dateKey" to dateKey,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(xpAward)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun completeHairProtocolCheck(
        userId: String,
        dateKey: String
    ): Result<Int> {
        val path = "users/$userId/daily_checkins/$dateKey"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val userRef = db.collection("users").document(uid)
            val checkinRef = userRef.collection("daily_checkins").document(dateKey)
            val snap = checkinRef.get().await()
            val existing = if (snap.exists()) {
                snap.toObject(DailyCheckin::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            } else null

            if (existing?.hairProtocolCheckDone == true) {
                return Result.success(0)
            }

            val xpAward = 35
            val newXpToday = (existing?.xpEarnedToday ?: 0) + xpAward

            val batch = db.batch()
            if (existing == null) {
                val created = DailyCheckin(
                    userId = uid,
                    dateKey = dateKey,
                    hairProtocolCheckDone = true,
                    xpEarnedToday = newXpToday
                )
                batch.set(checkinRef, created.toCreateMap(uid, dateKey))
            } else {
                batch.update(
                    checkinRef,
                    mapOf(
                        "hairProtocolCheckDone" to true,
                        "xpEarnedToday" to newXpToday,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            batch.update(
                userRef,
                mapOf(
                    "totalXp" to FieldValue.increment(xpAward.toLong()),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val eventId = "hair_${dateKey}_${UUID.randomUUID().toString().take(8)}"
            batch.set(
                userRef.collection("xp_events").document(eventId),
                mapOf(
                    "userId" to uid,
                    "source" to XpSource.HAIR_PROTOCOL_CHECK.name,
                    "title" to "Completed Daily Hair & Scalp Check-In",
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
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }
}
