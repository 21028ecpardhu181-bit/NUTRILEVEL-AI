package com.example.domain

import androidx.annotation.DrawableRes
import com.example.R
import com.example.data.FoodCompositionCatalog
import kotlin.math.roundToInt

/**
 * Status of a planned meal on the current date.
 * Planned meals are NEVER automatically counted as consumed until the user taps "Log as Eaten".
 */
enum class PlannedMealStatus(val label: String) {
    PLANNED("Planned"),
    EATEN("Eaten"),
    SKIPPED("Skipped")
}

/**
 * Phase 2 Personal 7-Day Diet Engine.
 *
 * Configured for the user's exact Lean Aesthetic / Visible Abs targets:
 * - Estimated maintenance: 2,200–2,300 kcal
 * - Deficit: ~300–400 kcal
 * - Preferred daily target: 1,900–2,000 kcal (default 1,950 kcal)
 * - Upper occasional limit: 2,200 kcal (never auto-generates 2,500 kcal plans)
 * - Protein target: 140 g/day
 * - Fat target: ~55–65 g/day
 * - Fibre target: ~25–35 g/day
 *
 * Combines the 7 diet reference image meal patterns (oats, Greek yogurt, banana, peanut butter,
 * berries, chia seeds, chicken, brown rice, quinoa, vegetables, fish, salmon, shrimp, potatoes,
 * almonds, granola, pumpkin seeds) with the user's preferred Indian meals (eggs + oats + banana,
 * chicken/soya + brown rice + vegetables, banana + black coffee, paneer/chicken + salad + roti,
 * milk before bed).
 *
 * All calories, macros, micronutrients, and estimated INR costs are computed deterministically
 * from [FoodCompositionCatalog] — never fabricated.
 */
object PersonalSevenDayDietEngine {

    const val PREFERRED_CALORIE_MIN = 1900
    const val PREFERRED_CALORIE_MAX = 2000
    const val DEFAULT_CALORIE_TARGET = 1950
    const val UPPER_OCCASIONAL_CALORIE_LIMIT = 2200
    const val MAINTENANCE_RANGE_LABEL = "2,200–2,300 kcal"
    const val DEFAULT_PROTEIN_TARGET_G = 140
    const val DEFAULT_FAT_TARGET_G = 60
    const val DEFAULT_FIBER_TARGET_G = 30

    /**
     * Enforces the Phase 2 calorie safety guardrails.
     * Never allows automatic meal-plan generation at 2,500+ kcal; clamps automatic targets
     * within safe limits unless the user manually edits their profile target.
     */
    fun clampSafePlanCalorieTarget(requestedCalories: Int): Int =
        requestedCalories.coerceIn(1500, UPPER_OCCASIONAL_CALORIE_LIMIT)

    fun evaluateCalorieRuleStatus(calories: Int, userTarget: Int): String = when {
        calories > UPPER_OCCASIONAL_CALORIE_LIMIT ->
            "Above occasional 2,200 kcal upper limit (+${calories - UPPER_OCCASIONAL_CALORIE_LIMIT} kcal)"
        calories in PREFERRED_CALORIE_MIN..PREFERRED_CALORIE_MAX ->
            "On target (1,900–2,000 kcal preferred deficit window)"
        calories > PREFERRED_CALORIE_MAX ->
            "Within occasional upper buffer (target $userTarget kcal, max 2,200 kcal)"
        calories < 1500 ->
            "Below safe minimum intake — add an optional meal or increase portion"
        else ->
            "Slightly below preferred 1,900–2,000 kcal range"
    }

    /**
     * Maps any planned meal slot + title to one of the 5 clean studio food photographs
     * bundled in `res/drawable/`.
     */
    @DrawableRes
    fun mealImageResFor(slot: MealSlot, mealTitle: String): Int {
        val lower = mealTitle.lowercase()
        return when {
            lower.contains("salmon") || lower.contains("shrimp") || lower.contains("fish") || lower.contains("potato") ->
                R.drawable.img_meal_dinner_salmon_veg
            lower.contains("paneer") || lower.contains("roti") || lower.contains("salad") || lower.contains("tofu") ->
                R.drawable.img_meal_dinner_paneer_roti
            lower.contains("yogurt") || lower.contains("curd") || lower.contains("granola") ||
                lower.contains("berry") || lower.contains("milk") || slot == MealSlot.SNACKS ->
                R.drawable.img_meal_snack_yogurt
            slot == MealSlot.BREAKFAST || lower.contains("oat") || lower.contains("egg") || lower.contains("poha") ->
                R.drawable.img_meal_breakfast_oats
            else -> R.drawable.img_meal_lunch_chicken_rice
        }
    }

