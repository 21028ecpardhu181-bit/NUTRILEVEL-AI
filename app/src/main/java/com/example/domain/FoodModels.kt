package com.example.domain

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import kotlin.math.roundToInt

enum class FoodSourceType(val label: String) {
    ICMR_NIN("ICMR-NIN (IFCT 2017)"),
    USDA_FDC("USDA FoodData Central"),
    OPEN_FOOD_FACTS("Open Food Facts"),
    CUSTOM_FOOD("Custom Food"),
    HOMEMADE_RECIPE("Homemade Recipe");

    companion object {
        fun fromRaw(raw: String): FoodSourceType =
            entries.firstOrNull { it.name == raw } ?: ICMR_NIN
    }
}

enum class FoodCategory(val label: String) {
    INDIAN_MEAL("Indian Meals"),
    INTERNATIONAL("International Foods"),
    RAW_INGREDIENT("Raw Ingredients"),
    COOKED_INGREDIENT("Cooked Ingredients"),
    HOMEMADE_RECIPE("Homemade Recipes"),
    PACKAGED_FOOD("Packaged Foods"),
    CUSTOM("Custom Foods");

    companion object {
        fun fromRaw(raw: String): FoodCategory =
            entries.firstOrNull { it.name == raw } ?: INDIAN_MEAL
    }
}

enum class MealSlot(val label: String) {
    BREAKFAST("Breakfast"),
    LUNCH("Lunch"),
    DINNER("Dinner"),
    SNACKS("Snacks");

    companion object {
        fun fromRaw(raw: String): MealSlot =
            entries.firstOrNull { it.name == raw } ?: BREAKFAST
    }
}

enum class NutrientCategory(val label: String) {
    MACRO("Macronutrients"),
    VITAMIN("Vitamins (A, B1-B12, C, D, E, K)"),
    MINERAL("Minerals"),
    ADDITIONAL("Additional Nutrients & Amino Acids")
}

/**
 * Full 35-nutrient key registry covering:
 * - 7 Macronutrients
 * - 13 Vitamins (A, B1, B2, B3, B5, B6, B7, B9, B12, C, D, E, K)
 * - 10 Minerals (Fe, Zn, Mg, Ca, K, Se, I, P, Cu, Mn)
 * - 5 Additional (Omega-3, Omega-6, Essential Amino Acids, Sodium, Added Sugars)
 */
