package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.FoodCatalogItem
import com.example.domain.FoodCategory
import com.example.domain.FoodLogEntry
import com.example.domain.FoodSourceType
import com.example.domain.FullHealthProfile
import com.example.domain.HouseholdMeasure
import com.example.domain.MealSlot
import com.example.domain.NutrientCategory
import com.example.domain.NutrientEngine
import com.example.domain.NutrientKey
import com.example.ui.AiPlannerUiState
import com.example.ui.DailyTrendPoint
import com.example.ui.NutritionHubState
import com.example.ui.NutritionViewModel
import com.example.ui.components.HudSystemWindow
import com.example.ui.components.NutrientTargetChip
import com.example.ui.theme.AmberAlert
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldVitality
import com.example.ui.theme.SubtleViolet
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiNutritionHubScreen(
    fullProfile: FullHealthProfile,
    hubState: NutritionHubState,
    searchQuery: String,
    selectedCategory: FoodCategory?,
    selectedSource: FoodSourceType?,
    aiPlannerState: AiPlannerUiState,
    nutritionViewModel: NutritionViewModel,
    onOpenFoodScanner: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    LaunchedEffect(fullProfile) {
        nutritionViewModel.syncUserProfile(fullProfile)
    }

    var activeTab by remember { mutableIntStateOf(0) }

    Column(
        modifier = modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.surface
        ) {
            FlowRow(
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = activeTab == 0,
                    onClick = { activeTab = 0 },
                    label = { Text("Overview") },
                    leadingIcon = { Icon(Icons.Filled.Dashboard, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    modifier = Modifier.testTag("tab_daily_nutrition_dashboard")
                )
                FilterChip(
                    selected = activeTab == 1,
                    onClick = { activeTab = 1 },
                    label = { Text("Add & Search Food") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    modifier = Modifier.testTag("tab_food_search_log")
                )
                FilterChip(
                    selected = activeTab == 2,
                    onClick = { activeTab = 2 },
                    label = { Text("Meal Plan") },
                    leadingIcon = { Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    modifier = Modifier.testTag("tab_ai_diet_planner")
                )
                FilterChip(
                    selected = false,
                    onClick = onOpenFoodScanner,
                    label = { Text("Scan Food") },
                    leadingIcon = { Icon(Icons.Filled.QrCodeScanner, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    modifier = Modifier.testTag("nutrition_open_scanner_chip")
                )
            }
        }
        HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))

        when (activeTab) {
            0 -> DailyNutritionDashboardSubScreen(
                fullProfile = fullProfile,
                hubState = hubState,
                onOpenFoodSearch = { activeTab = 1 },
                onOpenFoodScanner = onOpenFoodScanner,
                onUpdatePortion = { entry, newGrams, newLbl, newQty, newSlot ->
                    nutritionViewModel.updateLoggedFoodPortion(entry, newGrams, newLbl, newQty, newSlot)
                },
                onDeleteEntry = { logId ->
                    nutritionViewModel.deleteLoggedFood(logId)
                }
            )

            1 -> FoodSearchAndLogSubScreen(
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
                },
                customRecipes = hubState.customRecipes,
                onCreateHomemadeRecipe = nutritionViewModel::createHomemadeRecipe,
                onCreateCustomFood = nutritionViewModel::createCustomFood,
                onDeleteCustomRecipe = nutritionViewModel::deleteCustomRecipe
            )

            2 -> AiDietPlannerSubScreen(
                fullProfile = fullProfile,
                aiPlannerState = aiPlannerState,
                allowedSwapFoods = { preset ->
                    nutritionViewModel.allowedSwapCatalog(fullProfile, preset)
                },
                onGeneratePlan = { mode, preset, hint ->
                    nutritionViewModel.generateAiDietPlan(fullProfile, mode, preset, hint)
                },
                onSwapIngredient = { dIdx, slot, ingIdx, replacement ->
                    nutritionViewModel.swapPlanIngredient(dIdx, slot, ingIdx, replacement)
                },
                onLogPlannedMealToToday = { plannedMeal ->
                    nutritionViewModel.logPlannedMealToToday(plannedMeal)
                }
            )
        }
    }
}

@Composable
private fun DailyNutritionDashboardSubScreen(
    fullProfile: FullHealthProfile,
    hubState: NutritionHubState,
    onOpenFoodSearch: () -> Unit,
    onOpenFoodScanner: () -> Unit,
    onUpdatePortion: (FoodLogEntry, Double, String, Double, MealSlot) -> Unit,
    onDeleteEntry: (String) -> Unit
) {
    val core = fullProfile.core
    val agg = hubState.todayAggregated

    val consumedCalories = (agg.valueOrNull(NutrientKey.CALORIES) ?: 0.0).roundToInt()
    val energyRemaining = core.targetCalories - consumedCalories
    val consumedProtein = agg.valueOrNull(NutrientKey.PROTEIN) ?: 0.0
    val consumedCarbs = agg.valueOrNull(NutrientKey.CARBS) ?: 0.0
    val consumedFat = agg.valueOrNull(NutrientKey.TOTAL_FAT) ?: 0.0
    val consumedFiber = agg.valueOrNull(NutrientKey.DIETARY_FIBER)

    var entryBeingEdited by remember { mutableStateOf<FoodLogEntry?>(null) }
    var showAllNutrients by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // 1. Daily Calorie Progress & Macronutrients
        item {
            HudSystemWindow(
                title = "Daily Nutrition Summary",
                modifier = Modifier.widthIn(max = 760.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    NutrientTargetChip(
                        label = "Calories",
                        value = "$consumedCalories / ${core.targetCalories} kcal",
                        accentColor = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    NutrientTargetChip(
                        label = "Remaining",
                        value = if (energyRemaining >= 0) "$energyRemaining kcal left" else "${-energyRemaining} kcal over",
                        accentColor = if (energyRemaining >= 0) EmeraldVitality else AmberAlert,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
                MacroProgressBar("Protein", consumedProtein, core.targetProteinG.toDouble(), "g", EmeraldVitality)
                Spacer(modifier = Modifier.height(8.dp))
                MacroProgressBar("Carbohydrates", consumedCarbs, core.targetCarbsG.toDouble(), "g", ElectricBlue)
                Spacer(modifier = Modifier.height(8.dp))
                MacroProgressBar("Total Fat", consumedFat, core.targetFatG.toDouble(), "g", SubtleViolet)
                Spacer(modifier = Modifier.height(8.dp))
                MacroProgressBar(
                    label = "Dietary Fibre",
                    consumed = consumedFiber ?: 0.0,
                    target = core.targetFiberG.toDouble(),
                    unit = "g",
                    color = EmeraldVitality,
                    unavailable = hubState.todayEntries.isNotEmpty() && consumedFiber == null
                )

                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onOpenFoodSearch,
                        modifier = Modifier.weight(1f).testTag("summary_add_food_button")
                    ) {
                        Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add Food")
                    }
                    OutlinedButton(
                        onClick = onOpenFoodScanner,
                        modifier = Modifier.weight(1f).testTag("summary_scan_food_button")
                    ) {
                        Icon(Icons.Filled.QrCodeScanner, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Scan Food")
                    }
                }
            }
        }

        // 2. Today's Meals (Breakfast, Lunch, Dinner, Snacks)
        item {
            HudSystemWindow(
                title = "Today's Meals (${hubState.todayEntries.size} logged)",
                modifier = Modifier.widthIn(max = 760.dp)
            ) {
                MealSlot.entries.forEachIndexed { idx, slot ->
                    if (idx > 0) {
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 8.dp),
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                        )
                    }
                    val slotEntries = hubState.todayEntries.filter { it.slotEnum() == slot }
                    val slotKcal = slotEntries.sumOf { it.calories }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${slot.label} • $slotKcal kcal",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Surface(
                            onClick = onOpenFoodSearch,
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
                        ) {
                            Text(
                                text = "+ Add food",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }

                    if (slotEntries.isEmpty()) {
                        Text(
                            text = "No items logged for ${slot.label.lowercase()}.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                    } else {
                        Column(
                            modifier = Modifier.padding(top = 4.dp, bottom = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            slotEntries.forEach { entry ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = entry.foodName,
                                                style = MaterialTheme.typography.bodyLarge,
                                                fontWeight = FontWeight.Medium
                                            )
                                            Text(
                                                text = "${entry.portionGrams.roundToInt()} g (${entry.measureLabel}) • ${entry.calories} kcal • P ${entry.proteinG}g • C ${entry.carbsG}g • F ${entry.fatG}g",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Row {
                                            IconButton(
                                                onClick = { entryBeingEdited = entry },
                                                modifier = Modifier
                                                    .size(36.dp)
                                                    .testTag("edit_log_${entry.id}")
                                            ) {
                                                Icon(Icons.Filled.Edit, contentDescription = "Edit portion", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                            }
                                            IconButton(
                                                onClick = { onDeleteEntry(entry.id) },
                                                modifier = Modifier
                                                    .size(36.dp)
                                                    .testTag("delete_log_${entry.id}")
                                            ) {
                                                Icon(Icons.Filled.Delete, contentDescription = "Delete food log", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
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

        // 3. Key Vitamins & Minerals + Expandable "View all nutrients" section
        item {
            HudSystemWindow(
                title = "Key Vitamins & Minerals",
                modifier = Modifier.widthIn(max = 760.dp)
            ) {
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
                    MicronutrientRow(key = key, agg = agg, target = target)
                }

                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { showAllNutrients = !showAllNutrients },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("toggle_view_all_nutrients")
                ) {
                    Icon(
                        imageVector = if (showAllNutrients) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (showAllNutrients) "Hide full nutrient breakdown" else "View all nutrients (35 tracked)")
                }

                AnimatedVisibility(visible = showAllNutrients) {
                    Column(
                        modifier = Modifier.padding(top = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                        Text(
                            text = "Vitamins (A, B1–B12, C, D, E, K)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        val vitamins = NutrientKey.entries.filter { it.category == NutrientCategory.VITAMIN }
                        vitamins.forEach { key ->
                            val target = when (key) {
                                NutrientKey.VITAMIN_D -> core.targetVitaminDIu.toDouble()
                                NutrientKey.VITAMIN_B7 -> core.targetBiotinMcg.toDouble()
                                else -> key.defaultDailyDri
                            }
                            MicronutrientRow(key = key, agg = agg, target = target)
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                        Text(
                            text = "Minerals (Fe, Zn, Mg, Ca, K, Se, I, P, Cu, Mn)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        val minerals = NutrientKey.entries.filter { it.category == NutrientCategory.MINERAL }
                        minerals.forEach { key ->
                            val target = when (key) {
                                NutrientKey.IRON -> core.targetIronMg
                                NutrientKey.ZINC -> core.targetZincMg
                                else -> key.defaultDailyDri
                            }
                            MicronutrientRow(key = key, agg = agg, target = target)
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                        Text(
                            text = "Additional Nutrients (Omega-3/6, Amino Acids, Sodium, Added Sugars)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        val additional = NutrientKey.entries.filter { it.category == NutrientCategory.ADDITIONAL }
                        additional.forEach { key ->
                            MicronutrientRow(key = key, agg = agg, target = key.defaultDailyDri)
                        }
                    }
                }
            }
        }

        // 4. Meal History / 7-Day Calorie & Protein Trend
        item {
            HudSystemWindow(
                title = "7-Day Calorie & Protein History",
                modifier = Modifier.widthIn(max = 760.dp)
            ) {
                WeeklyNutrientTrendChart(
                    points = hubState.weeklyTrend,
                    targetCalories = core.targetCalories
                )
            }
        }
    }

    entryBeingEdited?.let { existing ->
        val tempFood = FoodCatalogItem(
            foodId = existing.foodId,
            name = existing.foodName,
            subtitle = "Logged to ${existing.slotEnum().label}",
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

@Composable
private fun MacroProgressBar(
    label: String,
    consumed: Double,
    target: Double,
    unit: String,
    color: androidx.compose.ui.graphics.Color,
    unavailable: Boolean = false
) {
    val progress = if (target > 0.0) (consumed / target).toFloat().coerceIn(0f, 1f) else 0f
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Text(
                text = if (unavailable) "Unavailable" else "${NutrientEngine.formatNumber(consumed)} / ${NutrientEngine.formatNumber(target)} $unit",
                style = MaterialTheme.typography.labelMedium,
                color = if (unavailable) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
            )
        }
        LinearProgressIndicator(
            progress = { if (unavailable) 0f else progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp)),
            color = color,
            trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
        )
    }
}

@Composable
private fun MicronutrientRow(
    key: NutrientKey,
    agg: NutrientEngine.AggregatedNutrientDay,
    target: Double
) {
    val valOrNull = agg.valueOrNull(key)
    val pct = if (valOrNull != null && target > 0.0) {
        ((valOrNull / target) * 100.0).roundToInt()
    } else null

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = key.label,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1.2f)
        )
        Text(
            text = if (valOrNull == null) {
                "Unavailable"
            } else {
                "${NutrientEngine.formatNumber(valOrNull)} / ${NutrientEngine.formatNumber(target)} ${key.unit}"
            },
            style = MaterialTheme.typography.labelMedium,
            color = if (valOrNull == null) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = if (pct == null) "N/A" else "$pct%",
            style = MaterialTheme.typography.labelMedium,
            color = when {
                pct == null -> MaterialTheme.colorScheme.onSurfaceVariant
                key.upperLimitNote && pct > 100 -> AmberAlert
                pct >= 80 -> EmeraldVitality
                else -> MaterialTheme.colorScheme.primary
            },
            modifier = Modifier.width(48.dp)
        )
    }
}

@Composable
private fun WeeklyNutrientTrendChart(
    points: List<DailyTrendPoint>,
    targetCalories: Int
) {
    val primary = MaterialTheme.colorScheme.primary
    val emerald = EmeraldVitality
    val outline = MaterialTheme.colorScheme.outline
    val maxKcal = maxOf(targetCalories, points.maxOfOrNull { it.calories } ?: 2000, 1500).toFloat()

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
        ) {
            val count = points.size.coerceAtLeast(1)
            val slotW = size.width / count
            val barW = (slotW * 0.45f).coerceAtMost(32.dp.toPx())

            // Target line
            val targetY = size.height - ((targetCalories / maxKcal) * (size.height * 0.85f))
            drawLine(
                color = emerald.copy(alpha = 0.6f),
                start = Offset(0f, targetY),
                end = Offset(size.width, targetY),
                strokeWidth = 1.5.dp.toPx()
            )

            points.forEachIndexed { idx, pt ->
                val xCenter = idx * slotW + slotW / 2f
                val frac = (pt.calories / maxKcal).coerceIn(0.02f, 1f)
                val barH = frac * (size.height * 0.85f)
                drawRoundRect(
                    color = if (pt.calories > 0) primary else outline.copy(alpha = 0.35f),
                    topLeft = Offset(xCenter - barW / 2f, size.height - barH),
                    size = Size(barW, barH),
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            points.forEach { pt ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(pt.shortLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("${pt.calories}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    Text("${pt.proteinG.roundToInt()}g P", style = MaterialTheme.typography.labelSmall, color = EmeraldVitality)
                }
            }
        }
    }
}
