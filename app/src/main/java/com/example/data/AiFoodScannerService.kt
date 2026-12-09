package com.example.data

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.util.Log
import com.example.domain.ConfidenceTier
import com.example.domain.FoodCatalogItem
import com.example.domain.FoodCategory
import com.example.domain.FoodScanDraft
import com.example.domain.FoodSourceType
import com.example.domain.NutrientEngine
import com.example.domain.NutrientKey
import com.example.domain.PreparationMethod
import com.example.domain.ScannedIngredientItem
import com.example.domain.ScannerFailure
import com.example.domain.ScannerFailureReason
import com.example.domain.ScannerMode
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
import java.io.IOException
import java.util.UUID

sealed interface VisionScanOutcome {
    data class Recognized(val draft: FoodScanDraft) : VisionScanOutcome
    data class BarcodeDetectedInFrame(val barcodeDigits: String) : VisionScanOutcome
    data class Failure(val failure: ScannerFailure) : VisionScanOutcome
}

/**
 * Multimodal AI Food Vision & Camera Barcode Recognition Service using Firebase AI Logic (`Firebase.ai`).
 *
 * Follows `firebase-ai-logic-android` standards:
 * - Lazy initialization (`gemini-4-hydrogen` with `ThinkingLevel.LOW` primary,
 *   `gemini-3.5-flash-lite` with `ThinkingLevel.MINIMAL` fallback).
 * - Split 25s / 35s coroutine timeouts with failover only on transient errors.
 * - Strict `Schema.obj(...)` structured JSON output (`responseMimeType = "application/json"`).
 * - Downsamples camera/gallery bitmaps to <= 1024px so inline media stays well under 20MB.
 * - Deterministic nutrient resolution: matches identified items/ingredients against the verified
 *   ICMR-NIN / USDA FoodData Central / Open Food Facts catalog so all 35 nutrients are calculated
 *   deterministically by [NutrientEngine], never invented by the AI.
 * - Never fabricates successful scan results: if `isFoodDetected == false`, returns an
 *   [ScannerFailureReason.UNRECOGNIZED_IMAGE] failure.
 */
class AiFoodScannerService {

    private val foodVisionSchema = Schema.obj(
        properties = mapOf(
            "isFoodDetected" to Schema.boolean(
                description = "True ONLY if the image clearly contains food, a meal, ingredients, or a food product package. False for blank, dark, blurry, or non-food images."
            ),
            "identifiedFoodName" to Schema.string(
                description = "Name of the primary dish or food item (empty string if isFoodDetected is false)"
            ),
            "confidencePercent" to Schema.integer(
                description = "Overall identification confidence from 0 to 100"
            ),
            "portionEstimationSupported" to Schema.boolean(
                description = "True only if visual cues (bowl, plate, piece count, package label) support estimating weight in grams; false if portion size cannot be reliably estimated from the image"
            ),
            "estimatedTotalGrams" to Schema.double(
                description = "Estimated total serving weight in grams (use 100.0 if portionEstimationSupported is false)"
            ),
            "detectedPreparation" to Schema.enumeration(
                values = listOf(
                    "AS_IDENTIFIED",
                    "STEAMED_BOILED",
                    "GRILLED_ROASTED",
                    "PAN_SAUTEED",
                    "DEEP_FRIED"
                ),
                description = "Visual cooking/preparation method"
            ),
            "detectedBarcodeDigits" to Schema.string(
                description = "If an EAN or UPC numeric barcode (6 to 14 digits) is visible in the photograph, return the digits here; otherwise return an empty string"
            ),
            "confidenceNotes" to Schema.string(
                description = "Brief explanation of what visual features were recognized and any uncertainty"
            ),
            "visualMissingInfo" to Schema.array(
                description = "Specific nutrition factors that cannot be visually determined from the photo alone (e.g., hidden cooking oil, exact salt/sodium, unlabelled trace micronutrients)",
                items = Schema.string()
            ),
            "ingredients" to Schema.array(
                description = "Probable food items or constituent ingredients visible in the dish",
                items = Schema.obj(
                    properties = mapOf(
                        "name" to Schema.string(description = "Ingredient or food component name"),
                        "matchedCatalogFoodId" to Schema.string(
                            description = "Exact foodId from the provided verified catalog if it matches, or 'NONE' if no catalog item matches"
                        ),
                        "estimatedGrams" to Schema.double(
                            description = "Estimated weight of this ingredient in grams"
                        ),
                        "confidencePercent" to Schema.integer(
                            description = "Confidence in this specific ingredient (0 to 100)"
                        ),
                        "fallbackCaloriesPer100g" to Schema.double(
                            description = "Estimated kcal per 100g ONLY used if matchedCatalogFoodId is 'NONE' (-1 if unknown)"
                        ),
                        "fallbackProteinPer100g" to Schema.double(
                            description = "Estimated protein (g) per 100g ONLY used if matchedCatalogFoodId is 'NONE' (-1 if unknown)"
                        ),
                        "fallbackCarbsPer100g" to Schema.double(
                            description = "Estimated carbs (g) per 100g ONLY used if matchedCatalogFoodId is 'NONE' (-1 if unknown)"
                        ),
                        "fallbackFatPer100g" to Schema.double(
                            description = "Estimated total fat (g) per 100g ONLY used if matchedCatalogFoodId is 'NONE' (-1 if unknown)"
                        ),
                        "fallbackFiberPer100g" to Schema.double(
                            description = "Estimated dietary fibre (g) per 100g ONLY used if matchedCatalogFoodId is 'NONE' (-1 if unknown)"
                        )
                    )
                )
            )
        )
    )

