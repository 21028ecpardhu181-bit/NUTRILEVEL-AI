package com.example.data

import com.example.domain.FoodCatalogItem
import com.example.domain.FoodCategory
import com.example.domain.FoodSourceType
import com.example.domain.HouseholdMeasure
import com.example.domain.NutrientKey as NK

/**
 * Curated evidence-based food composition catalog backed by ICMR-NIN (Indian Food Composition
 * Tables 2017), USDA FoodData Central SR Legacy / Foundation Foods, and verified packaged foods.
 *
 * Every food item records ONLY documented nutrient values per 100g. Missing nutrients are
 * intentionally omitted so [com.example.domain.NutrientEngine] reports them as "Unavailable"
 * rather than fabricating 0.
 */
object FoodCompositionCatalog {

    private fun m(vararg pairs: Pair<NK, Double>): Map<String, Double> =
        pairs.associate { it.first.key to it.second }

    private fun stdMeasures(primaryLabel: String, primaryGrams: Double, vararg extra: Pair<String, Double>): List<HouseholdMeasure> =
        buildList {
            add(HouseholdMeasure(primaryLabel, primaryGrams))
            extra.forEach { (lbl, g) -> add(HouseholdMeasure(lbl, g)) }
            add(HouseholdMeasure("100 grams", 100.0))
            add(HouseholdMeasure("1 gram", 1.0))
        }