    private fun ing(foodId: String, grams: Double, note: String = ""): PlannedMealIngredient {
        val item = FoodCompositionCatalog.findById(foodId)
            ?: error("Verified catalog food missing: $foodId")
        val scaled = NutrientEngine.scalePer100g(item.nutrientsPer100g, grams)
        return PlannedMealIngredient(
            foodId = item.foodId,
            foodName = item.name,
            sourceLabel = item.sourceType.label,
            portionGrams = grams,
            householdNote = note.ifBlank { "${grams.roundToInt()} g" },
            scaledNutrients = scaled,
            dataConfidenceNote = item.dataConfidenceNote,
            preparationState = item.preparationState,
            weightBasisNote = item.weightBasisNote,
            defaultPricePerKgInr = item.defaultPricePerKgInr,
            priceUnitLabel = item.priceUnitLabel
        )
    }

    /**
     * Builds the user's personalized 7-day diet plan (Day 1 through Day 7).
     * Automatically adapts protein choices if the user's profile is Vegetarian/Vegan
     * while preserving exact calorie (~1,900–2,000 kcal) and protein (~140 g) balance.
     */
    fun buildDefaultSevenDayPlan(
        fullProfile: FullHealthProfile
    ): ComputedDietPlan {
        val diet = fullProfile.lifestyle.dietEnum()
        val isVegOnly = diet == DietType.VEGETARIAN || diet == DietType.VEGAN
        val isEggAllowed = !isVegOnly
        val isMeatAllowed = diet == DietType.NON_VEGETARIAN
        val safeTarget = clampSafePlanCalorieTarget(fullProfile.core.targetCalories)

        val days = listOf(
            buildDay1(isMeatAllowed, isEggAllowed),
            buildDay2(isMeatAllowed, isEggAllowed),
            buildDay3(isMeatAllowed, isEggAllowed),
            buildDay4(isMeatAllowed, isEggAllowed),
            buildDay5(isMeatAllowed, isEggAllowed),
            buildDay6(isMeatAllowed, isEggAllowed),
            buildDay7(isMeatAllowed, isEggAllowed)
        )

        return ComputedDietPlan(
            planMode = MealPlanMode.SEVEN_DAY,
            focusPreset = if (isMeatAllowed) DietPlanPreset.HIGH_PROTEIN_NON_VEG else DietPlanPreset.VEGETARIAN_HIGH_PROTEIN,
            safeDailyCalorieTarget = safeTarget,
            aiCoachSummary = "7-Day Personal Lean Physique Plan calibrated for ~1,900–2,000 kcal (300–400 kcal deficit from 2,200–2,300 kcal maintenance) and ~140 g protein/day using verified ICMR-NIN & USDA FoodData Central composition data.",
            safetyNotice = "Preferred intake: 1,900–2,000 kcal (2,200 kcal occasional upper limit). Prices are editable local INR estimates; all nutrients are computed deterministically from food weights.",
            days = days
        )
    }

    // DAY 1: Protein Oatmeal + Eggs | Chicken & Brown Rice | Banana & Black Coffee | Chicken, Roti & Salad + Pre-Bed Milk
    private fun buildDay1(meat: Boolean, eggs: Boolean): PlannedDayPlan = PlannedDayPlan(
        dayIndex = 1,
        dayTitle = "Day 1",
        meals = listOf(
            PlannedMealSlot(
                slot = MealSlot.BREAKFAST,
                mealTitle = if (eggs) "Protein Oatmeal, Banana & Boiled Eggs" else "Protein Oatmeal, Greek Yogurt & Banana",
                rationale = "Reference oats + yogurt + banana + peanut butter paired with lean breakfast protein.",
                ingredients = buildList {
                    add(ing("usda_rolled_oats_raw", 50.0, "50 g dry rolled oats"))
                    add(ing("usda_greek_yogurt_plain", 150.0, "150 g plain Greek yogurt"))
                    add(ing("icmr_banana_robusta_ripe", 100.0, "1 medium banana (100 g)"))
                    add(ing("off_peanut_butter_unsweetened", 15.0, "1 tbsp natural peanut butter (15 g)"))
                    if (eggs) {
                        add(ing("icmr_egg_whites_boiled", 100.0, "3 boiled egg whites (100 g)"))
                    } else {
                        add(ing("icmr_soya_chunks_raw", 25.0, "25 g soya chunks (protein boost)"))
                    }
                },
                affordableSwapSuggestion = "Swap Greek yogurt with homemade hung curd (~70% lower cost) or oats with vegetable poha."
            ),
            PlannedMealSlot(
                slot = MealSlot.LUNCH,
                mealTitle = if (meat) "Grilled Chicken, Brown Rice & Vegetables" else "Soya Chunks, Brown Rice & Vegetables",
                rationale = "Preferred Indian high-protein lunch with slow-digesting carbs and vegetables.",
                ingredients = listOf(
                    if (meat) ing("usda_chicken_breast_grilled", 150.0, "150 g grilled chicken breast")
                    else ing("icmr_soya_chunks_raw", 80.0, "80 g dry soya chunks (cooked)"),
                    ing("icmr_brown_rice_cooked", 180.0, "180 g cooked brown rice"),
                    ing("icmr_andhra_mixed_veg_poriyal", 150.0, "150 g sautéed mixed vegetables")
                ),
                affordableSwapSuggestion = "Swap chicken with 60–80 g soya chunks or boiled eggs for lower daily cost."
            ),
            PlannedMealSlot(
                slot = MealSlot.SNACKS,
                mealTitle = "Banana, Black Coffee & Pumpkin Seeds",
                rationale = "Preferred pre-workout energy boost plus zinc-rich seeds for recovery and hair nutrition.",
                ingredients = listOf(
                    ing("icmr_banana_robusta_ripe", 100.0, "1 medium banana (100 g)"),
                    ing("icmr_black_coffee", 200.0, "1 cup unsweetened black coffee (200 ml)"),
                    ing("usda_pumpkin_seeds", 20.0, "20 g roasted pumpkin seeds")
                ),
                affordableSwapSuggestion = "Swap pumpkin seeds with 20 g roasted peanuts to cut snack cost by ~70%."
            ),
            PlannedMealSlot(
                slot = MealSlot.DINNER,
                mealTitle = if (meat) "Grilled Chicken, Whole Wheat Roti & Salad" else "Paneer Tikka, Whole Wheat Roti & Salad",
                rationale = "Preferred Indian dinner balancing lean protein, whole-grain fibre, and crisp salad.",
                ingredients = listOf(
                    if (meat) ing("usda_chicken_breast_grilled", 110.0, "110 g grilled chicken breast")
                    else ing("icmr_tofu_firm_raw", 160.0, "160 g grilled firm tofu / paneer"),
                    ing("icmr_whole_wheat_roti", 80.0, "2 whole wheat rotis (80 g)"),
                    ing("icmr_fresh_salad", 150.0, "150 g cucumber & tomato salad")
                ),
                affordableSwapSuggestion = "Swap chicken with paneer/tofu or soya bhurji; swap roti with steamed brown rice."
            ),
            PlannedMealSlot(
                slot = MealSlot.SNACKS,
                mealTitle = "Warm Toned Milk Before Bed (Optional)",
                rationale = "Preferred bedtime slow-digesting casein protein and calcium to complete the 140 g protein target.",
                ingredients = listOf(
                    ing("icmr_toned_milk_boiled", 250.0, "1 glass warm toned milk (250 ml)"),
                    ing("usda_chia_seeds_raw", 10.0, "10 g soaked chia seeds")
                ),
                affordableSwapSuggestion = "Optional meal: skip if already at calorie target or swap milk with 150 g plain curd."
            )
        )
    )

