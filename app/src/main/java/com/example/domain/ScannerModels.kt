package com.example.domain

import kotlin.math.roundToInt

enum class ScannerMode(val label: String, val subtitle: String) {
    CAMERA("Camera AI", "Capture live food photos for multimodal AI recognition"),
    IMAGE_UPLOAD("Photo Upload", "Select food or label photographs from device gallery"),
    BARCODE("Barcode", "Scan or enter EAN / UPC barcodes via Open Food Facts"),
    MANUAL_SEARCH("Manual Search", "Search ICMR-NIN, USDA FDC & Open Food Facts")
}

enum class ConfidenceTier(val label: String, val badgeText: String) {
    HIGH("High Confidence", "HIGH CONFIDENCE"),
    MEDIUM("Moderate Confidence", "MODERATE CONFIDENCE"),
    LOW("Low Confidence — Manual Review Required", "LOW CONFIDENCE"),
    UNRECOGNIZED("Unrecognized Image", "UNRECOGNIZED");

    companion object {
        fun fromPercent(percent: Int, isFoodDetected: Boolean): ConfidenceTier {
            if (!isFoodDetected || percent <= 0) return UNRECOGNIZED
            return when {
                percent >= 80 -> HIGH
                percent >= 60 -> MEDIUM
                else -> LOW
            }
        }
    }
}

enum class PreparationMethod(
    val label: String,
    val addedOilGramsPer100g: Double,
    val description: String
) {
    AS_IDENTIFIED(
        label = "As Identified (Standard)",
        addedOilGramsPer100g = 0.0,
        description = "Uses base composition of identified ingredients"
    ),
    STEAMED_BOILED(
        label = "Steamed / Boiled",
        addedOilGramsPer100g = 0.0,
        description = "No added cooking oil; preserves base calorie density"
    ),
    GRILLED_ROASTED(
        label = "Grilled / Dry Roasted",
        addedOilGramsPer100g = 2.0,
        description = "Light oil brush (+2g cooking fat / +18 kcal per 100g)"
    ),
    PAN_SAUTEED(
        label = "Pan Sautéed / Tadka",
        addedOilGramsPer100g = 5.0,
        description = "Standard sautéed temper (+5g cooking fat / +45 kcal per 100g)"
    ),
    DEEP_FRIED(
        label = "Deep Fried",
        addedOilGramsPer100g = 12.0,
        description = "High frying oil uptake (+12g cooking fat / +108 kcal per 100g)"
    );

    companion object {
        fun fromRaw(raw: String?): PreparationMethod =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: AS_IDENTIFIED
    }
}

enum class ScannerFailureReason(val title: String) {
    CAMERA_PERMISSION_DENIED("Camera Permission Denied"),
    UNRECOGNIZED_IMAGE("Unrecognized Food Image"),
    BARCODE_NOT_FOUND("Barcode Not Found"),
    API_UNAVAILABLE("Scanner Service Unavailable"),
    NETWORK_FAILURE("Network Connection Failure"),
    LOW_CONFIDENCE_RECOGNITION("Low-Confidence Recognition")
}

data class ScannerFailure(
    val reason: ScannerFailureReason,
    val message: String,
    val recoveryHint: String,
    val failedBarcode: String? = null
)

data class ScannedIngredientItem(
    val id: String,
    val name: String,
    val matchedCatalogFoodId: String?,
    val sourceLabel: String,
    val estimatedGrams: Double,
    val confidencePercent: Int,
    val nutrientsPer100g: Map<String, Double>
)

data class PackagedBarcodeDetails(
    val barcode: String,
    val format: String,
    val brand: String,
    val productName: String,
    val servingSizeText: String,
    val servingGrams: Double,
    val ingredientsText: String,
    val allergens: List<String>,
    val nutriScoreGrade: String? = null
)

/**
 * Represents a scanned food result awaiting user confirmation and optional editing
 * (renaming dish, changing quantities, removing/adding ingredients, changing preparation method,
 * or correcting packaged barcode info) before logging to Firestore.
 */
