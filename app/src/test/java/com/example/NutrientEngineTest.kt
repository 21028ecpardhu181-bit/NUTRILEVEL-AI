package com.example

import com.example.data.AiDietPlannerService
import com.example.data.ExternalFoodApiClient
import com.example.data.FoodCompositionCatalog
import com.example.domain.AnalyticsAndPlanningEngine
import com.example.domain.BiologicalSex
import com.example.domain.ClinicalProfile
import com.example.domain.DietPlanPreset
import com.example.domain.DietType
import com.example.domain.FoodCategory
import com.example.domain.FoodLogEntry
import com.example.domain.FoodSourceType
import com.example.domain.FullHealthProfile
import com.example.domain.LifestyleProfile
import com.example.domain.MealPlanMode
import com.example.domain.MealSlot
import com.example.domain.NutrientEngine
import com.example.domain.NutrientKey
import com.example.domain.NutritionCalculator
import com.example.domain.PlayerProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NutrientEngineTest {

    @Test
    fun `proportional scaling for ICMR-NIN Cooked Yellow Moong Dal 1 katori (150g)`() {
        val moongDal = FoodCompositionCatalog.findById("icmr_moong_dal_cooked")
        assertNotNull("ICMR-NIN Cooked Moong Dal must exist in verified catalog", moongDal)
        val food = moongDal!!

        // 1 katori = 150g -> factor 1.5x
        val grams = NutrientEngine.gramsForMeasure(food.defaultMeasure.gramsPerUnit, 1.0)
        assertEquals(150.0, grams, 0.01)

        val scaled = NutrientEngine.scalePer100g(food.nutrientsPer100g, grams)
        // Per 100g: 116 kcal, 7.2g protein, 17.8g carbs, 1.6mg iron, 0.9mg zinc, 62mcg folate
        assertEquals(174.0, scaled[NutrientKey.CALORIES.key]!!, 0.01)
        assertEquals(10.8, scaled[NutrientKey.PROTEIN.key]!!, 0.01)
        assertEquals(26.7, scaled[NutrientKey.CARBS.key]!!, 0.01)
        assertEquals(2.4, scaled[NutrientKey.IRON.key]!!, 0.01)
        assertEquals(1.35, scaled[NutrientKey.ZINC.key]!!, 0.01)
        assertEquals(93.0, scaled[NutrientKey.VITAMIN_B9.key]!!, 0.01)
    }

    @Test
    fun `proportional scaling for USDA Whole Hard-Boiled Egg 1 large egg (50g)`() {
        val egg = FoodCompositionCatalog.findById("usda_whole_egg_boiled")!!
        val oneLargeEggMeasure = egg.householdMeasures.first { it.label.contains("1 large egg") }
        val grams = NutrientEngine.gramsForMeasure(oneLargeEggMeasure.gramsPerUnit, 1.0)
        assertEquals(50.0, grams, 0.01)

        val scaled = NutrientEngine.scalePer100g(egg.nutrientsPer100g, grams)
        // Per 100g: 155 kcal, 12.6g protein, 20.0mcg biotin (B7), 1.11mcg B12, 87 IU Vit D
        assertEquals(77.5, scaled[NutrientKey.CALORIES.key]!!, 0.01)
        assertEquals(6.3, scaled[NutrientKey.PROTEIN.key]!!, 0.01)
        assertEquals(10.0, scaled[NutrientKey.VITAMIN_B7.key]!!, 0.01)
        assertEquals(0.56, scaled[NutrientKey.VITAMIN_B12.key]!!, 0.01)
        assertEquals(43.5, scaled[NutrientKey.VITAMIN_D.key]!!, 0.01)
    }

    @Test
    fun `missing nutrient values are never fabricated as zero and format as Unavailable`() {
        val offPeanutButter = FoodCompositionCatalog.findById("off_peanut_butter_unsweetened")!!
        // Open Food Facts packaged item reports macros & major minerals, but omits trace iodine and biotin
        val scaled = NutrientEngine.scalePer100g(offPeanutButter.nutrientsPer100g, 32.0)

        assertNotNull(scaled[NutrientKey.CALORIES.key])
        assertNotNull(scaled[NutrientKey.PROTEIN.key])
        assertNull("Unreported Iodine must remain null, not 0.0", scaled[NutrientKey.IODINE.key])
        assertNull("Unreported Biotin (B7) must remain null, not 0.0", scaled[NutrientKey.VITAMIN_B7.key])
        assertNull("Unreported Vitamin K must remain null, not 0.0", scaled[NutrientKey.VITAMIN_K.key])

        val entry = FoodLogEntry(
            id = "test_off_pb",
            dateKey = "2026-12-08",
            mealSlot = MealSlot.SNACKS.name,
            foodId = offPeanutButter.foodId,
            foodName = offPeanutButter.name,
            sourceType = offPeanutButter.sourceType.name,
            category = offPeanutButter.category.name,
            portionGrams = 32.0,
            measureLabel = "2 tablespoons",
            measureQuantity = 1.0,
            scaledNutrients = scaled
        )

        val dayAggregated = NutrientEngine.aggregateFoodEntries(listOf(entry))
        assertEquals("Unavailable", dayAggregated.formatValueOrUnavailable(NutrientKey.IODINE))
        assertEquals("Unavailable", dayAggregated.formatValueOrUnavailable(NutrientKey.VITAMIN_B7))
        assertEquals("Unavailable", dayAggregated.formatValueOrUnavailable(NutrientKey.VITAMIN_K))
        assertNull(dayAggregated.valueOrNull(NutrientKey.IODINE))

        // Reported nutrients format with their numerical value and unit
        assertTrue(dayAggregated.formatValueOrUnavailable(NutrientKey.PROTEIN).endsWith("g"))
    }

    @Test
    fun `homemade recipe calculation derives exact per-100g composition from ingredients`() {
        val moongDal = FoodCompositionCatalog.findById("icmr_moong_dal_cooked")!! // 116 kcal, 7.2g protein per 100g
        val brownRice = FoodCompositionCatalog.findById("icmr_brown_rice_cooked")!! // 123 kcal, 2.7g protein per 100g

        // Combine 150g Moong Dal + 150g Brown Rice = 300g total recipe weight
        val (totalGrams, per100g) = NutrientEngine.computeRecipePer100g(
            listOf(
                moongDal.nutrientsPer100g to 150.0,
                brownRice.nutrientsPer100g to 150.0
            )
        )

        assertEquals(300.0, totalGrams, 0.01)
        // Average of 116 and 123 = 119.5 kcal per 100g
        // Average of 7.2 and 2.7 = 4.95g protein per 100g
        assertEquals(119.5, per100g[NutrientKey.CALORIES.key]!!, 0.01)
        assertEquals(4.95, per100g[NutrientKey.PROTEIN.key]!!, 0.01)
    }

    @Test
    fun `external API parsers only map documented nutrients and leave unreported nutrients absent`() {
        val client = ExternalFoodApiClient()

        val sampleUsdaJson = """
            {
              "foods": [
                {
                  "fdcId": 999123,
                  "description": "SPINACH, RAW",
                  "foodCategory": "Vegetables and Vegetable Products",
                  "foodNutrients": [
                    { "nutrientNumber": "208", "value": 23.0 },
                    { "nutrientNumber": "203", "value": 2.86 },
                    { "nutrientNumber": "303", "value": 2.71 }
                  ]
                }
              ]
            }
        """.trimIndent()

        val usdaItems = client.parseUsdaSearchJson(sampleUsdaJson)
        assertEquals(1, usdaItems.size)
        val parsedSpinach = usdaItems.first()
        assertEquals(FoodSourceType.USDA_FDC, parsedSpinach.sourceType)
        assertEquals(23.0, parsedSpinach.nutrientsPer100g[NutrientKey.CALORIES.key]!!, 0.01)
        assertEquals(2.86, parsedSpinach.nutrientsPer100g[NutrientKey.PROTEIN.key]!!, 0.01)
        assertEquals(2.71, parsedSpinach.nutrientsPer100g[NutrientKey.IRON.key]!!, 0.01)
        assertNull("Unreported Selenium in USDA payload must remain null", parsedSpinach.nutrientsPer100g[NutrientKey.SELENIUM.key])

        val sampleOffJson = """
            {
              "products": [
                {
                  "code": "8901234567890",
                  "product_name": "Roasted Chana Pack",
                  "brands": "NutriFarm",
                  "nutriments": {
                    "energy-kcal_100g": 360.0,
                    "proteins_100g": 21.5,
                    "carbohydrates_100g": 58.0,
                    "fat_100g": 5.2
                  }
                }
              ]
            }
        """.trimIndent()

        val offItems = client.parseOpenFoodFactsJson(sampleOffJson)
        assertEquals(1, offItems.size)
        val parsedOff = offItems.first()
        assertEquals(FoodSourceType.OPEN_FOOD_FACTS, parsedOff.sourceType)
        assertEquals(FoodCategory.PACKAGED_FOOD, parsedOff.category)
        assertEquals(360.0, parsedOff.nutrientsPer100g[NutrientKey.CALORIES.key]!!, 0.01)
        assertNull("Unreported Vitamin D in OFF payload must remain null", parsedOff.nutrientsPer100g[NutrientKey.VITAMIN_D.key])
    }

    @Test
    fun `deterministic AI diet planner enforces calorie floor, respects allergies, and never prescribes supplements`() {
        val service = AiDietPlannerService()

        // Create a profile with Peanut allergy + Vegetarian diet
        val profile = FullHealthProfile(
            core = PlayerProfile(
                userId = "u_test",
                biologicalSex = BiologicalSex.FEMALE.name,
                targetCalories = 1650,
                targetProteinG = 110
            ),
            lifestyle = LifestyleProfile(
                dietType = DietType.VEGETARIAN.name,
                allergies = listOf("Peanut")
            ),
            clinical = ClinicalProfile()
        )

        val candidates = service.filterSafeCatalogForUser(profile, DietPlanPreset.VEGETARIAN, emptyList())
        assertFalse("Peanut allergy must exclude peanut butter", candidates.any { it.name.contains("Peanut", ignoreCase = true) })
        assertTrue("Vegetarian preset must exclude non-veg and egg foods", candidates.all { it.isVegetarian && !it.isEgg })

        // Provide an under-target JSON (only ~400 kcal) to verify deterministic safe floor scaling up to 1200 kcal
        val rawAiJson = """
            {
              "aiCoachSummary": "Whole-food iron and folate focus.",
              "days": [
                {
                  "dayIndex": 1,
                  "dayTitle": "Day 1 - Hair Micronutrient Focus",
                  "meals": [
                    {
                      "slot": "BREAKFAST",
                      "mealTitle": "Moong Dal Bowl",
                      "rationale": "Iron and folate",
                      "affordableSwapSuggestion": "Use seasonal local lentils",
                      "ingredients": [
                        { "foodId": "icmr_moong_dal_cooked", "portionGrams": 100.0, "householdNote": "100 g" }
                      ]
                    },
                    {
                      "slot": "LUNCH",
                      "mealTitle": "Palak & Brown Rice",
                      "rationale": "Iron + complex carbs",
                      "affordableSwapSuggestion": "Swap brown rice with hand-pounded rice",
                      "ingredients": [
                        { "foodId": "icmr_palak_paneer", "portionGrams": 100.0, "householdNote": "100 g" },
                        { "foodId": "icmr_brown_rice_cooked", "portionGrams": 100.0, "householdNote": "100 g" }
                      ]
                    },
                    {
                      "slot": "DINNER",
                      "mealTitle": "Rajma Masala",
                      "rationale": "Zinc + plant protein",
                      "affordableSwapSuggestion": "Swap with kala chana",
                      "ingredients": [
                        { "foodId": "icmr_rajma_masala", "portionGrams": 100.0, "householdNote": "100 g" }
                      ]
                    },
                    {
                      "slot": "SNACKS",
                      "mealTitle": "Roasted Makhana",
                      "rationale": "High protein crunch",
                      "affordableSwapSuggestion": "Home-roasted makhana",
                      "ingredients": [
                        { "foodId": "off_roasted_makhana", "portionGrams": 30.0, "householdNote": "30 g" }
                      ]
                    }
                  ]
                }
              ]
            }
        """.trimIndent()

        val plan = service.hydratePlanDeterministically(
            rawJson = rawAiJson,
            mode = MealPlanMode.DAILY,
            preset = DietPlanPreset.HAIR_HEALTH,
            safeCalorieTarget = 1650,
            sexFloor = 1200,
            allowedCatalog = candidates
        )

        assertEquals(1, plan.days.size)
        assertTrue(
            "Safety floor must scale daily total up to at least 1200 kcal for female profile",
            plan.days.first().dayCalories >= 1180
        )
        assertTrue(
            "Safety notice must explicitly state no supplements are prescribed",
            plan.safetyNotice.contains("no supplements prescribed", ignoreCase = true)
        )

        // Verify deterministic ingredient replacement
        val paneer = FoodCompositionCatalog.findById("icmr_paneer_raw")!!
        val swappedPlan = service.replaceIngredientDeterministically(
            plan = plan,
            dayIndex = 1,
            slot = MealSlot.BREAKFAST,
            ingredientIndex = 0,
            newCatalogFood = paneer
        )
        val newBreakfastIng = swappedPlan.days.first().meals.first { it.slot == MealSlot.BREAKFAST }.ingredients.first()
        assertEquals("icmr_paneer_raw", newBreakfastIng.foodId)
    }

    @Test
    fun `lean aesthetic six-pack defaults target 1950 kcal, 140g protein, 60g fat, 213g carbs, and 30g fibre`() {
        val targets = NutritionCalculator.leanAestheticSixPackTargets()
        assertEquals(2250, targets.tdee)
        assertEquals(1950, targets.calories)
        assertEquals(140, targets.proteinG)
        assertEquals(60, targets.fatG)
        assertEquals(213, targets.carbsG)
        assertEquals(30, targets.fiberG)

        val defaultProfile = PlayerProfile()
        assertEquals(1950, defaultProfile.targetCalories)
        assertEquals(140, defaultProfile.targetProteinG)
        assertEquals(60, defaultProfile.targetFatG)
        assertEquals(213, defaultProfile.targetCarbsG)
        assertEquals(30, defaultProfile.targetFiberG)
    }

    @Test
    fun `Andhra Pradesh staples support raw and cooked basis and editable Indian price calculations`() {
        val soyaChunks = FoodCompositionCatalog.findById("icmr_soya_chunks_raw")!!
        assertEquals("Raw", soyaChunks.preparationState)
        assertTrue(soyaChunks.isAndhraStaple)
        assertEquals(130.0, soyaChunks.effectivePricePerKgInr(emptyMap()), 0.01)
        assertEquals(13.0, soyaChunks.pricePer100gInr(emptyMap()), 0.01)
        assertEquals(6.5, soyaChunks.costForGramsInr(50.0, emptyMap()), 0.01)

        // Custom local price override (e.g. ₹160/kg)
        val overrides = mapOf("icmr_soya_chunks_raw" to 160.0)
        assertTrue(soyaChunks.isCustomPriceApplied(overrides))
        assertEquals(160.0, soyaChunks.effectivePricePerKgInr(overrides), 0.01)
        assertEquals(16.0, soyaChunks.pricePer100gInr(overrides), 0.01)
        assertEquals(8.0, soyaChunks.costForGramsInr(50.0, overrides), 0.01)

        val cookedRice = FoodCompositionCatalog.findById("icmr_sona_masoori_rice_cooked")!!
        assertEquals("Cooked", cookedRice.preparationState)
        assertTrue(cookedRice.weightBasisNote.contains("cooked", ignoreCase = true))

        val cookingOil = FoodCompositionCatalog.findById("icmr_groundnut_cooking_oil")!!
        assertEquals("litre", cookingOil.priceUnitLabel)
    }

    @Test
    fun `three primary Indian diet options generate 1950 kcal and 140g protein plans with cooking oil and smart substitutions`() {
        val service = AiDietPlannerService()
        val profile = FullHealthProfile(
            core = PlayerProfile(
                userId = "u_andhra",
                targetCalories = 1950,
                targetProteinG = 140,
                targetFatG = 60,
                targetCarbsG = 213,
                targetFiberG = 30
            ),
            lifestyle = LifestyleProfile(),
            clinical = ClinicalProfile()
        )

        val threeOptions = DietPlanPreset.primaryThreeIndianOptions
        assertEquals(
            listOf(
                DietPlanPreset.BUDGET_INDIAN,
                DietPlanPreset.HIGH_PROTEIN_NON_VEG,
                DietPlanPreset.VEGETARIAN_HIGH_PROTEIN
            ),
            threeOptions
        )

        threeOptions.forEach { preset ->
            val allowed = service.filterSafeCatalogForUser(profile, preset, emptyList())
            val plan = service.buildCuratedIndianDietPlan(
                profile = profile,
                mode = MealPlanMode.SEVEN_DAY,
                preset = preset,
                allowedCatalog = allowed
            )
            assertEquals(7, plan.days.size)
            val day1 = plan.days.first()
            assertTrue("Preset ${preset.name} must stay near 1,900-2,000 kcal (got ${day1.dayCalories})", day1.dayCalories in 1820..2100)
            assertTrue("Preset ${preset.name} must hit ~140g protein (got ${day1.dayProteinG})", day1.dayProteinG >= 125.0)
            assertTrue(
                "Preset ${preset.name} must explicitly include cooking oil",
                day1.meals.flatMap { it.ingredients }.any { it.foodId == "icmr_groundnut_cooking_oil" }
            )
            assertTrue("Daily estimated cost must be positive", day1.dayEstimatedCostInr() > 50.0)
        }

        // Test Smart Substitutions: Chicken <-> Soy chunks/Eggs, Paneer <-> Tofu, Rice <-> Roti, Oats <-> Poha, Almonds <-> Peanuts
        val allFoods = FoodCompositionCatalog.verifiedFoods
        assertTrue(
            FoodCompositionCatalog.recommendedSubstitutesFor("icmr_chicken_breast_raw", allFoods)
                .any { it.first.foodId == "icmr_soya_chunks_raw" || it.first.foodId == "usda_whole_egg_boiled" }
        )
        assertTrue(
            FoodCompositionCatalog.recommendedSubstitutesFor("icmr_paneer_raw", allFoods)
                .any { it.first.foodId == "icmr_tofu_firm_raw" }
        )
        assertTrue(
            FoodCompositionCatalog.recommendedSubstitutesFor("icmr_sona_masoori_rice_cooked", allFoods)
                .any { it.first.foodId == "icmr_whole_wheat_roti" }
        )
        assertTrue(
            FoodCompositionCatalog.recommendedSubstitutesFor("usda_rolled_oats_raw", allFoods)
                .any { it.first.foodId == "icmr_vegetable_poha_cooked" }
        )
        assertTrue(
            FoodCompositionCatalog.recommendedSubstitutesFor("usda_almonds_raw", allFoods)
                .any { it.first.foodId == "icmr_roasted_peanuts_palli" }
        )

        // Verify replacing chicken with soya chunks recalculates calories, protein, and cost
        val nonVegAllowed = service.filterSafeCatalogForUser(profile, DietPlanPreset.HIGH_PROTEIN_NON_VEG, emptyList())
        val nonVegPlan = service.buildCuratedIndianDietPlan(
            profile = profile,
            mode = MealPlanMode.DAILY,
            preset = DietPlanPreset.HIGH_PROTEIN_NON_VEG,
            allowedCatalog = nonVegAllowed
        )
        val lunch = nonVegPlan.days.first().meals.first { it.slot == MealSlot.LUNCH }
        val chickenIndex = lunch.ingredients.indexOfFirst { it.foodId == "icmr_chicken_breast_raw" }
        assertTrue(chickenIndex >= 0)

        val soyaFood = FoodCompositionCatalog.findById("icmr_soya_chunks_raw")!!
        val updatedPlan = service.replaceIngredientDeterministically(
            plan = nonVegPlan,
            dayIndex = 1,
            slot = MealSlot.LUNCH,
            ingredientIndex = chickenIndex,
            newCatalogFood = soyaFood
        )
        val replacedIng = updatedPlan.days.first().meals.first { it.slot == MealSlot.LUNCH }.ingredients[chickenIndex]
        assertEquals("icmr_soya_chunks_raw", replacedIng.foodId)
        assertTrue(
            "Replacing chicken with soya chunks should lower ingredient cost",
            replacedIng.estimatedCostInr() < lunch.ingredients[chickenIndex].estimatedCostInr()
        )
    }

    @Test
    fun `food budget evaluation and 7-day consolidated grocery list aggregate duplicate ingredients and weekly expenditure`() {
        val service = AiDietPlannerService()
        val profile = FullHealthProfile(
            core = PlayerProfile(
                userId = "u_budget",
                targetCalories = 1950,
                targetProteinG = 140
            ),
            lifestyle = LifestyleProfile(),
            clinical = ClinicalProfile()
        )
        val allowed = service.filterSafeCatalogForUser(profile, DietPlanPreset.BUDGET_INDIAN, emptyList())
        val weeklyPlan = service.buildCuratedIndianDietPlan(
            profile = profile,
            mode = MealPlanMode.SEVEN_DAY,
            preset = DietPlanPreset.BUDGET_INDIAN,
            allowedCatalog = allowed
        )

        // Evaluate budget with an unrealistically low ₹70/day budget to verify honest limitation explanation
        val tightEvaluation = AnalyticsAndPlanningEngine.evaluateFoodBudget(
            dailyBudgetInr = 70,
            targetCalories = 1950,
            targetProteinG = 140,
            dietType = DietType.NON_VEGETARIAN,
            todayEntries = emptyList(),
            activeDietPlan = weeklyPlan,
            customPriceOverrides = emptyMap()
        )
        assertFalse(tightEvaluation.isBudgetRealisticForTargets)
        assertTrue(tightEvaluation.honestLimitationExplanation!!.contains("Honest Budget Limitation", ignoreCase = true))
        assertTrue(tightEvaluation.affordableMealSuggestions.isNotEmpty())

        // Generate 7-day consolidated grocery list
        val groceryItems = AnalyticsAndPlanningEngine.generateSmartGroceryList(
            userId = "u_budget",
            fullProfile = profile,
            activeDietPlan = weeklyPlan,
            customPriceOverrides = emptyMap()
        )
        assertTrue(groceryItems.isNotEmpty())
        // Duplicate ingredients across 7 days must be combined into unique foodId rows
        val distinctFoodIds = groceryItems.map { it.foodId }.distinct()
        assertEquals(distinctFoodIds.size, groceryItems.size)

        val weeklyExpenditure = AnalyticsAndPlanningEngine.calculateWeeklyGroceryExpenditure(groceryItems)
        assertTrue("7-day weekly grocery expenditure must be positive", weeklyExpenditure > 400.0)
    }
}