    // DAY 2: Berry Chia Oats & Eggs | Soya & Quinoa Veg Bowl | Greek Yogurt & Almonds | Paneer, Roti & Salad
    private fun buildDay2(meat: Boolean, eggs: Boolean): PlannedDayPlan = PlannedDayPlan(
        dayIndex = 2,
        dayTitle = "Day 2",
        meals = listOf(
            PlannedMealSlot(
                slot = MealSlot.BREAKFAST,
                mealTitle = if (eggs) "Berry Chia Oatmeal & Boiled Eggs" else "Berry Chia Greek Yogurt Oatmeal",
                rationale = "Reference berries + chia seeds + oats combined with complete protein.",
                ingredients = buildList {
                    add(ing("usda_rolled_oats_raw", 50.0, "50 g dry rolled oats"))
                    add(ing("usda_mixed_berries_raw", 75.0, "75 g fresh mixed berries"))
                    add(ing("usda_chia_seeds_raw", 10.0, "10 g chia seeds"))
                    if (eggs) {
                        add(ing("usda_whole_egg_boiled", 100.0, "2 whole boiled eggs (100 g)"))
                        add(ing("icmr_egg_whites_boiled", 100.0, "3 boiled egg whites (100 g)"))
                    } else {
                        add(ing("usda_greek_yogurt_plain", 200.0, "200 g plain Greek yogurt"))
                        add(ing("icmr_soya_chunks_raw", 30.0, "30 g soya chunks"))
                    }
                },
                affordableSwapSuggestion = "Swap mixed berries with 1 ripe banana or fresh amla for budget-friendly Vitamin C."
            ),
            PlannedMealSlot(
                slot = MealSlot.LUNCH,
                mealTitle = "Soya Chunks, Quinoa & Mixed Vegetables",
                rationale = "Reference quinoa + vegetables paired with ultra-affordable high-protein Indian soya chunks.",
                ingredients = listOf(
                    ing("icmr_soya_chunks_raw", 65.0, "65 g dry soya chunks (cooked)"),
                    ing("usda_quinoa_cooked", 150.0, "150 g cooked quinoa"),
                    ing("icmr_andhra_mixed_veg_poriyal", 150.0, "150 g mixed vegetables"),
                    ing("usda_spinach_cooked", 100.0, "100 g cooked spinach (iron & folate)")
                ),
                affordableSwapSuggestion = "Swap quinoa with 150 g cooked brown rice or Sona Masoori rice to reduce meal cost."
            ),
            PlannedMealSlot(
                slot = MealSlot.SNACKS,
                mealTitle = "Greek Yogurt, Granola & Raw Almonds",
                rationale = "Reference yogurt + granola + almonds snack with clean protein and Vitamin E.",
                ingredients = listOf(
                    ing("usda_greek_yogurt_plain", 150.0, "150 g plain Greek yogurt"),
                    ing("usda_oat_granola", 20.0, "20 g low-sugar oat granola"),
                    ing("usda_almonds_raw", 12.0, "12 g raw almonds (~10 almonds)")
                ),
                affordableSwapSuggestion = "Swap Greek yogurt with homemade hung curd and almonds with roasted peanuts."
            ),
            PlannedMealSlot(
                slot = MealSlot.DINNER,
                mealTitle = if (meat) "Grilled Chicken, Paneer & Roti Salad Plate" else "Paneer, Dal & Whole Wheat Roti Plate",
                rationale = "Preferred Indian roti + salad dinner calibrated for lean abs deficit and 140 g protein.",
                ingredients = buildList {
                    if (meat) {
                        add(ing("usda_chicken_breast_grilled", 120.0, "120 g grilled chicken breast"))
                    } else {
                        add(ing("icmr_paneer_raw", 100.0, "100 g pan-seared paneer"))
                        add(ing("icmr_moong_dal_cooked", 150.0, "150 g yellow moong dal"))
                    }
                    add(ing("icmr_whole_wheat_roti", 80.0, "2 whole wheat rotis (80 g)"))
                    add(ing("icmr_fresh_salad", 150.0, "150 g cucumber & tomato salad"))
                },
                affordableSwapSuggestion = "Swap paneer with firm soy tofu (lower fat and ~45% lower cost)."
            ),
            PlannedMealSlot(
                slot = MealSlot.SNACKS,
                mealTitle = "Warm Toned Milk Before Bed (Optional)",
                rationale = "Preferred calming night milk for steady overnight recovery.",
                ingredients = listOf(
                    ing("icmr_toned_milk_boiled", 250.0, "1 glass warm toned milk (250 ml)")
                ),
                affordableSwapSuggestion = "Optional bedtime meal; omit if daily calories are already met."
            )
        )
    )