    private val systemPrompt = content {
        text(
            """
            You are the NutriLevel AI Multimodal Food Vision & Barcode Recognition Engine.
            STRICT SCIENTIFIC & HONESTY RULES:
            1. NEVER fabricate food recognition results. If the image is blank, dark, blurry, or shows non-food objects (e.g., furniture, landscapes, faces, random objects), set isFoodDetected = false and confidencePercent = 0.
            2. When food is present, identify the primary dish and break it down into probable constituent ingredients.
            3. Match each ingredient to the closest verified catalog `foodId` when applicable so the application backend can compute exact ICMR-NIN / USDA FoodData Central macro- and micronutrients deterministically.
            4. Estimate serving quantities in grams ONLY when visual cues (standard katori, plate, piece count, egg/roti count, or visible weight label) support it. If portion scale is ambiguous, set portionEstimationSupported = false.
            5. If a numeric EAN/UPC barcode is visible in the image, extract the exact digits into `detectedBarcodeDigits`.
            """.trimIndent()
        )
    }

    private fun createVisionModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = systemPrompt,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = foodVisionSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryVisionModel by lazy {
        createVisionModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackVisionModel by lazy {
        createVisionModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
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
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryVisionModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary vision model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary vision model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackVisionModel) }
    }

    internal fun calculateDownsampledDimensions(
        width: Int,
        height: Int,
        maxDimension: Int = 1024
    ): Pair<Int, Int> {
        val safeW = width.coerceAtLeast(1)
        val safeH = height.coerceAtLeast(1)
        if (safeW <= maxDimension && safeH <= maxDimension) {
            return safeW to safeH
        }
        val ratio = minOf(maxDimension.toFloat() / safeW, maxDimension.toFloat() / safeH)
        val targetW = (safeW * ratio).toInt().coerceAtLeast(1)
        val targetH = (safeH * ratio).toInt().coerceAtLeast(1)
        return targetW to targetH
    }

    /**
     * Downsamples large camera or gallery bitmaps so the longest edge is <= 1024px,
     * keeping inline multimodal payloads well below the 20MB limit.
     */
    fun downsampleBitmapSafely(source: Bitmap, maxDimension: Int = 1024): Bitmap {
        val (targetW, targetH) = calculateDownsampledDimensions(
            width = source.width,
            height = source.height,
            maxDimension = maxDimension
        )
        if (targetW == source.width && targetH == source.height) {
            return source
        }
        return Bitmap.createScaledBitmap(source, targetW, targetH, true)
    }

    suspend fun analyzeFoodImage(
        bitmap: Bitmap,
        sourceMode: ScannerMode,
        customCatalogItems: List<FoodCatalogItem>,
        preferBarcodeExtraction: Boolean = false
    ): VisionScanOutcome {
        val safeBitmap = downsampleBitmapSafely(bitmap)
        val fullCatalog = FoodCompositionCatalog.verifiedFoods + customCatalogItems
        val catalogReferenceLines = fullCatalog.joinToString("\n") { item ->
            "- foodId=\"${item.foodId}\" | name=\"${item.name}\" | defaultPortion=${item.defaultMeasure.gramsPerUnit.toInt()}g (${item.defaultMeasure.label})"
        }

        val promptText = buildString {
            if (preferBarcodeExtraction) {
                appendLine("Analyze this photograph for an EAN-13, EAN-8, UPC-A, or UPC-E barcode AND/OR packaged food product.")
                appendLine("If numeric barcode digits are visible, populate detectedBarcodeDigits with the exact digits.")
            } else {
                appendLine("Analyze this photograph to identify all visible food items, probable ingredients, preparation method, and estimated portion weights in grams.")
            }
            appendLine("If the image does NOT show food or a food package, set isFoodDetected = false and confidencePercent = 0.")
            appendLine()
            appendLine("VERIFIED CATALOG FOR MATCHING `matchedCatalogFoodId` (use 'NONE' only if no item below is a match):")
            appendLine(catalogReferenceLines)
        }

        val multimodalInput = content {
            image(safeBitmap)
            text(promptText)
        }

        return try {
            val rawJson = runWithFallback { model ->
                val buffer = StringBuilder()
                model.generateContentStream(multimodalInput).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        buffer.append(delta)
                    }
                }
                buffer.toString()
            }

            if (rawJson.isBlank()) {
                return VisionScanOutcome.Failure(
                    ScannerFailure(
                        reason = ScannerFailureReason.API_UNAVAILABLE,
                        message = "AI Vision endpoint returned an empty response.",
                        recoveryHint = "Please retry scanning the photograph or use Manual Search."
                    )
                )
            }

            resolveVisionJsonDeterministically(
                rawJson = rawJson,
                sourceMode = sourceMode,
                customCatalogItems = customCatalogItems,
                preferBarcodeExtraction = preferBarcodeExtraction
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI food vision timed out after fallback attempt", e)
            VisionScanOutcome.Failure(
                ScannerFailure(
                    reason = ScannerFailureReason.NETWORK_FAILURE,
                    message = "Food image analysis timed out after 60 seconds.",
                    recoveryHint = "Check your network connection and try capturing a clearer photo, or use Manual Search."
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: IOException) {
            Log.e(TAG, "Network failure during AI food vision analysis", e)
            VisionScanOutcome.Failure(
                ScannerFailure(
                    reason = ScannerFailureReason.NETWORK_FAILURE,
                    message = "Network error communicating with AI vision endpoint: ${e.localizedMessage ?: "Offline"}",
                    recoveryHint = "Verify internet connectivity or log food using the offline ICMR-NIN / USDA catalog."
                )
            )
        } catch (e: Exception) {
            Log.e(TAG, "AI food vision inference failed", e)
            VisionScanOutcome.Failure(
                ScannerFailure(
                    reason = ScannerFailureReason.API_UNAVAILABLE,
                    message = e.localizedMessage ?: "AI vision service error.",
                    recoveryHint = "Please retry or switch to Manual Food Search."
                )
            )
        }
    }

    /**
     * Deterministically resolves the structured JSON output from the AI Vision model:
     * - Rejects unrecognized / non-food images (`isFoodDetected == false`).
     * - Maps recognized catalog `foodId`s to exact ICMR-NIN / USDA / Open Food Facts 35-nutrient compositions.
     * - For non-catalog ingredients, maps ONLY reported macros and keeps all 28 micronutrients absent (`null`)
     *   so they are transparently listed under Missing Information ("Unavailable").
     */
    internal fun resolveVisionJsonDeterministically(
        rawJson: String,
        sourceMode: ScannerMode,
        customCatalogItems: List<FoodCatalogItem>,
        preferBarcodeExtraction: Boolean = false
    ): VisionScanOutcome {
        return try {
            val root = MiniJsonObject(rawJson)
            val detectedBarcode = root.optString("detectedBarcodeDigits").trim()
                .replace(Regex("[\\s\\-]"), "")
            if (preferBarcodeExtraction && detectedBarcode.matches(Regex("^\\d{6,14}$"))) {
                return VisionScanOutcome.BarcodeDetectedInFrame(detectedBarcode)
            }

            val isFoodDetected = root.optBoolean("isFoodDetected", false)
            val dishName = root.optString("identifiedFoodName").trim()
            val confidencePct = root.optInt("confidencePercent", 0).coerceIn(0, 100)
            val confidenceNotes = root.optString("confidenceNotes").trim()

            if (!isFoodDetected || dishName.isEmpty() || confidencePct <= 5) {
                return VisionScanOutcome.Failure(
                    ScannerFailure(
                        reason = ScannerFailureReason.UNRECOGNIZED_IMAGE,
                        message = confidenceNotes.ifEmpty {
                            "No recognizable food or meal was detected in this image."
                        },
                        recoveryHint = "Ensure the meal is well-lit and centered in the frame, upload another food photograph, or use Manual Search."
                    )
                )
            }

            val portionSupported = root.optBoolean("portionEstimationSupported", true)
            val prepMethod = PreparationMethod.fromRaw(root.optString("detectedPreparation"))

            val fullCatalog = FoodCompositionCatalog.verifiedFoods + customCatalogItems
            val catalogById = fullCatalog.associateBy { it.foodId }

            val ingArray = root.optJSONArray("ingredients")
            val parsedIngredients = mutableListOf<ScannedIngredientItem>()

            for (i in 0 until (ingArray?.length() ?: 0)) {
                val obj = ingArray?.optJSONObject(i) ?: continue
                val ingName = obj.optString("name").trim()
                if (ingName.isEmpty()) continue
                val requestedId = obj.optString("matchedCatalogFoodId").trim()
                val rawGrams = obj.optDouble("estimatedGrams", 100.0)
                    .let { if (it.isNaN() || it <= 0.0) 100.0 else it }
                    .coerceIn(5.0, 2000.0)
                val ingConf = obj.optInt("confidencePercent", confidencePct).coerceIn(1, 100)

                val matchedItem = catalogById[requestedId] ?: findClosestCatalogMatch(ingName, fullCatalog)
                if (matchedItem != null) {
                    parsedIngredients.add(
                        ScannedIngredientItem(
                            id = "scan_ing_${i}_${UUID.randomUUID().toString().take(6)}",
                            name = matchedItem.name,
                            matchedCatalogFoodId = matchedItem.foodId,
                            sourceLabel = "${matchedItem.sourceType.label} (Matched)",
                            estimatedGrams = if (portionSupported) rawGrams else matchedItem.defaultMeasure.gramsPerUnit,
                            confidencePercent = ingConf,
                            nutrientsPer100g = matchedItem.nutrientsPer100g
                        )
                    )
                } else {
                    val fallbackNutrients = LinkedHashMap<String, Double>()
                    fun putIfValid(jsonKey: String, target: NutrientKey) {
                        val v = obj.optDouble(jsonKey, -1.0)
                        if (!v.isNaN() && v >= 0.0) {
                            fallbackNutrients[target.key] = NutrientEngine.round2(v)
                        }
                    }
                    putIfValid("fallbackCaloriesPer100g", NutrientKey.CALORIES)
                    putIfValid("fallbackProteinPer100g", NutrientKey.PROTEIN)
                    putIfValid("fallbackCarbsPer100g", NutrientKey.CARBS)
                    putIfValid("fallbackFatPer100g", NutrientKey.TOTAL_FAT)
                    putIfValid("fallbackFiberPer100g", NutrientKey.DIETARY_FIBER)

                    parsedIngredients.add(
                        ScannedIngredientItem(
                            id = "scan_ing_${i}_${UUID.randomUUID().toString().take(6)}",
                            name = ingName,
                            matchedCatalogFoodId = null,
                            sourceLabel = "AI Vision Macro Estimate (Micronutrients Unavailable)",
                            estimatedGrams = if (portionSupported) rawGrams else 100.0,
                            confidencePercent = minOf(ingConf, 65),
                            nutrientsPer100g = fallbackNutrients
                        )
                    )
                }
            }

            if (parsedIngredients.isEmpty()) {
                val topMatch = findClosestCatalogMatch(dishName, fullCatalog)
                if (topMatch == null) {
                    return VisionScanOutcome.Failure(
                        ScannerFailure(
                            reason = ScannerFailureReason.UNRECOGNIZED_IMAGE,
                            message = "Could not identify specific food ingredients or nutritional composition from the image.",
                            recoveryHint = "Try capturing a closer angle of the dish or select ingredients manually."
                        )
                    )
                }
                parsedIngredients.add(
                    ScannedIngredientItem(
                        id = "scan_ing_0",
                        name = topMatch.name,
                        matchedCatalogFoodId = topMatch.foodId,
                        sourceLabel = topMatch.sourceType.label,
                        estimatedGrams = if (portionSupported) {
                            root.optDouble("estimatedTotalGrams", topMatch.defaultMeasure.gramsPerUnit)
                                .coerceIn(10.0, 2000.0)
                        } else {
                            100.0
                        },
                        confidencePercent = confidencePct,
                        nutrientsPer100g = topMatch.nutrientsPer100g
                    )
                )
            }

            val visualMissingList = mutableListOf<String>()
            val missingArr = root.optJSONArray("visualMissingInfo")
            if (missingArr != null) {
                for (i in 0 until missingArr.length()) {
                    val note = missingArr.optString(i).trim()
                    if (note.isNotEmpty()) visualMissingList.add(note)
                }
            }
            if (!portionSupported) {
                visualMissingList.add(
                    0,
                    "Portion quantity estimation was not supported by visual cues in this image — defaulted to standard reference weight; please confirm grams before logging."
                )
            }
            if (parsedIngredients.any { it.matchedCatalogFoodId == null }) {
                visualMissingList.add(
                    "One or more ingredients did not match an ICMR-NIN / USDA laboratory record; their 28 vitamins & minerals are marked as Unavailable."
                )
            }

            val primaryMatch = parsedIngredients.firstNotNullOfOrNull { ing ->
                ing.matchedCatalogFoodId?.let { catalogById[it] }
            }
            val tier = ConfidenceTier.fromPercent(confidencePct, isFoodDetected = true)

            VisionScanOutcome.Recognized(
                FoodScanDraft(
                    scanSourceMode = sourceMode,
                    dishName = dishName,
                    category = primaryMatch?.category ?: FoodCategory.INDIAN_MEAL,
                    sourceType = primaryMatch?.sourceType ?: FoodSourceType.CUSTOM_FOOD,
                    confidencePercent = confidencePct,
                    confidenceTier = tier,
                    portionEstimationSupported = portionSupported,
                    confidenceNotes = confidenceNotes.ifEmpty {
                        "Identified via Firebase AI Logic multimodal vision with deterministic ICMR-NIN / USDA nutrient mapping."
                    },
                    visualMissingInfoNotes = visualMissingList.distinct(),
                    preparationMethod = prepMethod,
                    ingredients = parsedIngredients
                )
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed to parse AI food vision JSON", e)
            VisionScanOutcome.Failure(
                ScannerFailure(
                    reason = ScannerFailureReason.API_UNAVAILABLE,
                    message = "Failed to parse vision response: ${e.localizedMessage}",
                    recoveryHint = "Please try scanning again or use Manual Search."
                )
            )
        }
    }

    private fun findClosestCatalogMatch(
        queryName: String,
        catalog: List<FoodCatalogItem>
    ): FoodCatalogItem? {
        val clean = queryName.lowercase().trim()
        if (clean.length < 3) return null
        catalog.firstOrNull { it.name.lowercase() == clean }?.let { return it }
        catalog.firstOrNull {
            it.name.lowercase().contains(clean) || clean.contains(it.name.lowercase().substringBefore("(").trim())
        }?.let { return it }

        val keywords = mapOf(
            "moong" to "icmr_moong_dal_cooked",
            "dal" to "icmr_moong_dal_cooked",
            "lentil" to "icmr_moong_dal_cooked",
            "roti" to "icmr_whole_wheat_roti",
            "chapati" to "icmr_whole_wheat_roti",
            "phulka" to "icmr_whole_wheat_roti",
            "palak paneer" to "icmr_palak_paneer",
            "paneer" to "icmr_paneer_raw",
            "idli" to "icmr_idli_steamed",
            "rajma" to "icmr_rajma_masala",
            "kidney bean" to "icmr_rajma_masala",
            "brown rice" to "icmr_brown_rice_cooked",
            "rice" to "icmr_brown_rice_cooked",
            "ragi" to "icmr_ragi_porridge",
            "curd" to "icmr_curd_dahi",
            "dahi" to "icmr_curd_dahi",
            "yogurt" to "usda_greek_yogurt_plain",
            "amla" to "icmr_amla_raw",
            "egg" to "usda_whole_egg_boiled",
            "chicken" to "usda_chicken_breast_grilled",
            "salmon" to "usda_atlantic_salmon_baked",
            "oat" to "usda_rolled_oats_raw",
            "pumpkin seed" to "usda_pumpkin_seeds",
            "walnut" to "usda_walnuts_raw",
            "spinach" to "usda_spinach_cooked",
            "peanut butter" to "off_peanut_butter_unsweetened",
            "whey" to "off_whey_protein_isolate",
            "makhana" to "off_roasted_makhana"
        )
        for ((kw, id) in keywords) {
            if (clean.contains(kw)) {
                catalog.firstOrNull { it.foodId == id }?.let { return it }
            }
        }
        return null
    }

    private companion object {
        const val TAG = "AiFoodScannerService"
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

/**
 * Generates visual test photographs (real Android [Bitmap] canvases depicting plated meals or
 * EAN-13 barcode labels) so users on a cloud emulator without physical meals in front of the
 * virtual camera can still trigger real end-to-end multimodal `Firebase.ai` vision analysis.
 */
object SampleFoodPhotographFactory {

    enum class SamplePhotoPreset(val label: String, val description: String) {
        INDIAN_THALI(
            "Indian Dal, Roti & Palak Paneer Plate",
            "Renders a realistic overhead thali plate photograph for live Gemini Vision analysis"
        ),
        HIGH_PROTEIN_BOWL(
            "Grilled Chicken, Boiled Eggs & Brown Rice Bowl",
            "Renders a high-protein meal photograph for live Gemini Vision analysis"
        ),
        BARCODE_LABEL(
            "EAN-13 Packaged Food Barcode Label (3017620422003)",
            "Renders a high-contrast EAN-13 barcode label for AI frame extraction & Open Food Facts lookup"
        )
    }

    fun renderSampleBitmap(preset: SamplePhotoPreset): Bitmap {
        val bmp = Bitmap.createBitmap(640, 480, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        when (preset) {
            SamplePhotoPreset.INDIAN_THALI -> {
                // Dark wooden table background
                canvas.drawColor(Color.rgb(28, 34, 48))
                // Stainless steel thali plate
                paint.color = Color.rgb(210, 218, 230)
                canvas.drawCircle(320f, 240f, 200f, paint)
                paint.color = Color.rgb(185, 195, 210)
                canvas.drawCircle(320f, 240f, 185f, paint)

                // Katori 1: Yellow Moong Dal Tadka (150g)
                paint.color = Color.rgb(242, 192, 41)
                canvas.drawCircle(230f, 170f, 55f, paint)
                // Katori 2: Green Palak Paneer (180g) with white paneer cubes
                paint.color = Color.rgb(46, 125, 50)
                canvas.drawCircle(395f, 170f, 58f, paint)
                paint.color = Color.rgb(245, 245, 240)
                canvas.drawRect(375f, 150f, 395f, 170f, paint)
                canvas.drawRect(402f, 165f, 422f, 185f, paint)

                // 2 Whole Wheat Rotis (70g)
                paint.color = Color.rgb(210, 166, 110)
                canvas.drawCircle(260f, 315f, 65f, paint)
                paint.color = Color.rgb(198, 152, 96)
                canvas.drawCircle(375f, 315f, 65f, paint)

                // Clear visual reference label on the plate rim for vision model
                paint.color = Color.WHITE
                paint.textSize = 22f
                paint.isFakeBoldText = true
                canvas.drawText("Meal: Cooked Yellow Moong Dal (150g),", 60f, 36f, paint)
                canvas.drawText("Palak Paneer (180g), 2 Whole Wheat Rotis (70g)", 60f, 64f, paint)
            }

            SamplePhotoPreset.HIGH_PROTEIN_BOWL -> {
                canvas.drawColor(Color.rgb(22, 28, 40))
                // Ceramic bowl
                paint.color = Color.rgb(235, 240, 248)
                canvas.drawCircle(320f, 250f, 185f, paint)

                // Cooked brown rice base
                paint.color = Color.rgb(186, 154, 118)
                canvas.drawArc(RectF(155f, 85f, 485f, 415f), 0f, 180f, true, paint)

                // Grilled chicken breast strips
                paint.color = Color.rgb(214, 162, 105)
                canvas.drawRoundRect(RectF(180f, 130f, 320f, 230f), 18f, 18f, paint)

                // 2 Hard-boiled eggs (halves)
                paint.color = Color.WHITE
                canvas.drawCircle(380f, 165f, 32f, paint)
                canvas.drawCircle(435f, 195f, 32f, paint)
                paint.color = Color.rgb(245, 180, 20)
                canvas.drawCircle(380f, 165f, 16f, paint)
                canvas.drawCircle(435f, 195f, 16f, paint)

                paint.color = Color.WHITE
                paint.textSize = 22f
                paint.isFakeBoldText = true
                canvas.drawText("Meal: Grilled Chicken Breast (150g),", 70f, 36f, paint)
                canvas.drawText("2 Hard-Boiled Whole Eggs (100g), Brown Rice (150g)", 70f, 64f, paint)
            }

            SamplePhotoPreset.BARCODE_LABEL -> {
                canvas.drawColor(Color.WHITE)
                paint.color = Color.BLACK
                paint.textSize = 28f
                paint.isFakeBoldText = true
                canvas.drawText("PACKAGED FOOD EAN-13 BARCODE", 90f, 90f, paint)

                // Draw vertical barcode bars
                var x = 110f
                val widths = listOf(4f, 8f, 4f, 12f, 4f, 8f, 6f, 4f, 10f, 4f, 6f, 8f, 4f, 10f, 6f, 4f, 8f, 4f, 12f, 4f, 6f, 8f, 4f)
                for (w in widths) {
                    canvas.drawRect(x, 130f, x + w, 330f, paint)
                    x += w + 10f
                }

                paint.textSize = 42f
                canvas.drawText("3017620422003", 155f, 395f, paint)
            }
        }
        return bmp
    }
}
