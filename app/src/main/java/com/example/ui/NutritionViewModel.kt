package com.example.ui

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AiDietPlannerService
import com.example.data.AiFoodScannerService
import com.example.data.BarcodeLookupOutcome
import com.example.data.ExternalFoodApiClient
import com.example.data.FoodCompositionCatalog
import com.example.data.NutritionRepository
import com.example.data.VisionScanOutcome
import com.example.domain.ClinicalProfile
import com.example.domain.ComputedDietPlan
import com.example.domain.ConfidenceTier
import com.example.domain.CustomRecipeRecord
import com.example.domain.DietPlanPreset
import com.example.domain.FoodCatalogItem
import com.example.domain.FoodCategory
import com.example.domain.FoodLogEntry
import com.example.domain.FoodScanDraft
import com.example.domain.FoodSourceType
import com.example.domain.FullHealthProfile
import com.example.domain.LifestyleProfile
import com.example.domain.MealPlanMode
import com.example.domain.MealSlot
import com.example.domain.PlayerProfile
import com.example.domain.NutrientEngine
import com.example.domain.NutrientKey
import com.example.domain.PackagedBarcodeDetails
import com.example.domain.PersonalSevenDayDietEngine
import com.example.domain.PlannedMealIngredient
import com.example.domain.PlannedMealSlot
import com.example.domain.PlannedMealStatus
import com.example.domain.PreparationMethod
import com.example.domain.ScannedIngredientItem
import com.example.domain.ScannerCalculationEngine
import com.example.domain.ScannerFailure
import com.example.domain.ScannerFailureReason
import com.example.domain.ScannerMode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID
import kotlin.math.roundToInt

sealed interface AiPlannerUiState {
    data object Idle : AiPlannerUiState
    data object Generating : AiPlannerUiState
    data class Ready(val plan: ComputedDietPlan) : AiPlannerUiState
    data class Error(val message: String) : AiPlannerUiState
}

sealed interface ScannerUiState {
    data object Idle : ScannerUiState
    data class AnalyzingImage(val mode: ScannerMode, val statusText: String) : ScannerUiState
    data class QueryingBarcode(val barcode: String) : ScannerUiState
    data class ReviewResult(val draft: FoodScanDraft) : ScannerUiState
    data class Failure(val failure: ScannerFailure) : ScannerUiState
}

data class DailyTrendPoint(
    val dateKey: String,
    val shortLabel: String,
    val calories: Int,
    val proteinG: Double,
    val ironMg: Double?
)

data class NutritionHubState(
    val todayDateKey: String = "",
    val todayEntries: List<FoodLogEntry> = emptyList(),
    val todayAggregated: NutrientEngine.AggregatedNutrientDay = NutrientEngine.AggregatedNutrientDay(emptyMap(), emptyMap(), 0),
    val sevenDayLogsByDate: Map<String, List<FoodLogEntry>> = emptyMap(),
    val weeklyTrend: List<DailyTrendPoint> = emptyList(),
    val customRecipes: List<CustomRecipeRecord> = emptyList(),
    val searchResults: List<FoodCatalogItem> = FoodCompositionCatalog.verifiedFoods,
    val isSearchingRemote: Boolean = false,
    val remoteSearchNote: String? = null,
    val dailyBudgetInr: Int = 150,
    val customFoodPrices: Map<String, Double> = emptyMap()
)