data class FoodScanDraft(
    val scanSourceMode: ScannerMode,
    val dishName: String,
    val category: FoodCategory,
    val sourceType: FoodSourceType,
    val targetMealSlot: MealSlot = MealSlot.LUNCH,
    val confidencePercent: Int,
    val confidenceTier: ConfidenceTier,
    val portionEstimationSupported: Boolean,
    val confidenceNotes: String,
    val visualMissingInfoNotes: List<String>,
    val preparationMethod: PreparationMethod = PreparationMethod.AS_IDENTIFIED,
    val ingredients: List<ScannedIngredientItem>,
    val overrideTotalGrams: Double? = null,
    val packagedBarcodeDetails: PackagedBarcodeDetails? = null
) {
    val isLowConfidence: Boolean
        get() = confidenceTier == ConfidenceTier.LOW || confidencePercent < 60

    val baseIngredientsGrams: Double
        get() = ingredients.sumOf { it.estimatedGrams.coerceAtLeast(1.0) }.coerceAtLeast(1.0)

    val effectiveTotalGrams: Double
        get() = (overrideTotalGrams ?: baseIngredientsGrams).coerceIn(1.0, 5000.0)

    val computedPer100g: Map<String, Double>
        get() = ScannerCalculationEngine.computeDraftPer100g(ingredients, preparationMethod)

    val computedScaledNutrients: Map<String, Double>
        get() = NutrientEngine.scalePer100g(computedPer100g, effectiveTotalGrams)

    val estimatedCalories: Int
        get() = (computedScaledNutrients[NutrientKey.CALORIES.key] ?: 0.0).roundToInt()

    val estimatedProteinG: Double
        get() = computedScaledNutrients[NutrientKey.PROTEIN.key] ?: 0.0

    val estimatedCarbsG: Double
        get() = computedScaledNutrients[NutrientKey.CARBS.key] ?: 0.0

    val estimatedFatG: Double
        get() = computedScaledNutrients[NutrientKey.TOTAL_FAT.key] ?: 0.0

    val estimatedFiberG: Double?
        get() = computedScaledNutrients[NutrientKey.DIETARY_FIBER.key]

    val availableMicronutrients: List<Pair<NutrientKey, Double>>
        get() = NutrientKey.entries
            .filter { it.category != NutrientCategory.MACRO }
            .mapNotNull { key ->
                val value = computedScaledNutrients[key.key]
                if (value != null) key to value else null
            }

    val missingNutrients: List<NutrientKey>
        get() = NutrientKey.entries.filter { computedScaledNutrients[it.key] == null }

    fun toConfirmableCatalogItem(): FoodCatalogItem {
        val grams = effectiveTotalGrams
        val measureLabel = when {
            packagedBarcodeDetails != null -> packagedBarcodeDetails.servingSizeText.ifBlank { "1 scanned serving" }
            !portionEstimationSupported -> "Verified portion (${grams.roundToInt()} g)"
            else -> "1 scanned portion (${grams.roundToInt()} g)"
        }
        val measure = HouseholdMeasure(measureLabel, grams)
        val prepSuffix = if (preparationMethod != PreparationMethod.AS_IDENTIFIED) {
            " • ${preparationMethod.label}"
        } else {
            ""
        }
        val finalName = (dishName.trim().ifEmpty { "Scanned Food" } + prepSuffix).take(95)

        return FoodCatalogItem(
            foodId = packagedBarcodeDetails?.let { "off_${it.barcode}" }
                ?: "scan_${finalName.lowercase().replace(Regex("[^a-z0-9]+"), "_").take(45)}",
            name = finalName,
            subtitle = "${scanSourceMode.label} • Confidence $confidencePercent%",
            sourceType = sourceType,
            category = category,
            isVegetarian = true,
            defaultMeasure = measure,
            householdMeasures = listOf(
                measure,
                HouseholdMeasure("100 grams", 100.0),
                HouseholdMeasure("1 gram", 1.0)
            ),
            nutrientsPer100g = computedPer100g,
            dataConfidenceNote = confidenceNotes
        )
    }
}

/**
 * Deterministic nutrition engine for scanned food items and preparation method adjustments.
 * - Combines identified ingredients proportionally by weight.
 * - Applies cooking oil/fat additions from [PreparationMethod] deterministically.
 * - Never fabricates missing micronutrients; unreported nutrients remain absent (`null`)
 *   so the Result Screen lists them under Missing Information ("Unavailable").
 */
object ScannerCalculationEngine {

    fun computeDraftPer100g(
        ingredients: List<ScannedIngredientItem>,
        preparationMethod: PreparationMethod
    ): Map<String, Double> {
        if (ingredients.isEmpty()) return emptyMap()
        val pairs = ingredients.map { it.nutrientsPer100g to it.estimatedGrams.coerceAtLeast(1.0) }
        val (_, basePer100g) = NutrientEngine.computeRecipePer100g(pairs)

        val extraOilG = preparationMethod.addedOilGramsPer100g
        if (extraOilG <= 0.0) {
            return basePer100g
        }

        val adjusted = LinkedHashMap<String, Double>(basePer100g)
        val extraCalories = extraOilG * 9.0
        val extraSatFat = NutrientEngine.round2(extraOilG * 0.15)
        val extraUnsatFat = NutrientEngine.round2(extraOilG * 0.85)
        val extraVitEMg = NutrientEngine.round2(extraOilG * 0.14)

        adjusted[NutrientKey.CALORIES.key] = NutrientEngine.round2(
            (adjusted[NutrientKey.CALORIES.key] ?: 0.0) + extraCalories
        )
        adjusted[NutrientKey.TOTAL_FAT.key] = NutrientEngine.round2(
            (adjusted[NutrientKey.TOTAL_FAT.key] ?: 0.0) + extraOilG
        )
        if (adjusted.containsKey(NutrientKey.SATURATED_FAT.key)) {
            adjusted[NutrientKey.SATURATED_FAT.key] = NutrientEngine.round2(
                (adjusted[NutrientKey.SATURATED_FAT.key] ?: 0.0) + extraSatFat
            )
        }
        if (adjusted.containsKey(NutrientKey.UNSATURATED_FAT.key)) {
            adjusted[NutrientKey.UNSATURATED_FAT.key] = NutrientEngine.round2(
                (adjusted[NutrientKey.UNSATURATED_FAT.key] ?: 0.0) + extraUnsatFat
            )
        }
        if (adjusted.containsKey(NutrientKey.VITAMIN_E.key)) {
            adjusted[NutrientKey.VITAMIN_E.key] = NutrientEngine.round2(
                (adjusted[NutrientKey.VITAMIN_E.key] ?: 0.0) + extraVitEMg
            )
        }
        return adjusted
    }

    fun validateBarcodeFormat(raw: String): Pair<Boolean, String> {
        val cleaned = raw.trim().replace(Regex("[\\s\\-]"), "")
        if (!cleaned.matches(Regex("^\\d{6,14}$"))) {
            return false to "INVALID"
        }
        val formatName = when (cleaned.length) {
            8 -> "EAN-8"
            12 -> "UPC-A"
            13 -> "EAN-13"
            14 -> "GTIN-14"
            else -> "UPC/EAN"
        }
        return true to formatName
    }
}