enum class NutrientKey(
    val key: String,
    val label: String,
    val unit: String,
    val category: NutrientCategory,
    val defaultDailyDri: Double,
    val upperLimitNote: Boolean = false
) {
    // Macronutrients (7)
    CALORIES("calories_kcal", "Calories", "kcal", NutrientCategory.MACRO, 2100.0),
    PROTEIN("protein_g", "Protein", "g", NutrientCategory.MACRO, 120.0),
    CARBS("carbs_g", "Carbohydrates", "g", NutrientCategory.MACRO, 240.0),
    TOTAL_FAT("total_fat_g", "Total Fat", "g", NutrientCategory.MACRO, 65.0),
    SATURATED_FAT("saturated_fat_g", "Saturated Fat", "g", NutrientCategory.MACRO, 20.0, upperLimitNote = true),
    UNSATURATED_FAT("unsaturated_fat_g", "Unsaturated Fat", "g", NutrientCategory.MACRO, 40.0),
    DIETARY_FIBER("fiber_g", "Dietary Fibre", "g", NutrientCategory.MACRO, 30.0),

    // Vitamins (13)
    VITAMIN_A("vit_a_mcg", "Vitamin A (RAE)", "mcg", NutrientCategory.VITAMIN, 800.0),
    VITAMIN_B1("vit_b1_mg", "Vitamin B1 (Thiamin)", "mg", NutrientCategory.VITAMIN, 1.2),
    VITAMIN_B2("vit_b2_mg", "Vitamin B2 (Riboflavin)", "mg", NutrientCategory.VITAMIN, 1.3),
    VITAMIN_B3("vit_b3_mg", "Vitamin B3 (Niacin)", "mg", NutrientCategory.VITAMIN, 15.0),
    VITAMIN_B5("vit_b5_mg", "Vitamin B5 (Pantothenic)", "mg", NutrientCategory.VITAMIN, 5.0),
    VITAMIN_B6("vit_b6_mg", "Vitamin B6 (Pyridoxine)", "mg", NutrientCategory.VITAMIN, 1.5),
    VITAMIN_B7("vit_b7_mcg", "Vitamin B7 (Biotin)", "mcg", NutrientCategory.VITAMIN, 30.0),
    VITAMIN_B9("vit_b9_mcg", "Vitamin B9 (Folate)", "mcg", NutrientCategory.VITAMIN, 400.0),
    VITAMIN_B12("vit_b12_mcg", "Vitamin B12 (Cobalamin)", "mcg", NutrientCategory.VITAMIN, 2.4),
    VITAMIN_C("vit_c_mg", "Vitamin C", "mg", NutrientCategory.VITAMIN, 80.0),
    VITAMIN_D("vit_d_iu", "Vitamin D", "IU", NutrientCategory.VITAMIN, 600.0),
    VITAMIN_E("vit_e_mg", "Vitamin E", "mg", NutrientCategory.VITAMIN, 15.0),
    VITAMIN_K("vit_k_mcg", "Vitamin K", "mcg", NutrientCategory.VITAMIN, 105.0),

    // Minerals (10)
    IRON("iron_mg", "Iron", "mg", NutrientCategory.MINERAL, 15.0),
    ZINC("zinc_mg", "Zinc", "mg", NutrientCategory.MINERAL, 11.0),
    MAGNESIUM("magnesium_mg", "Magnesium", "mg", NutrientCategory.MINERAL, 380.0),
    CALCIUM("calcium_mg", "Calcium", "mg", NutrientCategory.MINERAL, 1000.0),
    POTASSIUM("potassium_mg", "Potassium", "mg", NutrientCategory.MINERAL, 3000.0),
    SELENIUM("selenium_mcg", "Selenium", "mcg", NutrientCategory.MINERAL, 55.0),
    IODINE("iodine_mcg", "Iodine", "mcg", NutrientCategory.MINERAL, 150.0),
    PHOSPHORUS("phosphorus_mg", "Phosphorus", "mg", NutrientCategory.MINERAL, 700.0),
    COPPER("copper_mg", "Copper", "mg", NutrientCategory.MINERAL, 0.9),
    MANGANESE("manganese_mg", "Manganese", "mg", NutrientCategory.MINERAL, 2.1),

    // Additional (5)
    OMEGA_3("omega3_g", "Omega-3 Fatty Acids", "g", NutrientCategory.ADDITIONAL, 1.4),
    OMEGA_6("omega6_g", "Omega-6 Fatty Acids", "g", NutrientCategory.ADDITIONAL, 12.0),
    ESSENTIAL_AMINO_ACIDS("eaa_g", "Essential Amino Acids", "g", NutrientCategory.ADDITIONAL, 35.0),
    SODIUM("sodium_mg", "Sodium", "mg", NutrientCategory.ADDITIONAL, 2000.0, upperLimitNote = true),
    ADDED_SUGARS("added_sugars_g", "Added Sugars", "g", NutrientCategory.ADDITIONAL, 25.0, upperLimitNote = true);

    companion object {
        private val byKey = entries.associateBy { it.key }
        fun fromKey(key: String): NutrientKey? = byKey[key]
    }
}

data class HouseholdMeasure(
    val label: String,
    val gramsPerUnit: Double
)

/**
 * Represents a food item from ICMR-NIN, USDA FDC, Open Food Facts, or user custom/recipe storage.
 * [nutrientsPer100g] stores ONLY documented nutrient values present in the source database.
 * Missing nutrients are OMITTED from the map (never fabricated or defaulted to 0) so the UI
 * displays them as "Unavailable" rather than 0.
 *
 * Includes estimated Indian retail prices ([defaultPricePerKgInr], clearly marked as estimates
 * and overridable by the user) as well as explicit [preparationState] ("Raw" vs "Cooked") and
 * [weightBasisNote] (e.g. cooking yield or included cooking oil).
 */
