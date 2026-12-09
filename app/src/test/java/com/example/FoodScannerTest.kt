package com.example

import com.example.data.AiFoodScannerService
import com.example.data.BarcodeLookupOutcome
import com.example.data.ExternalFoodApiClient
import com.example.data.FoodCompositionCatalog
import com.example.data.SampleFoodPhotographFactory
import com.example.data.VisionScanOutcome
import com.example.domain.ConfidenceTier
import com.example.domain.NutrientKey
import com.example.domain.PreparationMethod
import com.example.domain.ScannerCalculationEngine
import com.example.domain.ScannerFailureReason
import com.example.domain.ScannerMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FoodScannerTest {

    private val scannerService = AiFoodScannerService()
    private val externalClient = ExternalFoodApiClient()

    @Test
    fun `sample food photograph presets and bitmap downsampling dimensions stay safely under 1024px`() {
        assertEquals(3, SampleFoodPhotographFactory.SamplePhotoPreset.entries.size)

        // Verify a 640x480 photograph stays unchanged
        val (sameW, sameH) = scannerService.calculateDownsampledDimensions(640, 480, maxDimension = 1024)
        assertEquals(640, sameW)
        assertEquals(480, sameH)

        // Verify an oversized 3000x2000 camera photograph downsamples proportionally to <= 1024px
        val (downW, downH) = scannerService.calculateDownsampledDimensions(3000, 2000, maxDimension = 1024)
        assertEquals(1024, downW)
        assertEquals(682, downH)
        assertTrue(downW <= 1024 && downH <= 1024)
    }

    @Test
    fun `multimodal AI vision recognition resolves Indian Thali ingredients deterministically to ICMR-NIN nutrients`() {
        val sampleVisionJson = """
            {
              "isFoodDetected": true,
              "identifiedFoodName": "North Indian Moong Dal, Palak Paneer & Roti Plate",
              "confidencePercent": 91,
              "portionEstimationSupported": true,
              "estimatedTotalGrams": 400.0,
              "detectedPreparation": "AS_IDENTIFIED",
              "detectedBarcodeDigits": "",
              "confidenceNotes": "Recognized yellow lentil bowl (150g), spinach paneer curry (180g), and 2 whole wheat rotis (70g).",
              "visualMissingInfo": [
                "Exact sodium added during home cooking cannot be visually measured."
              ],
              "ingredients": [
                {
                  "name": "Cooked Yellow Moong Dal (Tadka)",
                  "matchedCatalogFoodId": "icmr_moong_dal_cooked",
                  "estimatedGrams": 150.0,
                  "confidencePercent": 93,
                  "fallbackCaloriesPer100g": -1,
                  "fallbackProteinPer100g": -1,
                  "fallbackCarbsPer100g": -1,
                  "fallbackFatPer100g": -1,
                  "fallbackFiberPer100g": -1
                },
                {
                  "name": "Palak Paneer",
                  "matchedCatalogFoodId": "icmr_palak_paneer",
                  "estimatedGrams": 180.0,
                  "confidencePercent": 90,
                  "fallbackCaloriesPer100g": -1,
                  "fallbackProteinPer100g": -1,
                  "fallbackCarbsPer100g": -1,
                  "fallbackFatPer100g": -1,
                  "fallbackFiberPer100g": -1
                },
                {
                  "name": "Whole Wheat Roti",
                  "matchedCatalogFoodId": "icmr_whole_wheat_roti",
                  "estimatedGrams": 70.0,
                  "confidencePercent": 92,
                  "fallbackCaloriesPer100g": -1,
                  "fallbackProteinPer100g": -1,
                  "fallbackCarbsPer100g": -1,
                  "fallbackFatPer100g": -1,
                  "fallbackFiberPer100g": -1
                }
              ]
            }
        """.trimIndent()

        val outcome = scannerService.resolveVisionJsonDeterministically(
            rawJson = sampleVisionJson,
            sourceMode = ScannerMode.CAMERA,
            customCatalogItems = emptyList()
        )
        assertTrue(outcome is VisionScanOutcome.Recognized)
        val draft = (outcome as VisionScanOutcome.Recognized).draft

        assertEquals(ConfidenceTier.HIGH, draft.confidenceTier)
        assertEquals(91, draft.confidencePercent)
        assertEquals(400.0, draft.effectiveTotalGrams, 0.1)
        assertEquals(3, draft.ingredients.size)

        // Expected deterministic calories:
        // 150g Moong Dal (1.5 * 116 = 174 kcal) + 180g Palak Paneer (1.8 * 162 = 291.6 kcal) + 70g Roti (0.7 * 264 = 184.8 kcal) = 650.4 kcal
        assertEquals(650, draft.estimatedCalories)
        assertTrue("Iron micronutrient must be present from ICMR-NIN composition", draft.computedScaledNutrients[NutrientKey.IRON.key]!! > 6.0)
        assertTrue("Biotin (B7) micronutrient must be present", draft.computedScaledNutrients[NutrientKey.VITAMIN_B7.key]!! > 15.0)
    }

    @Test
    fun `preparation method adjustments and ingredient edits recalculate nutrition deterministically`() {
        val chicken = FoodCompositionCatalog.findById("usda_chicken_breast_grilled")!! // 165 kcal, 3.6g fat per 100g
        val rice = FoodCompositionCatalog.findById("icmr_brown_rice_cooked")!! // 123 kcal, 1.0g fat per 100g

        val json = """
            {
              "isFoodDetected": true,
              "identifiedFoodName": "Chicken & Brown Rice Bowl",
              "confidencePercent": 85,
              "portionEstimationSupported": true,
              "estimatedTotalGrams": 200.0,
              "detectedPreparation": "STEAMED_BOILED",
              "detectedBarcodeDigits": "",
              "confidenceNotes": "Clear overhead bowl view.",
              "visualMissingInfo": [],
              "ingredients": [
                {
                  "name": "Chicken Breast",
                  "matchedCatalogFoodId": "usda_chicken_breast_grilled",
                  "estimatedGrams": 100.0,
                  "confidencePercent": 88,
                  "fallbackCaloriesPer100g": -1,
                  "fallbackProteinPer100g": -1,
                  "fallbackCarbsPer100g": -1,
                  "fallbackFatPer100g": -1,
                  "fallbackFiberPer100g": -1
                },
                {
                  "name": "Brown Rice",
                  "matchedCatalogFoodId": "icmr_brown_rice_cooked",
                  "estimatedGrams": 100.0,
                  "confidencePercent": 84,
                  "fallbackCaloriesPer100g": -1,
                  "fallbackProteinPer100g": -1,
                  "fallbackCarbsPer100g": -1,
                  "fallbackFatPer100g": -1,
                  "fallbackFiberPer100g": -1
                }
              ]
            }
        """.trimIndent()

        val baseDraft = (scannerService.resolveVisionJsonDeterministically(json, ScannerMode.IMAGE_UPLOAD, emptyList()) as VisionScanOutcome.Recognized).draft
        // 100g chicken (165 kcal) + 100g brown rice (123 kcal) = 288 kcal
        assertEquals(288, baseDraft.estimatedCalories)

        // Switching to PAN_SAUTEED (+5g oil / +45 kcal per 100g -> for 200g total dish, +90 kcal and +10g fat)
        val sauteedDraft = baseDraft.copy(preparationMethod = PreparationMethod.PAN_SAUTEED)
        assertEquals(378, sauteedDraft.estimatedCalories)
        assertEquals(baseDraft.estimatedFatG + 10.0, sauteedDraft.estimatedFatG, 0.1)

        // Removing Brown Rice leaves 100g Chicken Breast (165 kcal)
        val chickenOnlyDraft = baseDraft.copy(ingredients = listOf(baseDraft.ingredients.first()))
        assertEquals(100.0, chickenOnlyDraft.effectiveTotalGrams, 0.1)
        assertEquals(165, chickenOnlyDraft.estimatedCalories)
    }

    @Test
    fun `unrecognized non-food image and low-confidence recognition are handled without fabricating results`() {
        val unrecognizedJson = """
            {
              "isFoodDetected": false,
              "identifiedFoodName": "",
              "confidencePercent": 0,
              "portionEstimationSupported": false,
              "estimatedTotalGrams": 0.0,
              "detectedPreparation": "AS_IDENTIFIED",
              "detectedBarcodeDigits": "",
              "confidenceNotes": "The photograph shows a wooden desk and keyboard with no food items.",
              "visualMissingInfo": [],
              "ingredients": []
            }
        """.trimIndent()

        val outcome = scannerService.resolveVisionJsonDeterministically(
            rawJson = unrecognizedJson,
            sourceMode = ScannerMode.CAMERA,
            customCatalogItems = emptyList()
        )
        assertTrue("Non-food photo must fail with UNRECOGNIZED_IMAGE, never fabricated", outcome is VisionScanOutcome.Failure)
        val failure = (outcome as VisionScanOutcome.Failure).failure
        assertEquals(ScannerFailureReason.UNRECOGNIZED_IMAGE, failure.reason)

        // Low-confidence + unsupported portion estimation
        val lowConfJson = """
            {
              "isFoodDetected": true,
              "identifiedFoodName": "Mixed Curry",
              "confidencePercent": 42,
              "portionEstimationSupported": false,
              "estimatedTotalGrams": 100.0,
              "detectedPreparation": "AS_IDENTIFIED",
              "detectedBarcodeDigits": "",
              "confidenceNotes": "Dim lighting makes portion depth uncertain.",
              "visualMissingInfo": ["Uncertain gravy ingredients"],
              "ingredients": [
                {
                  "name": "Mystery Curry Base",
                  "matchedCatalogFoodId": "NONE",
                  "estimatedGrams": 120.0,
                  "confidencePercent": 42,
                  "fallbackCaloriesPer100g": 140.0,
                  "fallbackProteinPer100g": 5.0,
                  "fallbackCarbsPer100g": 12.0,
                  "fallbackFatPer100g": 8.0,
                  "fallbackFiberPer100g": -1
                }
              ]
            }
        """.trimIndent()

        val lowConfOutcome = scannerService.resolveVisionJsonDeterministically(
            rawJson = lowConfJson,
            sourceMode = ScannerMode.CAMERA,
            customCatalogItems = emptyList()
        ) as VisionScanOutcome.Recognized

        assertTrue(lowConfOutcome.draft.isLowConfidence)
        assertEquals(ConfidenceTier.LOW, lowConfOutcome.draft.confidenceTier)
        assertFalse(lowConfOutcome.draft.portionEstimationSupported)
        // Because fallbackFiberPer100g was -1 (unknown), fibre and all 28 micronutrients must be null / missing
        assertNull(lowConfOutcome.draft.estimatedFiberG)
        assertTrue(lowConfOutcome.draft.missingNutrients.contains(NutrientKey.DIETARY_FIBER))
        assertTrue(lowConfOutcome.draft.missingNutrients.contains(NutrientKey.IRON))
    }

    @Test
    fun `real EAN-13 and UPC-A barcode parsing extracts Open Food Facts product, serving size, ingredients, and allergens`() {
        val (validEan, formatEan) = ScannerCalculationEngine.validateBarcodeFormat("3017620422003")
        assertTrue(validEan)
        assertEquals("EAN-13", formatEan)

        val (validUpc, formatUpc) = ScannerCalculationEngine.validateBarcodeFormat("737628064502")
        assertTrue(validUpc)
        assertEquals("UPC-A", formatUpc)

        val (invalidCode, _) = ScannerCalculationEngine.validateBarcodeFormat("ABC-123")
        assertFalse(invalidCode)

        val realOffProductJson = """
            {
              "code": "3017620422003",
              "status": 1,
              "product": {
                "product_name": "Hazelnut Cocoa Spread",
                "brands": "Ferrero",
                "serving_size": "1 tbsp (15 g)",
                "serving_quantity": 15.0,
                "ingredients_text": "Sugar, palm oil, hazelnuts (13%), skimmed milk powder (8.7%), fat-reduced cocoa (7.4%), emulsifier: lecithins (soya), vanillin.",
                "allergens_tags": ["en:milk", "en:nuts", "en:soybeans"],
                "nutriscore_grade": "e",
                "nutriments": {
                  "energy-kcal_100g": 539.0,
                  "proteins_100g": 6.3,
                  "carbohydrates_100g": 57.5,
                  "fat_100g": 30.9,
                  "saturated-fat_100g": 10.6,
                  "sugars_100g": 56.3,
                  "sodium_100g": 0.041
                }
              }
            }
        """.trimIndent()

        val outcome = externalClient.parseOpenFoodFactsBarcodeJson(
            cleanedBarcode = "3017620422003",
            formatName = "EAN-13",
            jsonBody = realOffProductJson
        )
        assertTrue(outcome is BarcodeLookupOutcome.Found)
        val draft = (outcome as BarcodeLookupOutcome.Found).draft
        val pkg = draft.packagedBarcodeDetails
        assertNotNull(pkg)
        assertEquals("3017620422003", pkg!!.barcode)
        assertEquals("Ferrero", pkg.brand)
        assertEquals(15.0, pkg.servingGrams, 0.01)
        assertEquals(listOf("Milk", "Nuts", "Soybeans"), pkg.allergens)
        assertEquals("E", pkg.nutriScoreGrade)

        // 15g serving of 539 kcal/100g = 80.85 -> 81 kcal
        assertEquals(81, draft.estimatedCalories)
        // Unlisted Vitamin D or Iodine on the package label must remain in missingNutrients ("Unavailable")
        assertTrue(draft.missingNutrients.contains(NutrientKey.VITAMIN_D))
        assertTrue(draft.missingNutrients.contains(NutrientKey.IODINE))

        // Verify barcode not found handling (status: 0)
        val notFoundJson = """{ "code": "0000000000000", "status": 0, "status_verbose": "product not found" }"""
        val notFoundOutcome = externalClient.parseOpenFoodFactsBarcodeJson(
            cleanedBarcode = "0000000000000",
            formatName = "EAN-13",
            jsonBody = notFoundJson
        )
        assertTrue(notFoundOutcome is BarcodeLookupOutcome.Failure)
        val err = (notFoundOutcome as BarcodeLookupOutcome.Failure).failure
        assertEquals(ScannerFailureReason.BARCODE_NOT_FOUND, err.reason)
        assertEquals("0000000000000", err.failedBarcode)
    }
}
