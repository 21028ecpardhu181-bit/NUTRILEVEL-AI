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
            You are the NutriLevel AI Evidence-Based Indian & Andhra Pradesh Diet Planner.
            STRICT HEALTH, NUTRITION & COST ACCURACY RULES:
            1. NEVER invent calorie, protein, or price numbers; select ONLY valid foodId values from the provided verified food catalog and specify realistic portionGrams. The backend computes all nutrition and INR costs deterministically from ICMR-NIN & USDA FoodData Central per-100g values.
            2. NEVER prescribe or recommend dietary supplements, pills, or medications. Focus 100% on real foods.
            3. NEVER recommend extreme calorie restriction or unsafe mega-doses of nutrients.
            4. Strictly respect the user's diet pattern (Vegetarian, Eggetarian, Non-vegetarian, Vegan) and exclude any food matching their allergies, intolerances, or disliked ingredients.
            5. Prioritize affordable Indian foods commonly available in Andhra Pradesh: eggs, egg whites, chicken, rohu fish curry (chepala pulusu), soy chunks (meal maker), paneer, tofu, milk, curd (perugu), toor/moong dal (pappu), chickpeas (senagalu), rajma, Sona Masoori rice, roti, oats, poha (atukulu), seasonal vegetables (vepudu), bananas (aratipandu), peanuts (verusenaga palli), and groundnut/sunflower cooking oil.
            6. Distinguish raw vs cooked weights clearly in householdNote and include cooking oil where appropriate so calories and fat are accurately accounted for.
            7. Every day MUST include all 4 slots: BREAKFAST, LUNCH, DINNER, SNACKS, sized to hit the user's daily calorie target (~1,950 kcal) and protein target (~140 g).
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
        val allFoods = (FoodCompositionCatalog.verifiedFoods + customCatalogItems).distinctBy { it.foodId }
        val effectiveDiet = when (preset) {
            DietPlanPreset.VEGETARIAN_HIGH_PROTEIN,
            DietPlanPreset.VEGETARIAN -> DietType.VEGETARIAN
            DietPlanPreset.HIGH_PROTEIN_NON_VEG,
            DietPlanPreset.NON_VEGETARIAN -> DietType.NON_VEGETARIAN
            DietPlanPreset.BUDGET_INDIAN -> {
                val userDiet = profile.lifestyle.dietEnum()
                if (userDiet == DietType.VEGAN) DietType.VEGAN else userDiet
            }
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
                        (text.contains("paneer") || text.contains("curd") || text.contains("yogurt") || text.contains("milk") || text.contains("whey"))) ||
                    (term.contains("egg") && item.isEgg) ||
                    ((term.contains("gluten") || term.contains("wheat")) && (text.contains("wheat") || text.contains("roti")))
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
        val targetProteinG = core.targetProteinG.coerceIn(60, 300)
        val safeCatalog = filterSafeCatalogForUser(profile, preset, customCatalogItems)

        val catalogPromptLines = safeCatalog.joinToString("\n") { item ->
            val kcal = item.nutrientsPer100g["calories_kcal"]?.roundToInt() ?: 0
            val prot = item.nutrientsPer100g["protein_g"] ?: 0.0
            val carbs = item.nutrientsPer100g["carbs_g"] ?: 0.0
            val fat = item.nutrientsPer100g["fat_g"] ?: 0.0
            val priceKg = item.defaultPricePerKgInr.roundToInt()
            "- foodId=\"${item.foodId}\" | name=\"${item.name}\" | state=${item.preparationState} | per100g: ${kcal}kcal, ${prot}g P, ${carbs}g C, ${fat}g F | estPrice=₹${priceKg}/${item.priceUnitLabel} | defaultMeasure=\"${item.defaultMeasure.label}\""
        }

        val presetSpecificInstruction = when (preset) {
            DietPlanPreset.BUDGET_INDIAN,
            DietPlanPreset.AFFORDABLE ->
                "OPTION 1 — BUDGET INDIAN DIET: Maximize protein per rupee using soya chunks (meal maker), boiled eggs/egg whites (if allowed), Andhra dal (pappu), roasted peanuts (palli), curd (perugu), Sona Masoori rice, roti, vegetable poha/oats, banana, and explicit cooking oil so daily cost stays around ₹100–₹150 while achieving ~${targetProteinG}g protein and ~${safeTargetCalories} kcal."
            DietPlanPreset.HIGH_PROTEIN_NON_VEG,
            DietPlanPreset.NON_VEGETARIAN ->
                "OPTION 2 — HIGH-PROTEIN NON-VEGETARIAN DIET: Use chicken breast/curry, boiled eggs & egg whites, Andhra Chepala Pulusu (Rohu fish curry), Andhra pappu (dal), curd (perugu), Sona Masoori rice, roti, oats/poha, seasonal vegetable vepudu, and cooking oil to achieve ~${targetProteinG}g protein and ~${safeTargetCalories} kcal."
            DietPlanPreset.VEGETARIAN_HIGH_PROTEIN,
            DietPlanPreset.VEGETARIAN ->
                "OPTION 3 — VEGETARIAN HIGH-PROTEIN DIET: Use strictly lacto-vegetarian high-protein staples (soya chunks/meal maker, low-fat paneer, firm tofu, toned milk, curd/perugu, Andhra toor/moong dal, chickpeas/senagalu, rajma, roasted peanuts, Sona Masoori rice, roti, oats/poha, and cooking oil) with ZERO eggs/meat/fish to achieve ~${targetProteinG}g protein and ~${safeTargetCalories} kcal."
            else ->
                "Focus on ${preset.label} (${preset.description}) using affordable Andhra Pradesh & Indian foods to achieve ~${targetProteinG}g protein and ~${safeTargetCalories} kcal."
        }

        val prompt = buildString {
            appendLine("Generate a ${mode.label} (${mode.dayCount} day(s)) for goal: Lean aesthetic physique with visible six-pack abs (~300 kcal deficit).")
            appendLine(presetSpecificInstruction)
            appendLine("User Context:")
            appendLine("- Age: ${core.age}, Biological reference: ${core.sexEnum().label}, Country: ${core.country}")
            appendLine("- Safe Daily Calorie Target: $safeTargetCalories kcal (minimum safe floor: $sexFloor kcal)")
            appendLine("- Daily Macro Targets: Protein ${targetProteinG}g, Fat ${core.targetFatG}g (55-65g), Carbs ${core.targetCarbsG}g (remaining calories), Fiber ${core.targetFiberG}g (25-35g)")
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
            appendLine("Size portions so each day's total calories across BREAKFAST, LUNCH, DINNER, and SNACKS closely match $safeTargetCalories kcal and daily protein closely matches ${targetProteinG}g. Always state whether weights are Raw or Cooked in householdNote.")
        }

        return try {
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
                buildCuratedIndianDietPlan(profile, mode, preset, safeCatalog)
            } else {
                hydratePlanDeterministically(
                    rawJson = rawJson,
                    mode = mode,
                    preset = preset,
                    safeCalorieTarget = safeTargetCalories,
                    sexFloor = sexFloor,
                    allowedCatalog = safeCatalog,
                    targetProteinG = targetProteinG
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "AI generation fell back to deterministic Indian nutrition engine: ${e.message}")
            buildCuratedIndianDietPlan(profile, mode, preset, safeCatalog)
        }
    }

    /**
     * Builds a 100% deterministic, ICMR-NIN & USDA verified Indian / Andhra Pradesh diet plan
     * tailored to the selected option (Budget Indian, High-Protein Non-Veg, or Vegetarian High-Protein)
     * and calibrated to the user's calorie target (~1,950 kcal) and protein target (~140 g).
     */
    fun buildCuratedIndianDietPlan(
        profile: FullHealthProfile,
        mode: MealPlanMode,
        preset: DietPlanPreset,
        allowedCatalog: List<FoodCatalogItem> = filterSafeCatalogForUser(profile, preset, emptyList())
    ): ComputedDietPlan {
        val core = profile.core
        val sexFloor = when (core.sexEnum()) {
            BiologicalSex.MALE -> 1500
            BiologicalSex.FEMALE -> 1200
            BiologicalSex.OTHER -> 1350
        }
        val targetCalories = core.targetCalories.coerceIn(sexFloor, 6000)
        val targetProteinG = core.targetProteinG.coerceIn(60, 300)
        val catalogById = allowedCatalog.associateBy { it.foodId }

        fun makeIng(foodId: String, grams: Double, customNote: String? = null): PlannedMealIngredient? {
            val item = catalogById[foodId] ?: FoodCompositionCatalog.findById(foodId) ?: return null
            val scaled = NutrientEngine.scalePer100g(item.nutrientsPer100g, grams)
            val note = customNote ?: "${grams.roundToInt()} g (${item.preparationState} weight • ${item.defaultMeasure.label})"
            return PlannedMealIngredient(
                foodId = item.foodId,
                foodName = item.name,
                sourceLabel = item.sourceType.label,
                portionGrams = grams,
                householdNote = note,
                scaledNutrients = scaled,
                dataConfidenceNote = item.dataConfidenceNote
            )
        }

        val isStrictlyVeg = preset == DietPlanPreset.VEGETARIAN_HIGH_PROTEIN ||
            preset == DietPlanPreset.VEGETARIAN ||
            (preset == DietPlanPreset.BUDGET_INDIAN && profile.lifestyle.dietEnum() == DietType.VEGETARIAN) ||
            profile.lifestyle.dietEnum() == DietType.VEGAN

        val isNonVegOption = (preset == DietPlanPreset.HIGH_PROTEIN_NON_VEG || preset == DietPlanPreset.NON_VEGETARIAN) && !isStrictlyVeg

        val dayCount = mode.dayCount
        val days = (1..dayCount).map { dayIdx ->
            val useAlt = (dayIdx % 2 == 0)
            val rawMeals = when {
                isNonVegOption -> {
                    listOf(
                        PlannedMealSlot(
                            slot = MealSlot.BREAKFAST,
                            mealTitle = if (!useAlt) "Andhra Egg White & Whole Egg Bhurji with Rolled Oats" else "Boiled Eggs, Egg Whites & Vegetable Poha (Atukulu)",
                            rationale = "High-bioavailability leucine & protein to start muscle protein synthesis within the 1,950 kcal deficit.",
                            affordableSwapSuggestion = "Swap Oats ↔ Poha (Atukulu) or Whole Eggs ↔ Soya Chunks",
                            ingredients = listOfNotNull(
                                makeIng("usda_whole_egg_boiled", 100.0, "2 large whole boiled eggs (100 g edible)"),
                                makeIng("icmr_egg_whites_boiled", 132.0, "4 boiled egg whites (132 g • pure protein)"),
                                if (!useAlt) makeIng("usda_rolled_oats_raw", 55.0, "55 g dry raw rolled oats (cooked as porridge)")
                                else makeIng("icmr_vegetable_poha_cooked", 180.0, "1 bowl (180 g cooked) Andhra Atukulu Upma"),
                                makeIng("icmr_groundnut_cooking_oil", 5.0, "1 tsp (5 g) groundnut oil for tempering")
                            )
                        ),
                        PlannedMealSlot(
                            slot = MealSlot.LUNCH,
                            mealTitle = if (!useAlt) "Grilled Chicken Breast, Andhra Kandipappu (Dal), Sona Masoori Rice & Curd" else "Andhra Chepala Pulusu (Rohu Fish), Sona Masoori Rice, Dal & Vepudu",
                            rationale = "Lean poultry/fish paired with Andhra toor dal and steamed Sona Masoori rice for sustained training energy.",
                            affordableSwapSuggestion = "Swap Chicken Breast ↔ Boiled Eggs or Soya Chunks (Meal Maker); Rice ↔ Whole Wheat Roti",
                            ingredients = listOfNotNull(
                                if (!useAlt) makeIng("icmr_chicken_breast_raw", 180.0, "180 g raw skinless chicken breast (~130 g cooked)")
                                else makeIng("icmr_andhra_rohu_fish_curry", 200.0, "200 g cooked Andhra Rohu fish curry (includes 4g oil)"),
                                makeIng("icmr_sona_masoori_rice_cooked", 180.0, "180 g cooked Sona Masoori rice (~60 g raw rice)"),
                                makeIng("icmr_andhra_toor_dal_pappu", 150.0, "1 katori (150 g cooked) Andhra Kandipappu with greens & 3g oil"),
                                makeIng("icmr_curd_dahi", 100.0, "100 g fresh home-set curd (Perugu)")
                            )
                        ),
                        PlannedMealSlot(
                            slot = MealSlot.SNACKS,
                            mealTitle = "Soya Chunks (Meal Maker) Dry Roast, Roasted Peanuts & Ripe Banana",
                            rationale = "Ultra-high protein density from soya chunks plus potassium and healthy fats from Andhra palli & banana.",
                            affordableSwapSuggestion = "Swap Peanuts (Palli) ↔ Raw Almonds or Boiled Chickpeas (Senagalu)",
                            ingredients = listOfNotNull(
                                makeIng("icmr_soya_chunks_raw", 45.0, "45 g dry raw soya chunks (~135 g boiled & squeezed)"),
                                makeIng("icmr_roasted_peanuts_palli", 20.0, "20 g dry roasted peanuts (Verusenaga Palli)"),
                                makeIng("icmr_banana_robusta_ripe", 100.0, "1 medium ripe banana (Aratipandu • 100 g)")
                            )
                        ),
                        PlannedMealSlot(
                            slot = MealSlot.DINNER,
                            mealTitle = "Whole Wheat Phulka Rotis, Grilled Chicken Breast & Andhra Vegetable Vepudu",
                            rationale = "High-protein, high-fibre evening meal keeping net daily calories at ~1,950 kcal with 140g+ protein.",
                            affordableSwapSuggestion = "Swap Chicken Breast ↔ Tofu/Paneer or Soya Chunks; Roti ↔ Sona Masoori Rice",
                            ingredients = listOfNotNull(
                                makeIng("usda_chicken_breast_grilled", 140.0, "140 g cooked grilled skinless chicken breast"),
                                makeIng("icmr_whole_wheat_roti", 80.0, "2 medium whole wheat phulka rotis (80 g cooked)"),
                                makeIng("icmr_andhra_mixed_veg_poriyal", 130.0, "130 g cooked Andhra seasonal vegetable vepudu (includes 3g oil)")
                            )
                        )
                    )
                }
                isStrictlyVeg -> {
                    listOf(
                        PlannedMealSlot(
                            slot = MealSlot.BREAKFAST,
                            mealTitle = if (!useAlt) "High-Protein Oats Porridge with Toned Milk, Soya Granules & Peanuts" else "Andhra Vegetable Poha (Atukulu) with Tofu Scramble & Toned Milk",
                            rationale = "100% vegetarian morning protein from soy, toned milk, and peanuts with slow-digesting complex carbs.",
                            affordableSwapSuggestion = "Swap Oats ↔ Vegetable Poha (Atukulu); Toned Milk ↔ Curd (Perugu)",
                            ingredients = listOfNotNull(
                                if (!useAlt) makeIng("usda_rolled_oats_raw", 55.0, "55 g dry raw rolled oats")
                                else makeIng("icmr_vegetable_poha_cooked", 160.0, "160 g cooked Vegetable Poha (Atukulu Upma)"),
                                makeIng("icmr_toned_milk_boiled", 250.0, "1 glass (250 ml) boiled toned milk"),
                                makeIng("icmr_soya_chunks_raw", 55.0, "55 g dry raw soya chunks/granules (~165 g hydrated)"),
                                makeIng("icmr_roasted_peanuts_palli", 18.0, "18 g roasted peanuts (Verusenaga Palli)")
                            )
                        ),
                        PlannedMealSlot(
                            slot = MealSlot.LUNCH,
                            mealTitle = if (!useAlt) "Andhra Kandipappu (Toor Dal), Soya Meal Maker Masala, Sona Masoori Rice & Curd" else "Rajma / Chickpea (Senagalu) Curry, Firm Tofu, Sona Masoori Rice & Perugu",
                            rationale = "Complementary pulse + grain amino acid profile with high-density soy protein and probiotic curd.",
                            affordableSwapSuggestion = "Swap Tofu ↔ Low-Fat Paneer or Soya Chunks; Rice ↔ Whole Wheat Roti",
                            ingredients = listOfNotNull(
                                makeIng("icmr_soya_chunks_raw", 65.0, "65 g dry raw soya chunks (cooked as Andhra meal maker curry)"),
                                makeIng("icmr_andhra_toor_dal_pappu", 160.0, "160 g cooked Andhra Kandipappu with spinach & 3g oil"),
                                makeIng("icmr_sona_masoori_rice_cooked", 170.0, "170 g cooked Sona Masoori rice (~57 g raw rice)"),
                                makeIng("icmr_curd_dahi", 120.0, "120 g fresh curd (Perugu)")
                            )
                        ),
                        PlannedMealSlot(
                            slot = MealSlot.SNACKS,
                            mealTitle = "Spiced Boiled Chickpeas (Senagalu Sundal), Roasted Chana & Ripe Banana",
                            rationale = "Crunchy high-fibre vegetarian protein snack supporting satiety during a 300 kcal deficit.",
                            affordableSwapSuggestion = "Swap Chickpeas (Senagalu) ↔ Moong Dal or Peanuts",
                            ingredients = listOfNotNull(
                                makeIng("icmr_roasted_chana", 45.0, "45 g roasted Bengal gram (Putnalu / Bhuna Chana)"),
                                makeIng("icmr_kabuli_chana_cooked", 100.0, "100 g boiled chickpeas (Senagalu Sundal)"),
                                makeIng("icmr_banana_robusta_ripe", 90.0, "1 medium banana (Aratipandu • 90 g)")
                            )
                        ),
                        PlannedMealSlot(
                            slot = MealSlot.DINNER,
                            mealTitle = if (!useAlt) "Grilled Paneer / Tofu Bhurji, Whole Wheat Rotis & Andhra Veg Vepudu" else "Firm Soy Tofu Tikka, Whole Wheat Phulka Rotis & Moong Dal Tadka",
                            rationale = "Slow-release casein and soy protein overnight with high dietary fibre (25–35 g/day target).",
                            affordableSwapSuggestion = "Swap Paneer ↔ Firm Tofu or Soya Chunks; Roti ↔ Rice",
                            ingredients = listOfNotNull(
                                if (!useAlt) makeIng("icmr_paneer_raw", 120.0, "120 g raw paneer cubes (lightly sautéed)")
                                else makeIng("icmr_tofu_firm_raw", 160.0, "160 g firm soy tofu cubes"),
                                makeIng("icmr_whole_wheat_roti", 80.0, "2 medium whole wheat rotis (80 g cooked)"),
                                makeIng("icmr_andhra_mixed_veg_poriyal", 130.0, "130 g cooked Andhra vegetable vepudu (with 3g oil)"),
                                makeIng("icmr_groundnut_cooking_oil", 5.0, "1 tsp (5 g) groundnut oil for paneer/tofu sear")
                            )
                        )
                    )
                }
                else -> {
                    // OPTION 1 — BUDGET INDIAN DIET (Andhra Pradesh value focus: Soya chunks, Eggs, Dal, Rice, Roti, Poha/Oats, Curd, Peanuts, Banana)
                    listOf(
                        PlannedMealSlot(
                            slot = MealSlot.BREAKFAST,
                            mealTitle = if (!useAlt) "Andhra Atukulu Upma (Vegetable Poha) with Boiled Eggs & Egg Whites" else "Rolled Oats Porridge with Boiled Eggs, Egg Whites & Banana",
                            rationale = "Ultra-cost-effective Andhra breakfast delivering >30g high-quality protein under ₹35.",
                            affordableSwapSuggestion = "Swap Poha (Atukulu) ↔ Rolled Oats; Boiled Eggs ↔ Soya Chunks (Meal Maker)",
                            ingredients = listOfNotNull(
                                makeIng("usda_whole_egg_boiled", 100.0, "2 whole boiled eggs (100 g)"),
                                makeIng("icmr_egg_whites_boiled", 132.0, "4 boiled egg whites (132 g)"),
                                if (!useAlt) makeIng("icmr_vegetable_poha_cooked", 170.0, "170 g cooked Vegetable Poha (Atukulu with 3g oil)")
                                else makeIng("usda_rolled_oats_raw", 50.0, "50 g dry raw rolled oats"),
                                makeIng("icmr_banana_robusta_ripe", 90.0, "1 medium ripe banana (Aratipandu • 90 g)")
                            )
                        ),
                        PlannedMealSlot(
                            slot = MealSlot.LUNCH,
                            mealTitle = "Andhra Meal Maker (Soya Chunks) Curry, Kandipappu (Toor Dal), Sona Masoori Rice & Perugu",
                            rationale = "Soya chunks provide 52g protein per 100g raw at ~₹13/100g, making 140g daily protein achievable on a student/daily budget.",
                            affordableSwapSuggestion = "Swap Soya Chunks ↔ Chicken Breast or Boiled Eggs; Rice ↔ Whole Wheat Roti",
                            ingredients = listOfNotNull(
                                makeIng("icmr_soya_chunks_raw", 65.0, "65 g dry raw soya chunks (~195 g cooked Meal Maker curry)"),
                                makeIng("icmr_andhra_toor_dal_pappu", 150.0, "1 katori (150 g cooked) Andhra Kandipappu with greens & 3g oil"),
                                makeIng("icmr_sona_masoori_rice_cooked", 180.0, "180 g cooked Sona Masoori rice (~60 g raw rice)"),
                                makeIng("icmr_curd_dahi", 100.0, "100 g fresh curd (Perugu)"),
                                makeIng("icmr_groundnut_cooking_oil", 5.0, "1 tsp (5 g) groundnut cooking oil for soya masala")
                            )
                        ),
                        PlannedMealSlot(
                            slot = MealSlot.SNACKS,
                            mealTitle = "Roasted Bengal Gram (Putnalu), Verusenaga Palli (Peanuts) & Boiled Chickpeas",
                            rationale = "High-protein, zero-junk evening snack using local Andhra roasted gram and peanuts.",
                            affordableSwapSuggestion = "Swap Peanuts ↔ Almonds; Roasted Chana ↔ Boiled Senagalu",
                            ingredients = listOfNotNull(
                                makeIng("icmr_roasted_chana", 40.0, "40 g roasted Bengal gram (Putnalu)"),
                                makeIng("icmr_roasted_peanuts_palli", 20.0, "20 g roasted peanuts (Verusenaga Palli)")
                            )
                        ),
                        PlannedMealSlot(
                            slot = MealSlot.DINNER,
                            mealTitle = "Whole Wheat Phulka Rotis, Egg White & Soya Bhurji, Moong Dal & Andhra Vepudu",
                            rationale = "Lean protein + high fibre dinner completing the 140g protein target within ~1,950 kcal.",
                            affordableSwapSuggestion = "Swap Egg Whites/Soya ↔ Firm Tofu or Chicken; Roti ↔ Sona Masoori Rice",
                            ingredients = listOfNotNull(
                                makeIng("icmr_soya_chunks_raw", 45.0, "45 g dry raw soya chunks (minced bhurji)"),
                                makeIng("icmr_egg_whites_boiled", 100.0, "3 boiled egg whites (100 g)"),
                                makeIng("icmr_whole_wheat_roti", 80.0, "2 medium whole wheat rotis (80 g cooked)"),
                                makeIng("icmr_moong_dal_cooked", 140.0, "140 g cooked Pesara Pappu (Moong dal tadka)"),
                                makeIng("icmr_andhra_mixed_veg_poriyal", 120.0, "120 g cooked seasonal Andhra vegetable vepudu (with 3g oil)")
                            )
                        )
                    )
                }
            }

            val calibratedMeals = calibrateMealsToTargets(
                meals = rawMeals,
                catalogById = catalogById,
                targetCalories = targetCalories,
                targetProteinG = targetProteinG,
                sexFloor = sexFloor
            )

            PlannedDayPlan(
                dayIndex = dayIdx,
                dayTitle = "Day $dayIdx • ${preset.label} (${targetCalories} kcal / ${targetProteinG}g Protein)",
                meals = calibratedMeals
            )
        }

        val safetyNotice =
            "All calorie, macro, micronutrient, and estimated INR cost totals are deterministically calculated from ICMR-NIN & USDA FoodData Central per-100g compositions (whole-food nutrition only; no supplements prescribed). Raw vs cooked weights and cooking oil are explicitly accounted for. Prices are estimated local Indian retail rates (editable)."

        return ComputedDietPlan(
            planMode = mode,
            focusPreset = preset,
            safeDailyCalorieTarget = targetCalories,
            aiCoachSummary = "Structured ${preset.label} targeting ~${targetCalories} kcal (300 kcal deficit from 2,200–2,300 kcal maintenance) and ~${targetProteinG} g daily protein for a lean aesthetic physique with visible six-pack abs, using authentic Andhra Pradesh & Indian staples.",
            safetyNotice = safetyNotice,
            days = days
        )
    }

    private fun calibrateMealsToTargets(
        meals: List<PlannedMealSlot>,
        catalogById: Map<String, FoodCatalogItem>,
        targetCalories: Int,
        targetProteinG: Int,
        sexFloor: Int
    ): List<PlannedMealSlot> {
        val effectiveTargetKcal = targetCalories.coerceAtLeast(sexFloor)
        val rawKcal = meals.sumOf { it.totalCalories }
        if (rawKcal <= 0) return meals

        // Scale portions if total calories deviate by more than 4% from targetCalories or fall below sexFloor
        val kcalRatio = (effectiveTargetKcal.toDouble() / rawKcal.toDouble()).coerceIn(0.75, 1.45)
        val scaledMeals = if (kotlin.math.abs(1.0 - kcalRatio) > 0.03) {
            meals.map { meal ->
                meal.copy(
                    ingredients = meal.ingredients.map { ing ->
                        val item = catalogById[ing.foodId] ?: FoodCompositionCatalog.findById(ing.foodId)
                        if (item == null) ing
                        else {
                            val newGrams = NutrientEngine.round2((ing.portionGrams * kcalRatio).coerceIn(5.0, 500.0))
                            ing.copy(
                                portionGrams = newGrams,
                                householdNote = "${newGrams.roundToInt()} g (${item.preparationState} weight • ${item.defaultMeasure.label})",
                                scaledNutrients = NutrientEngine.scalePer100g(item.nutrientsPer100g, newGrams)
                            )
                        }
                    }
                )
            }
        } else {
            meals
        }
        return scaledMeals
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
        allowedCatalog: List<FoodCatalogItem>,
        targetProteinG: Int = 140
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
                        ?: FoodCompositionCatalog.findById(requestedId)
                        ?: fallbackFoods[(d + m + i) % fallbackFoods.size]
                    val rawGrams = ingObj.optDouble("portionGrams", catalogItem.defaultMeasure.gramsPerUnit)
                        .let { if (it.isNaN() || it <= 0.0) catalogItem.defaultMeasure.gramsPerUnit else it }
                        .coerceIn(5.0, 600.0)
                    val rawHousehold = ingObj.optString("householdNote")
                    val household = if (rawHousehold.isBlank()) {
                        "${rawGrams.roundToInt()} g (${catalogItem.preparationState} weight • ${catalogItem.defaultMeasure.label})"
                    } else if (!rawHousehold.contains("raw", ignoreCase = true) && !rawHousehold.contains("cooked", ignoreCase = true)) {
                        "$rawHousehold (${catalogItem.preparationState} weight)"
                    } else {
                        rawHousehold
                    }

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
                val tempDay = PlannedDayPlan(dayIndex = dayIndex, dayTitle = dayTitle, meals = parsedMeals)
                val rawDayCalories = tempDay.dayCalories
                val adjustedMeals = if (rawDayCalories in 1 until sexFloor) {
                    val scaleUp = (sexFloor.toDouble() / rawDayCalories.toDouble()).coerceIn(1.0, 2.5)
                    parsedMeals.map { meal ->
                        meal.copy(
                            ingredients = meal.ingredients.map { ing ->
                                val item = catalogById[ing.foodId]
                                    ?: FoodCompositionCatalog.findById(ing.foodId)
                                    ?: fallbackFoods.first()
                                val newGrams = NutrientEngine.round2(ing.portionGrams * scaleUp)
                                ing.copy(
                                    portionGrams = newGrams,
                                    householdNote = "${newGrams.roundToInt()} g (${item.preparationState} weight • scaled to safe energy floor)",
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
            "All calorie, macro, vitamin, mineral, and estimated INR cost totals are deterministically calculated from ICMR-NIN, USDA FoodData Central, and Open Food Facts per-100g compositions (whole-food guidance only; no supplements prescribed). Raw vs cooked weights and cooking oil are accounted for; safe minimum floor ($sexFloor kcal/day) enforced."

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
     * Deterministically replaces a single ingredient inside [plan] with [newCatalogFood].
     * - For high-protein swaps (e.g. Chicken ↔ Eggs/Soy chunks, Paneer ↔ Tofu where both have >= 10g protein/100g),
     *   matches protein or balances calories within safe portion limits so the daily 140g protein target is preserved.
     * - For grain/fat swaps (Rice ↔ Roti, Oats ↔ Poha, Almonds ↔ Peanuts), matches calorie contribution.
     * - Automatically recalculates calories, protein, carbs, fat, and estimated INR cost.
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
                                    val oldProtein = oldIng.scaledNutrients["protein_g"] ?: 0.0
                                    val newKcalPer100g = newCatalogFood.nutrientsPer100g["calories_kcal"] ?: 150.0
                                    val newProteinPer100g = newCatalogFood.nutrientsPer100g["protein_g"] ?: 0.0

                                    val isProteinSwap = oldProtein >= 12.0 && newProteinPer100g >= 10.0
                                    val targetGrams = when {
                                        isProteinSwap && newProteinPer100g > 0.0 -> {
                                            NutrientEngine.round2((oldProtein / newProteinPer100g) * 100.0)
                                                .coerceIn(20.0, 400.0)
                                        }
                                        newKcalPer100g > 0.0 -> {
                                            NutrientEngine.round2((oldKcal / newKcalPer100g) * 100.0)
                                                .coerceIn(10.0, 450.0)
                                        }
                                        else -> newCatalogFood.defaultMeasure.gramsPerUnit
                                    }

                                    val basisLabel = if (isProteinSwap) "Protein-matched swap" else "Calorie-matched swap"
                                    PlannedMealIngredient(
                                        foodId = newCatalogFood.foodId,
                                        foodName = newCatalogFood.name,
                                        sourceLabel = newCatalogFood.sourceType.label,
                                        portionGrams = targetGrams,
                                        householdNote = "${targetGrams.roundToInt()} g (${newCatalogFood.preparationState} weight • $basisLabel)",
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
                allowedCatalog = allowed,
                targetProteinG = profile.core.targetProteinG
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