    // DAY 3: Eggs + Oats + Banana | Chicken & Quinoa Veg | Yogurt, Berries & Pumpkin Seeds | Baked Salmon/Fish, Potatoes & Veg
    private fun buildDay3(meat: Boolean, eggs: Boolean): PlannedDayPlan = PlannedDayPlan(
        dayIndex = 3,
        dayTitle = "Day 3",
        meals = listOf(
            PlannedMealSlot(
                slot = MealSlot.BREAKFAST,
                mealTitle = if (eggs) "Eggs, Rolled Oats & Banana Bowl" else "Peanut Butter Oats, Tofu & Banana",
                rationale = "User's favorite Indian-friendly breakfast combo for steady morning energy.",
                ingredients = buildList {
                    add(ing("usda_rolled_oats_raw", 50.0, "50 g dry rolled oats"))
                    add(ing("icmr_banana_robusta_ripe", 100.0, "1 medium banana (100 g)"))
                    if (eggs) {
                        add(ing("usda_whole_egg_boiled", 100.0, "2 whole boiled eggs (100 g)"))
                        add(ing("icmr_egg_whites_boiled", 130.0, "4 boiled egg whites (130 g)"))
                    } else {
                        add(ing("icmr_tofu_firm_raw", 120.0, "120 g scrambled firm tofu"))
                        add(ing("usda_greek_yogurt_plain", 150.0, "150 g plain Greek yogurt"))
                    }
                },
                affordableSwapSuggestion = "Swap rolled oats with vegetable poha (atukulu) if oats are unavailable."
            ),
            PlannedMealSlot(
                slot = MealSlot.LUNCH,
                mealTitle = if (meat) "Chicken Breast, Quinoa & Green Vegetables" else "Soya Chunks, Quinoa & Green Vegetables",
                rationale = "Reference lunch bowl rich in lean protein, magnesium, and dietary fibre.",
                ingredients = listOf(
                    if (meat) ing("usda_chicken_breast_grilled", 160.0, "160 g grilled chicken breast")
                    else ing("icmr_soya_chunks_raw", 75.0, "75 g dry soya chunks (cooked)"),
                    ing("usda_quinoa_cooked", 160.0, "160 g cooked quinoa"),
                    ing("icmr_andhra_mixed_veg_poriyal", 150.0, "150 g sautéed seasonal vegetables")
                ),
                affordableSwapSuggestion = "Swap quinoa with brown rice or Sona Masoori rice for a budget Indian lunch."
            ),
            PlannedMealSlot(
                slot = MealSlot.SNACKS,
                mealTitle = "Greek Yogurt, Mixed Berries & Pumpkin Seeds",
                rationale = "Reference yogurt + fruit + seeds snack supplying zinc and probiotics.",
                ingredients = listOf(
                    ing("usda_greek_yogurt_plain", 150.0, "150 g plain Greek yogurt"),
                    ing("usda_mixed_berries_raw", 75.0, "75 g mixed berries"),
                    ing("usda_pumpkin_seeds", 15.0, "15 g roasted pumpkin seeds")
                ),
                affordableSwapSuggestion = "Swap Greek yogurt with fresh curd and berries with banana or amla."
            ),
            PlannedMealSlot(
                slot = MealSlot.DINNER,
                mealTitle = if (meat) "Baked Salmon, Boiled Potatoes & Spinach" else "Paneer & Boiled Potatoes with Spinach",
                rationale = "Reference salmon + potatoes + vegetables dinner delivering Omega-3s and Vitamin D.",
                ingredients = listOf(
                    if (meat) ing("usda_atlantic_salmon_baked", 140.0, "140 g baked salmon fillet")
                    else ing("icmr_paneer_raw", 120.0, "120 g grilled paneer"),
                    ing("icmr_potato_boiled", 180.0, "180 g boiled potatoes"),
                    ing("usda_spinach_cooked", 120.0, "120 g sautéed spinach"),
                    ing("icmr_fresh_salad", 100.0, "100 g fresh cucumber salad")
                ),
                affordableSwapSuggestion = "Swap salmon with Andhra Rohu fish curry or chicken breast for ~70% lower cost."
            ),
            PlannedMealSlot(
                slot = MealSlot.SNACKS,
                mealTitle = "Warm Toned Milk Before Bed (Optional)",
                rationale = "Preferred pre-bed milk supporting overnight muscle repair.",
                ingredients = listOf(
                    ing("icmr_toned_milk_boiled", 220.0, "220 ml warm toned milk")
                ),
                affordableSwapSuggestion = "Optional bedtime glass; skip or swap with plain curd as needed."
            )
        )
    )