class NutritionViewModel(
    private val repository: NutritionRepository,
    private val externalApiClient: ExternalFoodApiClient,
    private val aiPlannerService: AiDietPlannerService,
    private val currentUserId: String,
    private val aiScannerService: AiFoodScannerService = AiFoodScannerService(),
    private val preferencesManager: com.example.core.PreferencesManager? = null
) : ViewModel() {

    private val todayKey = repository.currentDateKey()
    private val sevenDaysKeys = repository.pastSevenDateKeys()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _dailyBudgetInr = MutableStateFlow(150)
    val dailyBudgetInr: StateFlow<Int> = _dailyBudgetInr.asStateFlow()

    private val _customFoodPrices = MutableStateFlow<Map<String, Double>>(emptyMap())
    val customFoodPrices: StateFlow<Map<String, Double>> = _customFoodPrices.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow<FoodCategory?>(null)
    val selectedCategory: StateFlow<FoodCategory?> = _selectedCategory.asStateFlow()

    private val _selectedSource = MutableStateFlow<FoodSourceType?>(null)
    val selectedSource: StateFlow<FoodSourceType?> = _selectedSource.asStateFlow()

    private val _remoteResults = MutableStateFlow<List<FoodCatalogItem>>(emptyList())
    private val _isSearchingRemote = MutableStateFlow(false)
    private val _remoteSearchNote = MutableStateFlow<String?>(null)

    private val _aiPlannerState = MutableStateFlow<AiPlannerUiState>(AiPlannerUiState.Idle)
    val aiPlannerState: StateFlow<AiPlannerUiState> = _aiPlannerState.asStateFlow()

    private val _personalSevenDayPlan = MutableStateFlow<ComputedDietPlan?>(null)
    val personalSevenDayPlan: StateFlow<ComputedDietPlan?> = _personalSevenDayPlan.asStateFlow()

    private val _plannedMealStatuses = MutableStateFlow<Map<String, String>>(emptyMap())
    val plannedMealStatuses: StateFlow<Map<String, String>> = _plannedMealStatuses.asStateFlow()

    private val _scannerState = MutableStateFlow<ScannerUiState>(ScannerUiState.Idle)
    val scannerState: StateFlow<ScannerUiState> = _scannerState.asStateFlow()

    private var latestFullProfile: FullHealthProfile? = null
    private var latestCustomCatalog: List<FoodCatalogItem> = emptyList()
    private var loadedFirestorePlan = false

    init {
        viewModelScope.launch {
            preferencesManager?.dailyBudgetInrFlow?.collect { budget ->
                _dailyBudgetInr.value = budget
            }
        }
        viewModelScope.launch {
            preferencesManager?.customFoodPricesFlow?.collect { prices ->
                _customFoodPrices.value = prices
            }
        }
        viewModelScope.launch {
            preferencesManager?.mealStatusMapFlow?.collect { statuses ->
                _plannedMealStatuses.value = statuses
            }
        }
        viewModelScope.launch {
            repository.observeActiveMealPlan(currentUserId).collect { savedDoc ->
                if (savedDoc != null && savedDoc.planMode == MealPlanMode.SEVEN_DAY.name) {
                    val reconstructed = aiPlannerService.restoreFromDocument(
                        doc = savedDoc,
                        profile = latestFullProfile ?: FullHealthProfile(
                            core = PlayerProfile(),
                            lifestyle = LifestyleProfile(),
                            clinical = ClinicalProfile()
                        ),
                        customCatalogItems = latestCustomCatalog
                    )
                    if (reconstructed != null &&
                        reconstructed.days.size == 7 &&
                        reconstructed.safeDailyCalorieTarget <= PersonalSevenDayDietEngine.UPPER_OCCASIONAL_CALORIE_LIMIT
                    ) {
                        loadedFirestorePlan = true
                        _personalSevenDayPlan.value = reconstructed
                        _aiPlannerState.value = AiPlannerUiState.Ready(reconstructed)
                    }
                }
            }
        }
    }

    fun syncUserProfile(fullProfile: FullHealthProfile) {
        latestFullProfile = fullProfile
        if (_personalSevenDayPlan.value == null && !loadedFirestorePlan) {
            val defaultPlan = PersonalSevenDayDietEngine.buildDefaultSevenDayPlan(fullProfile)
            _personalSevenDayPlan.value = defaultPlan
            _aiPlannerState.value = AiPlannerUiState.Ready(defaultPlan)
        }
    }

    fun mealStatusKey(dayIndex: Int, mealIndex: Int): String = "${todayKey}_${dayIndex}_${mealIndex}"

    fun getPlannedMealStatus(dayIndex: Int, mealIndex: Int): PlannedMealStatus {
        val raw = _plannedMealStatuses.value[mealStatusKey(dayIndex, mealIndex)] ?: return PlannedMealStatus.PLANNED
        return PlannedMealStatus.entries.firstOrNull { it.name == raw } ?: PlannedMealStatus.PLANNED
    }

    fun updateDailyBudgetInr(budgetInr: Int) {
        val safe = budgetInr.coerceIn(50, 2000)
        _dailyBudgetInr.value = safe
        viewModelScope.launch {
            preferencesManager?.setDailyBudgetInr(safe)
            _statusMessage.value = "Daily food budget updated to ₹$safe/day"
        }
    }

    fun updateCustomFoodPricePerKg(foodId: String, foodName: String, pricePerKgInr: Double) {
        val safePrice = pricePerKgInr.coerceIn(5.0, 5000.0)
        _customFoodPrices.value = _customFoodPrices.value.toMutableMap().apply {
            put(foodId, safePrice)
        }
        viewModelScope.launch {
            preferencesManager?.setCustomFoodPricePerKg(foodId, safePrice)
            _statusMessage.value = "Updated local price for $foodName (₹${safePrice.roundToInt()}/kg est.)"
        }
    }

    fun resetCustomFoodPrices() {
        _customFoodPrices.value = emptyMap()
        viewModelScope.launch {
            preferencesManager?.resetCustomFoodPrices()
            _statusMessage.value = "Food prices reset to default estimates"
        }
    }

    val hubState: StateFlow<NutritionHubState> = combine(
        repository.observeFoodLogs(currentUserId),
        repository.observeCustomRecipes(currentUserId),
        _searchQuery,
        _selectedCategory,
        _selectedSource
    ) { allLogs, customRecipes, query, category, source ->
        val customCatalog = customRecipes.map { it.toCatalogItem() }
        latestCustomCatalog = customCatalog

        val todayLogs = allLogs.filter { it.dateKey == todayKey }
        val todayAgg = NutrientEngine.aggregateFoodEntries(todayLogs)

        val sevenDayMap = sevenDaysKeys.associateWith { dKey ->
            allLogs.filter { it.dateKey == dKey }
        }

        val trend = sevenDaysKeys.map { dKey ->
            val dayLogs = sevenDayMap[dKey].orEmpty()
            val dayAgg = NutrientEngine.aggregateFoodEntries(dayLogs)
            DailyTrendPoint(
                dateKey = dKey,
                shortLabel = dKey.takeLast(5),
                calories = (dayAgg.valueOrNull(NutrientKey.CALORIES) ?: 0.0).toInt(),
                proteinG = dayAgg.valueOrNull(NutrientKey.PROTEIN) ?: 0.0,
                ironMg = dayAgg.valueOrNull(NutrientKey.IRON)
            )
        }

        val localCatalog = FoodCompositionCatalog.searchLocal(query, category, source)
        val matchingCustom = customCatalog.filter { item ->
            val catOk = category == null || item.category == category
            val srcOk = source == null || item.sourceType == source
            val qOk = query.isBlank() || item.name.contains(query.trim(), ignoreCase = true)
            catOk && srcOk && qOk
        }

        Triple(
            NutritionHubState(
                todayDateKey = todayKey,
                todayEntries = todayLogs,
                todayAggregated = todayAgg,
                sevenDayLogsByDate = sevenDayMap,
                weeklyTrend = trend,
                customRecipes = customRecipes,
                searchResults = matchingCustom + localCatalog
            ),
            category,
            source
        )
    }.combine(
        combine(_remoteResults, _isSearchingRemote, _remoteSearchNote, _dailyBudgetInr, _customFoodPrices) { rem, loading, note, budget, prices ->
            listOf(rem, loading, note, budget, prices)
        }
    ) { (baseState, category, source), extras ->
        @Suppress("UNCHECKED_CAST")
        val remoteList = extras[0] as List<FoodCatalogItem>
        val isLoadingRemote = extras[1] as Boolean
        val remoteNote = extras[2] as String?
        val budget = extras[3] as Int
        @Suppress("UNCHECKED_CAST")
        val prices = extras[4] as Map<String, Double>

        val filteredRemote = remoteList.filter { item ->
            (category == null || item.category == category) &&
                (source == null || item.sourceType == source)
        }
        val merged = (baseState.searchResults + filteredRemote).distinctBy { it.foodId }
        baseState.copy(
            searchResults = merged,
            isSearchingRemote = isLoadingRemote,
            remoteSearchNote = remoteNote,
            dailyBudgetInr = budget,
            customFoodPrices = prices
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = NutritionHubState(todayDateKey = todayKey)
    )

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
        if (query.isBlank()) {
            _remoteResults.value = emptyList()
            _remoteSearchNote.value = null
        }
    }

    fun selectCategoryFilter(category: FoodCategory?) {
        _selectedCategory.value = category
    }

    fun selectSourceFilter(source: FoodSourceType?) {
        _selectedSource.value = source
    }

    fun searchExternalDatabases() {
        val q = _searchQuery.value.trim()
        if (q.length < 2) {
            _remoteSearchNote.value = "Enter at least 2 characters to search USDA FDC & Open Food Facts."
            return
        }
        viewModelScope.launch {
            _isSearchingRemote.value = true
            _remoteSearchNote.value = "Querying USDA FoodData Central & Open Food Facts..."
            val usdaDeferred = async { externalApiClient.searchUsdaFdc(q, limit = 5) }
            val offDeferred = async { externalApiClient.searchOpenFoodFacts(q, limit = 5) }
            val usda = usdaDeferred.await()
            val off = offDeferred.await()
            val combined = usda + off
            _remoteResults.value = combined
            _isSearchingRemote.value = false
            _remoteSearchNote.value = if (combined.isNotEmpty()) {
                "Found ${usda.size} USDA FDC + ${off.size} Open Food Facts records (missing nutrients shown as Unavailable)."
            } else {
                "No live remote records returned; showing verified offline ICMR-NIN & USDA catalog matches."
            }
        }
    }

    fun logFoodItem(
        mealSlot: MealSlot,
        food: FoodCatalogItem,
        portionGrams: Double,
        measureLabel: String,
        measureQuantity: Double
    ) {
        viewModelScope.launch {
            repository.addFoodLogEntry(
                userId = currentUserId,
                dateKey = todayKey,
                mealSlot = mealSlot,
                food = food,
                portionGrams = portionGrams,
                measureLabel = measureLabel,
                measureQuantity = measureQuantity
            ).onSuccess {
                _statusMessage.value = "Added to ${mealSlot.label}"
            }.onFailure { err ->
                _statusMessage.value = err.localizedMessage ?: "Failed to log food."
            }
        }
    }

    fun updateLoggedFoodPortion(
        entry: FoodLogEntry,
        newPortionGrams: Double,
        newMeasureLabel: String,
        newMeasureQuantity: Double,
        newMealSlot: MealSlot
    ) {
        viewModelScope.launch {
            repository.updateFoodLogPortion(
                userId = currentUserId,
                existingEntry = entry,
                newPortionGrams = newPortionGrams,
                newMeasureLabel = newMeasureLabel,
                newMeasureQuantity = newMeasureQuantity,
                newMealSlot = newMealSlot
            ).onSuccess {
                _statusMessage.value = "Portion updated (${newPortionGrams.toInt()} g)"
            }.onFailure { err ->
                _statusMessage.value = err.localizedMessage ?: "Failed to update portion."
            }
        }
    }

    fun deleteLoggedFood(logId: String) {
        viewModelScope.launch {
            repository.deleteFoodLogEntry(currentUserId, logId)
                .onSuccess {
                    _statusMessage.value = "Food item removed"
                }
                .onFailure { err ->
                    _statusMessage.value = err.localizedMessage ?: "Failed to remove food item."
                }
        }
    }

    fun createHomemadeRecipe(
        name: String,
        isVegetarian: Boolean,
        servingLabel: String,
        servingGrams: Double,
        ingredientsWithGrams: List<Pair<FoodCatalogItem, Double>>
    ) {
        if (name.isBlank() || ingredientsWithGrams.isEmpty()) {
            _statusMessage.value = "Enter a recipe name and add at least one ingredient."
            return
        }
        viewModelScope.launch {
            val (totalGrams, per100g) = NutrientEngine.computeRecipePer100g(
                ingredientsWithGrams.map { (item, grams) -> item.nutrientsPer100g to grams }
            )
            val summary = ingredientsWithGrams.map { (item, grams) ->
                "${item.name} (${grams.toInt()} g)"
            }
            repository.saveCustomRecipeOrFood(
                userId = currentUserId,
                name = name.trim(),
                isRecipe = true,
                isVegetarian = isVegetarian,
                servingLabel = servingLabel.ifBlank { "1 serving" },
                servingGrams = servingGrams.coerceIn(10.0, 2000.0),
                totalBatchGrams = totalGrams,
                ingredientSummary = summary,
                nutrientsPer100g = per100g
            ).onSuccess {
                _statusMessage.value = "Homemade recipe saved"
            }.onFailure { err ->
                _statusMessage.value = err.localizedMessage ?: "Failed to save homemade recipe."
            }
        }
    }

    fun createCustomFood(
        name: String,
        isVegetarian: Boolean,
        servingLabel: String,
        servingGrams: Double,
        nutrientsPer100g: Map<String, Double>
    ) {
        if (name.isBlank() || nutrientsPer100g[NutrientKey.CALORIES.key] == null) {
            _statusMessage.value = "Enter a food name and calories per 100g."
            return
        }
        viewModelScope.launch {
            repository.saveCustomRecipeOrFood(
                userId = currentUserId,
                name = name.trim(),
                isRecipe = false,
                isVegetarian = isVegetarian,
                servingLabel = servingLabel.ifBlank { "1 serving" },
                servingGrams = servingGrams.coerceIn(5.0, 2000.0),
                totalBatchGrams = servingGrams.coerceIn(5.0, 2000.0),
                ingredientSummary = listOf("Custom nutrition label per 100g"),
                nutrientsPer100g = nutrientsPer100g
            ).onSuccess {
                _statusMessage.value = "Custom food saved"
            }.onFailure { err ->
                _statusMessage.value = err.localizedMessage ?: "Failed to save custom food."
            }
        }
    }

    fun deleteCustomRecipe(recipeId: String) {
        viewModelScope.launch {
            repository.deleteCustomRecipe(currentUserId, recipeId)
                .onSuccess { _statusMessage.value = "Custom recipe removed" }
        }
    }

    fun generateAiDietPlan(
        fullProfile: FullHealthProfile,
        mode: MealPlanMode,
        preset: DietPlanPreset,
        regenerateSlotHint: String? = null
    ) {
        latestFullProfile = fullProfile
        viewModelScope.launch {
            _aiPlannerState.value = AiPlannerUiState.Generating
            try {
                val computedPlan = aiPlannerService.generateDietPlan(
                    profile = fullProfile,
                    mode = mode,
                    preset = preset,
                    customCatalogItems = latestCustomCatalog,
                    regenerateSlotHint = regenerateSlotHint
                )
                _aiPlannerState.value = AiPlannerUiState.Ready(computedPlan)
                repository.saveActiveMealPlan(currentUserId, computedPlan)
                _statusMessage.value = "AI ${mode.label.uppercase()} GENERATED & VERIFIED"
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI diet planner timed out after fallback attempt", e)
                _aiPlannerState.value = AiPlannerUiState.Error(
                    "AI Meal Plan generation timed out. Please tap Generate to try again."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI diet planner generation failed", e)
                _aiPlannerState.value = AiPlannerUiState.Error(
                    e.localizedMessage ?: "Failed to generate AI meal plan."
                )
            }
        }
    }

    fun swapPlanIngredient(
        dayIndex: Int,
        slot: MealSlot,
        ingredientIndex: Int,
        replacementFood: FoodCatalogItem
    ) {
        val current = (_aiPlannerState.value as? AiPlannerUiState.Ready)?.plan ?: return
        val updated = aiPlannerService.replaceIngredientDeterministically(
            plan = current,
            dayIndex = dayIndex,
            slot = slot,
            ingredientIndex = ingredientIndex,
            newCatalogFood = replacementFood
        )
        _aiPlannerState.value = AiPlannerUiState.Ready(updated)
        viewModelScope.launch {
            repository.saveActiveMealPlan(currentUserId, updated)
            _statusMessage.value = "INGREDIENT REPLACED WITH ${replacementFood.name.uppercase()}"
        }
    }

    fun logPlannedMealToToday(plannedMeal: PlannedMealSlot) {
        val allCatalog = (FoodCompositionCatalog.verifiedFoods + latestCustomCatalog).associateBy { it.foodId }
        viewModelScope.launch {
            var loggedCount = 0
            for (ing in plannedMeal.ingredients) {
                val catalogItem = allCatalog[ing.foodId] ?: continue
                repository.addFoodLogEntry(
                    userId = currentUserId,
                    dateKey = todayKey,
                    mealSlot = plannedMeal.slot,
                    food = catalogItem,
                    portionGrams = ing.portionGrams,
                    measureLabel = ing.householdNote,
                    measureQuantity = 1.0
                ).onSuccess { loggedCount++ }
            }
            if (loggedCount > 0) {
                _statusMessage.value = "Logged ${plannedMeal.mealTitle} to ${plannedMeal.slot.label}"
            }
        }
    }

    fun logPlannedMealAsEaten(dayIndex: Int, mealIndex: Int, plannedMeal: PlannedMealSlot) {
        val allCatalog = (FoodCompositionCatalog.verifiedFoods + latestCustomCatalog).associateBy { it.foodId }
        val key = mealStatusKey(dayIndex, mealIndex)
        viewModelScope.launch {
            var loggedCount = 0
            for (ing in plannedMeal.ingredients) {
                val catalogItem = allCatalog[ing.foodId] ?: continue
                repository.addFoodLogEntry(
                    userId = currentUserId,
                    dateKey = todayKey,
                    mealSlot = plannedMeal.slot,
                    food = catalogItem,
                    portionGrams = ing.portionGrams,
                    measureLabel = "${ing.householdNote} (Plan)",
                    measureQuantity = 1.0
                ).onSuccess { loggedCount++ }
            }
            if (loggedCount > 0) {
                _plannedMealStatuses.value = _plannedMealStatuses.value + (key to PlannedMealStatus.EATEN.name)
                preferencesManager?.setPlannedMealStatus(key, PlannedMealStatus.EATEN.name)
                _statusMessage.value = "Logged ${plannedMeal.mealTitle} as eaten (${plannedMeal.totalCalories} kcal, ${plannedMeal.totalProteinG.roundToInt()} g protein)"
            }
        }
    }

    fun markPlannedMealSkipped(dayIndex: Int, mealIndex: Int, mealTitle: String) {
        val key = mealStatusKey(dayIndex, mealIndex)
        _plannedMealStatuses.value = _plannedMealStatuses.value + (key to PlannedMealStatus.SKIPPED.name)
        viewModelScope.launch {
            preferencesManager?.setPlannedMealStatus(key, PlannedMealStatus.SKIPPED.name)
            _statusMessage.value = "Marked $mealTitle as skipped (0 kcal logged)"
        }
    }

    fun resetPlannedMealStatus(dayIndex: Int, mealIndex: Int) {
        val key = mealStatusKey(dayIndex, mealIndex)
        _plannedMealStatuses.value = _plannedMealStatuses.value + (key to PlannedMealStatus.PLANNED.name)
        viewModelScope.launch {
            preferencesManager?.setPlannedMealStatus(key, PlannedMealStatus.PLANNED.name)
        }
    }

    fun editPersonalMealIngredientGrams(
        dayIndex: Int,
        mealIndex: Int,
        ingredientIndex: Int,
        newGrams: Double
    ) {
        val current = _personalSevenDayPlan.value ?: return
        val safeGrams = newGrams.coerceIn(5.0, 2000.0)
        val allCatalog = (FoodCompositionCatalog.verifiedFoods + latestCustomCatalog).associateBy { it.foodId }
        val updatedDays = current.days.map { day ->
            if (day.dayIndex != dayIndex) day else day.copy(
                meals = day.meals.mapIndexed { mIdx, meal ->
                    if (mIdx != mealIndex) meal else meal.copy(
                        ingredients = meal.ingredients.mapIndexed { iIdx, ing ->
                            if (iIdx != ingredientIndex) ing else {
                                val catalog = allCatalog[ing.foodId]
                                val scaled = if (catalog != null) {
                                    NutrientEngine.scalePer100g(catalog.nutrientsPer100g, safeGrams)
                                } else {
                                    val ratio = safeGrams / ing.portionGrams.coerceAtLeast(1.0)
                                    ing.scaledNutrients.mapValues { (_, v) -> NutrientEngine.round2(v * ratio) }
                                }
                                ing.copy(
                                    portionGrams = safeGrams,
                                    householdNote = "${safeGrams.roundToInt()} g",
                                    scaledNutrients = scaled
                                )
                            }
                        }
                    )
                }
            )
        }
        val updatedPlan = current.copy(days = updatedDays)
        _personalSevenDayPlan.value = updatedPlan
        _aiPlannerState.value = AiPlannerUiState.Ready(updatedPlan)
        viewModelScope.launch {
            repository.saveActiveMealPlan(currentUserId, updatedPlan)
            _statusMessage.value = "Updated portion to ${safeGrams.roundToInt()} g"
        }
    }

    fun replacePersonalMealIngredient(
        dayIndex: Int,
        mealIndex: Int,
        ingredientIndex: Int,
        replacementFood: FoodCatalogItem,
        customGrams: Double? = null
    ) {
        val current = _personalSevenDayPlan.value ?: return
        val updatedDays = current.days.map { day ->
            if (day.dayIndex != dayIndex) day else day.copy(
                meals = day.meals.mapIndexed { mIdx, meal ->
                    if (mIdx != mealIndex) meal else meal.copy(
                        ingredients = meal.ingredients.mapIndexed { iIdx, ing ->
                            if (iIdx != ingredientIndex) ing else {
                                val targetGrams = (customGrams ?: replacementFood.defaultMeasure.gramsPerUnit).coerceIn(5.0, 2000.0)
                                val scaled = NutrientEngine.scalePer100g(replacementFood.nutrientsPer100g, targetGrams)
                                PlannedMealIngredient(
                                    foodId = replacementFood.foodId,
                                    foodName = replacementFood.name,
                                    sourceLabel = replacementFood.sourceType.label,
                                    portionGrams = targetGrams,
                                    householdNote = "${targetGrams.roundToInt()} g",
                                    scaledNutrients = scaled,
                                    dataConfidenceNote = replacementFood.dataConfidenceNote,
                                    preparationState = replacementFood.preparationState,
                                    weightBasisNote = replacementFood.weightBasisNote,
                                    defaultPricePerKgInr = replacementFood.defaultPricePerKgInr,
                                    priceUnitLabel = replacementFood.priceUnitLabel
                                )
                            }
                        }
                    )
                }
            )
        }
        val updatedPlan = current.copy(days = updatedDays)
        _personalSevenDayPlan.value = updatedPlan
        _aiPlannerState.value = AiPlannerUiState.Ready(updatedPlan)
        viewModelScope.launch {
            repository.saveActiveMealPlan(currentUserId, updatedPlan)
            _statusMessage.value = "Replaced ingredient with ${replacementFood.name}"
        }
    }

    fun addOptionalMealToPersonalPlan(
        dayIndex: Int,
        slot: MealSlot,
        mealTitle: String,
        food: FoodCatalogItem,
        portionGrams: Double
    ) {
        val current = _personalSevenDayPlan.value
            ?: latestFullProfile?.let { PersonalSevenDayDietEngine.buildDefaultSevenDayPlan(it) }
            ?: return
        val safeGrams = portionGrams.coerceIn(5.0, 2000.0)
        val scaled = NutrientEngine.scalePer100g(food.nutrientsPer100g, safeGrams)
        val newIngredient = PlannedMealIngredient(
            foodId = food.foodId,
            foodName = food.name,
            sourceLabel = food.sourceType.label,
            portionGrams = safeGrams,
            householdNote = "${safeGrams.roundToInt()} g",
            scaledNutrients = scaled,
            dataConfidenceNote = food.dataConfidenceNote,
            preparationState = food.preparationState,
            weightBasisNote = food.weightBasisNote,
            defaultPricePerKgInr = food.defaultPricePerKgInr,
            priceUnitLabel = food.priceUnitLabel
        )
        val newMeal = PlannedMealSlot(
            slot = slot,
            mealTitle = mealTitle.trim().ifBlank { food.name },
            rationale = "User-added meal item",
            ingredients = listOf(newIngredient),
            affordableSwapSuggestion = "Use Replace Food anytime to swap with a lower-cost item."
        )
        val updatedDays = current.days.map { day ->
            if (day.dayIndex != dayIndex) day else day.copy(meals = day.meals + newMeal)
        }
        val updatedPlan = current.copy(days = updatedDays)
        _personalSevenDayPlan.value = updatedPlan
        _aiPlannerState.value = AiPlannerUiState.Ready(updatedPlan)
        viewModelScope.launch {
            repository.saveActiveMealPlan(currentUserId, updatedPlan)
            _statusMessage.value = "Added ${newMeal.mealTitle} to Day $dayIndex meal plan"
        }
    }

    fun removeMealFromPersonalPlan(dayIndex: Int, mealIndex: Int) {
        val current = _personalSevenDayPlan.value ?: return
        val updatedDays = current.days.map { day ->
            if (day.dayIndex != dayIndex || day.meals.size <= 4) day else {
                day.copy(meals = day.meals.filterIndexed { idx, _ -> idx != mealIndex })
            }
        }
        val updatedPlan = current.copy(days = updatedDays)
        _personalSevenDayPlan.value = updatedPlan
        _aiPlannerState.value = AiPlannerUiState.Ready(updatedPlan)
        viewModelScope.launch {
            repository.saveActiveMealPlan(currentUserId, updatedPlan)
            _statusMessage.value = "Removed optional meal from Day $dayIndex"
        }
    }

    fun resetPersonalSevenDayPlan(fullProfile: FullHealthProfile) {
        val fresh = PersonalSevenDayDietEngine.buildDefaultSevenDayPlan(fullProfile)
        _personalSevenDayPlan.value = fresh
        _aiPlannerState.value = AiPlannerUiState.Ready(fresh)
        viewModelScope.launch {
            repository.saveActiveMealPlan(currentUserId, fresh)
            _statusMessage.value = "7-day personal meal plan restored"
        }
    }

    fun allowedSwapCatalog(fullProfile: FullHealthProfile, preset: DietPlanPreset): List<FoodCatalogItem> =
        aiPlannerService.filterSafeCatalogForUser(fullProfile, preset, latestCustomCatalog)

    fun recommendedSwapCatalog(
        currentFoodId: String,
        fullProfile: FullHealthProfile,
        preset: DietPlanPreset
    ): List<FoodCatalogItem> {
        val allowed = allowedSwapCatalog(fullProfile, preset)
        return FoodCompositionCatalog.recommendedSubstitutesFor(currentFoodId, allowed).map { it.first }
    }

    fun generateInstantCuratedDietPlan(
        fullProfile: FullHealthProfile,
        mode: MealPlanMode,
        preset: DietPlanPreset
    ) {
        latestFullProfile = fullProfile
        viewModelScope.launch {
            val allowed = allowedSwapCatalog(fullProfile, preset)
            val plan = aiPlannerService.buildCuratedIndianDietPlan(
                profile = fullProfile,
                mode = mode,
                preset = preset,
                allowedCatalog = allowed
            )
            _aiPlannerState.value = AiPlannerUiState.Ready(plan)
            if (mode == MealPlanMode.SEVEN_DAY) {
                _personalSevenDayPlan.value = plan
            }
            repository.saveActiveMealPlan(currentUserId, plan)
            _statusMessage.value = "${preset.label} (${mode.label}) ready"
        }
    }

    // =========================================================================
    // PHASE 4: AI FOOD SCANNER & BARCODE RECOGNITION WORKFLOWS
    // =========================================================================

    fun resetScannerState() {
        _scannerState.value = ScannerUiState.Idle
    }

    fun onCameraPermissionDenied() {
        _scannerState.value = ScannerUiState.Failure(
            ScannerFailure(
                reason = ScannerFailureReason.CAMERA_PERMISSION_DENIED,
                message = "Camera access was denied. Live camera capture requires the CAMERA permission.",
                recoveryHint = "Tap 'Request Camera Permission' after granting access, or switch to Photo Upload / Barcode / Manual Search."
            )
        )
    }

    fun analyzeFoodBitmap(
        bitmap: Bitmap,
        sourceMode: ScannerMode,
        preferBarcodeExtraction: Boolean = false
    ) {
        viewModelScope.launch {
            _scannerState.value = ScannerUiState.AnalyzingImage(
                mode = sourceMode,
                statusText = if (preferBarcodeExtraction) {
                    "EXTRACTING EAN / UPC BARCODE FROM FRAME VIA FIREBASE AI VISION..."
                } else {
                    "ANALYZING FOOD PHOTOGRAPH VIA FIREBASE AI MULTIMODAL VISION..."
                }
            )
            try {
                when (
                    val outcome = aiScannerService.analyzeFoodImage(
                        bitmap = bitmap,
                        sourceMode = sourceMode,
                        customCatalogItems = latestCustomCatalog,
                        preferBarcodeExtraction = preferBarcodeExtraction
                    )
                ) {
                    is VisionScanOutcome.BarcodeDetectedInFrame -> {
                        lookupBarcode(outcome.barcodeDigits)
                    }
                    is VisionScanOutcome.Recognized -> {
                        _scannerState.value = ScannerUiState.ReviewResult(outcome.draft)
                    }
                    is VisionScanOutcome.Failure -> {
                        _scannerState.value = ScannerUiState.Failure(outcome.failure)
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Unexpected error during food image analysis", e)
                _scannerState.value = ScannerUiState.Failure(
                    ScannerFailure(
                        reason = ScannerFailureReason.API_UNAVAILABLE,
                        message = e.localizedMessage ?: "Food scanner encountered an error.",
                        recoveryHint = "Please retry or use Manual Search."
                    )
                )
            }
        }
    }

    fun lookupBarcode(rawBarcode: String) {
        val trimmed = rawBarcode.trim()
        viewModelScope.launch {
            _scannerState.value = ScannerUiState.QueryingBarcode(trimmed)
            when (val outcome = externalApiClient.lookupBarcodeOpenFoodFacts(trimmed)) {
                is BarcodeLookupOutcome.Found -> {
                    _scannerState.value = ScannerUiState.ReviewResult(outcome.draft)
                }
                is BarcodeLookupOutcome.Failure -> {
                    _scannerState.value = ScannerUiState.Failure(outcome.failure)
                }
            }
        }
    }

    fun startManualBarcodeCorrection(
        barcodeDigits: String,
        productName: String,
        brand: String,
        servingGrams: Double,
        caloriesPer100g: Double,
        proteinPer100g: Double,
        carbsPer100g: Double,
        fatPer100g: Double,
        fiberPer100g: Double?,
        ingredientsText: String,
        allergensCsv: String
    ) {
        val cleanCode = barcodeDigits.trim().ifEmpty { "00000000" }
        val (_, formatName) = ScannerCalculationEngine.validateBarcodeFormat(cleanCode)
        val safeGrams = servingGrams.coerceIn(5.0, 2000.0)
        val nutrients = LinkedHashMap<String, Double>().apply {
            put(NutrientKey.CALORIES.key, NutrientEngine.round2(caloriesPer100g.coerceAtLeast(0.0)))
            put(NutrientKey.PROTEIN.key, NutrientEngine.round2(proteinPer100g.coerceAtLeast(0.0)))
            put(NutrientKey.CARBS.key, NutrientEngine.round2(carbsPer100g.coerceAtLeast(0.0)))
            put(NutrientKey.TOTAL_FAT.key, NutrientEngine.round2(fatPer100g.coerceAtLeast(0.0)))
            if (fiberPer100g != null && fiberPer100g >= 0.0) {
                put(NutrientKey.DIETARY_FIBER.key, NutrientEngine.round2(fiberPer100g))
            }
        }
        val cleanAllergens = allergensCsv.split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        val fullTitle = if (brand.isNotBlank() && !productName.contains(brand, ignoreCase = true)) {
            "${productName.trim()} (${brand.trim()})"
        } else {
            productName.trim().ifEmpty { "Packaged Food ($cleanCode)" }
        }

        val draft = FoodScanDraft(
            scanSourceMode = ScannerMode.BARCODE,
            dishName = fullTitle,
            category = FoodCategory.PACKAGED_FOOD,
            sourceType = FoodSourceType.OPEN_FOOD_FACTS,
            confidencePercent = 100,
            confidenceTier = ConfidenceTier.HIGH,
            portionEstimationSupported = true,
            confidenceNotes = "User-verified packaged product nutrition facts panel.",
            visualMissingInfoNotes = listOf(
                "Unlisted trace vitamins and minerals on the packaged label are marked as Unavailable."
            ),
            preparationMethod = PreparationMethod.AS_IDENTIFIED,
            ingredients = listOf(
                ScannedIngredientItem(
                    id = "manual_barcode_$cleanCode",
                    name = fullTitle,
                    matchedCatalogFoodId = null,
                    sourceLabel = "Manual Barcode Label Correction ($cleanCode)",
                    estimatedGrams = safeGrams,
                    confidencePercent = 100,
                    nutrientsPer100g = nutrients
                )
            ),
            packagedBarcodeDetails = PackagedBarcodeDetails(
                barcode = cleanCode,
                format = if (formatName == "INVALID") "EAN/UPC" else formatName,
                brand = brand.trim().ifEmpty { "Custom Brand" },
                productName = productName.trim().ifEmpty { fullTitle },
                servingSizeText = "1 serving (${safeGrams.roundToInt()} g)",
                servingGrams = safeGrams,
                ingredientsText = ingredientsText.trim().ifEmpty { "User-entered packaged food" },
                allergens = cleanAllergens
            )
        )
        _scannerState.value = ScannerUiState.ReviewResult(draft)
    }

    fun openCatalogFoodInScannerReview(
        food: FoodCatalogItem,
        targetSlot: MealSlot = MealSlot.LUNCH
    ) {
        val defaultGrams = food.defaultMeasure.gramsPerUnit.coerceIn(5.0, 2000.0)
        val draft = FoodScanDraft(
            scanSourceMode = ScannerMode.MANUAL_SEARCH,
            dishName = food.name,
            category = food.category,
            sourceType = food.sourceType,
            targetMealSlot = targetSlot,
            confidencePercent = 98,
            confidenceTier = ConfidenceTier.HIGH,
            portionEstimationSupported = true,
            confidenceNotes = food.dataConfidenceNote,
            visualMissingInfoNotes = if (food.sourceType == FoodSourceType.OPEN_FOOD_FACTS) {
                listOf("Packaged label record — unlisted trace vitamins and minerals are shown as Unavailable.")
            } else {
                emptyList()
            },
            preparationMethod = PreparationMethod.AS_IDENTIFIED,
            ingredients = listOf(
                ScannedIngredientItem(
                    id = "manual_${food.foodId}",
                    name = food.name,
                    matchedCatalogFoodId = food.foodId,
                    sourceLabel = food.sourceType.label,
                    estimatedGrams = defaultGrams,
                    confidencePercent = 98,
                    nutrientsPer100g = food.nutrientsPer100g
                )
            )
        )
        _scannerState.value = ScannerUiState.ReviewResult(draft)
    }

    private fun modifyCurrentDraft(transform: (FoodScanDraft) -> FoodScanDraft) {
        val current = (_scannerState.value as? ScannerUiState.ReviewResult)?.draft ?: return
        _scannerState.value = ScannerUiState.ReviewResult(transform(current))
    }

    fun updateScanDraftDishName(newName: String) {
        modifyCurrentDraft { it.copy(dishName = newName) }
    }

    fun updateScanDraftMealSlot(slot: MealSlot) {
        modifyCurrentDraft { it.copy(targetMealSlot = slot) }
    }

    fun updateScanDraftPreparationMethod(method: PreparationMethod) {
        modifyCurrentDraft { it.copy(preparationMethod = method) }
    }

    fun updateScanDraftTotalGrams(newTotalGrams: Double) {
        val safeTotal = newTotalGrams.coerceIn(5.0, 5000.0)
        modifyCurrentDraft { draft ->
            val currentSum = draft.baseIngredientsGrams
            val ratio = if (currentSum > 0.0) safeTotal / currentSum else 1.0
            val scaledIngredients = draft.ingredients.map { ing ->
                ing.copy(estimatedGrams = NutrientEngine.round2((ing.estimatedGrams * ratio).coerceIn(1.0, 5000.0)))
            }
            val updatedBarcode = draft.packagedBarcodeDetails?.copy(
                servingGrams = safeTotal,
                servingSizeText = "1 adjusted serving (${safeTotal.roundToInt()} g)"
            )
            draft.copy(
                ingredients = scaledIngredients,
                overrideTotalGrams = null,
                packagedBarcodeDetails = updatedBarcode
            )
        }
    }

    fun updateScanDraftIngredientGrams(ingredientId: String, newGrams: Double) {
        val safeGrams = newGrams.coerceIn(1.0, 3000.0)
        modifyCurrentDraft { draft ->
            val updated = draft.ingredients.map { ing ->
                if (ing.id == ingredientId) ing.copy(estimatedGrams = safeGrams) else ing
            }
            draft.copy(ingredients = updated, overrideTotalGrams = null)
        }
    }

    fun removeScanDraftIngredient(ingredientId: String) {
        modifyCurrentDraft { draft ->
            if (draft.ingredients.size <= 1) {
                _statusMessage.value = "A scanned dish must retain at least 1 ingredient."
                draft
            } else {
                draft.copy(
                    ingredients = draft.ingredients.filterNot { it.id == ingredientId },
                    overrideTotalGrams = null
                )
            }
        }
    }

    fun addCatalogIngredientToScanDraft(catalogFood: FoodCatalogItem, grams: Double) {
        val safeGrams = grams.coerceIn(5.0, 2000.0)
        modifyCurrentDraft { draft ->
            val added = ScannedIngredientItem(
                id = "added_${UUID.randomUUID().toString().take(8)}",
                name = catalogFood.name,
                matchedCatalogFoodId = catalogFood.foodId,
                sourceLabel = "${catalogFood.sourceType.label} (User Added)",
                estimatedGrams = safeGrams,
                confidencePercent = 100,
                nutrientsPer100g = catalogFood.nutrientsPer100g
            )
            draft.copy(
                ingredients = draft.ingredients + added,
                overrideTotalGrams = null
            )
        }
    }

    fun updateScanDraftPackagedCorrection(
        productName: String,
        brand: String,
        servingGrams: Double,
        ingredientsText: String,
        allergensCsv: String
    ) {
        val safeGrams = servingGrams.coerceIn(5.0, 2000.0)
        val allergensList = allergensCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        modifyCurrentDraft { draft ->
            val existingPkg = draft.packagedBarcodeDetails ?: return@modifyCurrentDraft draft
            val newTitle = if (brand.isNotBlank() && !productName.contains(brand, ignoreCase = true)) {
                "${productName.trim()} (${brand.trim()})"
            } else {
                productName.trim().ifEmpty { draft.dishName }
            }
            val updatedIngs = draft.ingredients.mapIndexed { idx, ing ->
                if (idx == 0) ing.copy(name = newTitle, estimatedGrams = safeGrams) else ing
            }
            draft.copy(
                dishName = newTitle,
                ingredients = updatedIngs,
                overrideTotalGrams = null,
                packagedBarcodeDetails = existingPkg.copy(
                    productName = productName.trim().ifEmpty { existingPkg.productName },
                    brand = brand.trim().ifEmpty { existingPkg.brand },
                    servingGrams = safeGrams,
                    servingSizeText = "1 serving (${safeGrams.roundToInt()} g)",
                    ingredientsText = ingredientsText.trim().ifEmpty { existingPkg.ingredientsText },
                    allergens = allergensList
                )
            )
        }
    }

    fun confirmAndLogScannedFood(onSuccessNavigate: () -> Unit = {}) {
        val currentDraft = (_scannerState.value as? ScannerUiState.ReviewResult)?.draft ?: return
        val catalogItem = currentDraft.toConfirmableCatalogItem()
        val finalGrams = currentDraft.effectiveTotalGrams
        val measureLabel = catalogItem.defaultMeasure.label
        val targetSlot = currentDraft.targetMealSlot

        viewModelScope.launch {
            repository.addFoodLogEntry(
                userId = currentUserId,
                dateKey = todayKey,
                mealSlot = targetSlot,
                food = catalogItem,
                portionGrams = finalGrams,
                measureLabel = measureLabel,
                measureQuantity = 1.0
            ).onSuccess {
                _scannerState.value = ScannerUiState.Idle
                _statusMessage.value = "Added ${catalogItem.name} to ${targetSlot.label}"
                onSuccessNavigate()
            }.onFailure { err ->
                _statusMessage.value = err.localizedMessage ?: "Failed to save scanned food log."
            }
        }
    }

    fun addScannedDraftToMealPlan(
        dayIndex: Int,
        slot: MealSlot,
        onSuccessNavigate: () -> Unit = {}
    ) {
        val currentDraft = (_scannerState.value as? ScannerUiState.ReviewResult)?.draft ?: return
        val catalogItem = currentDraft.toConfirmableCatalogItem()
        val finalGrams = currentDraft.effectiveTotalGrams
        addOptionalMealToPersonalPlan(
            dayIndex = dayIndex.coerceIn(1, 7),
            slot = slot,
            mealTitle = currentDraft.dishName.ifBlank { catalogItem.name },
            food = catalogItem,
            portionGrams = finalGrams
        )
        _scannerState.value = ScannerUiState.Idle
        onSuccessNavigate()
    }

    private companion object {
        const val TAG = "NutritionVM"
    }
}
