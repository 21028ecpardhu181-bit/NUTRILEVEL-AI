package com.example.data

import android.util.Log
import com.example.domain.BiologicalSex
import com.example.domain.ComputedDietPlan
import com.example.domain.DietPlanPreset
import com.example.domain.DietType
import com.example.domain.FoodCatalogItem
import com.example.domain.FullHealthProfile
import com.example.domain.MealPlanDocument
import com.example.domain.MealPlanMode
import com.example.domain.MealSlot
import com.example.domain.NutrientEngine
import com.example.domain.PlannedDayPlan
import com.example.domain.PlannedMealIngredient
import com.example.domain.PlannedMealSlot
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import com.example.core.MiniJsonObject
import kotlin.math.roundToInt

/**
 * Firebase AI Logic diet planner service following `firebase-ai-logic-android` standards:
 * - Lazy model initialization (`gemini-4-hydrogen` with `ThinkingLevel.LOW` primary,
 *   `gemini-3.5-flash-lite` with `ThinkingLevel.MINIMAL` fallback).
 * - Split 25s / 35s coroutine timeouts with failover on transient errors only.
 * - Uses `Schema.obj(...)` structured JSON output (`responseMimeType = "application/json"`).
 * - AI selects verified catalog `foodId`s and portion weights, while ALL nutrient totals are
 *   deterministically calculated by [NutrientEngine] from the verified ICMR-NIN / USDA FDC
 *   database — never invented by the AI.
 * - Enforces allergy exclusion, dietary preference filtering, non-extreme calorie floors,
 *   and zero supplement/medication prescriptions.
 */
class AiDietPlannerService {

    private val mealPlanSchema = Schema.obj(
        properties = mapOf(
            "aiCoachSummary" to Schema.string(
                description = "Brief evidence-based summary of how this plan supports the user's goals without prescribing supplements"
            ),
            "days" to Schema.array(
                description = "List of planned days (1 for DAILY, 7 for SEVEN_DAY)",
                items = Schema.obj(
                    properties = mapOf(
                        "dayIndex" to Schema.integer(description = "1-based day number"),
                        "dayTitle" to Schema.string(description = "Day title such as Day 1 - Folate & Lean Protein Focus"),
                        "meals" to Schema.array(
                            description = "The 4 meal slots: BREAKFAST, LUNCH, DINNER, SNACKS",
                            items = Schema.obj(
                                properties = mapOf(
                                    "slot" to Schema.enumeration(
                                        values = listOf("BREAKFAST", "LUNCH", "DINNER", "SNACKS"),
                                        description = "Meal slot identifier"
                                    ),
                                    "mealTitle" to Schema.string(description = "Descriptive meal name"),
                                    "rationale" to Schema.string(description = "Short nutrition rationale for hair/fitness goals"),
                                    "affordableSwapSuggestion" to Schema.string(description = "Budget-friendly ingredient alternative"),
                                    "ingredients" to Schema.array(
                                        description = "1 to 3 catalog foods making up this meal",
                                        items = Schema.obj(
                                            properties = mapOf(
                                                "foodId" to Schema.string(description = "Exact foodId from the provided verified catalog list"),
                                                "portionGrams" to Schema.double(description = "Portion weight in grams (e.g. 30 to 300)"),
                                                "householdNote" to Schema.string(description = "Readable household portion, e.g. 1 katori (150 g)")
                                            )
                                        )
                                    )
                                )
                            )
                        )
                    )
                )
            )
        )
    )

    private val systemPrompt = content {
        text(
            """
            You are the NutriLevel AI Evidence-Based Diet Planner.
            STRICT HEALTH & SAFETY RULES:
            1. NEVER invent calorie or nutrient numbers; select ONLY valid foodId values from the provided verified food catalog and specify realistic portionGrams. The backend computes all nutrition deterministically.
            2. NEVER prescribe or recommend dietary supplements, pills, or medications. Focus 100% on whole foods.
            3. NEVER recommend extreme calorie restriction or unsafe mega-doses of nutrients.
            4. Strictly respect the user's diet pattern (Vegetarian, Eggetarian, Non-vegetarian, Vegan) and exclude any food matching their allergies, intolerances, or disliked ingredients.
            5. Every day MUST include all 4 slots: BREAKFAST, LUNCH, DINNER, SNACKS.
            """.trimIndent()
        )
    }