data class FoodCatalogItem(
    val foodId: String,
    val name: String,
    val subtitle: String,
    val sourceType: FoodSourceType,
    val category: FoodCategory,
    val isVegetarian: Boolean,
    val isEgg: Boolean = false,
    val isVegan: Boolean = false,
    val defaultMeasure: HouseholdMeasure,
    val householdMeasures: List<HouseholdMeasure>,
    val nutrientsPer100g: Map<String, Double>,
    val dataConfidenceNote: String = "Verified food composition data",
    val preparationState: String = if (category == FoodCategory.RAW_INGREDIENT) "Raw" else "Cooked",
    val weightBasisNote: String = if (category == FoodCategory.RAW_INGREDIENT) {
        "Nutrients & weight measured on raw / dry basis"
    } else {
        "Nutrients & weight measured on cooked edible basis"
    },
    val defaultPricePerKgInr: Double = 120.0,
    val priceUnitLabel: String = "kg",
    val isAndhraStaple: Boolean = false
) {
    fun effectivePricePerKgInr(customOverrides: Map<String, Double> = emptyMap()): Double =
        (customOverrides[foodId] ?: defaultPricePerKgInr).coerceAtLeast(1.0)

    fun pricePer100gInr(customOverrides: Map<String, Double> = emptyMap()): Double =
        NutrientEngine.round2(effectivePricePerKgInr(customOverrides) / 10.0)

    fun costForGramsInr(portionGrams: Double, customOverrides: Map<String, Double> = emptyMap()): Double =
        NutrientEngine.round2((portionGrams.coerceAtLeast(0.0) / 1000.0) * effectivePricePerKgInr(customOverrides))

    fun isCustomPriceApplied(customOverrides: Map<String, Double>): Boolean =
        customOverrides.containsKey(foodId)
}

data class ScaledNutrientValue(
    val nutrient: NutrientKey,
    val amount: Double?,
    val isAvailable: Boolean
)

/**
 * Deterministic proportional nutrient calculation engine.
 * - Multiplies each documented per-100g nutrient by (grams / 100.0).
 * - Never fabricates missing nutrient values; if a key is absent from the source food,
 *   it remains absent (`null` / `isAvailable = false`) so the UI renders "Unavailable".
 * - When summing multiple logged foods for a day, a nutrient is available if at least one
 *   logged item reported it, and partial coverage is tracked transparently.
 */
object NutrientEngine {

    fun gramsForMeasure(measureGramsPerUnit: Double, quantity: Double): Double {
        val safeGrams = measureGramsPerUnit.coerceIn(0.5, 5000.0)
        val safeQty = quantity.coerceIn(0.05, 200.0)
        return round2(safeGrams * safeQty)
    }

    fun scalePer100g(
        nutrientsPer100g: Map<String, Double>,
        portionGrams: Double
    ): Map<String, Double> {
        val safePortion = portionGrams.coerceIn(0.1, 10000.0)
        val factor = safePortion / 100.0
        val scaled = LinkedHashMap<String, Double>()
        for ((key, valuePer100g) in nutrientsPer100g) {
            if (NutrientKey.fromKey(key) != null && valuePer100g.isFinite() && valuePer100g >= 0.0) {
                scaled[key] = round2(valuePer100g * factor)
            }
        }
        return scaled
    }

    fun inspectScaledNutrients(scaledMap: Map<String, Double>): List<ScaledNutrientValue> {
        return NutrientKey.entries.map { key ->
            val value = scaledMap[key.key]
            ScaledNutrientValue(
                nutrient = key,
                amount = value,
                isAvailable = value != null
            )
        }
    }

    data class AggregatedNutrientDay(
        val totals: Map<String, Double>,
        val contributorsCount: Map<String, Int>,
        val totalEntriesCount: Int
    ) {
        fun valueOrNull(key: NutrientKey): Double? = totals[key.key]
        fun formatValueOrUnavailable(key: NutrientKey): String {
            val v = totals[key.key] ?: return "Unavailable"
            return "${formatNumber(v)} ${key.unit}"
        }
    }