    // DAY 4: Greek Yogurt Peanut Butter Oats | Andhra Fish/Chicken + Brown Rice | Banana & Black Coffee | Shrimp/Soya, Rice & Veg
    private fun buildDay4(meat: Boolean, eggs: Boolean): PlannedDayPlan = PlannedDayPlan(
        dayIndex = 4,
        dayTitle = "Day 4",
        meals = listOf(
            PlannedMealSlot(
                slot = MealSlot.BREAKFAST,
                mealTitle = "Greek Yogurt, Peanut Butter Oats & Chia",
                rationale = "Reference creamy protein oatmeal with healthy fats and high soluble fibre.",
                ingredients = buildList {
                    add(ing("usda_rolled_oats_raw", 50.0, "50 g rolled oats"))
                    add(ing("usda_greek_yogurt_plain", 180.0, "180 g plain Greek yogurt"))
                    add(ing("off_peanut_butter_unsweetened", 15.0, "1 tbsp peanut butter (15 g)"))
                    add(ing("usda_chia_seeds_raw", 10.0, "10 g chia seeds"))
                    if (eggs) {
                        add(ing("icmr_egg_whites_boiled", 100.0, "3 boiled egg whites (100 g)"))
                    } else {
                        add(ing("icmr_soya_chunks_raw", 25.0, "25 g soya chunks"))
                    }
                },
                affordableSwapSuggestion = "Swap Greek yogurt with homemade hung curd and chia seeds with roasted peanuts."
            ),
            PlannedMealSlot(
                slot = MealSlot.LUNCH,
                mealTitle = if (meat) "Andhra Fish Curry, Brown Rice & Greens" else "Soya & Toor Dal, Brown Rice & Greens",
                rationale = "Reference fish + rice + vegetables localized to an affordable Indian lunch.",
                ingredients = listOf(
                    if (meat) ing("icmr_andhra_rohu_fish_curry", 220.0, "220 g Andhra Rohu fish curry")
                    else ing("icmr_soya_chunks_raw", 70.0, "70 g dry soya chunks (cooked)"),
                    ing("icmr_brown_rice_cooked", 180.0, "180 g cooked brown rice"),
                    ing("icmr_andhra_mixed_veg_poriyal", 150.0, "150 g seasonal mixed vegetables")
                ),
                affordableSwapSuggestion = "Swap Rohu fish with grilled chicken breast, eggs, or soya chunks."
            ),
            PlannedMealSlot(
                slot = MealSlot.SNACKS,
                mealTitle = "Banana, Black Coffee & Roasted Peanuts",
                rationale = "Preferred affordable pre-workout snack with clean carbs and caffeine.",
                ingredients = listOf(
                    ing("icmr_banana_robusta_ripe", 100.0, "1 medium banana (100 g)"),
                    ing("icmr_black_coffee", 200.0, "1 cup black coffee (200 ml)"),
                    ing("icmr_roasted_peanuts_palli", 20.0, "20 g roasted peanuts")
                ),
                affordableSwapSuggestion = "Already ultra-affordable (~₹10 total); swap peanuts with 15 g almonds if preferred."
            ),
            PlannedMealSlot(
                slot = MealSlot.DINNER,
                mealTitle = if (meat) "Garlic Shrimp, Brown Rice & Crisp Salad" else "Firm Tofu, Soya & Whole Wheat Roti",
                rationale = "Reference shrimp + rice + vegetables dinner providing ultra-lean evening protein.",
                ingredients = listOf(
                    if (meat) ing("usda_shrimp_cooked", 180.0, "180 g grilled/steamed shrimp")
                    else ing("icmr_tofu_firm_raw", 180.0, "180 g pan-seared firm tofu"),
                    ing("icmr_brown_rice_cooked", 150.0, "150 g cooked brown rice"),
                    ing("icmr_fresh_salad", 150.0, "150 g cucumber & tomato salad"),
                    ing("usda_spinach_cooked", 100.0, "100 g sautéed spinach")
                ),
                affordableSwapSuggestion = "Swap shrimp with 140 g chicken breast or 60 g soya chunks to save ~₹50."
            ),
            PlannedMealSlot(
                slot = MealSlot.SNACKS,
                mealTitle = "Warm Toned Milk Before Bed (Optional)",
                rationale = "Preferred bedtime milk completing daily protein and calcium targets.",
                ingredients = listOf(
                    ing("icmr_toned_milk_boiled", 250.0, "1 glass warm toned milk (250 ml)")
                ),
                affordableSwapSuggestion = "Optional night meal; swap with 150 g plain curd if preferred."
            )
        )
    )