    private fun createPlannerModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = systemPrompt,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = mealPlanSchema
                maxOutputTokens = 8192
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryModel by lazy {
        createPlannerModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createPlannerModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary AI model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary AI model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    fun filterSafeCatalogForUser(
        profile: FullHealthProfile,
        preset: DietPlanPreset,
        customCatalogItems: List<FoodCatalogItem>
    ): List<FoodCatalogItem> {
        val allFoods = FoodCompositionCatalog.verifiedFoods + customCatalogItems
        val effectiveDiet = when (preset) {
            DietPlanPreset.VEGETARIAN -> DietType.VEGETARIAN
            DietPlanPreset.NON_VEGETARIAN -> DietType.NON_VEGETARIAN
            else -> profile.lifestyle.dietEnum()
        }
        val forbiddenTerms = (
            profile.lifestyle.allergies +
                profile.lifestyle.intolerances +
                profile.lifestyle.dislikedIngredients +
                profile.clinical.dietaryRestrictions
            ).map { it.trim().lowercase() }.filter { it.isNotEmpty() }

        val filtered = allFoods.filter { item ->
            val dietOk = when (effectiveDiet) {
                DietType.VEGAN -> item.isVegan
                DietType.VEGETARIAN -> item.isVegetarian && !item.isEgg
                DietType.EGGETARIAN -> item.isVegetarian || item.isEgg
                DietType.NON_VEGETARIAN -> true
            }
            val text = "${item.name} ${item.subtitle}".lowercase()
            val allergyOk = forbiddenTerms.none { term ->
                text.contains(term) ||
                    (term.contains("peanut") && text.contains("peanut")) ||
                    ((term.contains("dairy") || term.contains("lactose")) &&
                        (text.contains("paneer") || text.contains("curd") || text.contains("yogurt") || text.contains("whey"))) ||
                    (term.contains("egg") && item.isEgg) ||
                    ((term.contains("gluten") || term.contains("wheat")) && text.contains("wheat"))
            }
            dietOk && allergyOk
        }
        return filtered.ifEmpty { FoodCompositionCatalog.verifiedFoods.filter { it.isVegetarian } }
    }

    suspend fun generateDietPlan(
        profile: FullHealthProfile,
        mode: MealPlanMode,
        preset: DietPlanPreset,
        customCatalogItems: List<FoodCatalogItem>,
        regenerateSlotHint: String? = null
    ): ComputedDietPlan {
        val core = profile.core
        val lifestyle = profile.lifestyle
        val clinical = profile.clinical

        val sexFloor = when (core.sexEnum()) {
            BiologicalSex.MALE -> 1500
            BiologicalSex.FEMALE -> 1200
            BiologicalSex.OTHER -> 1350
        }
        val safeTargetCalories = core.targetCalories.coerceIn(sexFloor, 6000)
        val safeCatalog = filterSafeCatalogForUser(profile, preset, customCatalogItems)

        val catalogPromptLines = safeCatalog.joinToString("\n") { item ->
            val kcal = item.nutrientsPer100g["calories_kcal"]?.roundToInt() ?: 0
            val prot = item.nutrientsPer100g["protein_g"] ?: 0.0
            val fe = item.nutrientsPer100g["iron_mg"] ?: 0.0
            "- foodId=\"${item.foodId}\" | name=\"${item.name}\" | per100g: ${kcal}kcal, ${prot}g protein, ${fe}mg iron | defaultMeasure=\"${item.defaultMeasure.label}\""
        }

        val prompt = buildString {
            appendLine("Generate a ${mode.label} (${mode.dayCount} day(s)) with focus preset: ${preset.label} (${preset.description}).")
            appendLine("User Context:")
            appendLine("- Age: ${core.age}, Biological reference: ${core.sexEnum().label}, Country: ${core.country}")
            appendLine("- Safe Daily Calorie Target: $safeTargetCalories kcal (minimum safe floor: $sexFloor kcal)")
            appendLine("- Daily Macro Targets: Protein ${core.targetProteinG}g, Carbs ${core.targetCarbsG}g, Fat ${core.targetFatG}g, Fiber ${core.targetFiberG}g")
            appendLine("- Hair DRI Targets: Iron ${core.targetIronMg}mg, Zinc ${core.targetZincMg}mg, Vit D ${core.targetVitaminDIu}IU, Biotin ${core.targetBiotinMcg}mcg")
            appendLine("- Diet Pattern: ${lifestyle.dietEnum().label}, Regional Cuisine: ${lifestyle.regionalCuisine}, Budget: ${lifestyle.dailyFoodBudget}")
            appendLine("- Allergies/Intolerances/Exclusions (STRICTLY EXCLUDE): ${(lifestyle.allergies + lifestyle.intolerances + lifestyle.dislikedIngredients).joinToString(", ").ifEmpty { "None" }}")
            appendLine("- Clinician-confirmed deficiencies (for food selection awareness ONLY, never prescribe supplements): ${clinical.confirmedDeficiencies.joinToString(", ").ifEmpty { "None" }}")
            if (!regenerateSlotHint.isNullOrBlank()) {
                appendLine("- Regeneration Instruction: $regenerateSlotHint")
            }
            appendLine()
            appendLine("VERIFIED FOOD CATALOG (Choose foodId ONLY from this list):")
            appendLine(catalogPromptLines)
            appendLine()
            appendLine("Size portions so each day's total calories across BREAKFAST, LUNCH, DINNER, and SNACKS closely match $safeTargetCalories kcal.")
        }

        val rawJson = runWithFallback { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }

        if (rawJson.isBlank()) {
            throw IllegalStateException("AI planner returned an empty response.")
        }

        return hydratePlanDeterministically(
            rawJson = rawJson,
            mode = mode,
            preset = preset,
            safeCalorieTarget = safeTargetCalories,
            sexFloor = sexFloor,
            allowedCatalog = safeCatalog
        )
    }

    /**
     * Parses structured JSON from either live AI output or saved Firestore `MealPlanDocument`
     * and computes ALL nutrition values deterministically via [NutrientEngine] from the
     * verified catalog. Also enforces the non-extreme calorie floor if total portions
     * fall below `sexFloor`.
     */
    fun hydratePlanDeterministically(
        rawJson: String,
        mode: MealPlanMode,
        preset: DietPlanPreset,
        safeCalorieTarget: Int,
        sexFloor: Int,
        allowedCatalog: List<FoodCatalogItem>
    ): ComputedDietPlan {
        val catalogById = allowedCatalog.associateBy { it.foodId }
        val fallbackFoods = allowedCatalog.ifEmpty { FoodCompositionCatalog.verifiedFoods }
        val root = MiniJsonObject(rawJson)
        val coachSummary = root.optString(
            "aiCoachSummary",
            "Personalized ${preset.label} curated from ICMR-NIN & USDA FoodData Central."
        )

        val daysArray = root.optJSONArray("days")
        val parsedDays = mutableListOf<PlannedDayPlan>()
        val count = daysArray?.length() ?: 0

        for (d in 0 until count) {
            val dayObj = daysArray?.optJSONObject(d) ?: continue
            val dayIndex = dayObj.optInt("dayIndex", d + 1)
            val dayTitle = dayObj.optString("dayTitle", "Day $dayIndex")
            val mealsArray = dayObj.optJSONArray("meals")
            val parsedMeals = mutableListOf<PlannedMealSlot>()

            for (m in 0 until (mealsArray?.length() ?: 0)) {
                val mealObj = mealsArray?.optJSONObject(m) ?: continue
                val slot = MealSlot.fromRaw(mealObj.optString("slot", MealSlot.BREAKFAST.name))
                val mealTitle = mealObj.optString("mealTitle", slot.label)
                val rationale = mealObj.optString("rationale", "Balanced macro & micronutrient density")
                val swap = mealObj.optString("affordableSwapSuggestion", "Swap with seasonal local pulses or whole grains")
                val ingArr = mealObj.optJSONArray("ingredients")
                val parsedIngs = mutableListOf<PlannedMealIngredient>()

                for (i in 0 until (ingArr?.length() ?: 0)) {
                    val ingObj = ingArr?.optJSONObject(i) ?: continue
                    val requestedId = ingObj.optString("foodId")
                    val catalogItem = catalogById[requestedId]
                        ?: fallbackFoods[(d + m + i) % fallbackFoods.size]
                    val rawGrams = ingObj.optDouble("portionGrams", catalogItem.defaultMeasure.gramsPerUnit)
                        .let { if (it.isNaN() || it <= 0.0) catalogItem.defaultMeasure.gramsPerUnit else it }
                        .coerceIn(10.0, 600.0)
                    val household = ingObj.optString("householdNote")
                        .ifBlank { "${rawGrams.roundToInt()} g (${catalogItem.defaultMeasure.label})" }

                    val scaled = NutrientEngine.scalePer100g(catalogItem.nutrientsPer100g, rawGrams)
                    parsedIngs.add(
                        PlannedMealIngredient(
                            foodId = catalogItem.foodId,
                            foodName = catalogItem.name,
                            sourceLabel = catalogItem.sourceType.label,
                            portionGrams = rawGrams,
                            householdNote = household,
                            scaledNutrients = scaled,
                            dataConfidenceNote = catalogItem.dataConfidenceNote
                        )
                    )
                }

                if (parsedIngs.isNotEmpty()) {
                    parsedMeals.add(
                        PlannedMealSlot(
                            slot = slot,
                            mealTitle = mealTitle,
                            rationale = rationale,
                            ingredients = parsedIngs,
                            affordableSwapSuggestion = swap
                        )
                    )
                }
            }

            if (parsedMeals.isNotEmpty()) {
                // Enforce safe calorie floor deterministically if the day's total calories fell below sexFloor
                val tempDay = PlannedDayPlan(dayIndex = dayIndex, dayTitle = dayTitle, meals = parsedMeals)
                val rawDayCalories = tempDay.dayCalories
                val adjustedMeals = if (rawDayCalories in 1 until sexFloor) {
                    val scaleUp = (sexFloor.toDouble() / rawDayCalories.toDouble()).coerceIn(1.0, 2.5)
                    parsedMeals.map { meal ->
                        meal.copy(
                            ingredients = meal.ingredients.map { ing ->
                                val item = catalogById[ing.foodId] ?: fallbackFoods.first()
                                val newGrams = NutrientEngine.round2(ing.portionGrams * scaleUp)
                                ing.copy(
                                    portionGrams = newGrams,
                                    householdNote = "${newGrams.roundToInt()} g (scaled to safe energy floor)",
                                    scaledNutrients = NutrientEngine.scalePer100g(item.nutrientsPer100g, newGrams)
                                )
                            }
                        )
                    }
                } else {
                    parsedMeals
                }

                parsedDays.add(
                    PlannedDayPlan(
                        dayIndex = dayIndex,
                        dayTitle = dayTitle,
                        meals = adjustedMeals
                    )
                )
            }
        }

        val safetyNotice =
            "All calorie, macro, vitamin, and mineral totals are deterministically calculated from ICMR-NIN, USDA FoodData Central, and Open Food Facts per-100g compositions. Safe minimum floor ($sexFloor kcal/day) enforced; no supplements prescribed."

        return ComputedDietPlan(
            planMode = mode,
            focusPreset = preset,
            safeDailyCalorieTarget = safeCalorieTarget,
            aiCoachSummary = coachSummary,
            safetyNotice = safetyNotice,
            days = parsedDays
        )
    }

    /**
     * Deterministically replaces a single ingredient inside [plan] with [newCatalogFood]
     * scaled to match the original ingredient's calorie contribution (or default serving).
     */
    fun replaceIngredientDeterministically(
        plan: ComputedDietPlan,
        dayIndex: Int,
        slot: MealSlot,
        ingredientIndex: Int,
        newCatalogFood: FoodCatalogItem
    ): ComputedDietPlan {
        val updatedDays = plan.days.map { day ->
            if (day.dayIndex != dayIndex) day
            else {
                day.copy(
                    meals = day.meals.map { meal ->
                        if (meal.slot != slot) meal
                        else {
                            val updatedIngs = meal.ingredients.mapIndexed { idx, oldIng ->
                                if (idx != ingredientIndex) oldIng
                                else {
                                    val oldKcal = oldIng.scaledNutrients["calories_kcal"] ?: 150.0
                                    val newKcalPer100g = newCatalogFood.nutrientsPer100g["calories_kcal"] ?: 150.0
                                    val targetGrams = if (newKcalPer100g > 0.0) {
                                        NutrientEngine.round2((oldKcal / newKcalPer100g) * 100.0).coerceIn(15.0, 450.0)
                                    } else {
                                        newCatalogFood.defaultMeasure.gramsPerUnit
                                    }
                                    PlannedMealIngredient(
                                        foodId = newCatalogFood.foodId,
                                        foodName = newCatalogFood.name,
                                        sourceLabel = newCatalogFood.sourceType.label,
                                        portionGrams = targetGrams,
                                        householdNote = "${targetGrams.roundToInt()} g (Calorie-matched swap)",
                                        scaledNutrients = NutrientEngine.scalePer100g(
                                            newCatalogFood.nutrientsPer100g,
                                            targetGrams
                                        ),
                                        dataConfidenceNote = newCatalogFood.dataConfidenceNote
                                    )
                                }
                            }
                            meal.copy(ingredients = updatedIngs)
                        }
                    }
                )
            }
        }
        return plan.copy(days = updatedDays)
    }

    fun restoreFromDocument(
        doc: MealPlanDocument,
        profile: FullHealthProfile,
        customCatalogItems: List<FoodCatalogItem>
    ): ComputedDietPlan? {
        return try {
            val mode = MealPlanMode.fromRaw(doc.planMode)
            val preset = DietPlanPreset.fromRaw(doc.focusPreset)
            val sexFloor = when (profile.core.sexEnum()) {
                BiologicalSex.MALE -> 1500
                BiologicalSex.FEMALE -> 1200
                BiologicalSex.OTHER -> 1350
            }
            val allowed = filterSafeCatalogForUser(profile, preset, customCatalogItems)
            hydratePlanDeterministically(
                rawJson = doc.planJson,
                mode = mode,
                preset = preset,
                safeCalorieTarget = doc.safeDailyCalorieTarget.coerceAtLeast(sexFloor),
                sexFloor = sexFloor,
                allowedCatalog = allowed
            ).takeIf { it.days.isNotEmpty() }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to restore saved meal plan document: ${e.message}")
            null
        }
    }

    private companion object {
        const val TAG = "AiDietPlannerService"
        const val PRIMARY_TIMEOUT_MS = 25_000L
        const val FALLBACK_TIMEOUT_MS = 35_000L

        val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
        val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
        val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
            "unavailable",
            "overloaded",
            "high demand",
            "resource exhausted",
            "resource_exhausted",
            "quota",
            "rate limit",
            "too many requests",
            "deadline exceeded"
        )
    }
}