    fun aggregateFoodEntries(entries: List<FoodLogEntry>): AggregatedNutrientDay {
        val sums = LinkedHashMap<String, Double>()
        val counts = LinkedHashMap<String, Int>()
        for (entry in entries) {
            for ((key, value) in entry.scaledNutrients) {
                if (NutrientKey.fromKey(key) != null && value.isFinite() && value >= 0.0) {
                    sums[key] = round2((sums[key] ?: 0.0) + value)
                    counts[key] = (counts[key] ?: 0) + 1
                }
            }
        }
        return AggregatedNutrientDay(
            totals = sums,
            contributorsCount = counts,
            totalEntriesCount = entries.size
        )
    }

    /**
     * Computes per-100g nutrient density for a custom homemade recipe from its ingredients.
     * Only includes nutrients that are documented across the constituent ingredients.
     */
    fun computeRecipePer100g(
        ingredients: List<Pair<Map<String, Double>, Double>>
    ): Pair<Double, Map<String, Double>> {
        val totalWeightGrams = ingredients.sumOf { it.second.coerceAtLeast(0.0) }.coerceAtLeast(1.0)
        val totalNutrients = LinkedHashMap<String, Double>()
        for ((per100g, grams) in ingredients) {
            val scaled = scalePer100g(per100g, grams)
            for ((k, v) in scaled) {
                totalNutrients[k] = (totalNutrients[k] ?: 0.0) + v
            }
        }
        val per100gOut = LinkedHashMap<String, Double>()
        val factorTo100g = 100.0 / totalWeightGrams
        for ((k, totalVal) in totalNutrients) {
            per100gOut[k] = round2(totalVal * factorTo100g)
        }
        return round2(totalWeightGrams) to per100gOut
    }

    fun formatNumber(value: Double): String {
        return if (value >= 100.0 || value == value.roundToInt().toDouble()) {
            value.roundToInt().toString()
        } else {
            val rounded1 = (value * 10.0).roundToInt() / 10.0
            rounded1.toString()
        }
    }

    internal fun round2(v: Double): Double = ((v * 100.0).roundToInt()) / 100.0
}

@Keep
@IgnoreExtraProperties
data class FoodLogEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = "",
    val mealSlot: String = MealSlot.BREAKFAST.name,
    val foodId: String = "",
    val foodName: String = "",
    val sourceType: String = FoodSourceType.ICMR_NIN.name,
    val category: String = FoodCategory.INDIAN_MEAL.name,
    val portionGrams: Double = 100.0,
    val measureLabel: String = "100 g",
    val measureQuantity: Double = 1.0,
    val calories: Int = 0,
    val proteinG: Double = 0.0,
    val carbsG: Double = 0.0,
    val fatG: Double = 0.0,
    val fiberG: Double = 0.0,
    val nutrientsPer100g: Map<String, Double> = emptyMap(),
    val scaledNutrients: Map<String, Double> = emptyMap(),
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun slotEnum(): MealSlot = MealSlot.fromRaw(mealSlot)
    fun sourceEnum(): FoodSourceType = FoodSourceType.fromRaw(sourceType)

    fun toCreateMap(uid: String): Map<String, Any> = toUpdateMap().toMutableMap().apply {
        put("userId", uid)
        put("createdAt", FieldValue.serverTimestamp())
    }

    fun toUpdateMap(): Map<String, Any> {
        val safePortion = portionGrams.coerceIn(1.0, 5000.0)
        val cleanPer100 = sanitizeNutrientMap(nutrientsPer100g)
        val cleanScaled = NutrientEngine.scalePer100g(cleanPer100, safePortion)
        return mapOf(
            "dateKey" to dateKey.take(10),
            "mealSlot" to slotEnum().name,
            "foodId" to foodId.trim().take(80).ifEmpty { "custom_food" },
            "foodName" to foodName.trim().take(100).ifEmpty { "Food Item" },
            "sourceType" to sourceEnum().name,
            "category" to FoodCategory.fromRaw(category).name,
            "portionGrams" to safePortion,
            "measureLabel" to measureLabel.trim().take(50).ifEmpty { "g" },
            "measureQuantity" to measureQuantity.coerceIn(0.05, 5000.0),
            "calories" to (cleanScaled[NutrientKey.CALORIES.key]?.roundToInt() ?: calories).coerceIn(0, 10000),
            "proteinG" to (cleanScaled[NutrientKey.PROTEIN.key] ?: proteinG).coerceIn(0.0, 1000.0),
            "carbsG" to (cleanScaled[NutrientKey.CARBS.key] ?: carbsG).coerceIn(0.0, 2000.0),
            "fatG" to (cleanScaled[NutrientKey.TOTAL_FAT.key] ?: fatG).coerceIn(0.0, 1000.0),
            "fiberG" to (cleanScaled[NutrientKey.DIETARY_FIBER.key] ?: fiberG).coerceIn(0.0, 500.0),
            "nutrientsPer100g" to cleanPer100,
            "scaledNutrients" to cleanScaled,
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }
}