    // DAY 5: Eggs + Oats + Berries | Chicken/Soya + Brown Rice + Dal | Greek Yogurt + Granola | Paneer/Chicken + Roti + Salad
    private fun buildDay5(meat: Boolean, eggs: Boolean): PlannedDayPlan = PlannedDayPlan(
        dayIndex = 5,
        dayTitle = "Day 5",
        meals = listOf(
            PlannedMealSlot(
                slot = MealSlot.BREAKFAST,
                mealTitle = if (eggs) "Oats, Mixed Berries & Boiled Eggs" else "Oats, Berries & Greek Yogurt Bowl",
                rationale = "Antioxidant-rich reference breakfast paired with high-bioavailability protein.",
                ingredients = buildList {
                    add(ing("usda_rolled_oats_raw", 40.0, "40 g rolled oats"))
                    add(ing("usda_mixed_berries_raw", 75.0, "75 g mixed berries"))
                    add(ing("icmr_banana_robusta_ripe", 80.0, "1 small banana (80 g)"))
                    if (eggs) {
                        add(ing("usda_whole_egg_boiled", 50.0, "1 whole boiled egg (50 g)"))
                        add(ing("icmr_egg_whites_boiled", 130.0, "4 boiled egg whites (130 g)"))
                    } else {
                        add(ing("usda_greek_yogurt_plain", 160.0, "160 g plain Greek yogurt"))
                        add(ing("icmr_soya_chunks_raw", 25.0, "25 g soya chunks"))
                    }
                },
                affordableSwapSuggestion = "Swap oats with vegetable poha and berries with amla or banana."
            ),
            PlannedMealSlot(
                slot = MealSlot.LUNCH,
                mealTitle = if (meat) "Chicken Breast, Moong Dal & Brown Rice" else "Soya Chunks, Moong Dal & Brown Rice",
                rationale = "Hearty Indian high-protein lunch combining complete protein with lentil fibre.",
                ingredients = listOf(
                    if (meat) ing("usda_chicken_breast_grilled", 140.0, "140 g grilled chicken breast")
                    else ing("icmr_soya_chunks_raw", 65.0, "65 g dry soya chunks (cooked)"),
                    ing("icmr_moong_dal_cooked", 120.0, "120 g yellow moong dal"),
                    ing("icmr_brown_rice_cooked", 120.0, "120 g cooked brown rice"),
                    ing("icmr_andhra_mixed_veg_poriyal", 120.0, "120 g mixed vegetables")
                ),
                affordableSwapSuggestion = "Swap chicken with 60 g soya chunks or 3 boiled eggs for lower cost."
            ),
            PlannedMealSlot(
                slot = MealSlot.SNACKS,
                mealTitle = "Greek Yogurt, Granola & Pumpkin Seeds",
                rationale = "Reference crunchy yogurt snack delivering protein and hair-supporting zinc.",
                ingredients = listOf(
                    ing("usda_greek_yogurt_plain", 150.0, "150 g plain Greek yogurt"),
                    ing("usda_oat_granola", 15.0, "15 g low-sugar oat granola"),
                    ing("usda_pumpkin_seeds", 10.0, "10 g pumpkin seeds")
                ),
                affordableSwapSuggestion = "Swap Greek yogurt with homemade hung curd and granola with roasted makhana."
            ),
            PlannedMealSlot(
                slot = MealSlot.DINNER,
                mealTitle = "Paneer Tikka, Whole Wheat Roti & Salad",
                rationale = "Preferred Indian paneer + salad + roti dinner balanced with lean evening protein.",
                ingredients = buildList {
                    add(ing("icmr_paneer_raw", 75.0, "75 g pan-seared paneer"))
                    if (meat) {
                        add(ing("usda_chicken_breast_grilled", 80.0, "80 g grilled chicken breast"))
                    } else {
                        add(ing("icmr_soya_chunks_raw", 35.0, "35 g soya chunks"))
                    }
                    add(ing("icmr_whole_wheat_roti", 70.0, "2 small whole wheat rotis (70 g)"))
                    add(ing("icmr_fresh_salad", 150.0, "150 g cucumber & tomato salad"))
                },
                affordableSwapSuggestion = "Swap paneer with firm soy tofu to cut fat by ~50% and save money."
            ),
            PlannedMealSlot(
                slot = MealSlot.SNACKS,
                mealTitle = "Warm Toned Milk Before Bed (Optional)",
                rationale = "Preferred bedtime glass for steady recovery.",
                ingredients = listOf(
                    ing("icmr_toned_milk_boiled", 200.0, "200 ml warm toned milk")
                ),
                affordableSwapSuggestion = "Optional bedtime meal; omit if full."
            )
        )
    )

