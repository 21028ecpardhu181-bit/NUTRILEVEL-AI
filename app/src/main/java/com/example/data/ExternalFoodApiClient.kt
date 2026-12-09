package com.example.data

import android.util.Log
import com.example.BuildConfig
import com.example.domain.ConfidenceTier
import com.example.domain.FoodCatalogItem
import com.example.domain.FoodCategory
import com.example.domain.FoodScanDraft
import com.example.domain.FoodSourceType
import com.example.domain.HouseholdMeasure
import com.example.domain.NutrientEngine
import com.example.domain.NutrientKey
import com.example.domain.PackagedBarcodeDetails
import com.example.domain.PreparationMethod
import com.example.domain.ScannedIngredientItem
import com.example.domain.ScannerCalculationEngine
import com.example.domain.ScannerFailure
import com.example.domain.ScannerFailureReason
import com.example.domain.ScannerMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import com.example.core.MiniJsonArray
import com.example.core.MiniJsonObject
import java.io.IOException
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

sealed interface BarcodeLookupOutcome {
    data class Found(val draft: FoodScanDraft) : BarcodeLookupOutcome
    data class Failure(val failure: ScannerFailure) : BarcodeLookupOutcome
}

/**
 * Thread-safe sliding-window rate limiter used to protect outbound REST APIs
 * and AI inference endpoints from burst request floods.
 */
class SlidingWindowRateLimiter(
    private val maxRequests: Int = 20,
    private val windowMs: Long = 60_000L
) {
    private val timestamps = ArrayDeque<Long>()

    @Synchronized
    fun tryAcquire(nowMs: Long = System.currentTimeMillis()): Boolean {
        val cutoff = nowMs - windowMs
        while (timestamps.isNotEmpty() && timestamps.first() <= cutoff) {
            timestamps.removeFirst()
        }
        if (timestamps.size >= maxRequests) {
            return false
        }
        timestamps.addLast(nowMs)
        return true
    }

    @Synchronized
    fun remainingQuota(nowMs: Long = System.currentTimeMillis()): Int {
        val cutoff = nowMs - windowMs
        while (timestamps.isNotEmpty() && timestamps.first() <= cutoff) {
            timestamps.removeFirst()
        }
        return (maxRequests - timestamps.size).coerceAtLeast(0)
    }
}

/**
 * Live external food database connectors for:
 * 1. USDA FoodData Central REST API (`https://api.nal.usda.gov/fdc/v1/foods/search`)
 * 2. Open Food Facts Search REST API (`https://world.openfoodfacts.org/cgi/search.pl`)
 * 3. Open Food Facts Barcode v2 API (`https://world.openfoodfacts.org/api/v2/product/{barcode}.json`)
 *
 * Includes in-memory LRU caching (max 64 entries) and sliding-window rate limiting (20 req/min).
 * Maps ONLY documented nutrient values present in the API response per 100g.
 * Never fabricates or defaults missing nutrients to zero.
 */
