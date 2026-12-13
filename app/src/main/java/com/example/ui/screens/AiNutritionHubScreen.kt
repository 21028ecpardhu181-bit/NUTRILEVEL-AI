package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import com.example.ui.icons.AutoAwesome
import com.example.ui.icons.BarChart
import com.example.ui.icons.CalendarMonth
import com.example.ui.icons.CameraAlt
import com.example.ui.icons.ExpandLess
import com.example.ui.icons.ExpandMore
import com.example.ui.icons.PhotoLibrary
import com.example.ui.icons.QrCodeScanner
import com.example.ui.icons.Restaurant
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.ComputedDietPlan
import com.example.domain.DailyCheckin
import com.example.domain.DietPlanPreset
import com.example.domain.FoodCatalogItem
import com.example.domain.FoodCategory
import com.example.domain.FoodLogEntry
import com.example.domain.FoodSourceType
import com.example.domain.FullHealthProfile
import com.example.domain.HairJournalEntry
import com.example.domain.HairTreatmentRecord
import com.example.domain.HouseholdMeasure
import com.example.domain.MealSlot
import com.example.domain.NutrientEngine
import com.example.domain.NutrientKey
import com.example.domain.NutritionCalculator
import com.example.domain.PersonalSevenDayDietEngine
import com.example.domain.PlannedMealStatus
import com.example.ui.DailyTrendPoint
import com.example.ui.NutritionHubState
import com.example.ui.NutritionViewModel
import com.example.ui.WorkoutAndAssistantUiState
import com.example.ui.WorkoutAndAssistantViewModel
import com.example.ui.components.CleanAiAssistantCard
import com.example.ui.components.HudSystemWindow
import com.example.ui.components.NutrientTargetChip
import com.example.ui.theme.CardBorder
import com.example.ui.theme.PrimaryAccent
import com.example.ui.theme.PrimaryText
import com.example.ui.theme.SecondaryAccent
import com.example.ui.theme.SecondaryBackground
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.SoftLavenderSurface
import com.example.ui.theme.SubtleSurface
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber
import java.time.LocalDate
import kotlin.math.roundToInt

enum class NutritionSectionTab(val label: String, val icon: ImageVector) {
    DIET_PLAN("My Diet Plan", Icons.Filled.CalendarMonth),
    FOOD_LOG("Daily Food Log", Icons.Filled.Restaurant),
    FOOD_SCAN("Food Scan", Icons.Filled.QrCodeScanner),
    AI_ASSISTANT("Nutri AI", Icons.Filled.AutoAwesome),
    SUMMARY("Summary", Icons.Filled.BarChart)
}

private val NUTRITION_AI_QUICK_PROMPTS = listOf(
    "I don't have chicken today",
    "I have only ₹50 for dinner",
    "I don't have oats",
    "Suggest a cheap alternative to Greek yogurt",
    "What else should I eat today?"
)