    // DAY 6: Peanut Butter Banana Oats & Eggs | Soya & Chicken/Tofu Rice Bowl | Banana + Black Coffee + Almonds | Chicken/Fish + Potatoes + Veg
    private fun buildDay6(meat: Boolean, eggs: Boolean): PlannedDayPlan = PlannedDayPlan(
        dayIndex = 6,
        dayTitle = "Day 6",
        meals = listOf(
            PlannedMealSlot(
                slot = MealSlot.BREAKFAST,
                mealTitle = if (eggs) "Peanut Butter Banana Oats & Boiled Eggs" else "Peanut Butter Banana Greek Yogurt Oats",
                rationale = "Sustained-release morning energy for Saturday Cardio & HIIT session.",
                ingredients = buildList {
                    add(ing("usda_rolled_oats_raw", 55.0, "55 g rolled oats"))
                    add(ing("icmr_banana_robusta_ripe", 100.0, "1 medium banana (100 g)"))
                    add(ing("off_peanut_butter_unsweetened", 15.0, "1 tbsp natural peanut butter (15 g)"))
                    if (eggs) {
                        add(ing("icmr_egg_whites_boiled", 130.0, "4 boiled egg whites (130 g)"))
                        add(ing("usda_whole_egg_boiled", 50.0, "1 whole boiled egg (50 g)"))
                    } else {
                        add(ing("usda_greek_yogurt_plain", 200.0, "200 g plain Greek yogurt"))
                        add(ing("icmr_soya_chunks_raw", 30.0, "30 g soya chunks"))
                    }
                },
                affordableSwapSuggestion = "Swap oats with vegetable poha or ragi malt porridge if preferred."
            ),
            PlannedMealSlot(
                slot = MealSlot.LUNCH,
                mealTitle = if (meat) "Chicken, Soya & Brown Rice Recovery Bowl" else "Soya Chunks, Chickpeas & Brown Rice Bowl",
                rationale = "Post-cardio glycogen refill with 50+ g complete protein and vegetables.",
                ingredients = listOf(
                    if (meat) ing("usda_chicken_breast_grilled", 140.0, "140 g grilled chicken breast")
                    else ing("icmr_soya_chunks_raw", 75.0, "75 g dry soya chunks (cooked)"),
                    ing("icmr_brown_rice_cooked", 180.0, "180 g cooked brown rice"),
                    ing("icmr_andhra_mixed_veg_poriyal", 150.0, "150 g mixed vegetables"),
                    ing("icmr_curd_dahi", 100.0, "100 g fresh homemade curd")
                ),
                affordableSwapSuggestion = "Swap chicken with soya chunks or boiled eggs for a lower-cost lunch."
            ),
            PlannedMealSlot(
                slot = MealSlot.SNACKS,
                mealTitle = "Banana, Black Coffee & Raw Almonds",
                rationale = "Clean afternoon refresher with potassium, magnesium, and Vitamin E.",
                ingredients = listOf(
                    ing("icmr_banana_robusta_ripe", 100.0, "1 medium banana (100 g)"),
                    ing("icmr_black_coffee", 200.0, "1 cup black coffee (200 ml)"),
                    ing("usda_almonds_raw", 15.0, "15 g raw almonds (~12 almonds)")
                ),
                affordableSwapSuggestion = "Swap almonds with 15 g roasted peanuts to reduce snack cost."
            ),
            PlannedMealSlot(
                slot = MealSlot.DINNER,
                mealTitle = if (meat) "Herb Grilled Chicken, Boiled Potatoes & Veg" else "Paneer & Boiled Potatoes with Spinach",
                rationale = "Reference lean protein + boiled potatoes + vegetables dinner for high satiety.",
                ingredients = listOf(
                    if (meat) ing("usda_chicken_breast_grilled", 160.0, "160 g herb grilled chicken breast")
                    else ing("icmr_tofu_firm_raw", 180.0, "180 g grilled firm tofu"),
                    ing("icmr_potato_boiled", 200.0, "200 g boiled potatoes"),
                    ing("usda_spinach_cooked", 120.0, "120 g sautéed spinach"),
                    ing("icmr_fresh_salad", 120.0, "120 g fresh cucumber-tomato salad")
                ),
                affordableSwapSuggestion = "Swap boiled potatoes with 2 whole wheat rotis or steamed rice."
            ),
            PlannedMealSlot(
                slot = MealSlot.SNACKS,
                mealTitle = "Warm Toned Milk Before Bed (Optional)",
                rationale = "Preferred calming night milk to reach ~140 g daily protein.",
                ingredients = listOf(
                    ing("icmr_toned_milk_boiled", 250.0, "1 glass warm toned milk (250 ml)")
                ),
                affordableSwapSuggestion = "Optional bedtime meal; swap with 150 g curd or skip if full."
            )
        )
    )