    val verifiedFoods: List<FoodCatalogItem> = listOf(
        // 1.INDIAN MEALS & COOKED INGREDIENTS (ICMR-NIN IFCT 2017)
        FoodCatalogItem(
            foodId = "icmr_moong_dal_cooked",
            name = "Cooked Yellow Moong Dal (Tadka)",
            subtitle = "ICMR-NIN • Indian Lentil Dish",
            sourceType = FoodSourceType.ICMR_NIN,
            category = FoodCategory.INDIAN_MEAL,
            isVegetarian = true,
            isVegan = true,
            defaultMeasure = HouseholdMeasure("1 katori / bowl (150 g)", 150.0),
            householdMeasures = stdMeasures("1 katori / bowl (150 g)", 150.0, "1 ladle (75 g)" to 75.0, "1 large bowl (250 g)" to 250.0),
            nutrientsPer100g = m(
                NK.CALORIES to 116.0, NK.PROTEIN to 7.2, NK.CARBS to 17.8, NK.TOTAL_FAT to 1.8,
                NK.SATURATED_FAT to 0.3, NK.UNSATURATED_FAT to 1.4, NK.DIETARY_FIBER to 4.1,
                NK.VITAMIN_A to 18.0, NK.VITAMIN_B1 to 0.14, NK.VITAMIN_B2 to 0.07, NK.VITAMIN_B3 to 0.7,
                NK.VITAMIN_B5 to 0.41, NK.VITAMIN_B6 to 0.15, NK.VITAMIN_B7 to 4.2, NK.VITAMIN_B9 to 62.0,
                NK.VITAMIN_C to 1.5, NK.VITAMIN_E to 0.25, NK.VITAMIN_K to 3.8,
                NK.IRON to 1.6, NK.ZINC to 0.9, NK.MAGNESIUM to 48.0, NK.CALCIUM to 27.0,
                NK.POTASSIUM to 265.0, NK.SELENIUM to 2.8, NK.PHOSPHORUS to 115.0, NK.COPPER to 0.28, NK.MANGANESE to 0.31,
                NK.OMEGA_3 to 0.04, NK.OMEGA_6 to 0.62, NK.ESSENTIAL_AMINO_ACIDS to 2.7, NK.SODIUM to 180.0, NK.ADDED_SUGARS to 0.0
            )
        ),
        FoodCatalogItem(
            foodId = "icmr_whole_wheat_roti",
            name = "Whole Wheat Roti / Chapati (Phulka)",
            subtitle = "ICMR-NIN • Indian Flatbread",
            sourceType = FoodSourceType.ICMR_NIN,
            category = FoodCategory.INDIAN_MEAL,
            isVegetarian = true,
            isVegan = true,
            defaultMeasure = HouseholdMeasure("1 medium roti (35 g)", 35.0),
            householdMeasures = stdMeasures("1 medium roti (35 g)", 35.0, "2 medium rotis (70 g)" to 70.0, "1 large roti (50 g)" to 50.0),
            nutrientsPer100g = m(
                NK.CALORIES to 264.0, NK.PROTEIN to 9.1, NK.CARBS to 52.8, NK.TOTAL_FAT to 1.7,
                NK.SATURATED_FAT to 0.3, NK.UNSATURATED_FAT to 1.2, NK.DIETARY_FIBER to 7.8,
                NK.VITAMIN_B1 to 0.31, NK.VITAMIN_B2 to 0.11, NK.VITAMIN_B3 to 2.9, NK.VITAMIN_B5 to 0.58,
                NK.VITAMIN_B6 to 0.24, NK.VITAMIN_B7 to 4.8, NK.VITAMIN_B9 to 28.0, NK.VITAMIN_E to 0.55, NK.VITAMIN_K to 1.9,
                NK.IRON to 3.4, NK.ZINC to 2.1, NK.MAGNESIUM to 96.0, NK.CALCIUM to 32.0,
                NK.POTASSIUM to 240.0, NK.SELENIUM to 18.5, NK.PHOSPHORUS to 235.0, NK.COPPER to 0.34, NK.MANGANESE to 1.9,
                NK.OMEGA_3 to 0.05, NK.OMEGA_6 to 0.72, NK.ESSENTIAL_AMINO_ACIDS to 3.1, NK.SODIUM to 45.0, NK.ADDED_SUGARS to 0.0
            )
        ),
        FoodCatalogItem(
            foodId = "icmr_palak_paneer",
            name = "Palak Paneer (Spinach & Cottage Cheese Curry)",
            subtitle = "ICMR-NIN • Iron, Folate & Protein Rich Indian Meal",
            sourceType = FoodSourceType.ICMR_NIN,
            category = FoodCategory.INDIAN_MEAL,
            isVegetarian = true,
            defaultMeasure = HouseholdMeasure("1 katori / bowl (180 g)", 180.0),
            householdMeasures = stdMeasures("1 katori / bowl (180 g)", 180.0, "1 small bowl (120 g)" to 120.0),
            nutrientsPer100g = m(
                NK.CALORIES to 162.0, NK.PROTEIN to 9.6, NK.CARBS to 6.4, NK.TOTAL_FAT to 11.2,
                NK.SATURATED_FAT to 6.1, NK.UNSATURATED_FAT to 4.2, NK.DIETARY_FIBER to 2.4,
                NK.VITAMIN_A to 310.0, NK.VITAMIN_B1 to 0.08, NK.VITAMIN_B2 to 0.22, NK.VITAMIN_B3 to 0.6,
                NK.VITAMIN_B5 to 0.32, NK.VITAMIN_B6 to 0.14, NK.VITAMIN_B7 to 5.4, NK.VITAMIN_B9 to 78.0,
                NK.VITAMIN_B12 to 0.45, NK.VITAMIN_C to 18.0, NK.VITAMIN_D to 16.0, NK.VITAMIN_E to 1.4, NK.VITAMIN_K to 185.0,
                NK.IRON to 2.7, NK.ZINC to 1.3, NK.MAGNESIUM to 54.0, NK.CALCIUM to 245.0,
                NK.POTASSIUM to 310.0, NK.SELENIUM to 6.4, NK.IODINE to 18.0, NK.PHOSPHORUS to 195.0,
                NK.COPPER to 0.14, NK.MANGANESE to 0.48,
                NK.OMEGA_3 to 0.12, NK.OMEGA_6 to 1.1, NK.ESSENTIAL_AMINO_ACIDS to 4.2, NK.SODIUM to 240.0, NK.ADDED_SUGARS to 0.0
            )
        ),
        FoodCatalogItem(
            foodId = "icmr_paneer_raw",
            name = "Paneer (Indian Cottage Cheese, Raw)",
            subtitle = "ICMR-NIN • Raw Ingredient",
            sourceType = FoodSourceType.ICMR_NIN,
            category = FoodCategory.RAW_INGREDIENT,
            isVegetarian = true,
            defaultMeasure = HouseholdMeasure("100 g cube block", 100.0),
            householdMeasures = stdMeasures("100 g cube block", 100.0, "50 g cubes" to 50.0, "1 piece (25 g)" to 25.0),
            nutrientsPer100g = m(
                NK.CALORIES to 265.0, NK.PROTEIN to 18.8, NK.CARBS to 2.6, NK.TOTAL_FAT to 20.2,
                NK.SATURATED_FAT to 12.8, NK.UNSATURATED_FAT to 6.1, NK.DIETARY_FIBER to 0.0,
                NK.VITAMIN_A to 195.0, NK.VITAMIN_B2 to 0.34, NK.VITAMIN_B5 to 0.48, NK.VITAMIN_B7 to 6.2,
                NK.VITAMIN_B9 to 15.0, NK.VITAMIN_B12 to 0.82, NK.VITAMIN_D to 24.0,
                NK.IRON to 0.4, NK.ZINC to 2.5, NK.MAGNESIUM to 24.0, NK.CALCIUM to 480.0,
                NK.POTASSIUM to 110.0, NK.SELENIUM to 12.0, NK.IODINE to 32.0, NK.PHOSPHORUS to 340.0,
                NK.ESSENTIAL_AMINO_ACIDS to 8.6, NK.SODIUM to 42.0, NK.ADDED_SUGARS to 0.0
            )
        ),
        FoodCatalogItem(
            foodId = "icmr_idli_steamed",
            name = "Steamed Rice & Urad Dal Idli",
            subtitle = "ICMR-NIN • Fermented South Indian Meal",
            sourceType = FoodSourceType.ICMR_NIN,
            category = FoodCategory.INDIAN_MEAL,
            isVegetarian = true,
            isVegan = true,
            defaultMeasure = HouseholdMeasure("2 medium idlis (110 g)", 110.0),
            householdMeasures = stdMeasures("2 medium idlis (110 g)", 110.0, "1 idli (55 g)" to 55.0, "3 idlis (165 g)" to 165.0),
            nutrientsPer100g = m(
                NK.CALORIES to 146.0, NK.PROTEIN to 4.8, NK.CARBS to 29.4, NK.TOTAL_FAT to 0.6,
                NK.SATURATED_FAT to 0.1, NK.UNSATURATED_FAT to 0.4, NK.DIETARY_FIBER to 2.1,
                NK.VITAMIN_B1 to 0.16, NK.VITAMIN_B2 to 0.12, NK.VITAMIN_B3 to 1.1, NK.VITAMIN_B6 to 0.11,
                NK.VITAMIN_B9 to 34.0, NK.IRON to 1.2, NK.ZINC to 0.7, NK.MAGNESIUM to 28.0,
                NK.CALCIUM to 24.0, NK.POTASSIUM to 118.0, NK.PHOSPHORUS to 86.0,
                NK.ESSENTIAL_AMINO_ACIDS to 1.8, NK.SODIUM to 165.0, NK.ADDED_SUGARS to 0.0
            )
        ),
        FoodCatalogItem(
            foodId = "icmr_rajma_masala",
            name = "Rajma Masala (Red Kidney Bean Curry)",
            subtitle = "ICMR-NIN • High Fiber & Iron North Indian Meal",
            sourceType = FoodSourceType.ICMR_NIN,
            category = FoodCategory.INDIAN_MEAL,
            isVegetarian = true,
            isVegan = true,
            defaultMeasure = HouseholdMeasure("1 katori / bowl (170 g)", 170.0),
            householdMeasures = stdMeasures("1 katori / bowl (170 g)", 170.0, "1 large bowl (250 g)" to 250.0),
            nutrientsPer100g = m(
                NK.CALORIES to 134.0, NK.PROTEIN to 7.6, NK.CARBS to 19.5, NK.TOTAL_FAT to 2.8,
                NK.SATURATED_FAT to 0.4, NK.UNSATURATED_FAT to 2.1, NK.DIETARY_FIBER to 6.2,
                NK.VITAMIN_B1 to 0.15, NK.VITAMIN_B2 to 0.06, NK.VITAMIN_B3 to 0.6, NK.VITAMIN_B6 to 0.13,
                NK.VITAMIN_B7 to 4.5, NK.VITAMIN_B9 to 84.0, NK.VITAMIN_C to 3.8, NK.VITAMIN_K to 5.4,
                NK.IRON to 2.4, NK.ZINC to 1.0, NK.MAGNESIUM to 44.0, NK.CALCIUM to 36.0,
                NK.POTASSIUM to 350.0, NK.SELENIUM to 1.9, NK.PHOSPHORUS to 132.0, NK.COPPER to 0.24, NK.MANGANESE to 0.42,
                NK.ESSENTIAL_AMINO_ACIDS to 2.9, NK.SODIUM to 210.0, NK.ADDED_SUGARS to 0.0
            )
        ),
        FoodCatalogItem(
            foodId = "icmr_brown_rice_cooked",
            name = "Cooked Brown Rice (Steamed)",
            subtitle = "ICMR-NIN • Cooked Whole Grain Ingredient",
            sourceType = FoodSourceType.ICMR_NIN,
            category = FoodCategory.COOKED_INGREDIENT,
            isVegetarian = true,
            isVegan = true,
            defaultMeasure = HouseholdMeasure("1 katori / cup (150 g)", 150.0),
            householdMeasures = stdMeasures("1 katori / cup (150 g)", 150.0, "1 small bowl (100 g)" to 100.0, "1 plate (220 g)" to 220.0),
            nutrientsPer100g = m(
                NK.CALORIES to 123.0, NK.PROTEIN to 2.7, NK.CARBS to 25.6, NK.TOTAL_FAT to 1.0,
                NK.SATURATED_FAT to 0.2, NK.UNSATURATED_FAT to 0.7, NK.DIETARY_FIBER to 1.6,
                NK.VITAMIN_B1 to 0.18, NK.VITAMIN_B2 to 0.03, NK.VITAMIN_B3 to 2.5, NK.VITAMIN_B5 to 0.38,
                NK.VITAMIN_B6 to 0.14, NK.VITAMIN_B7 to 3.1, NK.VITAMIN_B9 to 9.0,
                NK.IRON to 0.6, NK.ZINC to 0.7, NK.MAGNESIUM to 43.0, NK.CALCIUM to 10.0,
                NK.POTASSIUM to 86.0, NK.SELENIUM to 9.8, NK.PHOSPHORUS to 103.0, NK.COPPER to 0.11, NK.MANGANESE to 0.97,
                NK.ESSENTIAL_AMINO_ACIDS to 1.0, NK.SODIUM to 4.0, NK.ADDED_SUGARS to 0.0
            )
        ),
        FoodCatalogItem(
            foodId = "icmr_ragi_porridge",
            name = "Ragi Malt / Finger Millet Porridge",
            subtitle = "ICMR-NIN • Calcium & Iron Rich Millet Meal",
            sourceType = FoodSourceType.ICMR_NIN,
            category = FoodCategory.INDIAN_MEAL,
            isVegetarian = true,
            defaultMeasure = HouseholdMeasure("1 bowl / mug (220 g)", 220.0),
            householdMeasures = stdMeasures("1 bowl / mug (220 g)", 220.0, "1 small cup (140 g)" to 140.0),
            nutrientsPer100g = m(
                NK.CALORIES to 118.0, NK.PROTEIN to 3.6, NK.CARBS to 22.4, NK.TOTAL_FAT to 1.4,
                NK.DIETARY_FIBER to 3.8, NK.VITAMIN_B1 to 0.14, NK.VITAMIN_B2 to 0.09, NK.VITAMIN_B3 to 0.5,
                NK.VITAMIN_B9 to 18.0, NK.IRON to 1.9, NK.ZINC to 0.8, NK.MAGNESIUM to 48.0,
                NK.CALCIUM to 142.0, NK.POTASSIUM to 165.0, NK.PHOSPHORUS to 98.0, NK.MANGANESE to 1.6,
                NK.ESSENTIAL_AMINO_ACIDS to 1.4, NK.SODIUM to 35.0, NK.ADDED_SUGARS to 0.0
            )
        ),
        FoodCatalogItem(
            foodId = "icmr_curd_dahi",
            name = "Fresh Homemade Dahi / Curd (Plain Yogurt)",
            subtitle = "ICMR-NIN • Probiotic Dairy",
            sourceType = FoodSourceType.ICMR_NIN,
            category = FoodCategory.RAW_INGREDIENT,
            isVegetarian = true,
            defaultMeasure = HouseholdMeasure("1 katori / cup (150 g)", 150.0),
            householdMeasures = stdMeasures("1 katori / cup (150 g)", 150.0, "1 tablespoon (15 g)" to 15.0),
            nutrientsPer100g = m(
                NK.CALORIES to 61.0, NK.PROTEIN to 3.5, NK.CARBS to 4.7, NK.TOTAL_FAT to 3.3,
                NK.SATURATED_FAT to 2.1, NK.UNSATURATED_FAT to 1.0, NK.DIETARY_FIBER to 0.0,
                NK.VITAMIN_A to 27.0, NK.VITAMIN_B2 to 0.16, NK.VITAMIN_B5 to 0.39, NK.VITAMIN_B7 to 2.8,
                NK.VITAMIN_B12 to 0.37, NK.VITAMIN_D to 6.0,
                NK.IRON to 0.1, NK.ZINC to 0.59, NK.MAGNESIUM to 12.0, NK.CALCIUM to 121.0,
                NK.POTASSIUM to 155.0, NK.SELENIUM to 2.2, NK.IODINE to 34.0, NK.PHOSPHORUS to 95.0,
                NK.ESSENTIAL_AMINO_ACIDS to 1.6, NK.SODIUM to 46.0, NK.ADDED_SUGARS to 0.0
            )
        ),
        FoodCatalogItem(
            foodId = "icmr_amla_raw",
            name = "Amla / Indian Gooseberry (Fresh Raw)",
            subtitle = "ICMR-NIN • Ultra-High Vitamin C Hair & Iron Absorption Booster",
            sourceType = FoodSourceType.ICMR_NIN,
            category = FoodCategory.RAW_INGREDIENT,
            isVegetarian = true,
            isVegan = true,
            defaultMeasure = HouseholdMeasure("1 medium amla (35 g)", 35.0),
            householdMeasures = stdMeasures("1 medium amla (35 g)", 35.0, "2 amlas (70 g)" to 70.0),
            nutrientsPer100g = m(
                NK.CALORIES to 44.0, NK.PROTEIN to 0.9, NK.CARBS to 10.2, NK.TOTAL_FAT to 0.6,
                NK.DIETARY_FIBER to 4.3, NK.VITAMIN_A to 9.0, NK.VITAMIN_B1 to 0.03, NK.VITAMIN_B2 to 0.03,
                NK.VITAMIN_B3 to 0.2, NK.VITAMIN_B6 to 0.08, NK.VITAMIN_B9 to 6.0, NK.VITAMIN_C to 252.0,
                NK.IRON to 1.2, NK.ZINC to 0.12, NK.MAGNESIUM to 10.0, NK.CALCIUM to 25.0,
                NK.POTASSIUM to 198.0, NK.PHOSPHORUS to 20.0, NK.COPPER to 0.07, NK.MANGANESE to 0.14,
                NK.SODIUM to 1.0, NK.ADDED_SUGARS to 0.0
            )
        ),

        // 2. USDA FOODDATA CENTRAL (COOKED, RAW & INTERNATIONAL FOODS)
        FoodCatalogItem(
            foodId = "usda_whole_egg_boiled",
            name = "Whole Egg (Hard-Boiled)",
            subtitle = "USDA FDC #173424 • Biotin, B12, Selenium & Complete Protein",
            sourceType = FoodSourceType.USDA_FDC,
            category = FoodCategory.COOKED_INGREDIENT,
            isVegetarian = false,
            isEgg = true,
            defaultMeasure = HouseholdMeasure("2 large eggs (100 g)", 100.0),
            householdMeasures = stdMeasures("2 large eggs (100 g)", 100.0, "1 large egg (50 g)" to 50.0, "3 large eggs (150 g)" to 150.0),
            nutrientsPer100g = m(
                NK.CALORIES to 155.0, NK.PROTEIN to 12.6, NK.CARBS to 1.1, NK.TOTAL_FAT to 10.6,
                NK.SATURATED_FAT to 3.3, NK.UNSATURATED_FAT to 6.2, NK.DIETARY_FIBER to 0.0,
                NK.VITAMIN_A to 149.0, NK.VITAMIN_B1 to 0.07, NK.VITAMIN_B2 to 0.51, NK.VITAMIN_B3 to 0.06,
                NK.VITAMIN_B5 to 1.4, NK.VITAMIN_B6 to 0.12, NK.VITAMIN_B7 to 20.0, NK.VITAMIN_B9 to 44.0,
                NK.VITAMIN_B12 to 1.11, NK.VITAMIN_C to 0.0, NK.VITAMIN_D to 87.0, NK.VITAMIN_E to 1.03, NK.VITAMIN_K to 0.3,
                NK.IRON to 1.19, NK.ZINC to 1.05, NK.MAGNESIUM to 10.0, NK.CALCIUM to 50.0,
                NK.POTASSIUM to 126.0, NK.SELENIUM to 30.8, NK.IODINE to 49.0, NK.PHOSPHORUS to 172.0,
                NK.COPPER to 0.06, NK.MANGANESE to 0.03,
                NK.OMEGA_3 to 0.11, NK.OMEGA_6 to 1.18, NK.ESSENTIAL_AMINO_ACIDS to 5.8, NK.SODIUM to 124.0, NK.ADDED_SUGARS to 0.0
            )
        ),
        FoodCatalogItem(
            foodId = "usda_chicken_breast_grilled",
            name = "Grilled Skinless Chicken Breast",
            subtitle = "USDA FDC #171477 • Lean High-Protein Cooked Ingredient",
            sourceType = FoodSourceType.USDA_FDC,
            category = FoodCategory.COOKED_INGREDIENT,
            isVegetarian = false,
            defaultMeasure = HouseholdMeasure("1 medium breast fillet (150 g)", 150.0),
            householdMeasures = stdMeasures("1 medium breast fillet (150 g)", 150.0, "100 g portion" to 100.0, "200 g large fillet" to 200.0),
            nutrientsPer100g = m(
                NK.CALORIES to 165.0, NK.PROTEIN to 31.0, NK.CARBS to 0.0, NK.TOTAL_FAT to 3.6,
                NK.SATURATED_FAT to 1.0, NK.UNSATURATED_FAT to 2.2, NK.DIETARY_FIBER to 0.0,
                NK.VITAMIN_A to 6.0, NK.VITAMIN_B1 to 0.07, NK.VITAMIN_B2 to 0.11, NK.VITAMIN_B3 to 13.7,
                NK.VITAMIN_B5 to 0.96, NK.VITAMIN_B6 to 0.6, NK.VITAMIN_B7 to 2.1, NK.VITAMIN_B9 to 4.0,
                NK.VITAMIN_B12 to 0.34, NK.VITAMIN_C to 0.0, NK.VITAMIN_D to 5.0, NK.VITAMIN_E to 0.27, NK.VITAMIN_K to 0.3,
                NK.IRON to 1.04, NK.ZINC to 1.0, NK.MAGNESIUM to 29.0, NK.CALCIUM to 15.0,
                NK.POTASSIUM to 256.0, NK.SELENIUM to 27.6, NK.PHOSPHORUS to 228.0, NK.COPPER to 0.05, NK.MANGANESE to 0.02,
                NK.OMEGA_3 to 0.04, NK.OMEGA_6 to 0.69, NK.ESSENTIAL_AMINO_ACIDS to 14.2, NK.SODIUM to 74.0, NK.ADDED_SUGARS to 0.0
            )
        ),
        FoodCatalogItem(
            foodId = "usda_atlantic_salmon_baked",
            name = "Baked Atlantic Salmon Fillet",
            subtitle = "USDA FDC #175168 • Omega-3, Vitamin D & Hair Vitality Fish",
            sourceType = FoodSourceType.USDA_FDC,
            category = FoodCategory.INTERNATIONAL,
            isVegetarian = false,
            defaultMeasure = HouseholdMeasure("1 fillet (140 g)", 140.0),
            householdMeasures = stdMeasures("1 fillet (140 g)", 140.0, "100 g portion" to 100.0),
            nutrientsPer100g = m(
                NK.CALORIES to 206.0, NK.PROTEIN to 22.1, NK.CARBS to 0.0, NK.TOTAL_FAT to 12.4,
                NK.SATURATED_FAT to 2.5, NK.UNSATURATED_FAT to 8.8, NK.DIETARY_FIBER to 0.0,
                NK.VITAMIN_A to 69.0, NK.VITAMIN_B1 to 0.28, NK.VITAMIN_B2 to 0.15, NK.VITAMIN_B3 to 8.0,
                NK.VITAMIN_B5 to 1.5, NK.VITAMIN_B6 to 0.64, NK.VITAMIN_B7 to 5.0, NK.VITAMIN_B9 to 29.0,
                NK.VITAMIN_B12 to 2.8, NK.VITAMIN_C to 0.0, NK.VITAMIN_D to 526.0, NK.VITAMIN_E to 1.1, NK.VITAMIN_K to 0.5,
                NK.IRON to 0.34, NK.ZINC to 0.43, NK.MAGNESIUM to 30.0, NK.CALCIUM to 15.0,
                NK.POTASSIUM to 384.0, NK.SELENIUM to 41.4, NK.IODINE to 28.0, NK.PHOSPHORUS to 252.0,
                NK.COPPER to 0.06, NK.MANGANESE to 0.02,
                NK.OMEGA_3 to 2.26, NK.OMEGA_6 to 0.65, NK.ESSENTIAL_AMINO_ACIDS to 10.1, NK.SODIUM to 61.0, NK.ADDED_SUGARS to 0.0
            )
        ),
        FoodCatalogItem(
            foodId = "usda_rolled_oats_raw",
            name = "Rolled Oats (Whole Grain, Dry)",
            subtitle = "USDA FDC #173904 • Zinc, Biotin, Iron & Beta-Glucan Fiber",
            sourceType = FoodSourceType.USDA_FDC,
            category = FoodCategory.RAW_INGREDIENT,
            isVegetarian = true,
            isVegan = true,
            defaultMeasure = HouseholdMeasure("1/2 cup dry (45 g)", 45.0),
            householdMeasures = stdMeasures("1/2 cup dry (45 g)", 45.0, "1 cup dry (90 g)" to 90.0, "1 tablespoon (10 g)" to 10.0),
            nutrientsPer100g = m(
                NK.CALORIES to 379.0, NK.PROTEIN to 13.2, NK.CARBS to 67.7, NK.TOTAL_FAT to 6.5,
                NK.SATURATED_FAT to 1.1, NK.UNSATURATED_FAT to 4.9, NK.DIETARY_FIBER to 10.1,
                NK.VITAMIN_B1 to 0.46, NK.VITAMIN_B2 to 0.16, NK.VITAMIN_B3 to 1.1, NK.VITAMIN_B5 to 1.1,
                NK.VITAMIN_B6 to 0.1, NK.VITAMIN_B7 to 16.0, NK.VITAMIN_B9 to 32.0, NK.VITAMIN_E to 0.42, NK.VITAMIN_K to 2.0,
                NK.IRON to 4.25, NK.ZINC to 3.64, NK.MAGNESIUM to 138.0, NK.CALCIUM to 52.0,
                NK.POTASSIUM to 362.0, NK.SELENIUM to 28.9, NK.PHOSPHORUS to 410.0, NK.COPPER to 0.39, NK.MANGANESE to 3.63,
                NK.OMEGA_3 to 0.11, NK.OMEGA_6 to 2.42, NK.ESSENTIAL_AMINO_ACIDS to 4.9, NK.SODIUM to 6.0, NK.ADDED_SUGARS to 0.0
            )
        ),
        FoodCatalogItem(
            foodId = "usda_pumpkin_seeds",
            name = "Roasted Pumpkin Seeds (Pepitas, Unsalted)",
            subtitle = "USDA FDC #170556 • Top Plant Zinc, Magnesium & Iron Source",
            sourceType = FoodSourceType.USDA_FDC,
            category = FoodCategory.RAW_INGREDIENT,
            isVegetarian = true,
            isVegan = true,
            defaultMeasure = HouseholdMeasure("2 tablespoons (28 g)", 28.0),
            householdMeasures = stdMeasures("2 tablespoons (28 g)", 28.0, "1 tablespoon (14 g)" to 14.0),
            nutrientsPer100g = m(
                NK.CALORIES to 559.0, NK.PROTEIN to 30.2, NK.CARBS to 10.7, NK.TOTAL_FAT to 49.1,
                NK.SATURATED_FAT to 8.7, NK.UNSATURATED_FAT to 37.1, NK.DIETARY_FIBER to 6.0,
                NK.VITAMIN_A to 1.0, NK.VITAMIN_B1 to 0.27, NK.VITAMIN_B2 to 0.15, NK.VITAMIN_B3 to 4.99,
                NK.VITAMIN_B5 to 0.75, NK.VITAMIN_B6 to 0.14, NK.VITAMIN_B7 to 11.0, NK.VITAMIN_B9 to 58.0,
                NK.VITAMIN_C to 1.9, NK.VITAMIN_E to 2.18, NK.VITAMIN_K to 7.3,
                NK.IRON to 8.82, NK.ZINC to 7.81, NK.MAGNESIUM to 592.0, NK.CALCIUM to 46.0,
                NK.POTASSIUM to 809.0, NK.SELENIUM to 9.4, NK.PHOSPHORUS to 1233.0, NK.COPPER to 1.34, NK.MANGANESE to 4.54,
                NK.OMEGA_3 to 0.12, NK.OMEGA_6 to 20.7, NK.ESSENTIAL_AMINO_ACIDS to 11.4, NK.SODIUM to 7.0, NK.ADDED_SUGARS to 0.0
            )
        ),
        FoodCatalogItem(
            foodId = "usda_walnuts_raw",
            name = "English Walnuts (Raw Halves)",
            subtitle = "USDA FDC #170187 • Plant Omega-3 ALA, Biotin & Copper",
            sourceType = FoodSourceType.USDA_FDC,
            category = FoodCategory.RAW_INGREDIENT,
            isVegetarian = true,
            isVegan = true,
            defaultMeasure = HouseholdMeasure("7 walnut halves (28 g)", 28.0),
            householdMeasures = stdMeasures("7 walnut halves (28 g)", 28.0, "3 walnut halves (12 g)" to 12.0),
            nutrientsPer100g = m(
                NK.CALORIES to 654.0, NK.PROTEIN to 15.2, NK.CARBS to 13.7, NK.TOTAL_FAT to 65.2,
                NK.SATURATED_FAT to 6.1, NK.UNSATURATED_FAT to 56.1, NK.DIETARY_FIBER to 6.7,
                NK.VITAMIN_A to 1.0, NK.VITAMIN_B1 to 0.34, NK.VITAMIN_B2 to 0.15, NK.VITAMIN_B3 to 1.13,
                NK.VITAMIN_B5 to 0.57, NK.VITAMIN_B6 to 0.54, NK.VITAMIN_B7 to 19.0, NK.VITAMIN_B9 to 98.0,
                NK.VITAMIN_C to 1.3, NK.VITAMIN_E to 0.7, NK.VITAMIN_K to 2.7,
                NK.IRON to 2.91, NK.ZINC to 3.09, NK.MAGNESIUM to 158.0, NK.CALCIUM to 98.0,
                NK.POTASSIUM to 441.0, NK.SELENIUM to 4.9, NK.PHOSPHORUS to 346.0, NK.COPPER to 1.59, NK.MANGANESE to 3.41,
                NK.OMEGA_3 to 9.08, NK.OMEGA_6 to 38.1, NK.ESSENTIAL_AMINO_ACIDS to 5.4, NK.SODIUM to 2.0, NK.ADDED_SUGARS to 0.0
            )
        ),
        FoodCatalogItem(
            foodId = "usda_spinach_cooked",
            name = "Spinach / Palak (Boiled, Drained)",
            subtitle = "USDA FDC #168463 • Vitamin A, K, Folate & Iron",
            sourceType = FoodSourceType.USDA_FDC,
            category = FoodCategory.COOKED_INGREDIENT,
            isVegetarian = true,
            isVegan = true,
            defaultMeasure = HouseholdMeasure("1 cup cooked (180 g)", 180.0),
            householdMeasures = stdMeasures("1 cup cooked (180 g)", 180.0, "1/2 cup cooked (90 g)" to 90.0),
            nutrientsPer100g = m(
                NK.CALORIES to 23.0, NK.PROTEIN to 2.97, NK.CARBS to 3.75, NK.TOTAL_FAT to 0.26,
                NK.SATURATED_FAT to 0.04, NK.UNSATURATED_FAT to 0.12, NK.DIETARY_FIBER to 2.4,
                NK.VITAMIN_A to 524.0, NK.VITAMIN_B1 to 0.095, NK.VITAMIN_B2 to 0.236, NK.VITAMIN_B3 to 0.49,
                NK.VITAMIN_B5 to 0.145, NK.VITAMIN_B6 to 0.242, NK.VITAMIN_B7 to 6.9, NK.VITAMIN_B9 to 146.0,
                NK.VITAMIN_C to 9.8, NK.VITAMIN_E to 2.08, NK.VITAMIN_K to 493.6,
                NK.IRON to 3.57, NK.ZINC to 0.76, NK.MAGNESIUM to 87.0, NK.CALCIUM to 136.0,
                NK.POTASSIUM to 466.0, NK.SELENIUM to 1.5, NK.PHOSPHORUS to 56.0, NK.COPPER to 0.174, NK.MANGANESE to 0.935,
                NK.OMEGA_3 to 0.09, NK.OMEGA_6 to 0.02, NK.ESSENTIAL_AMINO_ACIDS to 1.1, NK.SODIUM to 70.0, NK.ADDED_SUGARS to 0.0
            )
        ),
        FoodCatalogItem(
            foodId = "usda_greek_yogurt_plain",
            name = "Greek Yogurt (Plain, Low-Fat)",
            subtitle = "USDA FDC #170903 • International High-Protein Dairy",
            sourceType = FoodSourceType.USDA_FDC,
            category = FoodCategory.INTERNATIONAL,
            isVegetarian = true,
            defaultMeasure = HouseholdMeasure("1 container / cup (170 g)", 170.0),
            householdMeasures = stdMeasures("1 container / cup (170 g)", 170.0, "100 g bowl" to 100.0),
            nutrientsPer100g = m(
                NK.CALORIES to 73.0, NK.PROTEIN to 9.95, NK.CARBS to 3.94, NK.TOTAL_FAT to 1.92,
                NK.SATURATED_FAT to 1.23, NK.UNSATURATED_FAT to 0.55, NK.DIETARY_FIBER to 0.0,
                NK.VITAMIN_A to 90.0, NK.VITAMIN_B1 to 0.02, NK.VITAMIN_B2 to 0.23, NK.VITAMIN_B3 to 0.2,
                NK.VITAMIN_B5 to 0.35, NK.VITAMIN_B6 to 0.06, NK.VITAMIN_B7 to 2.5, NK.VITAMIN_B9 to 7.0,
                NK.VITAMIN_B12 to 0.52, NK.VITAMIN_D to 12.0,
                NK.IRON to 0.04, NK.ZINC to 0.6, NK.MAGNESIUM to 11.0, NK.CALCIUM to 115.0,
                NK.POTASSIUM to 141.0, NK.SELENIUM to 9.7, NK.IODINE to 42.0, NK.PHOSPHORUS to 137.0,
                NK.ESSENTIAL_AMINO_ACIDS to 4.6, NK.SODIUM to 36.0, NK.ADDED_SUGARS to 0.0
            )
        ),

        // 3. PACKAGED FOODS (OPEN FOOD FACTS) — NOTE: Missing micronutrients intentionally omitted!
        FoodCatalogItem(
            foodId = "off_peanut_butter_unsweetened",
            name = "Natural 100% Roasted Peanut Butter (Unsweetened)",
            subtitle = "Open Food Facts • Packaged Food (Label Nutrients Only)",
            sourceType = FoodSourceType.OPEN_FOOD_FACTS,
            category = FoodCategory.PACKAGED_FOOD,
            isVegetarian = true,
            isVegan = true,
            defaultMeasure = HouseholdMeasure("2 tablespoons (32 g)", 32.0),
            householdMeasures = stdMeasures("2 tablespoons (32 g)", 32.0, "1 tablespoon (16 g)" to 16.0),
            // Intentionally omits undocumented micronutrients (like Iodine, Selenium, B7) so they display as "Unavailable"
            nutrientsPer100g = m(
                NK.CALORIES to 588.0, NK.PROTEIN to 25.1, NK.CARBS to 20.0, NK.TOTAL_FAT to 50.4,
                NK.SATURATED_FAT to 10.3, NK.UNSATURATED_FAT to 37.8, NK.DIETARY_FIBER to 8.0,
                NK.VITAMIN_B3 to 13.4, NK.VITAMIN_E to 9.1,
                NK.IRON to 1.9, NK.ZINC to 2.5, NK.MAGNESIUM to 168.0, NK.POTASSIUM to 649.0,
                NK.SODIUM to 18.0, NK.ADDED_SUGARS to 0.0
            ),
            dataConfidenceNote = "Packaged nutrition facts panel — unlisted trace vitamins/minerals shown as Unavailable"
        ),
        FoodCatalogItem(
            foodId = "off_whey_protein_isolate",
            name = "Unflavored Whey Protein Isolate Powder",
            subtitle = "Open Food Facts • Packaged High-Protein Food",
            sourceType = FoodSourceType.OPEN_FOOD_FACTS,
            category = FoodCategory.PACKAGED_FOOD,
            isVegetarian = true,
            defaultMeasure = HouseholdMeasure("1 scoop (30 g)", 30.0),
            householdMeasures = stdMeasures("1 scoop (30 g)", 30.0, "1/2 scoop (15 g)" to 15.0),
            nutrientsPer100g = m(
                NK.CALORIES to 370.0, NK.PROTEIN to 86.0, NK.CARBS to 2.5, NK.TOTAL_FAT to 1.5,
                NK.SATURATED_FAT to 0.8, NK.DIETARY_FIBER to 0.0,
                NK.CALCIUM to 420.0, NK.POTASSIUM to 480.0, NK.PHOSPHORUS to 310.0,
                NK.ESSENTIAL_AMINO_ACIDS to 41.5, NK.SODIUM to 180.0, NK.ADDED_SUGARS to 0.0
            ),
            dataConfidenceNote = "Packaged label nutrients only — unlisted micronutrients shown as Unavailable"
        ),
        FoodCatalogItem(
            foodId = "off_roasted_makhana",
            name = "Roasted Fox Nuts / Phool Makhana (Lightly Salted)",
            subtitle = "Open Food Facts • Packaged Indian Snack",
            sourceType = FoodSourceType.OPEN_FOOD_FACTS,
            category = FoodCategory.PACKAGED_FOOD,
            isVegetarian = true,
            isVegan = true,
            defaultMeasure = HouseholdMeasure("1 bowl / pack (30 g)", 30.0),
            householdMeasures = stdMeasures("1 bowl / pack (30 g)", 30.0, "1 cup (20 g)" to 20.0),
            nutrientsPer100g = m(
                NK.CALORIES to 347.0, NK.PROTEIN to 9.7, NK.CARBS to 76.9, NK.TOTAL_FAT to 0.5,
                NK.SATURATED_FAT to 0.1, NK.DIETARY_FIBER to 7.6,
                NK.IRON to 1.4, NK.MAGNESIUM to 67.0, NK.CALCIUM to 60.0, NK.POTASSIUM to 500.0,
                NK.PHOSPHORUS to 200.0, NK.SODIUM to 190.0, NK.ADDED_SUGARS to 0.0
            ),
            dataConfidenceNote = "Packaged label + IFCT reference — unlisted vitamins shown as Unavailable"
        )
    )

    fun findById(foodId: String): FoodCatalogItem? =
        verifiedFoods.firstOrNull { it.foodId == foodId }

    fun searchLocal(
        query: String,
        categoryFilter: FoodCategory? = null,
        sourceFilter: FoodSourceType? = null
    ): List<FoodCatalogItem> {
        val trimmed = query.trim().lowercase()
        return verifiedFoods.filter { item ->
            val matchesCategory = categoryFilter == null || item.category == categoryFilter
            val matchesSource = sourceFilter == null || item.sourceType == sourceFilter
            val matchesQuery = trimmed.isEmpty() ||
                item.name.lowercase().contains(trimmed) ||
                item.subtitle.lowercase().contains(trimmed) ||
                item.foodId.lowercase().contains(trimmed)
            matchesCategory && matchesSource && matchesQuery
        }
    }
}