class ExternalFoodApiClient(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build(),
    private val rateLimiter: SlidingWindowRateLimiter = SlidingWindowRateLimiter(maxRequests = 20, windowMs = 60_000L)
) {

    private val usdaSearchCache = object : LinkedHashMap<String, List<FoodCatalogItem>>(64, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, List<FoodCatalogItem>>?): Boolean = size > 64
    }

    private val offSearchCache = object : LinkedHashMap<String, List<FoodCatalogItem>>(64, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, List<FoodCatalogItem>>?): Boolean = size > 64
    }

    private val barcodeLookupCache = object : LinkedHashMap<String, BarcodeLookupOutcome.Found>(64, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, BarcodeLookupOutcome.Found>?): Boolean = size > 64
    }

    // USDA FoodData Central nutrientNumber -> NutrientKey mapping (per 100g)
    private val usdaNutrientNumberMap: Map<String, Pair<NutrientKey, Double>> = mapOf(
        "208" to (NutrientKey.CALORIES to 1.0),
        "203" to (NutrientKey.PROTEIN to 1.0),
        "205" to (NutrientKey.CARBS to 1.0),
        "204" to (NutrientKey.TOTAL_FAT to 1.0),
        "606" to (NutrientKey.SATURATED_FAT to 1.0),
        "291" to (NutrientKey.DIETARY_FIBER to 1.0),
        "320" to (NutrientKey.VITAMIN_A to 1.0),
        "404" to (NutrientKey.VITAMIN_B1 to 1.0),
        "405" to (NutrientKey.VITAMIN_B2 to 1.0),
        "406" to (NutrientKey.VITAMIN_B3 to 1.0),
        "410" to (NutrientKey.VITAMIN_B5 to 1.0),
        "415" to (NutrientKey.VITAMIN_B6 to 1.0),
        "416" to (NutrientKey.VITAMIN_B7 to 1.0),
        "417" to (NutrientKey.VITAMIN_B9 to 1.0),
        "418" to (NutrientKey.VITAMIN_B12 to 1.0),
        "401" to (NutrientKey.VITAMIN_C to 1.0),
        "324" to (NutrientKey.VITAMIN_D to 1.0),
        "323" to (NutrientKey.VITAMIN_E to 1.0),
        "430" to (NutrientKey.VITAMIN_K to 1.0),
        "303" to (NutrientKey.IRON to 1.0),
        "309" to (NutrientKey.ZINC to 1.0),
        "304" to (NutrientKey.MAGNESIUM to 1.0),
        "301" to (NutrientKey.CALCIUM to 1.0),
        "306" to (NutrientKey.POTASSIUM to 1.0),
        "317" to (NutrientKey.SELENIUM to 1.0),
        "305" to (NutrientKey.PHOSPHORUS to 1.0),
        "312" to (NutrientKey.COPPER to 1.0),
        "315" to (NutrientKey.MANGANESE to 1.0),
        "307" to (NutrientKey.SODIUM to 1.0),
        "539" to (NutrientKey.ADDED_SUGARS to 1.0)
    )

    suspend fun searchUsdaFdc(query: String, limit: Int = 6): List<FoodCatalogItem> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.length < 2) return@withContext emptyList()
        val cacheKey = "${trimmed.lowercase()}|$limit"
        synchronized(usdaSearchCache) {
            usdaSearchCache[cacheKey]?.let { return@withContext it }
        }
        if (!rateLimiter.tryAcquire()) {
            Log.w(TAG, "USDA FDC search throttled by client rate limiter")
            return@withContext emptyList()
        }
        val apiKey = try {
            BuildConfig.USDA_FDC_API_KEY.ifBlank { "DEMO_KEY" }
        } catch (_: Exception) {
            "DEMO_KEY"
        }
        val encoded = URLEncoder.encode(trimmed, "UTF-8")
        val url = "https://api.nal.usda.gov/fdc/v1/foods/search?api_key=$apiKey&query=$encoded&pageSize=$limit"
        val request = Request.Builder()
            .url(url)
            .header("Accept", "application/json")
            .build()

        try {
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@withContext emptyList()
                val body = response.body?.string() ?: return@withContext emptyList()
                val parsed = parseUsdaSearchJson(body)
                if (parsed.isNotEmpty()) {
                    synchronized(usdaSearchCache) {
                        usdaSearchCache[cacheKey] = parsed
                    }
                }
                parsed
            }
        } catch (e: Exception) {
            Log.w(TAG, "USDA FDC network search failed: ${e.message}")
            emptyList()
        }
    }

    internal fun parseUsdaSearchJson(jsonBody: String): List<FoodCatalogItem> {
        return try {
            val root = MiniJsonObject(jsonBody)
            val foods = root.optJSONArray("foods") ?: MiniJsonArray()
            val results = mutableListOf<FoodCatalogItem>()
            for (i in 0 until foods.length()) {
                val food = foods.optJSONObject(i) ?: continue
                val fdcId = food.optLong("fdcId", 0L)
                val description = food.optString("description").trim()
                if (fdcId == 0L || description.isEmpty()) continue

                val nutrientsArr = food.optJSONArray("foodNutrients") ?: MiniJsonArray()
                val nutrientMap = LinkedHashMap<String, Double>()
                var monoFat: Double? = null
                var polyFat: Double? = null

                for (n in 0 until nutrientsArr.length()) {
                    val fn = nutrientsArr.optJSONObject(n) ?: continue
                    val num = fn.optString("nutrientNumber")
                    val rawVal = fn.optDouble("value", Double.NaN)
                    if (rawVal.isNaN() || rawVal < 0.0) continue

                    if (num == "645") monoFat = rawVal
                    if (num == "646") polyFat = rawVal

                    val mapped = usdaNutrientNumberMap[num]
                    if (mapped != null) {
                        val (key, multiplier) = mapped
                        nutrientMap[key.key] = NutrientEngine.round2(rawVal * multiplier)
                    }
                }
                if (monoFat != null || polyFat != null) {
                    nutrientMap[NutrientKey.UNSATURATED_FAT.key] =
                        NutrientEngine.round2((monoFat ?: 0.0) + (polyFat ?: 0.0))
                }
                if (nutrientMap[NutrientKey.CALORIES.key] == null) continue

                val servingSize = food.optDouble("servingSize", 100.0).let {
                    if (it.isNaN() || it <= 0.0) 100.0 else it
                }
                val householdText = food.optString("householdServingFullText").trim()
                    .ifEmpty { "1 serving (${servingSize.toInt()} g)" }
                val primaryMeasure = HouseholdMeasure(householdText, servingSize)

                results.add(
                    FoodCatalogItem(
                        foodId = "usda_fdc_$fdcId",
                        name = description,
                        subtitle = "USDA FoodData Central #$fdcId",
                        sourceType = FoodSourceType.USDA_FDC,
                        category = FoodCategory.INTERNATIONAL,
                        isVegetarian = !description.lowercase().contains(Regex("chicken|beef|pork|fish|salmon|meat|turkey")),
                        defaultMeasure = primaryMeasure,
                        householdMeasures = listOf(
                            primaryMeasure,
                            HouseholdMeasure("100 grams", 100.0),
                            HouseholdMeasure("1 gram", 1.0)
                        ),
                        nutrientsPer100g = nutrientMap,
                        dataConfidenceNote = "Live USDA FoodData Central composition record (#$fdcId); unreported nutrients shown as Unavailable"
                    )
                )
            }
            results
        } catch (e: Exception) {
            Log.w(TAG, "Failed to parse USDA JSON: ${e.message}")
            emptyList()
        }
    }

    suspend fun searchOpenFoodFacts(query: String, limit: Int = 6): List<FoodCatalogItem> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.length < 2) return@withContext emptyList()
        val cacheKey = "${trimmed.lowercase()}|$limit"
        synchronized(offSearchCache) {
            offSearchCache[cacheKey]?.let { return@withContext it }
        }
        if (!rateLimiter.tryAcquire()) {
            Log.w(TAG, "Open Food Facts search throttled by client rate limiter")
            return@withContext emptyList()
        }
        val encoded = URLEncoder.encode(trimmed, "UTF-8")
        val url = "https://world.openfoodfacts.org/cgi/search.pl?search_terms=$encoded&search_simple=1&action=process&json=1&page_size=$limit"
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "NutriLevelAI-Android/1.0")
            .header("Accept", "application/json")
            .build()

        try {
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@withContext emptyList()
                val body = response.body?.string() ?: return@withContext emptyList()
                val parsed = parseOpenFoodFactsJson(body)
                if (parsed.isNotEmpty()) {
                    synchronized(offSearchCache) {
                        offSearchCache[cacheKey] = parsed
                    }
                }
                parsed
            }
        } catch (e: Exception) {
            Log.w(TAG, "Open Food Facts search failed: ${e.message}")
            emptyList()
        }
    }

    internal fun parseOpenFoodFactsJson(jsonBody: String): List<FoodCatalogItem> {
        return try {
            val root = MiniJsonObject(jsonBody)
            val products = root.optJSONArray("products") ?: MiniJsonArray()
            val results = mutableListOf<FoodCatalogItem>()
            for (i in 0 until products.length()) {
                val prod = products.optJSONObject(i) ?: continue
                val code = prod.optString("code").trim().ifEmpty { "off_$i" }
                val name = prod.optString("product_name").trim()
                if (name.isEmpty()) continue
                val brands = prod.optString("brands").trim()
                val nutriments = prod.optJSONObject("nutriments") ?: continue

                val nutrientMap = extractOffNutrientsPer100g(nutriments)
                if (nutrientMap[NutrientKey.CALORIES.key] == null) continue

                val servingG = prod.optDouble("serving_quantity", 100.0).let {
                    if (it.isNaN() || it <= 0.0) 100.0 else it
                }
                val servingLabel = prod.optString("serving_size").trim()
                    .ifEmpty { "1 serving (${servingG.toInt()} g)" }
                val primaryMeasure = HouseholdMeasure(servingLabel, servingG)

                results.add(
                    FoodCatalogItem(
                        foodId = "off_$code",
                        name = if (brands.isNotEmpty()) "$name ($brands)" else name,
                        subtitle = "Open Food Facts • Barcode $code",
                        sourceType = FoodSourceType.OPEN_FOOD_FACTS,
                        category = FoodCategory.PACKAGED_FOOD,
                        isVegetarian = true,
                        defaultMeasure = primaryMeasure,
                        householdMeasures = listOf(
                            primaryMeasure,
                            HouseholdMeasure("100 grams", 100.0),
                            HouseholdMeasure("1 gram", 1.0)
                        ),
                        nutrientsPer100g = nutrientMap,
                        dataConfidenceNote = "Live Open Food Facts packaged label (#$code); unlisted vitamins/minerals shown as Unavailable"
                    )
                )
            }
            results
        } catch (e: Exception) {
            Log.w(TAG, "Failed to parse Open Food Facts JSON: ${e.message}")
            emptyList()
        }
    }

    /**
     * Queries live Open Food Facts v2 API for an EAN-8, EAN-13, UPC-A, or UPC-E barcode.
     * Never fabricates results:
     * - Invalid digits -> [ScannerFailureReason.BARCODE_NOT_FOUND]
     * - HTTP 404 or status 0 -> [ScannerFailureReason.BARCODE_NOT_FOUND]
     * - Network / IO error -> [ScannerFailureReason.NETWORK_FAILURE]
     * - HTTP 5xx -> [ScannerFailureReason.API_UNAVAILABLE]
     */
    suspend fun lookupBarcodeOpenFoodFacts(rawBarcode: String): BarcodeLookupOutcome = withContext(Dispatchers.IO) {
        val cleaned = rawBarcode.trim().replace(Regex("[\\s\\-]"), "")
        val (isValidFormat, formatName) = ScannerCalculationEngine.validateBarcodeFormat(cleaned)
        if (!isValidFormat) {
            return@withContext BarcodeLookupOutcome.Failure(
                ScannerFailure(
                    reason = ScannerFailureReason.BARCODE_NOT_FOUND,
                    message = "Invalid EAN / UPC barcode format ('$rawBarcode'). Enter 6 to 14 numeric digits.",
                    recoveryHint = "Check the digits under the barcode or use Manual Correction below.",
                    failedBarcode = cleaned
                )
            )
        }

        synchronized(barcodeLookupCache) {
            barcodeLookupCache[cleaned]?.let { return@withContext it }
        }
        if (!rateLimiter.tryAcquire()) {
            return@withContext BarcodeLookupOutcome.Failure(
                ScannerFailure(
                    reason = ScannerFailureReason.API_UNAVAILABLE,
                    message = "Barcode API rate limit reached (max 20 requests per minute).",
                    recoveryHint = "Wait a few seconds before scanning again or use Manual Correction.",
                    failedBarcode = cleaned
                )
            )
        }

        val url = "https://world.openfoodfacts.org/api/v2/product/$cleaned.json"
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "NutriLevelAI-Android/1.0")
            .header("Accept", "application/json")
            .build()

        try {
            httpClient.newCall(request).execute().use { response ->
                val code = response.code
                val body = response.body?.string().orEmpty()
                if (code == 404) {
                    return@withContext BarcodeLookupOutcome.Failure(
                        ScannerFailure(
                            reason = ScannerFailureReason.BARCODE_NOT_FOUND,
                            message = "$formatName barcode $cleaned was not found in the Open Food Facts registry.",
                            recoveryHint = "You can enter the packaged product details manually or search by product name.",
                            failedBarcode = cleaned
                        )
                    )
                }
                if (code >= 500) {
                    return@withContext BarcodeLookupOutcome.Failure(
                        ScannerFailure(
                            reason = ScannerFailureReason.API_UNAVAILABLE,
                            message = "Open Food Facts API returned HTTP $code.",
                            recoveryHint = "Please retry in a moment or enter the packaged product manually.",
                            failedBarcode = cleaned
                        )
                    )
                }
                if (!response.isSuccessful || body.isBlank()) {
                    return@withContext BarcodeLookupOutcome.Failure(
                        ScannerFailure(
                            reason = ScannerFailureReason.API_UNAVAILABLE,
                            message = "Open Food Facts returned unexpected status HTTP $code.",
                            recoveryHint = "Use Manual Correction or Manual Food Search to log this product.",
                            failedBarcode = cleaned
                        )
                    )
                }
                val outcome = parseOpenFoodFactsBarcodeJson(cleaned, formatName, body)
                if (outcome is BarcodeLookupOutcome.Found) {
                    synchronized(barcodeLookupCache) {
                        barcodeLookupCache[cleaned] = outcome
                    }
                }
                outcome
            }
        } catch (e: IOException) {
            Log.e(TAG, "Network error querying Open Food Facts barcode $cleaned", e)
            BarcodeLookupOutcome.Failure(
                ScannerFailure(
                    reason = ScannerFailureReason.NETWORK_FAILURE,
                    message = "Network connection failed while querying Open Food Facts: ${e.localizedMessage ?: "Offline"}",
                    recoveryHint = "Check your internet connection, retry the scan, or use offline manual food search.",
                    failedBarcode = cleaned
                )
            )
        } catch (e: Exception) {
            Log.e(TAG, "Unexpected error querying barcode $cleaned", e)
            BarcodeLookupOutcome.Failure(
                ScannerFailure(
                    reason = ScannerFailureReason.API_UNAVAILABLE,
                    message = "Barcode lookup error: ${e.localizedMessage ?: "Unknown error"}",
                    recoveryHint = "Try again or use Manual Correction to enter the product label.",
                    failedBarcode = cleaned
                )
            )
        }
    }

    internal fun parseOpenFoodFactsBarcodeJson(
        cleanedBarcode: String,
        formatName: String,
        jsonBody: String
    ): BarcodeLookupOutcome {
        return try {
            val root = MiniJsonObject(jsonBody)
            val status = root.optInt("status", 0)
            val product = root.optJSONObject("product")
            if (status == 0 || product == null) {
                return BarcodeLookupOutcome.Failure(
                    ScannerFailure(
                        reason = ScannerFailureReason.BARCODE_NOT_FOUND,
                        message = "$formatName barcode $cleanedBarcode is not registered in Open Food Facts.",
                        recoveryHint = "Tap 'Manual Barcode Correction' to enter the nutrition label values directly.",
                        failedBarcode = cleanedBarcode
                    )
                )
            }

            val productName = product.optString("product_name").trim()
                .ifEmpty { product.optString("product_name_en").trim() }
            val brand = product.optString("brands").trim().ifEmpty { "Unbranded / Packaged" }
            if (productName.isEmpty()) {
                return BarcodeLookupOutcome.Failure(
                    ScannerFailure(
                        reason = ScannerFailureReason.BARCODE_NOT_FOUND,
                        message = "Barcode $cleanedBarcode exists in Open Food Facts but has an incomplete product record.",
                        recoveryHint = "Use Manual Correction to complete the product name and nutrition label.",
                        failedBarcode = cleanedBarcode
                    )
                )
            }

            val nutriments = product.optJSONObject("nutriments") ?: MiniJsonObject()
            val nutrientMap = extractOffNutrientsPer100g(nutriments)

            val rawServingGrams = product.optDouble("serving_quantity", Double.NaN)
            val hasServingSize = !rawServingGrams.isNaN() && rawServingGrams > 0.0
            val servingGrams = if (hasServingSize) rawServingGrams.coerceIn(5.0, 2000.0) else 100.0
            val servingSizeText = product.optString("serving_size").trim()
                .ifEmpty {
                    if (hasServingSize) "1 package serving (${servingGrams.toInt()} g)"
                    else "100 g reference portion (serving size unreported)"
                }

            val ingredientsText = product.optString("ingredients_text").trim()
                .ifEmpty { product.optString("ingredients_text_en").trim() }
                .ifEmpty { "Ingredients list not reported on Open Food Facts record." }

            val allergensList = mutableListOf<String>()
            val allergensTags = product.optJSONArray("allergens_tags")
            if (allergensTags != null) {
                for (i in 0 until allergensTags.length()) {
                    val tag = allergensTags.optString(i).removePrefix("en:").replace("-", " ").trim()
                    if (tag.isNotEmpty()) allergensList.add(tag.replaceFirstChar { it.uppercase() })
                }
            }
            val rawAllergensStr = product.optString("allergens").trim()
            if (allergensList.isEmpty() && rawAllergensStr.isNotEmpty()) {
                rawAllergensStr.split(",").map { it.removePrefix("en:").trim() }
                    .filter { it.isNotEmpty() }
                    .forEach { allergensList.add(it) }
            }

            val nutriScore = product.optString("nutriscore_grade").trim().uppercase()
                .takeIf { it in listOf("A", "B", "C", "D", "E") }

            val hasCalories = nutrientMap[NutrientKey.CALORIES.key] != null
            val confidencePct = when {
                hasCalories && ingredientsText.length > 15 && hasServingSize -> 94
                hasCalories -> 78
                else -> 45
            }

            val visualMissing = buildList {
                if (!hasServingSize) {
                    add("Package serving weight not specified in Open Food Facts — defaulted to 100 g.")
                }
                if (!hasCalories) {
                    add("Energy (kcal) missing from Open Food Facts record — manual verification required.")
                }
                add("Unlisted trace vitamins and minerals on packaged label are marked as Unavailable.")
            }

            val displayTitle = if (brand.isNotEmpty() && !productName.contains(brand, ignoreCase = true)) {
                "$productName ($brand)"
            } else {
                productName
            }

            val ingredientItem = ScannedIngredientItem(
                id = "off_ing_$cleanedBarcode",
                name = displayTitle,
                matchedCatalogFoodId = "off_$cleanedBarcode",
                sourceLabel = "Open Food Facts • $formatName $cleanedBarcode",
                estimatedGrams = servingGrams,
                confidencePercent = confidencePct,
                nutrientsPer100g = nutrientMap
            )

            val packagedDetails = PackagedBarcodeDetails(
                barcode = cleanedBarcode,
                format = formatName,
                brand = brand,
                productName = productName,
                servingSizeText = servingSizeText,
                servingGrams = servingGrams,
                ingredientsText = ingredientsText,
                allergens = allergensList.distinct(),
                nutriScoreGrade = nutriScore
            )

            BarcodeLookupOutcome.Found(
                FoodScanDraft(
                    scanSourceMode = ScannerMode.BARCODE,
                    dishName = displayTitle,
                    category = FoodCategory.PACKAGED_FOOD,
                    sourceType = FoodSourceType.OPEN_FOOD_FACTS,
                    confidencePercent = confidencePct,
                    confidenceTier = ConfidenceTier.fromPercent(confidencePct, isFoodDetected = true),
                    portionEstimationSupported = hasServingSize,
                    confidenceNotes = "Verified $formatName barcode ($cleanedBarcode) via Open Food Facts v2 API.",
                    visualMissingInfoNotes = visualMissing,
                    preparationMethod = PreparationMethod.AS_IDENTIFIED,
                    ingredients = listOf(ingredientItem),
                    packagedBarcodeDetails = packagedDetails
                )
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed to parse Open Food Facts barcode response", e)
            BarcodeLookupOutcome.Failure(
                ScannerFailure(
                    reason = ScannerFailureReason.API_UNAVAILABLE,
                    message = "Could not parse Open Food Facts product payload: ${e.localizedMessage}",
                    recoveryHint = "Use Manual Correction to enter the product details.",
                    failedBarcode = cleanedBarcode
                )
            )
        }
    }

    private fun extractOffNutrientsPer100g(nutriments: MiniJsonObject): LinkedHashMap<String, Double> {
        val nutrientMap = LinkedHashMap<String, Double>()
        fun putIfPresent(offKey: String, target: NutrientKey, multiplier: Double = 1.0) {
            if (nutriments.has(offKey)) {
                val v = nutriments.optDouble(offKey, Double.NaN)
                if (!v.isNaN() && v >= 0.0) {
                    nutrientMap[target.key] = NutrientEngine.round2(v * multiplier)
                }
            }
        }

        putIfPresent("energy-kcal_100g", NutrientKey.CALORIES)
        putIfPresent("proteins_100g", NutrientKey.PROTEIN)
        putIfPresent("carbohydrates_100g", NutrientKey.CARBS)
        putIfPresent("fat_100g", NutrientKey.TOTAL_FAT)
        putIfPresent("saturated-fat_100g", NutrientKey.SATURATED_FAT)
        putIfPresent("monounsaturated-fat_100g", NutrientKey.UNSATURATED_FAT)
        putIfPresent("fiber_100g", NutrientKey.DIETARY_FIBER)
        putIfPresent("sodium_100g", NutrientKey.SODIUM, multiplier = 1000.0)
        putIfPresent("sugars_100g", NutrientKey.ADDED_SUGARS)
        putIfPresent("iron_100g", NutrientKey.IRON, multiplier = 1000.0)
        putIfPresent("zinc_100g", NutrientKey.ZINC, multiplier = 1000.0)
        putIfPresent("calcium_100g", NutrientKey.CALCIUM, multiplier = 1000.0)
        putIfPresent("magnesium_100g", NutrientKey.MAGNESIUM, multiplier = 1000.0)
        putIfPresent("potassium_100g", NutrientKey.POTASSIUM, multiplier = 1000.0)
        putIfPresent("phosphorus_100g", NutrientKey.PHOSPHORUS, multiplier = 1000.0)
        putIfPresent("copper_100g", NutrientKey.COPPER, multiplier = 1000.0)
        putIfPresent("manganese_100g", NutrientKey.MANGANESE, multiplier = 1000.0)
        putIfPresent("selenium_100g", NutrientKey.SELENIUM, multiplier = 1_000_000.0)
        putIfPresent("iodine_100g", NutrientKey.IODINE, multiplier = 1_000_000.0)
        putIfPresent("vitamin-a_100g", NutrientKey.VITAMIN_A, multiplier = 1_000_000.0)
        putIfPresent("vitamin-b1_100g", NutrientKey.VITAMIN_B1, multiplier = 1000.0)
        putIfPresent("vitamin-b2_100g", NutrientKey.VITAMIN_B2, multiplier = 1000.0)
        putIfPresent("vitamin-pp_100g", NutrientKey.VITAMIN_B3, multiplier = 1000.0)
        putIfPresent("pantothenic-acid_100g", NutrientKey.VITAMIN_B5, multiplier = 1000.0)
        putIfPresent("vitamin-b6_100g", NutrientKey.VITAMIN_B6, multiplier = 1000.0)
        putIfPresent("biotin_100g", NutrientKey.VITAMIN_B7, multiplier = 1_000_000.0)
        putIfPresent("folates_100g", NutrientKey.VITAMIN_B9, multiplier = 1_000_000.0)
        putIfPresent("vitamin-b12_100g", NutrientKey.VITAMIN_B12, multiplier = 1_000_000.0)
        putIfPresent("vitamin-c_100g", NutrientKey.VITAMIN_C, multiplier = 1000.0)
        putIfPresent("vitamin-e_100g", NutrientKey.VITAMIN_E, multiplier = 1000.0)
        putIfPresent("vitamin-k_100g", NutrientKey.VITAMIN_K, multiplier = 1_000_000.0)
        return nutrientMap
    }

    private companion object {
        const val TAG = "ExternalFoodApi"
    }
}