@Keep
@IgnoreExtraProperties
data class CustomRecipeRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val category: String = FoodCategory.HOMEMADE_RECIPE.name,
    val isRecipe: Boolean = true,
    val isVegetarian: Boolean = true,
    val servingLabel: String = "1 bowl / serving",
    val servingGrams: Double = 200.0,
    val totalBatchGrams: Double = 200.0,
    val ingredientSummary: List<String> = emptyList(),
    val nutrientsPer100g: Map<String, Double> = emptyMap(),
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toCatalogItem(): FoodCatalogItem {
        val safeServingG = servingGrams.coerceIn(5.0, 2000.0)
        val primaryMeasure = HouseholdMeasure(
            label = "${servingLabel.ifBlank { "1 serving" }} (${safeServingG.roundToInt()} g)",
            gramsPerUnit = safeServingG
        )
        return FoodCatalogItem(
            foodId = id.ifEmpty { "custom_${name.lowercase().replace(" ", "_")}" },
            name = name,
            subtitle = if (isRecipe) "Homemade Recipe (${ingredientSummary.size} ingredients)" else "Custom Food",
            sourceType = if (isRecipe) FoodSourceType.HOMEMADE_RECIPE else FoodSourceType.CUSTOM_FOOD,
            category = FoodCategory.fromRaw(category),
            isVegetarian = isVegetarian,
            defaultMeasure = primaryMeasure,
            householdMeasures = listOf(
                primaryMeasure,
                HouseholdMeasure("100 grams", 100.0),
                HouseholdMeasure("1 gram", 1.0)
            ),
            nutrientsPer100g = nutrientsPer100g,
            dataConfidenceNote = if (isRecipe) {
                "Calculated deterministically from ingredient weights"
            } else {
                "User-entered nutrition label data"
            }
        )
    }

    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "name" to name.trim().take(80).ifEmpty { "Homemade Recipe" },
        "category" to FoodCategory.fromRaw(category).name,
        "isRecipe" to isRecipe,
        "isVegetarian" to isVegetarian,
        "servingLabel" to servingLabel.trim().take(50).ifEmpty { "1 serving" },
        "servingGrams" to servingGrams.coerceIn(5.0, 2000.0),
        "totalBatchGrams" to totalBatchGrams.coerceIn(5.0, 10000.0),
        "ingredientSummary" to sanitizeStringList(ingredientSummary, 25, 100),
        "nutrientsPer100g" to sanitizeNutrientMap(nutrientsPer100g),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

internal fun sanitizeNutrientMap(raw: Map<String, Double>): Map<String, Double> {
    val out = LinkedHashMap<String, Double>()
    for ((k, v) in raw) {
        if (NutrientKey.fromKey(k) != null && v.isFinite() && v >= 0.0 && v <= 100000.0) {
            out[k] = NutrientEngine.round2(v)
        }
    }
    return out
}