/**
 * Phase 1 Reset — Clean Nutrition Module containing only the 5 core features:
 * 1. My Diet Plan (clean empty state prepared for Phase 2 seven-day plan)
 * 2. Daily Food Log (real Firestore meal logs + clean food search/add)
 * 3. Food Scan (integrated entry to Camera AI, Photo Upload, Barcode & Manual Search)
 * 4. AI Nutrition Assistant (Firebase AI Logic grounded in real Firestore records)
 * 5. Nutrition Summary (daily calories/macros, editable targets, 7-day history)
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiNutritionHubScreen(
    fullProfile: FullHealthProfile,
    hubState: NutritionHubState,
    searchQuery: String,
    selectedCategory: FoodCategory?,
    selectedSource: FoodSourceType?,
    nutritionViewModel: NutritionViewModel,
    workoutUiState: WorkoutAndAssistantUiState,
    workoutViewModel: WorkoutAndAssistantViewModel,
    todayCheckin: DailyCheckin? = null,
    hairJournalEntries: List<HairJournalEntry> = emptyList(),
    hairTreatments: List<HairTreatmentRecord> = emptyList(),
    initialTab: NutritionSectionTab = NutritionSectionTab.DIET_PLAN,
    onOpenFoodScanner: () -> Unit = {},
    onUpdateNutritionTargets: (Int, Int, Int, Int, Int, Int?) -> Unit = { _, _, _, _, _, _ -> },
    modifier: Modifier = Modifier
) {
    LaunchedEffect(fullProfile) {
        nutritionViewModel.syncUserProfile(fullProfile)
    }

    val personalPlanState by nutritionViewModel.personalSevenDayPlan.collectAsStateWithLifecycle()
    val plannedMealStatuses by nutritionViewModel.plannedMealStatuses.collectAsStateWithLifecycle()
    val activePersonalPlan = remember(personalPlanState, fullProfile) {
        personalPlanState ?: PersonalSevenDayDietEngine.buildDefaultSevenDayPlan(fullProfile)
    }
    val allowedSwapCatalog = remember(fullProfile, hubState.customRecipes) {
        nutritionViewModel.allowedSwapCatalog(fullProfile, DietPlanPreset.LEAN_BODY)
    }

    var activeTab by remember(initialTab) { mutableStateOf(initialTab) }
    var isAddingFood by remember { mutableStateOf(false) }

    Column(
        modifier = modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Minimal top section switcher (white surface + light lavender active chip)
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = SecondaryBackground
        ) {
            FlowRow(
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                NutritionSectionTab.entries.forEach { tab ->
                    val selected = activeTab == tab
                    FilterChip(
                        selected = selected,
                        onClick = {
                            activeTab = tab
                            if (tab != NutritionSectionTab.FOOD_LOG) {
                                isAddingFood = false
                            }
                        },
                        label = {
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SoftLavenderSurface,
                            selectedLabelColor = PrimaryAccent,
                            selectedLeadingIconColor = PrimaryAccent
                        ),
                        modifier = Modifier.testTag("nutrition_tab_${tab.name.lowercase()}")
                    )
                }
            }
        }
        HorizontalDivider(thickness = 1.dp, color = CardBorder)

        when (activeTab) {
            NutritionSectionTab.DIET_PLAN -> PersonalMealPlanSection(
                fullProfile = fullProfile,
                hubState = hubState,
                plan = activePersonalPlan,
                plannedMealStatuses = plannedMealStatuses,
                mealStatusKeyFor = { dIdx, mIdx -> nutritionViewModel.mealStatusKey(dIdx, mIdx) },
                allowedSwapCatalog = allowedSwapCatalog,
                onLogMealAsEaten = { dIdx, mIdx, meal ->
                    nutritionViewModel.logPlannedMealAsEaten(dIdx, mIdx, meal)
                },
                onMarkMealSkipped = { dIdx, mIdx, title ->
                    nutritionViewModel.markPlannedMealSkipped(dIdx, mIdx, title)
                },
                onResetMealStatus = { dIdx, mIdx ->
                    nutritionViewModel.resetPlannedMealStatus(dIdx, mIdx)
                },
                onEditIngredientGrams = { dIdx, mIdx, iIdx, grams ->
                    nutritionViewModel.editPersonalMealIngredientGrams(dIdx, mIdx, iIdx, grams)
                },
                onReplaceIngredient = { dIdx, mIdx, iIdx, food, grams ->
                    nutritionViewModel.replacePersonalMealIngredient(dIdx, mIdx, iIdx, food, grams)
                },
                onAddOptionalMeal = { dIdx, slot, title, food, grams ->
                    nutritionViewModel.addOptionalMealToPersonalPlan(dIdx, slot, title, food, grams)
                },
                onRemoveOptionalMeal = { dIdx, mIdx ->
                    nutritionViewModel.removeMealFromPersonalPlan(dIdx, mIdx)
                },
                onUpdateFoodPrice = { foodId, foodName, price ->
                    nutritionViewModel.updateCustomFoodPricePerKg(foodId, foodName, price)
                },
                onResetPlan = {
                    nutritionViewModel.resetPersonalSevenDayPlan(fullProfile)
                },
                onOpenDailyLog = {
                    activeTab = NutritionSectionTab.FOOD_LOG
                    isAddingFood = false
                }
            )

            NutritionSectionTab.FOOD_LOG -> {
                if (isAddingFood) {
                    FoodSearchAndLogSubScreen(
                        searchQuery = searchQuery,
                        onSearchQueryChange = nutritionViewModel::updateSearchQuery,
                        selectedCategory = selectedCategory,
                        onSelectCategory = nutritionViewModel::selectCategoryFilter,
                        selectedSource = selectedSource,
                        onSelectSource = nutritionViewModel::selectSourceFilter,
                        searchResults = hubState.searchResults,
                        isSearchingRemote = hubState.isSearchingRemote,
                        remoteSearchNote = hubState.remoteSearchNote,
                        onSearchRemoteDatabases = nutritionViewModel::searchExternalDatabases,
                        onLogFood = { slot, food, grams, lbl, qty ->
                            nutritionViewModel.logFoodItem(slot, food, grams, lbl, qty)
                            isAddingFood = false
                        },
                        customRecipes = hubState.customRecipes,
                        onCreateHomemadeRecipe = nutritionViewModel::createHomemadeRecipe,
                        onCreateCustomFood = nutritionViewModel::createCustomFood,
                        onDeleteCustomRecipe = nutritionViewModel::deleteCustomRecipe,
                        onBackToLog = { isAddingFood = false }
                    )
                } else {
                    DailyFoodLogSection(
                        fullProfile = fullProfile,
                        hubState = hubState,
                        activePersonalPlan = activePersonalPlan,
                        plannedMealStatuses = plannedMealStatuses,
                        mealStatusKeyFor = { dIdx, mIdx -> nutritionViewModel.mealStatusKey(dIdx, mIdx) },
                        onAddFoodClick = { isAddingFood = true },
                        onOpenScanner = onOpenFoodScanner,
                        onOpenDietPlan = { activeTab = NutritionSectionTab.DIET_PLAN },
                        onUpdatePortion = { entry, newGrams, newLbl, newQty, newSlot ->
                            nutritionViewModel.updateLoggedFoodPortion(entry, newGrams, newLbl, newQty, newSlot)
                        },
                        onDeleteEntry = { logId ->
                            nutritionViewModel.deleteLoggedFood(logId)
                        }
                    )
                }
            }

            NutritionSectionTab.FOOD_SCAN -> FoodScanEntrySection(
                onOpenFoodScanner = onOpenFoodScanner
            )

            NutritionSectionTab.AI_ASSISTANT -> {
                val nutritionMessages = remember(workoutUiState.assistantMessages) {
                    workoutUiState.assistantMessages.filter { msg ->
                        msg.safetyTags.contains("DOMAIN_NUTRITION")
                    }
                }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    item {
                        CleanAiAssistantCard(
                            title = "Nutri AI – Your Personal Food Assistant",
                            subtitle = "Connected to your 1,950 kcal / 140g protein targets, 7-day meal plan, daily food log, and verified local food prices.",
                            quickPrompts = NUTRITION_AI_QUICK_PROMPTS,
                            messages = nutritionMessages,
                            isStreaming = workoutUiState.isAssistantStreaming,
                            streamingPartialText = workoutUiState.streamingPartialText,
                            lastFailedQuestion = workoutUiState.lastFailedQuestion,
                            inputPlaceholder = "Ask for cheap swaps, remaining macros, or meal adjustments...",
                            testTagPrefix = "nutrition_ai",
                            onSendQuestion = { query ->
                                workoutViewModel.askAiHealthAssistant(
                                    question = query,
                                    fullProfile = fullProfile,
                                    todayAggregated = hubState.todayAggregated,
                                    latestHairJournal = hairJournalEntries.firstOrNull(),
                                    activeTreatments = hairTreatments,
                                    todayEntries = hubState.todayEntries,
                                    sevenDayLogsByDate = hubState.sevenDayLogsByDate,
                                    allHairJournalEntries = hairJournalEntries,
                                    activeDietPlan = activePersonalPlan,
                                    todayCheckin = todayCheckin,
                                    isRetry = false,
                                    domainMode = "NUTRITION"
                                )
                            },
                            onRetryQuestion = { retryQuery ->
                                workoutViewModel.askAiHealthAssistant(
                                    question = retryQuery,
                                    fullProfile = fullProfile,
                                    todayAggregated = hubState.todayAggregated,
                                    latestHairJournal = hairJournalEntries.firstOrNull(),
                                    activeTreatments = hairTreatments,
                                    todayEntries = hubState.todayEntries,
                                    sevenDayLogsByDate = hubState.sevenDayLogsByDate,
                                    allHairJournalEntries = hairJournalEntries,
                                    activeDietPlan = activePersonalPlan,
                                    todayCheckin = todayCheckin,
                                    isRetry = true,
                                    domainMode = "NUTRITION"
                                )
                            },
                            onClearHistory = { workoutViewModel.clearChatHistory("DOMAIN_NUTRITION") },
                            modifier = Modifier.widthIn(max = 760.dp)
                        )
                    }
                }
            }

            NutritionSectionTab.SUMMARY -> NutritionSummarySection(
                fullProfile = fullProfile,
                hubState = hubState,
                onUpdateNutritionTargets = onUpdateNutritionTargets
            )
        }
    }
}

/**
 * 2. Daily Food Log — Real consumed meal log showing Remaining Calories & Protein,
 * distinguishing Planned Meals (Eaten / Skipped / Pending) vs. Actually Consumed & Additional foods.
 */