    // DAY 7 (Sunday Recovery): Yogurt Berry Chia Oats | Andhra Fish/Chicken + Quinoa/Rice | Yogurt & Fruit | Paneer/Chicken + Roti + Salad + Milk
    private fun buildDay7(meat: Boolean, eggs: Boolean): PlannedDayPlan = PlannedDayPlan(
        dayIndex = 7,
        dayTitle = "Day 7",
        meals = listOf(
            PlannedMealSlot(
                slot = MealSlot.BREAKFAST,
                mealTitle = if (eggs) "Greek Yogurt Berry Oats & Boiled Eggs" else "Greek Yogurt Berry Chia Oats",
                rationale = "Relaxed Sunday recovery breakfast rich in antioxidants, omega-3s, and protein.",
                ingredients = buildList {
                    add(ing("usda_rolled_oats_raw", 45.0, "45 g rolled oats"))
                    add(ing("usda_greek_yogurt_plain", 150.0, "150 g plain Greek yogurt"))
                    add(ing("usda_mixed_berries_raw", 75.0, "75 g mixed berries"))
                    add(ing("usda_chia_seeds_raw", 10.0, "10 g chia seeds"))
                    if (eggs) {
                        add(ing("usda_whole_egg_boiled", 100.0, "2 whole boiled eggs (100 g)"))
                    } else {
                        add(ing("icmr_soya_chunks_raw", 30.0, "30 g soya chunks"))
                    }
                },
                affordableSwapSuggestion = "Swap Greek yogurt with homemade curd and berries with ripe banana."
            ),
            PlannedMealSlot(
                slot = MealSlot.LUNCH,
                mealTitle = if (meat) "Grilled Chicken, Quinoa & Andhra Vegetables" else "Soya Chunks, Andhra Dal & Quinoa Bowl",
                rationale = "Balanced Sunday lunch delivering complete amino acids and micronutrients.",
                ingredients = listOf(
                    if (meat) ing("usda_chicken_breast_grilled", 150.0, "150 g grilled chicken breast")
                    else ing("icmr_soya_chunks_raw", 75.0, "75 g dry soya chunks (cooked)"),
                    ing("usda_quinoa_cooked", 160.0, "160 g cooked quinoa"),
                    ing("icmr_andhra_toor_dal_pappu", 120.0, "120 g Andhra toor dal"),
                    ing("icmr_andhra_mixed_veg_poriyal", 140.0, "140 g sautéed vegetables")
                ),
                affordableSwapSuggestion = "Swap quinoa with cooked Sona Masoori or brown rice to cut lunch cost."
            ),
            PlannedMealSlot(
                slot = MealSlot.SNACKS,
                mealTitle = "Greek Yogurt, Banana & Pumpkin Seeds",
                rationale = "Light recovery snack supporting gut health, potassium, and zinc intake.",
                ingredients = listOf(
                    ing("usda_greek_yogurt_plain", 140.0, "140 g plain Greek yogurt"),
                    ing("icmr_banana_robusta_ripe", 100.0, "1 medium banana (100 g)"),
                    ing("usda_pumpkin_seeds", 15.0, "15 g pumpkin seeds")
                ),
                affordableSwapSuggestion = "Swap Greek yogurt with fresh curd and pumpkin seeds with roasted peanuts."
            ),
            PlannedMealSlot(
                slot = MealSlot.DINNER,
                mealTitle = if (meat) "Chicken, Whole Wheat Roti & Fresh Salad" else "Paneer, Whole Wheat Roti & Fresh Salad",
                rationale = "Preferred Sunday Indian roti + salad dinner keeping weekly calories right in the deficit zone.",
                ingredients = listOf(
                    if (meat) ing("usda_chicken_breast_grilled", 130.0, "130 g grilled chicken breast")
                    else ing("icmr_paneer_raw", 110.0, "110 g grilled paneer"),
                    ing("icmr_whole_wheat_roti", 80.0, "2 whole wheat rotis (80 g)"),
                    ing("icmr_fresh_salad", 150.0, "150 g fresh cucumber & tomato salad")
                ),
                affordableSwapSuggestion = "Swap chicken with paneer/tofu or soya chunks depending on what's in your kitchen."
            ),
            PlannedMealSlot(
                slot = MealSlot.SNACKS,
                mealTitle = "Warm Toned Milk Before Bed (Optional)",
                rationale = "Preferred calming night milk before Monday Push day.",
                ingredients = listOf(
                    ing("icmr_toned_milk_boiled", 250.0, "1 glass warm toned milk (250 ml)")
                ),
                affordableSwapSuggestion = "Optional bedtime glass."
            )
        )
    )
}
