package com.example.data

import com.example.domain.FoodCatalogItem
import com.example.domain.FoodCategory
import com.example.domain.FoodSourceType
import com.example.domain.HouseholdMeasure
import com.example.domain.NutrientEngine
import com.example.domain.NutrientKey as NK

/**
 * Curated evidence-based food composition catalog backed by ICMR-NIN (Indian Food Composition
 * Tables 2017), USDA FoodData Central SR Legacy / Foundation Foods, and verified packaged foods.
 *
 * - Distinguishes Raw vs. Cooked food weights ([preparationState] and [weightBasisNote]).
 * - Includes cooking oil explicitly ([icmr_groundnut_cooking_oil]) as well as oil-accounted
 *   cooked Indian dishes.
 * - Includes estimated Indian / Andhra Pradesh retail prices ([defaultPricePerKgInr]), clearly
 *   labeled as user-editable estimates rather than live market prices.
 * - Missing nutrients are intentionally omitted so [NutrientEngine] reports them as "Unavailable"
 *   rather than fabricating 0.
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
        // =========================================================================
        // 1. INDIAN MEALS, ANDHRA PRADESH STAPLES & COOKED INGREDIENTS (ICMR-NIN)
        // =========================================================================
        FoodCatalogItem(
            foodId = "icmr_moong_dal_cooked",
            name = "Cooked Yellow Moong Dal (Pesara Pappu Tadka)",
            subtitle = "ICMR-NIN • Andhra & Indian Lentil Dish (Includes 3g oil/katori)",
            sourceType = FoodSourceType.ICMR_NIN,
            category = FoodCategory.INDIAN_MEAL,
            isVegetarian = true,
            isVegan = true,
            defaultMeasure = HouseholdMeasure("1 katori / bowl (150 g cooked)", 150.0),
            householdMeasures = stdMeasures("1 katori / bowl (150 g cooked)", 150.0, "1 ladle (75 g)" to 75.0, "1 large bowl (250 g)" to 250.0),
            nutrientsPer100g = m(
                NK.CALORIES to 116.0, NK.PROTEIN to 7.2, NK.CARBS to 17.8, NK.TOTAL_FAT to 1.8,
                NK.SATURATED_FAT to 0.3, NK.UNSATURATED_FAT to 1.4, NK.DIETARY_FIBER to 4.1,
                NK.VITAMIN_A to 18.0, NK.VITAMIN_B1 to 0.14, NK.VITAMIN_B2 to 0.07, NK.VITAMIN_B3 to 0.7,
                NK.VITAMIN_B5 to 0.41, NK.VITAMIN_B6 to 0.15, NK.VITAMIN_B7 to 4.2, NK.VITAMIN_B9 to 62.0,
                NK.VITAMIN_C to 1.5, NK.VITAMIN_E to 0.25, NK.VITAMIN_K to 3.8,
                NK.IRON to 1.6, NK.ZINC to 0.9, NK.MAGNESIUM to 48.0, NK.CALCIUM to 27.0,
                NK.POTASSIUM to 265.0, NK.SELENIUM to 2.8, NK.PHOSPHORUS to 115.0, NK.COPPER to 0.28, NK.MANGANESE to 0.31,
                NK.OMEGA_3 to 0.04, NK.OMEGA_6 to 0.62, NK.ESSENTIAL_AMINO_ACIDS to 2.7, NK.SODIUM to 180.0, NK.ADDED_SUGARS to 0.0
            ),
            preparationState = "Cooked",
            weightBasisNote = "Cooked weight (45 g raw dry dal + 3 g oil ≈ 150 g cooked katori)",
            defaultPricePerKgInr = 65.0,
            isAndhraStaple = true
        ),
        FoodCatalogItem(
            foodId = "icmr_andhra_toor_dal_pappu",
            name = "Andhra Toor Dal / Kandipappu (Cooked with Greens)",
            subtitle = "ICMR-NIN • Andhra Staple Dal (Includes 3g groundnut oil/katori)",
            sourceType = FoodSourceType.ICMR_NIN,
            category = FoodCategory.INDIAN_MEAL,
            isVegetarian = true,
            isVegan = true,
            defaultMeasure = HouseholdMeasure("1 katori / bowl (160 g cooked)", 160.0),
            householdMeasures = stdMeasures("1 katori / bowl (160 g cooked)", 160.0, "1 large bowl (240 g)" to 240.0),
            nutrientsPer100g = m(
                NK.CALORIES to 128.0, NK.PROTEIN to 7.8, NK.CARBS to 18.4, NK.TOTAL_FAT to 2.4,
                NK.SATURATED_FAT to 0.4, NK.UNSATURATED_FAT to 1.8, NK.DIETARY_FIBER to 4.5,
                NK.VITAMIN_A to 145.0, NK.VITAMIN_B1 to 0.16, NK.VITAMIN_B2 to 0.08, NK.VITAMIN_B3 to 0.8,
                NK.VITAMIN_B6 to 0.17, NK.VITAMIN_B7 to 4.5, NK.VITAMIN_B9 to 74.0, NK.VITAMIN_C to 6.0,
                NK.IRON to 2.1, NK.ZINC to 1.0, NK.MAGNESIUM to 52.0, NK.CALCIUM to 44.0,
                NK.POTASSIUM to 290.0, NK.PHOSPHORUS to 124.0, NK.COPPER to 0.31, NK.MANGANESE to 0.38,
                NK.ESSENTIAL_AMINO_ACIDS to 3.0, NK.SODIUM to 195.0, NK.ADDED_SUGARS to 0.0
            ),
            preparationState = "Cooked",
            weightBasisNote = "Cooked weight (50 g raw toor dal + thotakura greens + 3 g oil ≈ 160 g cooked)",
            defaultPricePerKgInr = 70.0,
            isAndhraStaple = true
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
            householdMeasures = stdMeasures("1 medium roti (35 g)", 35.0, "2 medium rotis (70 g)" to 70.0, "3 medium rotis (105 g)" to 105.0, "1 large roti (50 g)" to 50.0),
            nutrientsPer100g = m(
                NK.CALORIES to 264.0, NK.PROTEIN to 9.1, NK.CARBS to 52.8, NK.TOTAL_FAT to 1.7,
                NK.SATURATED_FAT to 0.3, NK.UNSATURATED_FAT to 1.2, NK.DIETARY_FIBER to 7.8,
                NK.VITAMIN_B1 to 0.31, NK.VITAMIN_B2 to 0.11, NK.VITAMIN_B3 to 2.9, NK.VITAMIN_B5 to 0.58,
                NK.VITAMIN_B6 to 0.24, NK.VITAMIN_B7 to 4.8, NK.VITAMIN_B9 to 28.0, NK.VITAMIN_E to 0.55, NK.VITAMIN_K to 1.9,
                NK.IRON to 3.4, NK.ZINC to 2.1, NK.MAGNESIUM to 96.0, NK.CALCIUM to 32.0,
                NK.POTASSIUM to 240.0, NK.SELENIUM to 18.5, NK.PHOSPHORUS to 235.0, NK.COPPER to 0.34, NK.MANGANESE to 1.9,
                NK.OMEGA_3 to 0.05, NK.OMEGA_6 to 0.72, NK.ESSENTIAL_AMINO_ACIDS to 3.1, NK.SODIUM to 45.0, NK.ADDED_SUGARS to 0.0
            ),
            preparationState = "Cooked",
            weightBasisNote = "Cooked flatbread weight (25 g dry atta yields ~35 g cooked roti)",
            defaultPricePerKgInr = 60.0,
            isAndhraStaple = true
        ),
        FoodCatalogItem(
            foodId = "icmr_sona_masoori_rice_cooked",
            name = "Steamed Sona Masoori Rice (Cooked)",
            subtitle = "ICMR-NIN • Andhra Pradesh Everyday Rice Staple (Cooked Weight)",
            sourceType = FoodSourceType.ICMR_NIN,
            category = FoodCategory.COOKED_INGREDIENT,
            isVegetarian = true,
            isVegan = true,
            defaultMeasure = HouseholdMeasure("1 medium bowl (150 g cooked)", 150.0),
            householdMeasures = stdMeasures("1 medium bowl (150 g cooked)", 150.0, "1 plate serving (200 g cooked)" to 200.0, "1 small katori (100 g)" to 100.0),
            nutrientsPer100g = m(
                NK.CALORIES to 130.0, NK.PROTEIN to 2.7, NK.CARBS to 28.2, NK.TOTAL_FAT to 0.3,
                NK.SATURATED_FAT to 0.1, NK.UNSATURATED_FAT to 0.2, NK.DIETARY_FIBER to 0.6,
                NK.VITAMIN_B1 to 0.07, NK.VITAMIN_B2 to 0.02, NK.VITAMIN_B3 to 1.2, NK.VITAMIN_B5 to 0.32,
                NK.VITAMIN_B6 to 0.09, NK.VITAMIN_B9 to 8.0,
                NK.IRON to 0.4, NK.ZINC to 0.5, NK.MAGNESIUM to 14.0, NK.CALCIUM to 9.0,
                NK.POTASSIUM to 38.0, NK.SELENIUM to 7.5, NK.PHOSPHORUS to 43.0, NK.MANGANESE to 0.45,
                NK.ESSENTIAL_AMINO_ACIDS to 1.0, NK.SODIUM to 2.0, NK.ADDED_SUGARS to 0.0
            ),
            preparationState = "Cooked",
            weightBasisNote = "Cooked weight (100 g dry raw Sona Masoori rice ≈ 280 g cooked steamed rice)",
            defaultPricePerKgInr = 30.0,
            isAndhraStaple = true
        ),
        FoodCatalogItem(
            foodId = "icmr_sona_masoori_rice_raw",
            name = "Sona Masoori Rice (Raw / Uncooked Grain)",
            subtitle = "ICMR-NIN • Andhra Pradesh Raw Rice Grain (Dry Weight)",
            sourceType = FoodSourceType.ICMR_NIN,
            category = FoodCategory.RAW_INGREDIENT,
            isVegetarian = true,
            isVegan = true,
            defaultMeasure = HouseholdMeasure("1/2 cup raw (75 g dry)", 75.0),
            householdMeasures = stdMeasures("1/2 cup raw (75 g dry)", 75.0, "1 cup raw (150 g dry)" to 150.0),
            nutrientsPer100g = m(
                NK.CALORIES to 356.0, NK.PROTEIN to 7.5, NK.CARBS to 78.2, NK.TOTAL_FAT to 0.6,
                NK.SATURATED_FAT to 0.2, NK.UNSATURATED_FAT to 0.4, NK.DIETARY_FIBER to 1.4,
                NK.VITAMIN_B1 to 0.21, NK.VITAMIN_B3 to 3.4, NK.VITAMIN_B6 to 0.24, NK.VITAMIN_B9 to 20.0,
                NK.IRON to 1.1, NK.ZINC to 1.3, NK.MAGNESIUM to 38.0, NK.CALCIUM to 18.0,
                NK.POTASSIUM to 105.0, NK.PHOSPHORUS to 120.0,
                NK.ESSENTIAL_AMINO_ACIDS to 2.8, NK.SODIUM to 4.0, NK.ADDED_SUGARS to 0.0
            ),
            preparationState = "Raw",
            weightBasisNote = "Raw dry weight before cooking (75 g raw rice yields ~210 g cooked)",
            defaultPricePerKgInr = 58.0,
            isAndhraStaple = true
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
            ),
            preparationState = "Cooked",
            weightBasisNote = "Cooked steamed weight (55 g raw brown rice ≈ 150 g cooked)",
            defaultPricePerKgInr = 40.0,
            isAndhraStaple = true
        ),
        FoodCatalogItem(
            foodId = "icmr_soya_chunks_raw",
            name = "Soya Chunks / Meal Maker (Dry Raw Weight)",
            subtitle = "ICMR-NIN • #1 Ultra-Affordable High-Protein Indian Staple (52g Protein/100g)",
            sourceType = FoodSourceType.ICMR_NIN,
            category = FoodCategory.RAW_INGREDIENT,
            isVegetarian = true,
            isVegan = true,
            defaultMeasure = HouseholdMeasure("1 cup dry chunks (50 g raw)", 50.0),
            householdMeasures = stdMeasures("1 cup dry chunks (50 g raw)", 50.0, "30 g dry portion" to 30.0, "60 g high-protein portion" to 60.0),
            nutrientsPer100g = m(
                NK.CALORIES to 345.0, NK.PROTEIN to 52.0, NK.CARBS to 33.0, NK.TOTAL_FAT to 0.5,
                NK.SATURATED_FAT to 0.1, NK.UNSATURATED_FAT to 0.3, NK.DIETARY_FIBER to 13.0,
                NK.VITAMIN_B1 to 0.55, NK.VITAMIN_B2 to 0.26, NK.VITAMIN_B3 to 2.4, NK.VITAMIN_B6 to 0.42,
                NK.VITAMIN_B7 to 18.0, NK.VITAMIN_B9 to 205.0,
                NK.IRON to 11.5, NK.ZINC to 4.2, NK.MAGNESIUM to 245.0, NK.CALCIUM to 350.0,
                NK.POTASSIUM to 1480.0, NK.SELENIUM to 14.0, NK.PHOSPHORUS to 580.0, NK.COPPER to 1.2, NK.MANGANESE to 2.4,
                NK.ESSENTIAL_AMINO_ACIDS to 21.8, NK.SODIUM to 15.0, NK.ADDED_SUGARS to 0.0
            ),
            preparationState = "Raw",
            weightBasisNote = "Measured dry before boiling (50 g dry soya chunks = 26 g protein; expands to ~150 g when boiled)",
            defaultPricePerKgInr = 130.0,
            isAndhraStaple = true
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
            ),
            preparationState = "Raw",
            weightBasisNote = "Raw block weight before sautéing or curry addition",
            defaultPricePerKgInr = 360.0,
            isAndhraStaple = true
        ),
        FoodCatalogItem(
            foodId = "icmr_tofu_firm_raw",
            name = "Firm Soy Tofu (Soya Paneer, Raw)",
            subtitle = "ICMR-NIN / USDA • Lean Lower-Fat Alternative to Paneer",
            sourceType = FoodSourceType.ICMR_NIN,
            category = FoodCategory.RAW_INGREDIENT,
            isVegetarian = true,
            isVegan = true,
            defaultMeasure = HouseholdMeasure("100 g firm block", 100.0),
            householdMeasures = stdMeasures("100 g firm block", 100.0, "150 g high-protein block" to 150.0, "50 g cubes" to 50.0),
            nutrientsPer100g = m(
                NK.CALORIES to 144.0, NK.PROTEIN to 15.8, NK.CARBS to 2.8, NK.TOTAL_FAT to 8.2,
                NK.SATURATED_FAT to 1.2, NK.UNSATURATED_FAT to 6.6, NK.DIETARY_FIBER to 1.9,
                NK.VITAMIN_B1 to 0.14, NK.VITAMIN_B2 to 0.09, NK.VITAMIN_B6 to 0.08, NK.VITAMIN_B9 to 29.0,
                NK.IRON to 2.66, NK.ZINC to 1.5, NK.MAGNESIUM to 58.0, NK.CALCIUM to 350.0,
                NK.POTASSIUM to 215.0, NK.SELENIUM to 15.4, NK.PHOSPHORUS to 180.0, NK.COPPER to 0.35, NK.MANGANESE to 1.1,
                NK.OMEGA_3 to 0.54, NK.OMEGA_6 to 4.1, NK.ESSENTIAL_AMINO_ACIDS to 6.9, NK.SODIUM to 14.0, NK.ADDED_SUGARS to 0.0
            ),
            preparationState = "Raw",
            weightBasisNote = "Drained raw block weight (144 kcal & 15.8g protein per 100g)",
            defaultPricePerKgInr = 200.0,
            isAndhraStaple = true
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
            ),
            preparationState = "Cooked",
            weightBasisNote = "Cooked curry weight including spinach gravy, paneer cubes & 5 g cooking oil",
            defaultPricePerKgInr = 210.0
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
            ),
            preparationState = "Cooked",
            weightBasisNote = "Steamed oil-free fermented batter weight",
            defaultPricePerKgInr = 75.0,
            isAndhraStaple = true
        ),
        FoodCatalogItem(
            foodId = "icmr_vegetable_poha_cooked",
            name = "Vegetable Poha / Atukulu Upma (with Peanuts)",
            subtitle = "ICMR-NIN • Affordable Indian & Andhra Flattened Rice Breakfast",
            sourceType = FoodSourceType.ICMR_NIN,
            category = FoodCategory.INDIAN_MEAL,
            isVegetarian = true,
            isVegan = true,
            defaultMeasure = HouseholdMeasure("1 medium plate / bowl (160 g cooked)", 160.0),
            householdMeasures = stdMeasures("1 medium plate / bowl (160 g cooked)", 160.0, "1 small katori (100 g)" to 100.0, "1 large plate (220 g)" to 220.0),
            nutrientsPer100g = m(
                NK.CALORIES to 158.0, NK.PROTEIN to 3.9, NK.CARBS to 26.8, NK.TOTAL_FAT to 3.8,
                NK.SATURATED_FAT to 0.6, NK.UNSATURATED_FAT to 2.9, NK.DIETARY_FIBER to 2.4,
                NK.VITAMIN_B1 to 0.14, NK.VITAMIN_B3 to 1.4, NK.VITAMIN_B6 to 0.12, NK.VITAMIN_B9 to 22.0,
                NK.VITAMIN_C to 6.5, NK.IRON to 3.2, NK.ZINC to 0.7, NK.MAGNESIUM to 34.0,
                NK.CALCIUM to 18.0, NK.POTASSIUM to 145.0, NK.PHOSPHORUS to 78.0,
                NK.ESSENTIAL_AMINO_ACIDS to 1.4, NK.SODIUM to 185.0, NK.ADDED_SUGARS to 0.0
            ),
            preparationState = "Cooked",
            weightBasisNote = "Cooked weight (60 g raw poha + onions + 10 g peanuts + 3 g oil ≈ 160 g cooked)",
            defaultPricePerKgInr = 65.0,
            isAndhraStaple = true
        ),
        FoodCatalogItem(
            foodId = "icmr_kabuli_chana_cooked",
            name = "Boiled Chickpeas / Senagalu Sundal",
            subtitle = "ICMR-NIN • High-Fiber & Plant Protein Andhra Legume Staple",
            sourceType = FoodSourceType.ICMR_NIN,
            category = FoodCategory.COOKED_INGREDIENT,
            isVegetarian = true,
            isVegan = true,
            defaultMeasure = HouseholdMeasure("1 katori boiled (150 g cooked)", 150.0),
            householdMeasures = stdMeasures("1 katori boiled (150 g cooked)", 150.0, "100 g bowl" to 100.0, "200 g large bowl" to 200.0),
            nutrientsPer100g = m(
                NK.CALORIES to 164.0, NK.PROTEIN to 8.9, NK.CARBS to 27.4, NK.TOTAL_FAT to 2.6,
                NK.SATURATED_FAT to 0.27, NK.UNSATURATED_FAT to 1.9, NK.DIETARY_FIBER to 7.6,
                NK.VITAMIN_B1 to 0.12, NK.VITAMIN_B2 to 0.06, NK.VITAMIN_B3 to 0.53, NK.VITAMIN_B6 to 0.14,
                NK.VITAMIN_B7 to 6.0, NK.VITAMIN_B9 to 172.0, NK.VITAMIN_C to 1.3, NK.VITAMIN_K to 4.0,
                NK.IRON to 2.89, NK.ZINC to 1.53, NK.MAGNESIUM to 48.0, NK.CALCIUM to 49.0,
                NK.POTASSIUM to 291.0, NK.SELENIUM to 3.7, NK.PHOSPHORUS to 168.0, NK.COPPER to 0.35, NK.MANGANESE to 1.03,
                NK.ESSENTIAL_AMINO_ACIDS to 3.5, NK.SODIUM to 24.0, NK.ADDED_SUGARS to 0.0
            ),
            preparationState = "Cooked",
            weightBasisNote = "Boiled drained weight (65 g dry raw chickpeas ≈ 150 g boiled)",
            defaultPricePerKgInr = 65.0,
            isAndhraStaple = true
        ),
        FoodCatalogItem(
            foodId = "icmr_rajma_masala",
            name = "Rajma Masala (Red Kidney Bean Curry)",
            subtitle = "ICMR-NIN • High Fiber & Iron Indian Meal (Includes 3g oil/katori)",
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
            ),
            preparationState = "Cooked",
            weightBasisNote = "Cooked curry weight (55 g dry rajma + onion-tomato masala + 3 g oil ≈ 170 g cooked)",
            defaultPricePerKgInr = 75.0
        ),
        FoodCatalogItem(
            foodId = "icmr_ragi_porridge",
            name = "Ragi Malt / Finger Millet Porridge (Ambali)",
            subtitle = "ICMR-NIN • Calcium & Iron Rich Andhra Millet Meal",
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
            ),
            preparationState = "Cooked",
            weightBasisNote = "Cooked porridge weight",
            defaultPricePerKgInr = 55.0,
            isAndhraStaple = true
        ),
        FoodCatalogItem(
            foodId = "icmr_curd_dahi",
            name = "Fresh Homemade Dahi / Perugu (Plain Curd)",
            subtitle = "ICMR-NIN • Probiotic Andhra Dairy Staple",
            sourceType = FoodSourceType.ICMR_NIN,
            category = FoodCategory.RAW_INGREDIENT,
            isVegetarian = true,
            defaultMeasure = HouseholdMeasure("1 katori / cup (150 g)", 150.0),
            householdMeasures = stdMeasures("1 katori / cup (150 g)", 150.0, "1 tablespoon (15 g)" to 15.0, "1 large bowl (200 g)" to 200.0),
            nutrientsPer100g = m(
                NK.CALORIES to 61.0, NK.PROTEIN to 3.5, NK.CARBS to 4.7, NK.TOTAL_FAT to 3.3,
                NK.SATURATED_FAT to 2.1, NK.UNSATURATED_FAT to 1.0, NK.DIETARY_FIBER to 0.0,
                NK.VITAMIN_A to 27.0, NK.VITAMIN_B2 to 0.16, NK.VITAMIN_B5 to 0.39, NK.VITAMIN_B7 to 2.8,
                NK.VITAMIN_B12 to 0.37, NK.VITAMIN_D to 6.0,
                NK.IRON to 0.1, NK.ZINC to 0.59, NK.MAGNESIUM to 12.0, NK.CALCIUM to 121.0,
                NK.POTASSIUM to 155.0, NK.SELENIUM to 2.2, NK.IODINE to 34.0, NK.PHOSPHORUS to 95.0,
                NK.ESSENTIAL_AMINO_ACIDS to 1.6, NK.SODIUM to 46.0, NK.ADDED_SUGARS to 0.0
            ),
            preparationState = "Raw",
            weightBasisNote = "Ready-to-eat fermented curd weight",
            defaultPricePerKgInr = 75.0,
            isAndhraStaple = true
        ),
        FoodCatalogItem(
            foodId = "icmr_toned_milk_boiled",
            name = "Toned Milk (3% Fat, Boiled)",
            subtitle = "ICMR-NIN • Economical Indian Dairy Protein & Calcium",
            sourceType = FoodSourceType.ICMR_NIN,
            category = FoodCategory.COOKED_INGREDIENT,
            isVegetarian = true,
            defaultMeasure = HouseholdMeasure("1 glass (250 ml)", 250.0),
            householdMeasures = stdMeasures("1 glass (250 ml)", 250.0, "1 cup (150 ml)" to 150.0),
            nutrientsPer100g = m(
                NK.CALORIES to 58.0, NK.PROTEIN to 3.3, NK.CARBS to 4.8, NK.TOTAL_FAT to 3.0,
                NK.SATURATED_FAT to 1.9, NK.UNSATURATED_FAT to 0.9, NK.DIETARY_FIBER to 0.0,
                NK.VITAMIN_A to 32.0, NK.VITAMIN_B2 to 0.18, NK.VITAMIN_B12 to 0.42, NK.VITAMIN_D to 12.0,
                NK.IRON to 0.1, NK.ZINC to 0.42, NK.MAGNESIUM to 11.0, NK.CALCIUM to 125.0,
                NK.POTASSIUM to 148.0, NK.IODINE to 28.0, NK.PHOSPHORUS to 92.0,
                NK.ESSENTIAL_AMINO_ACIDS to 1.5, NK.SODIUM to 44.0, NK.ADDED_SUGARS to 0.0
            ),
            preparationState = "Cooked",
            weightBasisNote = "Liquid volume (100 ml ≈ 103 g)",
            defaultPricePerKgInr = 60.0,
            priceUnitLabel = "litre",
            isAndhraStaple = true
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
            ),
            preparationState = "Raw",
            weightBasisNote = "Fresh raw edible fruit weight",
            defaultPricePerKgInr = 80.0,
            isAndhraStaple = true
        ),
        FoodCatalogItem(
            foodId = "icmr_banana_robusta_ripe",
            name = "Ripe Banana / Aratipandu",
            subtitle = "ICMR-NIN • Affordable Andhra Pre/Post-Workout Fruit",
            sourceType = FoodSourceType.ICMR_NIN,
            category = FoodCategory.RAW_INGREDIENT,
            isVegetarian = true,
            isVegan = true,
            defaultMeasure = HouseholdMeasure("1 medium peeled banana (110 g)", 110.0),
            householdMeasures = stdMeasures("1 medium peeled banana (110 g)", 110.0, "2 bananas (220 g)" to 220.0),
            nutrientsPer100g = m(
                NK.CALORIES to 89.0, NK.PROTEIN to 1.1, NK.CARBS to 22.8, NK.TOTAL_FAT to 0.3,
                NK.SATURATED_FAT to 0.1, NK.UNSATURATED_FAT to 0.1, NK.DIETARY_FIBER to 2.6,
                NK.VITAMIN_A to 3.0, NK.VITAMIN_B1 to 0.03, NK.VITAMIN_B2 to 0.07, NK.VITAMIN_B3 to 0.66,
                NK.VITAMIN_B6 to 0.37, NK.VITAMIN_B9 to 20.0, NK.VITAMIN_C to 8.7,
                NK.IRON to 0.26, NK.ZINC to 0.15, NK.MAGNESIUM to 27.0, NK.CALCIUM to 5.0,
                NK.POTASSIUM to 358.0, NK.PHOSPHORUS to 22.0, NK.MANGANESE to 0.27,
                NK.ESSENTIAL_AMINO_ACIDS to 0.4, NK.SODIUM to 1.0, NK.ADDED_SUGARS to 0.0
            ),
            preparationState = "Raw",
            weightBasisNote = "Peeled raw edible banana weight",
            defaultPricePerKgInr = 50.0,
            isAndhraStaple = true
        ),
        FoodCatalogItem(
            foodId = "icmr_roasted_peanuts_palli",
            name = "Roasted Peanuts / Verusenaga Palli",
            subtitle = "ICMR-NIN • Economical Healthy Fats, Protein, Biotin & Niacin",
            sourceType = FoodSourceType.ICMR_NIN,
            category = FoodCategory.RAW_INGREDIENT,
            isVegetarian = true,
            isVegan = true,
            defaultMeasure = HouseholdMeasure("1 small handful (30 g)", 30.0),
            householdMeasures = stdMeasures("1 small handful (30 g)", 30.0, "2 tablespoons (20 g)" to 20.0, "50 g portion" to 50.0),
            nutrientsPer100g = m(
                NK.CALORIES to 567.0, NK.PROTEIN to 25.8, NK.CARBS to 16.1, NK.TOTAL_FAT to 49.2,
                NK.SATURATED_FAT to 6.8, NK.UNSATURATED_FAT to 40.0, NK.DIETARY_FIBER to 8.5,
                NK.VITAMIN_B1 to 0.64, NK.VITAMIN_B2 to 0.14, NK.VITAMIN_B3 to 12.1, NK.VITAMIN_B5 to 1.77,
                NK.VITAMIN_B6 to 0.35, NK.VITAMIN_B7 to 17.5, NK.VITAMIN_B9 to 240.0, NK.VITAMIN_E to 8.33,
                NK.IRON to 4.58, NK.ZINC to 3.27, NK.MAGNESIUM to 168.0, NK.CALCIUM to 92.0,
                NK.POTASSIUM to 705.0, NK.SELENIUM to 7.2, NK.PHOSPHORUS to 376.0, NK.COPPER to 1.14, NK.MANGANESE to 1.93,
                NK.OMEGA_6 to 15.6, NK.ESSENTIAL_AMINO_ACIDS to 9.2, NK.SODIUM to 18.0, NK.ADDED_SUGARS to 0.0
            ),
            preparationState = "Raw",
            weightBasisNote = "Dry-roasted shelled peanut kernel weight",
            defaultPricePerKgInr = 140.0,
            isAndhraStaple = true
        ),
        FoodCatalogItem(
            foodId = "icmr_andhra_mixed_veg_poriyal",
            name = "Seasonal Andhra Vegetable Vepudu (Beans, Carrot, Cabbage)",
            subtitle = "ICMR-NIN • Cooked Seasonal Vegetables (Includes 3g cooking oil/katori)",
            sourceType = FoodSourceType.ICMR_NIN,
            category = FoodCategory.INDIAN_MEAL,
            isVegetarian = true,
            isVegan = true,
            defaultMeasure = HouseholdMeasure("1 katori / bowl (150 g cooked)", 150.0),
            householdMeasures = stdMeasures("1 katori / bowl (150 g cooked)", 150.0, "1 large bowl (220 g)" to 220.0),
            nutrientsPer100g = m(
                NK.CALORIES to 78.0, NK.PROTEIN to 2.4, NK.CARBS to 9.2, NK.TOTAL_FAT to 3.4,
                NK.SATURATED_FAT to 0.5, NK.UNSATURATED_FAT to 2.6, NK.DIETARY_FIBER to 3.6,
                NK.VITAMIN_A to 285.0, NK.VITAMIN_B1 to 0.07, NK.VITAMIN_B2 to 0.06, NK.VITAMIN_B6 to 0.14,
                NK.VITAMIN_B9 to 46.0, NK.VITAMIN_C to 24.0, NK.VITAMIN_E to 0.85, NK.VITAMIN_K to 64.0,
                NK.IRON to 1.4, NK.ZINC to 0.45, NK.MAGNESIUM to 26.0, NK.CALCIUM to 48.0,
                NK.POTASSIUM to 245.0, NK.PHOSPHORUS to 46.0, NK.MANGANESE to 0.32,
                NK.ESSENTIAL_AMINO_ACIDS to 0.8, NK.SODIUM to 160.0, NK.ADDED_SUGARS to 0.0
            ),
            preparationState = "Cooked",
            weightBasisNote = "Cooked weight including 3 g mustard/groundnut tempering oil per 150 g serving",
            defaultPricePerKgInr = 60.0,
            isAndhraStaple = true
        ),
        FoodCatalogItem(
            foodId = "icmr_groundnut_cooking_oil",
            name = "Groundnut / Sunflower Cooking Oil",
            subtitle = "ICMR-NIN • Explicit Cooking Oil Tracker (1 tsp = 5 g = 44 kcal)",
            sourceType = FoodSourceType.ICMR_NIN,
            category = FoodCategory.RAW_INGREDIENT,
            isVegetarian = true,
            isVegan = true,
            defaultMeasure = HouseholdMeasure("1 teaspoon (5 g)", 5.0),
            householdMeasures = stdMeasures("1 teaspoon (5 g)", 5.0, "2 teaspoons (10 g)" to 10.0, "1 tablespoon (14 g)" to 14.0),
            nutrientsPer100g = m(
                NK.CALORIES to 884.0, NK.PROTEIN to 0.0, NK.CARBS to 0.0, NK.TOTAL_FAT to 100.0,
                NK.SATURATED_FAT to 16.9, NK.UNSATURATED_FAT to 78.2, NK.DIETARY_FIBER to 0.0,
                NK.VITAMIN_E to 15.7, NK.VITAMIN_K to 0.7,
                NK.OMEGA_6 to 32.0, NK.SODIUM to 0.0, NK.ADDED_SUGARS to 0.0
            ),
            preparationState = "Raw",
            weightBasisNote = "Pure cooking oil weight (always account for 5–10 g oil used in home cooking)",
            defaultPricePerKgInr = 160.0,
            priceUnitLabel = "litre",
            isAndhraStaple = true
        ),

        // =========================================================================
        // 2. EGGS, CHICKEN, FISH & INTERNATIONAL/USDA FOODS
        // =========================================================================
        FoodCatalogItem(
            foodId = "usda_whole_egg_boiled",
            name = "Whole Egg (Hard-Boiled)",
            subtitle = "USDA FDC #173424 • Biotin, B12, Selenium & Complete Protein",
            sourceType = FoodSourceType.USDA_FDC,
            category = FoodCategory.COOKED_INGREDIENT,
            isVegetarian = false,
            isEgg = true,
            defaultMeasure = HouseholdMeasure("2 large eggs (100 g)", 100.0),
            householdMeasures = stdMeasures("2 large eggs (100 g)", 100.0, "1 large egg (50 g)" to 50.0, "3 large eggs (150 g)" to 150.0, "4 large eggs (200 g)" to 200.0),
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
            ),
            preparationState = "Cooked",
            weightBasisNote = "Peeled boiled egg edible weight (1 large egg ≈ 50 g = ₹6 est.)",
            defaultPricePerKgInr = 120.0,
            isAndhraStaple = true
        ),
        FoodCatalogItem(
            foodId = "icmr_egg_whites_boiled",
            name = "Boiled Egg Whites (Albumen Only)",
            subtitle = "USDA / ICMR-NIN • Pure Lean Protein for Six-Pack Calorie Deficit",
            sourceType = FoodSourceType.USDA_FDC,
            category = FoodCategory.COOKED_INGREDIENT,
            isVegetarian = false,
            isEgg = true,
            defaultMeasure = HouseholdMeasure("4 egg whites (132 g)", 132.0),
            householdMeasures = stdMeasures("4 egg whites (132 g)", 132.0, "3 egg whites (100 g)" to 100.0, "5 egg whites (165 g)" to 165.0),
            nutrientsPer100g = m(
                NK.CALORIES to 52.0, NK.PROTEIN to 10.9, NK.CARBS to 0.7, NK.TOTAL_FAT to 0.2,
                NK.SATURATED_FAT to 0.0, NK.UNSATURATED_FAT to 0.0, NK.DIETARY_FIBER to 0.0,
                NK.VITAMIN_B2 to 0.44, NK.VITAMIN_B3 to 0.1, NK.VITAMIN_B5 to 0.19, NK.VITAMIN_B7 to 7.0,
                NK.VITAMIN_B9 to 4.0, NK.VITAMIN_B12 to 0.09,
                NK.IRON to 0.08, NK.ZINC to 0.03, NK.MAGNESIUM to 11.0, NK.CALCIUM to 7.0,
                NK.POTASSIUM to 163.0, NK.SELENIUM to 20.0, NK.PHOSPHORUS to 15.0,
                NK.ESSENTIAL_AMINO_ACIDS to 5.2, NK.SODIUM to 166.0, NK.ADDED_SUGARS to 0.0
            ),
            preparationState = "Cooked",
            weightBasisNote = "Cooked egg white weight (1 large egg white ≈ 33 g = 3.6 g pure protein)",
            defaultPricePerKgInr = 135.0,
            isAndhraStaple = true
        ),
        FoodCatalogItem(
            foodId = "usda_chicken_breast_grilled",
            name = "Grilled / Pan-Roasted Skinless Chicken Breast (Cooked)",
            subtitle = "USDA FDC #171477 • Lean High-Protein Cooked Ingredient",
            sourceType = FoodSourceType.USDA_FDC,
            category = FoodCategory.COOKED_INGREDIENT,
            isVegetarian = false,
            defaultMeasure = HouseholdMeasure("1 medium cooked breast (150 g)", 150.0),
            householdMeasures = stdMeasures("1 medium cooked breast (150 g)", 150.0, "100 g cooked portion" to 100.0, "200 g cooked portion" to 200.0),
            nutrientsPer100g = m(
                NK.CALORIES to 165.0, NK.PROTEIN to 31.0, NK.CARBS to 0.0, NK.TOTAL_FAT to 3.6,
                NK.SATURATED_FAT to 1.0, NK.UNSATURATED_FAT to 2.2, NK.DIETARY_FIBER to 0.0,
                NK.VITAMIN_A to 6.0, NK.VITAMIN_B1 to 0.07, NK.VITAMIN_B2 to 0.11, NK.VITAMIN_B3 to 13.7,
                NK.VITAMIN_B5 to 0.96, NK.VITAMIN_B6 to 0.6, NK.VITAMIN_B7 to 2.1, NK.VITAMIN_B9 to 4.0,
                NK.VITAMIN_B12 to 0.34, NK.VITAMIN_C to 0.0, NK.VITAMIN_D to 5.0, NK.VITAMIN_E to 0.27, NK.VITAMIN_K to 0.3,
                NK.IRON to 1.04, NK.ZINC to 1.0, NK.MAGNESIUM to 29.0, NK.CALCIUM to 15.0,
                NK.POTASSIUM to 256.0, NK.SELENIUM to 27.6, NK.PHOSPHORUS to 228.0, NK.COPPER to 0.05, NK.MANGANESE to 0.02,
                NK.OMEGA_3 to 0.04, NK.OMEGA_6 to 0.69, NK.ESSENTIAL_AMINO_ACIDS to 14.2, NK.SODIUM to 74.0, NK.ADDED_SUGARS to 0.0
            ),
            preparationState = "Cooked",
            weightBasisNote = "Cooked weight (200 g raw chicken breast yields ~150 g cooked = 46.5 g protein)",
            defaultPricePerKgInr = 280.0,
            isAndhraStaple = true
        ),
        FoodCatalogItem(
            foodId = "icmr_chicken_breast_raw",
            name = "Raw Skinless Chicken Breast (Uncooked Weight)",
            subtitle = "ICMR-NIN / USDA • Raw Weight Basis for Meal Prep",
            sourceType = FoodSourceType.ICMR_NIN,
            category = FoodCategory.RAW_INGREDIENT,
            isVegetarian = false,
            defaultMeasure = HouseholdMeasure("200 g raw breast (yields ~150 g cooked)", 200.0),
            householdMeasures = stdMeasures("200 g raw breast (yields ~150 g cooked)", 200.0, "150 g raw breast" to 150.0, "100 g raw" to 100.0),
            nutrientsPer100g = m(
                NK.CALORIES to 114.0, NK.PROTEIN to 22.5, NK.CARBS to 0.0, NK.TOTAL_FAT to 1.9,
                NK.SATURATED_FAT to 0.5, NK.UNSATURATED_FAT to 1.2, NK.DIETARY_FIBER to 0.0,
                NK.VITAMIN_B3 to 10.4, NK.VITAMIN_B5 to 0.82, NK.VITAMIN_B6 to 0.52, NK.VITAMIN_B12 to 0.28,
                NK.IRON to 0.78, NK.ZINC to 0.74, NK.MAGNESIUM to 24.0, NK.CALCIUM to 11.0,
                NK.POTASSIUM to 210.0, NK.SELENIUM to 21.0, NK.PHOSPHORUS to 190.0,
                NK.ESSENTIAL_AMINO_ACIDS to 10.4, NK.SODIUM to 56.0, NK.ADDED_SUGARS to 0.0
            ),
            preparationState = "Raw",
            weightBasisNote = "Raw uncooked weight before moisture loss during cooking (22.5 g protein/100g raw)",
            defaultPricePerKgInr = 240.0,
            isAndhraStaple = true
        ),
        FoodCatalogItem(
            foodId = "icmr_andhra_rohu_fish_curry",
            name = "Andhra Rohu Fish Curry (Chepala Pulusu)",
            subtitle = "ICMR-NIN • High-Protein Andhra Freshwater Fish (Includes 4g oil/serving)",
            sourceType = FoodSourceType.ICMR_NIN,
            category = FoodCategory.INDIAN_MEAL,
            isVegetarian = false,
            defaultMeasure = HouseholdMeasure("1 medium serving (150 g cooked)", 150.0),
            householdMeasures = stdMeasures("1 medium serving (150 g cooked)", 150.0, "100 g piece" to 100.0),
            nutrientsPer100g = m(
                NK.CALORIES to 138.0, NK.PROTEIN to 16.4, NK.CARBS to 3.8, NK.TOTAL_FAT to 6.1,
                NK.SATURATED_FAT to 1.2, NK.UNSATURATED_FAT to 4.4, NK.DIETARY_FIBER to 0.8,
                NK.VITAMIN_A to 45.0, NK.VITAMIN_B3 to 3.2, NK.VITAMIN_B6 to 0.28, NK.VITAMIN_B12 to 2.1,
                NK.VITAMIN_C to 6.0, NK.VITAMIN_D to 180.0,
                NK.IRON to 1.1, NK.ZINC to 0.9, NK.MAGNESIUM to 28.0, NK.CALCIUM to 65.0,
                NK.POTASSIUM to 275.0, NK.SELENIUM to 26.0, NK.IODINE to 35.0, NK.PHOSPHORUS to 205.0,
                NK.OMEGA_3 to 0.65, NK.OMEGA_6 to 1.2, NK.ESSENTIAL_AMINO_ACIDS to 7.6, NK.SODIUM to 220.0, NK.ADDED_SUGARS to 0.0
            ),
            preparationState = "Cooked",
            weightBasisNote = "Cooked fish piece + tamarind gravy including 4 g cooking oil per 150 g serving",
            defaultPricePerKgInr = 220.0,
            isAndhraStaple = true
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
            ),
            preparationState = "Cooked",
            weightBasisNote = "Baked fillet cooked weight",
            defaultPricePerKgInr = 950.0
        ),
        FoodCatalogItem(
            foodId = "usda_rolled_oats_raw",
            name = "Rolled Oats (Whole Grain, Dry Raw)",
            subtitle = "USDA FDC #173904 • Zinc, Biotin, Iron & Beta-Glucan Fiber",
            sourceType = FoodSourceType.USDA_FDC,
            category = FoodCategory.RAW_INGREDIENT,
            isVegetarian = true,
            isVegan = true,
            defaultMeasure = HouseholdMeasure("1/2 cup dry (45 g)", 45.0),
            householdMeasures = stdMeasures("1/2 cup dry (45 g)", 45.0, "1 cup dry (90 g)" to 90.0, "60 g dry bowl" to 60.0),
            nutrientsPer100g = m(
                NK.CALORIES to 379.0, NK.PROTEIN to 13.2, NK.CARBS to 67.7, NK.TOTAL_FAT to 6.5,
                NK.SATURATED_FAT to 1.1, NK.UNSATURATED_FAT to 4.9, NK.DIETARY_FIBER to 10.1,
                NK.VITAMIN_B1 to 0.46, NK.VITAMIN_B2 to 0.16, NK.VITAMIN_B3 to 1.1, NK.VITAMIN_B5 to 1.1,
                NK.VITAMIN_B6 to 0.1, NK.VITAMIN_B7 to 16.0, NK.VITAMIN_B9 to 32.0, NK.VITAMIN_E to 0.42, NK.VITAMIN_K to 2.0,
                NK.IRON to 4.25, NK.ZINC to 3.64, NK.MAGNESIUM to 138.0, NK.CALCIUM to 52.0,
                NK.POTASSIUM to 362.0, NK.SELENIUM to 28.9, NK.PHOSPHORUS to 410.0, NK.COPPER to 0.39, NK.MANGANESE to 3.63,
                NK.OMEGA_3 to 0.11, NK.OMEGA_6 to 2.42, NK.ESSENTIAL_AMINO_ACIDS to 4.9, NK.SODIUM to 6.0, NK.ADDED_SUGARS to 0.0
            ),
            preparationState = "Raw",
            weightBasisNote = "Dry raw oats weight before cooking in water or milk",
            defaultPricePerKgInr = 160.0,
            isAndhraStaple = true
        ),
        FoodCatalogItem(
            foodId = "usda_almonds_raw",
            name = "Raw Almonds / Badam",
            subtitle = "USDA FDC #170567 • Vitamin E, Biotin & Magnesium",
            sourceType = FoodSourceType.USDA_FDC,
            category = FoodCategory.RAW_INGREDIENT,
            isVegetarian = true,
            isVegan = true,
            defaultMeasure = HouseholdMeasure("20 almonds (24 g)", 24.0),
            householdMeasures = stdMeasures("20 almonds (24 g)", 24.0, "10 almonds (12 g)" to 12.0),
            nutrientsPer100g = m(
                NK.CALORIES to 579.0, NK.PROTEIN to 21.2, NK.CARBS to 21.6, NK.TOTAL_FAT to 49.9,
                NK.SATURATED_FAT to 3.8, NK.UNSATURATED_FAT to 43.9, NK.DIETARY_FIBER to 12.5,
                NK.VITAMIN_B2 to 1.14, NK.VITAMIN_B3 to 3.62, NK.VITAMIN_B7 to 44.0, NK.VITAMIN_B9 to 44.0,
                NK.VITAMIN_E to 25.6,
                NK.IRON to 3.71, NK.ZINC to 3.12, NK.MAGNESIUM to 270.0, NK.CALCIUM to 269.0,
                NK.POTASSIUM to 733.0, NK.PHOSPHORUS to 481.0, NK.COPPER to 1.03, NK.MANGANESE to 2.18,
                NK.ESSENTIAL_AMINO_ACIDS to 7.1, NK.SODIUM to 1.0, NK.ADDED_SUGARS to 0.0
            ),
            preparationState = "Raw",
            weightBasisNote = "Raw whole almond kernel weight (economical swap: Roasted Peanuts)",
            defaultPricePerKgInr = 750.0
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
            ),
            preparationState = "Raw",
            weightBasisNote = "Shelled dry seed weight",
            defaultPricePerKgInr = 480.0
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
            ),
            preparationState = "Raw",
            weightBasisNote = "Raw shelled walnut halves weight",
            defaultPricePerKgInr = 850.0
        ),
        FoodCatalogItem(
            foodId = "usda_spinach_cooked",
            name = "Spinach / Palak / Thotakura (Boiled, Drained)",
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
            ),
            preparationState = "Cooked",
            weightBasisNote = "Boiled drained leafy greens weight",
            defaultPricePerKgInr = 50.0,
            isAndhraStaple = true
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
            ),
            preparationState = "Raw",
            weightBasisNote = "Strained yogurt ready-to-eat weight",
            defaultPricePerKgInr = 260.0
        ),

        // =========================================================================
        // 3. PACKAGED FOODS (OPEN FOOD FACTS) — Missing micronutrients omitted!
        // =========================================================================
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
            nutrientsPer100g = m(
                NK.CALORIES to 588.0, NK.PROTEIN to 25.1, NK.CARBS to 20.0, NK.TOTAL_FAT to 50.4,
                NK.SATURATED_FAT to 10.3, NK.UNSATURATED_FAT to 37.8, NK.DIETARY_FIBER to 8.0,
                NK.VITAMIN_B3 to 13.4, NK.VITAMIN_E to 9.1,
                NK.IRON to 1.9, NK.ZINC to 2.5, NK.MAGNESIUM to 168.0, NK.POTASSIUM to 649.0,
                NK.SODIUM to 18.0, NK.ADDED_SUGARS to 0.0
            ),
            dataConfidenceNote = "Packaged nutrition facts panel — unlisted trace vitamins/minerals shown as Unavailable",
            preparationState = "Raw",
            weightBasisNote = "Packaged spread weight",
            defaultPricePerKgInr = 320.0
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
            dataConfidenceNote = "Packaged label nutrients only — unlisted micronutrients shown as Unavailable",
            preparationState = "Raw",
            weightBasisNote = "Dry powder weight",
            defaultPricePerKgInr = 2200.0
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
            dataConfidenceNote = "Packaged label + IFCT reference — unlisted vitamins shown as Unavailable",
            preparationState = "Cooked",
            weightBasisNote = "Dry roasted snack weight",
            defaultPricePerKgInr = 650.0
        ),
        // =========================================================================
        // PHASE 2 REFERENCE DIET ITEMS (USDA FDC & ICMR-NIN)
        // =========================================================================
        FoodCatalogItem(
            foodId = "usda_quinoa_cooked",
            name = "Cooked Quinoa (Steamed)",
            subtitle = "USDA FoodData Central • Complete-Protein Whole Grain",
            sourceType = FoodSourceType.USDA_FDC,
            category = FoodCategory.COOKED_INGREDIENT,
            isVegetarian = true,
            isVegan = true,
            defaultMeasure = HouseholdMeasure("1 cup cooked (150 g)", 150.0),
            householdMeasures = stdMeasures("1 cup cooked (150 g)", 150.0, "1/2 cup (75 g)" to 75.0),
            nutrientsPer100g = m(
                NK.CALORIES to 120.0, NK.PROTEIN to 4.4, NK.CARBS to 21.3, NK.TOTAL_FAT to 1.9,
                NK.SATURATED_FAT to 0.2, NK.UNSATURATED_FAT to 1.6,
                NK.DIETARY_FIBER to 2.8,
                NK.VITAMIN_B1 to 0.11, NK.VITAMIN_B2 to 0.11, NK.VITAMIN_B3 to 0.4, NK.VITAMIN_B6 to 0.12,
                NK.VITAMIN_B9 to 42.0, NK.VITAMIN_E to 0.6,
                NK.IRON to 1.5, NK.ZINC to 1.1, NK.MAGNESIUM to 64.0, NK.CALCIUM to 17.0,
                NK.POTASSIUM to 172.0, NK.PHOSPHORUS to 152.0, NK.SELENIUM to 2.8,
                NK.ESSENTIAL_AMINO_ACIDS to 1.7, NK.SODIUM to 7.0, NK.ADDED_SUGARS to 0.0
            ),
            dataConfidenceNote = "USDA FDC SR Legacy (Cooked Quinoa, boiled)",
            preparationState = "Cooked",
            weightBasisNote = "Cooked drained weight",
            defaultPricePerKgInr = 160.0
        ),
        FoodCatalogItem(
            foodId = "usda_mixed_berries_raw",
            name = "Mixed Berries (Blueberries & Strawberries, Fresh)",
            subtitle = "USDA FoodData Central • Antioxidant Fruit",
            sourceType = FoodSourceType.USDA_FDC,
            category = FoodCategory.RAW_INGREDIENT,
            isVegetarian = true,
            isVegan = true,
            defaultMeasure = HouseholdMeasure("1/2 cup (75 g)", 75.0),
            householdMeasures = stdMeasures("1/2 cup (75 g)", 75.0, "1 cup (150 g)" to 150.0),
            nutrientsPer100g = m(
                NK.CALORIES to 45.0, NK.PROTEIN to 0.7, NK.CARBS to 11.0, NK.TOTAL_FAT to 0.3,
                NK.DIETARY_FIBER to 2.2,
                NK.VITAMIN_C to 34.0, NK.VITAMIN_K to 11.0, NK.VITAMIN_B9 to 15.0, NK.VITAMIN_E to 0.4,
                NK.IRON to 0.35, NK.POTASSIUM to 115.0, NK.MAGNESIUM to 10.0, NK.CALCIUM to 11.0,
                NK.SODIUM to 1.0, NK.ADDED_SUGARS to 0.0
            ),
            dataConfidenceNote = "USDA FDC average of raw strawberries & blueberries",
            preparationState = "Raw",
            weightBasisNote = "Fresh whole fruit weight",
            defaultPricePerKgInr = 420.0
        ),
        FoodCatalogItem(
            foodId = "usda_chia_seeds_raw",
            name = "Chia Seeds (Dry Raw)",
            subtitle = "USDA FoodData Central • Omega-3 & Fibre Seed",
            sourceType = FoodSourceType.USDA_FDC,
            category = FoodCategory.RAW_INGREDIENT,
            isVegetarian = true,
            isVegan = true,
            defaultMeasure = HouseholdMeasure("1 tbsp (15 g)", 15.0),
            householdMeasures = stdMeasures("1 tbsp (15 g)", 15.0, "1 tsp (5 g)" to 5.0),
            nutrientsPer100g = m(
                NK.CALORIES to 486.0, NK.PROTEIN to 16.5, NK.CARBS to 42.1, NK.TOTAL_FAT to 30.7,
                NK.SATURATED_FAT to 3.3, NK.UNSATURATED_FAT to 26.0,
                NK.OMEGA_3 to 17.8, NK.OMEGA_6 to 5.8, NK.DIETARY_FIBER to 34.4,
                NK.VITAMIN_B1 to 0.62, NK.VITAMIN_B3 to 8.8, NK.VITAMIN_B9 to 49.0, NK.VITAMIN_E to 0.5,
                NK.IRON to 7.7, NK.ZINC to 4.6, NK.MAGNESIUM to 335.0, NK.CALCIUM to 631.0,
                NK.POTASSIUM to 407.0, NK.PHOSPHORUS to 860.0, NK.SELENIUM to 55.2,
                NK.SODIUM to 16.0, NK.ADDED_SUGARS to 0.0
            ),
            dataConfidenceNote = "USDA FDC SR Legacy (Chia seeds, dried)",
            preparationState = "Raw",
            weightBasisNote = "Dry seed weight",
            defaultPricePerKgInr = 450.0
        ),
        FoodCatalogItem(
            foodId = "usda_shrimp_cooked",
            name = "Grilled / Steamed Shrimp (Prawns, Cooked)",
            subtitle = "USDA FoodData Central • Ultra-Lean Seafood Protein",
            sourceType = FoodSourceType.USDA_FDC,
            category = FoodCategory.COOKED_INGREDIENT,
            isVegetarian = false,
            defaultMeasure = HouseholdMeasure("1 serving (150 g)", 150.0),
            householdMeasures = stdMeasures("1 serving (150 g)", 150.0, "100 g cooked" to 100.0),
            nutrientsPer100g = m(
                NK.CALORIES to 99.0, NK.PROTEIN to 24.0, NK.CARBS to 0.2, NK.TOTAL_FAT to 0.3,
                NK.SATURATED_FAT to 0.1, NK.OMEGA_3 to 0.28, NK.DIETARY_FIBER to 0.0,
                NK.VITAMIN_B12 to 1.66, NK.VITAMIN_B3 to 2.6, NK.VITAMIN_B6 to 0.24, NK.VITAMIN_D to 12.0,
                NK.VITAMIN_E to 2.2,
                NK.IRON to 0.5, NK.ZINC to 1.6, NK.MAGNESIUM to 39.0, NK.CALCIUM to 70.0,
                NK.POTASSIUM to 259.0, NK.PHOSPHORUS to 237.0, NK.SELENIUM to 49.5, NK.IODINE to 35.0,
                NK.ESSENTIAL_AMINO_ACIDS to 10.6, NK.SODIUM to 111.0, NK.ADDED_SUGARS to 0.0
            ),
            dataConfidenceNote = "USDA FDC SR Legacy (Crustaceans, shrimp, cooked moist heat)",
            preparationState = "Cooked",
            weightBasisNote = "Cooked peeled edible weight",
            defaultPricePerKgInr = 520.0
        ),
        FoodCatalogItem(
            foodId = "icmr_potato_boiled",
            name = "Boiled Potato / Aloo (Peeled)",
            subtitle = "ICMR-NIN IFCT • Satiating Whole-Food Carb",
            sourceType = FoodSourceType.ICMR_NIN,
            category = FoodCategory.COOKED_INGREDIENT,
            isVegetarian = true,
            isVegan = true,
            defaultMeasure = HouseholdMeasure("1 medium boiled (150 g)", 150.0),
            householdMeasures = stdMeasures("1 medium boiled (150 g)", 150.0, "1 small (100 g)" to 100.0),
            nutrientsPer100g = m(
                NK.CALORIES to 87.0, NK.PROTEIN to 1.9, NK.CARBS to 20.1, NK.TOTAL_FAT to 0.1,
                NK.DIETARY_FIBER to 1.8,
                NK.VITAMIN_C to 13.0, NK.VITAMIN_B6 to 0.27, NK.VITAMIN_B9 to 10.0, NK.VITAMIN_B3 to 1.3,
                NK.IRON to 0.31, NK.MAGNESIUM to 20.0, NK.POTASSIUM to 379.0, NK.PHOSPHORUS to 40.0,
                NK.SODIUM to 4.0, NK.ADDED_SUGARS to 0.0
            ),
            dataConfidenceNote = "ICMR-NIN / USDA FDC (Potatoes, boiled without skin)",
            preparationState = "Cooked",
            weightBasisNote = "Cooked peeled edible weight",
            defaultPricePerKgInr = 35.0
        ),
        FoodCatalogItem(
            foodId = "icmr_black_coffee",
            name = "Black Coffee (Unsweetened, Brewed)",
            subtitle = "USDA FoodData Central • Zero-Calorie Pre-Workout Beverage",
            sourceType = FoodSourceType.USDA_FDC,
            category = FoodCategory.COOKED_INGREDIENT,
            isVegetarian = true,
            isVegan = true,
            defaultMeasure = HouseholdMeasure("1 cup (200 ml)", 200.0),
            householdMeasures = stdMeasures("1 cup (200 ml)", 200.0, "1 mug (250 ml)" to 250.0),
            nutrientsPer100g = m(
                NK.CALORIES to 1.0, NK.PROTEIN to 0.1, NK.CARBS to 0.0, NK.TOTAL_FAT to 0.0,
                NK.DIETARY_FIBER to 0.0, NK.VITAMIN_B2 to 0.08, NK.VITAMIN_B3 to 0.2,
                NK.POTASSIUM to 49.0, NK.MAGNESIUM to 3.0, NK.SODIUM to 2.0, NK.ADDED_SUGARS to 0.0
            ),
            dataConfidenceNote = "USDA FDC (Brewed black coffee without milk or sugar)",
            preparationState = "Cooked",
            weightBasisNote = "Brewed beverage volume (1 ml ≈ 1 g)",
            defaultPricePerKgInr = 25.0,
            priceUnitLabel = "L"
        ),
        FoodCatalogItem(
            foodId = "icmr_fresh_salad",
            name = "Fresh Cucumber, Tomato & Onion Salad",
            subtitle = "ICMR-NIN IFCT • Crisp Hydrating Meal Side",
            sourceType = FoodSourceType.ICMR_NIN,
            category = FoodCategory.INDIAN_MEAL,
            isVegetarian = true,
            isVegan = true,
            defaultMeasure = HouseholdMeasure("1 katori / bowl (150 g)", 150.0),
            householdMeasures = stdMeasures("1 katori / bowl (150 g)", 150.0, "1 small bowl (100 g)" to 100.0),
            nutrientsPer100g = m(
                NK.CALORIES to 22.0, NK.PROTEIN to 0.9, NK.CARBS to 4.5, NK.TOTAL_FAT to 0.2,
                NK.DIETARY_FIBER to 1.4,
                NK.VITAMIN_A to 28.0, NK.VITAMIN_C to 11.0, NK.VITAMIN_K to 12.0, NK.VITAMIN_B9 to 14.0,
                NK.IRON to 0.3, NK.POTASSIUM to 180.0, NK.MAGNESIUM to 12.0, NK.CALCIUM to 15.0,
                NK.SODIUM to 8.0, NK.ADDED_SUGARS to 0.0
            ),
            dataConfidenceNote = "ICMR-NIN composite (50% cucumber, 35% tomato, 15% onion, no oil)",
            preparationState = "Raw",
            weightBasisNote = "Fresh chopped weight",
            defaultPricePerKgInr = 45.0
        ),
        FoodCatalogItem(
            foodId = "usda_oat_granola",
            name = "Oat Granola (Low Sugar, Baked)",
            subtitle = "USDA FoodData Central • Crunchy Whole-Grain Topping",
            sourceType = FoodSourceType.USDA_FDC,
            category = FoodCategory.PACKAGED_FOOD,
            isVegetarian = true,
            isVegan = true,
            defaultMeasure = HouseholdMeasure("2 tbsp (25 g)", 25.0),
            householdMeasures = stdMeasures("2 tbsp (25 g)", 25.0, "1/4 cup (30 g)" to 30.0),
            nutrientsPer100g = m(
                NK.CALORIES to 440.0, NK.PROTEIN to 11.0, NK.CARBS to 64.0, NK.TOTAL_FAT to 15.0,
                NK.SATURATED_FAT to 2.5, NK.DIETARY_FIBER to 7.5,
                NK.IRON to 3.4, NK.ZINC to 2.4, NK.MAGNESIUM to 110.0, NK.POTASSIUM to 340.0,
                NK.SODIUM to 120.0, NK.ADDED_SUGARS to 8.0
            ),
            dataConfidenceNote = "USDA FDC reference for low-sugar toasted oat granola",
            preparationState = "Cooked",
            weightBasisNote = "Dry cereal weight",
            defaultPricePerKgInr = 380.0
        )
    )

    fun findById(foodId: String): FoodCatalogItem? =
        verifiedFoods.firstOrNull { it.foodId == foodId }

    fun estimatePricePerKgInr(foodId: String, customOverrides: Map<String, Double> = emptyMap()): Double {
        customOverrides[foodId]?.let { return it }
        return findById(foodId)?.defaultPricePerKgInr ?: 120.0
    }

    fun estimatePortionCostInr(
        foodId: String,
        portionGrams: Double,
        customOverrides: Map<String, Double> = emptyMap()
    ): Double {
        val pricePerKg = estimatePricePerKgInr(foodId, customOverrides)
        return NutrientEngine.round2((portionGrams.coerceAtLeast(0.0) / 1000.0) * pricePerKg)
    }

    /**
     * Returns curated Indian food substitutions for [foodId], prioritizing:
     * - Chicken <-> Eggs / Egg Whites or Soya Chunks
     * - Paneer <-> Tofu or Soya Chunks
     * - Rice <-> Whole Wheat Roti
     * - Oats <-> Vegetable Poha (Atukulu)
     * - Almonds / Walnuts / Seeds <-> Roasted Peanuts (Palli)
     * - Dal / Chickpeas / Rajma inter-substitutions
     */
    fun recommendedSubstitutesFor(
        foodId: String,
        allowedFoods: List<FoodCatalogItem>
    ): List<Pair<FoodCatalogItem, String>> {
        val allowedById = allowedFoods.associateBy { it.foodId }
        val results = mutableListOf<Pair<FoodCatalogItem, String>>()

        fun addIfAllowed(targetId: String, reason: String) {
            if (targetId != foodId) {
                allowedById[targetId]?.let { results.add(it to reason) }
            }
        }

        when {
            foodId.contains("chicken") || foodId.contains("fish") || foodId.contains("salmon") || foodId.contains("shrimp") -> {
                addIfAllowed("icmr_soya_chunks_raw", "Swap with Soya Chunks (₹130/kg est., 52g protein/100g — most affordable)")
                addIfAllowed("usda_whole_egg_boiled", "Swap with Whole Boiled Eggs (economical complete protein)")
                addIfAllowed("icmr_egg_whites_boiled", "Swap with Boiled Egg Whites (ultra-lean protein)")
                addIfAllowed("icmr_paneer_raw", "Swap with Paneer (vegetarian dairy protein)")
                addIfAllowed("icmr_andhra_rohu_fish_curry", "Swap with Andhra Rohu Fish Curry")
            }
            foodId.contains("greek_yogurt") -> {
                addIfAllowed("icmr_curd_dahi", "Swap Greek Yogurt with Homemade Curd / Hung Dahi (~70% lower cost)")
                addIfAllowed("icmr_toned_milk_boiled", "Swap Greek Yogurt with Toned Milk (budget dairy protein)")
                addIfAllowed("icmr_paneer_raw", "Swap Greek Yogurt with Paneer")
            }
            foodId.contains("curd") -> {
                addIfAllowed("usda_greek_yogurt_plain", "Swap Homemade Curd with Plain Greek Yogurt (higher protein density)")
                addIfAllowed("icmr_toned_milk_boiled", "Swap Curd with Toned Milk")
            }
            foodId.contains("quinoa") -> {
                addIfAllowed("icmr_brown_rice_cooked", "Swap Quinoa with Cooked Brown Rice (~75% lower cost)")
                addIfAllowed("icmr_sona_masoori_rice_cooked", "Swap Quinoa with Sona Masoori Rice (budget staple)")
                addIfAllowed("icmr_whole_wheat_roti", "Swap Quinoa with Whole Wheat Roti")
            }
            foodId.contains("egg") -> {
                addIfAllowed("icmr_soya_chunks_raw", "Swap Eggs with Soya Chunks (vegetarian high-protein alternative)")
                addIfAllowed("usda_chicken_breast_grilled", "Swap Eggs with Grilled Chicken Breast")
                addIfAllowed("icmr_tofu_firm_raw", "Swap Eggs with Firm Soy Tofu")
                addIfAllowed("icmr_paneer_raw", "Swap Eggs with Paneer")
                addIfAllowed("icmr_egg_whites_boiled", "Swap Whole Eggs with Boiled Egg Whites (lower fat/calories)")
                addIfAllowed("usda_whole_egg_boiled", "Swap Egg Whites with Whole Boiled Eggs")
            }
            foodId.contains("paneer") -> {
                addIfAllowed("icmr_tofu_firm_raw", "Swap Paneer with Firm Tofu (lower fat & ~45% lower cost)")
                addIfAllowed("icmr_soya_chunks_raw", "Swap Paneer with Soya Chunks (highest protein per ₹)")
                addIfAllowed("usda_chicken_breast_grilled", "Swap Paneer with Grilled Chicken Breast (higher protein, lower fat)")
                addIfAllowed("icmr_kabuli_chana_cooked", "Swap Paneer with Boiled Chickpeas")
            }
            foodId.contains("tofu") -> {
                addIfAllowed("icmr_paneer_raw", "Swap Tofu with Paneer (classic dairy cottage cheese)")
                addIfAllowed("icmr_soya_chunks_raw", "Swap Tofu with Soya Chunks")
            }
            foodId.contains("soya_chunks") -> {
                addIfAllowed("usda_whole_egg_boiled", "Swap Soya Chunks with Whole Boiled Eggs")
                addIfAllowed("usda_chicken_breast_grilled", "Swap Soya Chunks with Chicken Breast")
                addIfAllowed("icmr_tofu_firm_raw", "Swap Soya Chunks with Firm Tofu")
                addIfAllowed("icmr_paneer_raw", "Swap Soya Chunks with Paneer")
            }
            foodId.contains("rice") || foodId.contains("potato") -> {
                addIfAllowed("icmr_whole_wheat_roti", "Swap with Whole Wheat Roti (higher dietary fibre)")
                addIfAllowed("icmr_brown_rice_cooked", "Swap with Cooked Brown Rice")
                addIfAllowed("icmr_sona_masoori_rice_cooked", "Swap with Steamed Sona Masoori Rice")
                addIfAllowed("usda_quinoa_cooked", "Swap with Cooked Quinoa")
            }
            foodId.contains("roti") -> {
                addIfAllowed("icmr_brown_rice_cooked", "Swap Roti with Cooked Brown Rice")
                addIfAllowed("icmr_sona_masoori_rice_cooked", "Swap Roti with Steamed Sona Masoori Rice")
                addIfAllowed("icmr_potato_boiled", "Swap Roti with Boiled Potato")
            }
            foodId.contains("oats") || foodId.contains("granola") -> {
                addIfAllowed("icmr_vegetable_poha_cooked", "Swap Oats with Vegetable Poha / Atukulu (classic affordable Indian breakfast)")
                addIfAllowed("icmr_idli_steamed", "Swap Oats with Steamed Idli")
                addIfAllowed("icmr_ragi_porridge", "Swap Oats with Ragi Malt Porridge")
            }
            foodId.contains("poha") || foodId.contains("idli") || foodId.contains("ragi") -> {
                addIfAllowed("usda_rolled_oats_raw", "Swap with Rolled Oats (high beta-glucan fiber & protein)")
                addIfAllowed("icmr_vegetable_poha_cooked", "Swap with Vegetable Poha / Atukulu")
                addIfAllowed("icmr_idli_steamed", "Swap with Steamed Idli")
            }
            foodId.contains("berries") || foodId.contains("banana") -> {
                addIfAllowed("icmr_banana_robusta_ripe", "Swap with Ripe Banana (affordable potassium & energy)")
                addIfAllowed("icmr_amla_raw", "Swap with Fresh Amla / Indian Gooseberry (ultra-high Vitamin C)")
                addIfAllowed("usda_mixed_berries_raw", "Swap with Fresh Mixed Berries")
            }
            foodId.contains("almond") || foodId.contains("walnut") || foodId.contains("pumpkin_seed") || foodId.contains("chia") || foodId.contains("peanut") -> {
                addIfAllowed("icmr_roasted_peanuts_palli", "Swap Nuts/Seeds with Roasted Peanuts (₹140/kg est. vs ₹750/kg)")
                addIfAllowed("off_peanut_butter_unsweetened", "Swap with Unsweetened Peanut Butter")
                addIfAllowed("usda_almonds_raw", "Swap with Raw Almonds")
                addIfAllowed("usda_pumpkin_seeds", "Swap with Roasted Pumpkin Seeds (rich in zinc)")
            }
            foodId.contains("dal") || foodId.contains("chana") || foodId.contains("rajma") -> {
                addIfAllowed("icmr_andhra_toor_dal_pappu", "Swap with Andhra Kandipappu / Toor Dal")
                addIfAllowed("icmr_moong_dal_cooked", "Swap with Yellow Moong Dal Tadka")
                addIfAllowed("icmr_kabuli_chana_cooked", "Swap with Boiled Chickpeas / Senagalu")
                addIfAllowed("icmr_rajma_masala", "Swap with Rajma Masala")
            }
        }

        // Fill remaining slots with other allowed high-value staples
        for (item in allowedFoods) {
            if (results.none { it.first.foodId == item.foodId } && item.foodId != foodId) {
                results.add(item to "Verified ${item.preparationState.lowercase()} alternative (${item.defaultMeasure.label})")
            }
            if (results.size >= 10) break
        }
        return results
    }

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
                item.foodId.lowercase().contains(trimmed) ||
                item.weightBasisNote.lowercase().contains(trimmed)
            matchesCategory && matchesSource && matchesQuery
        }
    }
}