@Composable
private fun DailyFoodLogSection(
    fullProfile: FullHealthProfile,
    hubState: NutritionHubState,
    activePersonalPlan: ComputedDietPlan,
    plannedMealStatuses: Map<String, String>,
    mealStatusKeyFor: (Int, Int) -> String,
    onAddFoodClick: () -> Unit,
    onOpenScanner: () -> Unit,
    onOpenDietPlan: () -> Unit,
    onUpdatePortion: (FoodLogEntry, Double, String, Double, MealSlot) -> Unit,
    onDeleteEntry: (String) -> Unit
) {
    var entryBeingEdited by remember { mutableStateOf<FoodLogEntry?>(null) }

    val core = fullProfile.core
    val agg = hubState.todayAggregated
    val todayKcal = (agg.valueOrNull(NutrientKey.CALORIES) ?: 0.0).roundToInt()
    val todayProtein = (agg.valueOrNull(NutrientKey.PROTEIN) ?: 0.0).roundToInt()
    val remainingKcal = core.targetCalories - todayKcal
    val remainingProtein = core.targetProteinG - todayProtein

    val todayDayIdx = remember {
        try {
            LocalDate.now().dayOfWeek.value.coerceIn(1, 7)
        } catch (_: Exception) {
            1
        }
    }
    val todayPlannedDay = activePersonalPlan.days.firstOrNull { it.dayIndex == todayDayIdx }
        ?: activePersonalPlan.days.firstOrNull()
    val plannedMeals = todayPlannedDay?.meals.orEmpty()
    val eatenCount = plannedMeals.indices.count { mIdx ->
        plannedMealStatuses[mealStatusKeyFor(todayDayIdx, mIdx)] == PlannedMealStatus.EATEN.name
    }
    val skippedCount = plannedMeals.indices.count { mIdx ->
        plannedMealStatuses[mealStatusKeyFor(todayDayIdx, mIdx)] == PlannedMealStatus.SKIPPED.name
    }
    val pendingCount = (plannedMeals.size - eatenCount - skippedCount).coerceAtLeast(0)
    val additionalEntries = hubState.todayEntries.filterNot { it.measureLabel.endsWith("(Plan)") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("nutrition_daily_food_log_section"),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            HudSystemWindow(
                title = "Daily Food Log",
                accentColor = PrimaryAccent,
                modifier = Modifier.widthIn(max = 760.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    NutrientTargetChip(
                        label = "Consumed",
                        value = "$todayKcal / ${core.targetCalories} kcal",
                        accentColor = PrimaryAccent,
                        modifier = Modifier.weight(1f)
                    )
                    NutrientTargetChip(
                        label = if (remainingKcal >= 0) "Remaining" else "Over Target",
                        value = "${kotlin.math.abs(remainingKcal)} kcal",
                        accentColor = if (remainingKcal >= 0) SuccessGreen else WarningAmber,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    NutrientTargetChip(
                        label = "Protein Eaten",
                        value = "${todayProtein}g / ${core.targetProteinG}g",
                        accentColor = SuccessGreen,
                        modifier = Modifier.weight(1f)
                    )
                    NutrientTargetChip(
                        label = if (remainingProtein >= 0) "Protein Left" else "Protein Met",
                        value = if (remainingProtein >= 0) "${remainingProtein}g left" else "+${-remainingProtein}g",
                        accentColor = SecondaryAccent,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = SubtleSurface.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, CardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Plan: $eatenCount eaten • $pendingCount planned • $skippedCount skipped • ${additionalEntries.size} extra",
                            style = MaterialTheme.typography.labelSmall,
                            color = SecondaryText,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(
                            onClick = onOpenDietPlan,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text("Plan", style = MaterialTheme.typography.labelSmall, color = PrimaryAccent)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onAddFoodClick,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PrimaryAccent,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("food_log_add_food_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add Food", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onOpenScanner,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        border = BorderStroke(1.dp, CardBorder),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("food_log_scan_food_button")
                    ) {
                        Icon(Icons.Filled.QrCodeScanner, contentDescription = null, tint = PrimaryAccent, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Scan Food", style = MaterialTheme.typography.labelMedium, color = PrimaryText, maxLines = 1)
                    }
                }
            }
        }

        item {
            HudSystemWindow(
                title = "Today's Meals",
                accentColor = SecondaryAccent,
                modifier = Modifier.widthIn(max = 760.dp)
            ) {
                MealSlot.entries.forEachIndexed { idx, slot ->
                    if (idx > 0) {
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 10.dp),
                            color = CardBorder
                        )
                    }
                    val slotEntries = hubState.todayEntries.filter { it.slotEnum() == slot }
                    val slotKcal = slotEntries.sumOf { it.calories }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = slot.label,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = PrimaryText
                        )
                        Text(
                            text = "$slotKcal kcal",
                            style = MaterialTheme.typography.labelMedium,
                            color = SecondaryText
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    if (slotEntries.isEmpty()) {
                        Text(
                            text = "No items logged.",
                            style = MaterialTheme.typography.bodySmall,
                            color = SecondaryText
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            slotEntries.forEach { entry ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = SubtleSurface.copy(alpha = 0.55f),
                                    border = BorderStroke(1.dp, CardBorder)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    text = entry.foodName,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.Medium,
                                                    color = PrimaryText
                                                )
                                                val isFromPlan = entry.measureLabel.endsWith("(Plan)")
                                                Surface(
                                                    shape = RoundedCornerShape(5.dp),
                                                    color = if (isFromPlan) SoftLavenderSurface else SubtleSurface
                                                ) {
                                                    Text(
                                                        text = if (isFromPlan) "Plan" else "Extra",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = if (isFromPlan) PrimaryAccent else SecondaryText,
                                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                    )
                                                }
                                            }
                                            Text(
                                                text = "${entry.portionGrams.roundToInt()} g • ${entry.calories} kcal • P ${entry.proteinG}g • C ${entry.carbsG}g • F ${entry.fatG}g",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = SecondaryText
                                            )
                                        }
                                        Row {
                                            IconButton(
                                                onClick = { entryBeingEdited = entry },
                                                modifier = Modifier
                                                    .size(36.dp)
                                                    .testTag("edit_log_${entry.id}")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Edit,
                                                    contentDescription = "Edit portion",
                                                    tint = PrimaryAccent,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                            IconButton(
                                                onClick = { onDeleteEntry(entry.id) },
                                                modifier = Modifier
                                                    .size(36.dp)
                                                    .testTag("delete_log_${entry.id}")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Delete,
                                                    contentDescription = "Remove food item",
                                                    tint = MaterialTheme.colorScheme.error,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    entryBeingEdited?.let { existing ->
        val tempFood = FoodCatalogItem(
            foodId = existing.foodId,
            name = existing.foodName,
            subtitle = existing.slotEnum().label,
            sourceType = existing.sourceEnum(),
            category = FoodCategory.fromRaw(existing.category),
            isVegetarian = true,
            defaultMeasure = HouseholdMeasure(existing.measureLabel, existing.portionGrams),
            householdMeasures = listOf(
                HouseholdMeasure(existing.measureLabel, existing.portionGrams),
                HouseholdMeasure("100 grams", 100.0),
                HouseholdMeasure("1 gram", 1.0)
            ),
            nutrientsPer100g = existing.nutrientsPer100g
        )
        PortionSelectionDialog(
            food = tempFood,
            initialSlot = existing.slotEnum(),
            initialGrams = existing.portionGrams,
            confirmButtonLabel = "Save Portion",
            onDismiss = { entryBeingEdited = null },
            onConfirmLog = { newSlot, newGrams, newLbl, newQty ->
                onUpdatePortion(existing, newGrams, newLbl, newQty, newSlot)
                entryBeingEdited = null
            }
        )
    }
}

/**
 * 3. Food Scan — Clean entry into the existing Camera AI, Photo Upload, Barcode & Manual Food Scanner.
 */
@Composable
private fun FoodScanEntrySection(
    onOpenFoodScanner: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("nutrition_food_scan_section"),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            HudSystemWindow(
                title = "Food Scanner",
                accentColor = PrimaryAccent,
                modifier = Modifier.widthIn(max = 760.dp)
            ) {
                Text(
                    text = "Identify dishes from your camera or gallery, scan packaged barcodes via Open Food Facts, or look up verified nutrition values before logging.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SecondaryText
                )
                Spacer(modifier = Modifier.height(14.dp))

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ScanCapabilityRow(
                        icon = Icons.Filled.CameraAlt,
                        title = "Camera Meal Recognition",
                        subtitle = "Capture a photo of your plate to estimate ingredients and macros"
                    )
                    ScanCapabilityRow(
                        icon = Icons.Filled.PhotoLibrary,
                        title = "Gallery Photo Upload",
                        subtitle = "Analyze a saved food photo using the Android Photo Picker"
                    )
                    ScanCapabilityRow(
                        icon = Icons.Filled.QrCodeScanner,
                        title = "Packaged Barcode Lookup",
                        subtitle = "Read EAN/UPC labels with automatic nutrition breakdown"
                    )
                    ScanCapabilityRow(
                        icon = Icons.Filled.Search,
                        title = "Verified Manual Lookup",
                        subtitle = "Confirm or adjust portions before adding to your Daily Food Log"
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))
                Button(
                    onClick = onOpenFoodScanner,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PrimaryAccent,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("launch_food_scanner_button")
                ) {
                    Icon(Icons.Filled.QrCodeScanner, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Open Food Scanner", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun ScanCapabilityRow(
    icon: ImageVector,
    title: String,
    subtitle: String
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = SoftLavenderSurface.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, CardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = PrimaryAccent,
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = PrimaryText,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = SecondaryText
                )
            }
        }
    }
}

/**
 * 5. Nutrition Summary — Clean calories, macros, key micronutrients, and 7-day history.
 */
@Composable
private fun NutritionSummarySection(
    fullProfile: FullHealthProfile,
    hubState: NutritionHubState,
    onUpdateNutritionTargets: (Int, Int, Int, Int, Int, Int?) -> Unit
) {
    val core = fullProfile.core
    val agg = hubState.todayAggregated

    val consumedCalories = (agg.valueOrNull(NutrientKey.CALORIES) ?: 0.0).roundToInt()
    val energyRemaining = core.targetCalories - consumedCalories
    val consumedProtein = agg.valueOrNull(NutrientKey.PROTEIN) ?: 0.0
    val consumedCarbs = agg.valueOrNull(NutrientKey.CARBS) ?: 0.0
    val consumedFat = agg.valueOrNull(NutrientKey.TOTAL_FAT) ?: 0.0
    val consumedFiber = agg.valueOrNull(NutrientKey.DIETARY_FIBER)

    var showKeyMicronutrients by remember { mutableStateOf(false) }
    var showEditTargetsDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("nutrition_summary_section"),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            HudSystemWindow(
                title = "Nutrition Summary",
                accentColor = PrimaryAccent,
                modifier = Modifier.widthIn(max = 760.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Lean physique target • Maintenance 2,200–2,300 kcal",
                            style = MaterialTheme.typography.bodySmall,
                            color = SecondaryText
                        )
                        Text(
                            text = "Preferred 1,900–2,000 kcal • Occasional limit 2,200 kcal",
                            style = MaterialTheme.typography.labelSmall,
                            color = PrimaryAccent
                        )
                    }
                    TextButton(
                        onClick = { showEditTargetsDialog = true },
                        modifier = Modifier.testTag("open_edit_nutrition_targets_button")
                    ) {
                        Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Edit Targets", style = MaterialTheme.typography.labelMedium)
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    NutrientTargetChip(
                        label = "Calories",
                        value = "$consumedCalories / ${core.targetCalories} kcal",
                        accentColor = PrimaryAccent,
                        modifier = Modifier.weight(1f)
                    )
                    NutrientTargetChip(
                        label = if (energyRemaining >= 0) "Remaining" else "Over Target",
                        value = "${kotlin.math.abs(energyRemaining)} kcal",
                        accentColor = if (energyRemaining >= 0) SuccessGreen else WarningAmber,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))
                CleanMacroBar("Protein", consumedProtein, core.targetProteinG.toDouble(), "g", SuccessGreen)
                Spacer(modifier = Modifier.height(10.dp))
                CleanMacroBar("Carbohydrates", consumedCarbs, core.targetCarbsG.toDouble(), "g", PrimaryAccent)
                Spacer(modifier = Modifier.height(10.dp))
                CleanMacroBar("Fat", consumedFat, core.targetFatG.toDouble(), "g", SecondaryAccent)
                Spacer(modifier = Modifier.height(10.dp))
                CleanMacroBar(
                    label = "Dietary Fibre",
                    consumed = consumedFiber ?: 0.0,
                    target = core.targetFiberG.toDouble(),
                    unit = "g",
                    color = SuccessGreen,
                    unavailable = hubState.todayEntries.isNotEmpty() && consumedFiber == null
                )

                Spacer(modifier = Modifier.height(12.dp))
                OutlinedButton(
                    onClick = { showKeyMicronutrients = !showKeyMicronutrients },
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    border = BorderStroke(1.dp, CardBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("toggle_view_key_micronutrients")
                ) {
                    Icon(
                        imageVector = if (showKeyMicronutrients) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                        contentDescription = null,
                        tint = PrimaryAccent,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (showKeyMicronutrients) "Hide micronutrients" else "View key vitamins & minerals",
                        style = MaterialTheme.typography.labelMedium,
                        color = PrimaryText
                    )
                }

                AnimatedVisibility(visible = showKeyMicronutrients) {
                    Column(
                        modifier = Modifier.padding(top = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HorizontalDivider(color = CardBorder)
                        val keyNutrients = listOf(
                            NutrientKey.IRON to core.targetIronMg,
                            NutrientKey.ZINC to core.targetZincMg,
                            NutrientKey.VITAMIN_D to core.targetVitaminDIu.toDouble(),
                            NutrientKey.VITAMIN_B12 to NutrientKey.VITAMIN_B12.defaultDailyDri,
                            NutrientKey.VITAMIN_B7 to core.targetBiotinMcg.toDouble(),
                            NutrientKey.CALCIUM to NutrientKey.CALCIUM.defaultDailyDri,
                            NutrientKey.OMEGA_3 to NutrientKey.OMEGA_3.defaultDailyDri
                        )
                        keyNutrients.forEach { (key, target) ->
                            val value = agg.valueOrNull(key)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = key.label,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = PrimaryText
                                )
                                Text(
                                    text = if (value == null) {
                                        if (hubState.todayEntries.isEmpty()) "0 / ${NutrientEngine.formatNumber(target)} ${key.unit}"
                                        else "Unavailable"
                                    } else {
                                        "${NutrientEngine.formatNumber(value)} / ${NutrientEngine.formatNumber(target)} ${key.unit}"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SecondaryText
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            HudSystemWindow(
                title = "7-Day Calorie Consistency",
                accentColor = SecondaryAccent,
                modifier = Modifier.widthIn(max = 760.dp)
            ) {
                CleanSevenDayTrendBars(
                    points = hubState.weeklyTrend,
                    targetCalories = core.targetCalories
                )
            }
        }
    }

    if (showEditTargetsDialog) {
        EditNutritionTargetsDialog(
            initialCalories = core.targetCalories,
            initialProteinG = core.targetProteinG,
            initialFatG = core.targetFatG,
            initialCarbsG = core.targetCarbsG,
            initialFiberG = core.targetFiberG,
            onDismiss = { showEditTargetsDialog = false },
            onSaveTargets = { cal, prot, fat, carbs, fib, budget ->
                onUpdateNutritionTargets(cal, prot, fat, carbs, fib, budget)
                showEditTargetsDialog = false
            }
        )
    }
}

@Composable
private fun CleanMacroBar(
    label: String,
    consumed: Double,
    target: Double,
    unit: String,
    color: Color,
    unavailable: Boolean = false
) {
    val safeTarget = target.coerceAtLeast(1.0)
    val progress = if (unavailable) 0f else (consumed / safeTarget).toFloat().coerceIn(0f, 1f)
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                color = PrimaryText
            )
            Text(
                text = if (unavailable) "Unavailable" else "${NutrientEngine.formatNumber(consumed)} / ${NutrientEngine.formatNumber(target)} $unit",
                style = MaterialTheme.typography.labelSmall,
                color = SecondaryText
            )
        }
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(RoundedCornerShape(4.dp)),
            color = color,
            trackColor = SubtleSurface
        )
    }
}

@Composable
private fun CleanSevenDayTrendBars(
    points: List<DailyTrendPoint>,
    targetCalories: Int
) {
    val safeTarget = targetCalories.coerceAtLeast(1200)
    if (points.isEmpty()) {
        Text(
            text = "Log meals to see your 7-day nutrition consistency.",
            style = MaterialTheme.typography.bodySmall,
            color = SecondaryText
        )
        return
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(110.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(SubtleSurface.copy(alpha = 0.5f))
            .padding(horizontal = 10.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.Bottom
    ) {
        points.takeLast(7).forEach { pt ->
            val ratio = (pt.calories.toFloat() / safeTarget.toFloat()).coerceIn(0.08f, 1f)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom,
                modifier = Modifier.fillMaxHeight()
            ) {
                Text(
                    text = if (pt.calories > 0) "${pt.calories}" else "—",
                    style = MaterialTheme.typography.labelSmall,
                    color = SecondaryText
                )
                Spacer(modifier = Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .width(20.dp)
                        .fillMaxHeight(ratio * 0.6f)
                        .clip(RoundedCornerShape(5.dp))
                        .background(if (pt.calories > 0) PrimaryAccent else CardBorder)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = pt.shortLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = SecondaryText
                )
            }
        }
    }
}

@Composable
fun EditNutritionTargetsDialog(
    initialCalories: Int,
    initialProteinG: Int,
    initialFatG: Int,
    initialCarbsG: Int,
    initialFiberG: Int,
    initialDailyBudgetInr: Int = 150,
    onDismiss: () -> Unit,
    onSaveTargets: (Int, Int, Int, Int, Int, Int?) -> Unit
) {
    var caloriesText by remember(initialCalories) { mutableStateOf(initialCalories.toString()) }
    var proteinText by remember(initialProteinG) { mutableStateOf(initialProteinG.toString()) }
    var fatText by remember(initialFatG) { mutableStateOf(initialFatG.toString()) }
    var fiberText by remember(initialFiberG) { mutableStateOf(initialFiberG.toString()) }

    val parsedCal = caloriesText.toIntOrNull()?.coerceIn(1200, 6000) ?: initialCalories.coerceIn(1200, 6000)
    val parsedProt = proteinText.toIntOrNull()?.coerceIn(45, 350) ?: initialProteinG.coerceIn(45, 350)
    val parsedFat = fatText.toIntOrNull()?.coerceIn(30, 220) ?: initialFatG.coerceIn(30, 220)
    val autoRemainingCarbs = NutritionCalculator.calculateRemainingCarbsG(parsedCal, parsedProt, parsedFat)
    val parsedFiber = fiberText.toIntOrNull()?.coerceIn(20, 70) ?: initialFiberG.coerceIn(20, 70)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("Edit Daily Nutrition Targets", style = MaterialTheme.typography.titleLarge)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = caloriesText,
                        onValueChange = { caloriesText = it.filter { ch -> ch.isDigit() }.take(4) },
                        label = { Text("Calories (kcal)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("edit_target_calories_input")
                    )
                    OutlinedTextField(
                        value = proteinText,
                        onValueChange = { proteinText = it.filter { ch -> ch.isDigit() }.take(3) },
                        label = { Text("Protein (g)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("edit_target_protein_input")
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = fatText,
                        onValueChange = { fatText = it.filter { ch -> ch.isDigit() }.take(3) },
                        label = { Text("Fat (g)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("edit_target_fat_input")
                    )
                    OutlinedTextField(
                        value = fiberText,
                        onValueChange = { fiberText = it.filter { ch -> ch.isDigit() }.take(2) },
                        label = { Text("Fibre (g)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("edit_target_fiber_input")
                    )
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = SoftLavenderSurface.copy(alpha = 0.6f),
                    border = BorderStroke(1.dp, CardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Carbohydrates auto-calculated from remaining calories: ${autoRemainingCarbs} g\nPreferred lean cut range: 1,900–2,000 kcal (default 1,950 kcal) • Maintenance: 2,200–2,300 kcal.",
                        style = MaterialTheme.typography.bodySmall,
                        color = PrimaryText,
                        modifier = Modifier.padding(10.dp)
                    )
                }
                if (parsedCal > PersonalSevenDayDietEngine.UPPER_OCCASIONAL_CALORIE_LIMIT) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = WarningAmber.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, WarningAmber.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Heads up: $parsedCal kcal exceeds your 2,200 kcal upper occasional limit for visible abs fat loss. Save only if you intentionally want a maintenance/surplus phase.",
                            style = MaterialTheme.typography.bodySmall,
                            color = PrimaryText,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSaveTargets(
                        parsedCal,
                        parsedProt,
                        parsedFat,
                        autoRemainingCarbs,
                        parsedFiber,
                        initialDailyBudgetInr
                    )
                },
                modifier = Modifier.testTag("save_nutrition_targets_button")
            ) {
                Text("Save Targets")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
