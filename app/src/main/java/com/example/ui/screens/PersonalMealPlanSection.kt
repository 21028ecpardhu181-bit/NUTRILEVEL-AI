package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import com.example.ui.icons.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.FoodCompositionCatalog
import com.example.domain.ComputedDietPlan
import com.example.domain.FoodCatalogItem
import com.example.domain.FullHealthProfile
import com.example.domain.MealSlot
import com.example.domain.NutrientEngine
import com.example.domain.NutrientKey
import com.example.domain.PersonalSevenDayDietEngine
import com.example.domain.PlannedMealIngredient
import com.example.domain.PlannedMealSlot
import com.example.domain.PlannedMealStatus
import com.example.ui.NutritionHubState
import com.example.ui.components.HudSystemWindow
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

/**
 * Phase 2 — Personal 7-Day Diet Plan UI (Day 1 through Day 7).
 * Displays clean meal cards with studio food photos, deterministic nutrition & INR cost estimates,
 * and interactive actions: View Ingredients, Replace Food, Log as Eaten, Edit Quantity, Skip,
 * and Add Optional Meal.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PersonalMealPlanSection(
    fullProfile: FullHealthProfile,
    hubState: NutritionHubState,
    plan: ComputedDietPlan,
    plannedMealStatuses: Map<String, String>,
    mealStatusKeyFor: (Int, Int) -> String,
    allowedSwapCatalog: List<FoodCatalogItem>,
    onLogMealAsEaten: (Int, Int, PlannedMealSlot) -> Unit,
    onMarkMealSkipped: (Int, Int, String) -> Unit,
    onResetMealStatus: (Int, Int) -> Unit,
    onEditIngredientGrams: (Int, Int, Int, Double) -> Unit,
    onReplaceIngredient: (Int, Int, Int, FoodCatalogItem, Double?) -> Unit,
    onAddOptionalMeal: (Int, MealSlot, String, FoodCatalogItem, Double) -> Unit,
    onRemoveOptionalMeal: (Int, Int) -> Unit,
    onUpdateFoodPrice: (String, String, Double) -> Unit,
    onResetPlan: () -> Unit,
    onOpenDailyLog: () -> Unit,
    modifier: Modifier = Modifier
) {
    val defaultDay = remember {
        try {
            LocalDate.now().dayOfWeek.value.coerceIn(1, 7)
        } catch (_: Exception) {
            1
        }
    }
    var selectedDayIndex by remember { mutableIntStateOf(defaultDay) }
    val activeDay = plan.days.firstOrNull { it.dayIndex == selectedDayIndex } ?: plan.days.first()

    val core = fullProfile.core
    val customPrices = hubState.customFoodPrices
    val consumedCal = (hubState.todayAggregated.valueOrNull(NutrientKey.CALORIES) ?: 0.0).roundToInt()
    val consumedProtein = (hubState.todayAggregated.valueOrNull(NutrientKey.PROTEIN) ?: 0.0).roundToInt()
    val remainingCal = (core.targetCalories - consumedCal).coerceAtLeast(0)
    val remainingProtein = (core.targetProteinG - consumedProtein).coerceAtLeast(0)

    // Dialog states
    var mealForQuantityEdit by remember { mutableStateOf<Pair<Int, PlannedMealSlot>?>(null) }
    var mealForFoodSwap by remember { mutableStateOf<Pair<Int, PlannedMealSlot>?>(null) }
    var showAddOptionalMealDialog by remember { mutableStateOf(false) }
    var ingredientForPriceEdit by remember { mutableStateOf<PlannedMealIngredient?>(null) }

    val dayCalories = activeDay.dayCalories
    val dayProtein = activeDay.dayProteinG.roundToInt()
    val dayCarbs = activeDay.dayCarbsG.roundToInt()
    val dayFat = activeDay.dayFatG.roundToInt()
    val dayFiber = activeDay.dayFiberG.roundToInt()
    val dayCost = activeDay.dayEstimatedCostInr(customPrices)
    val calorieRuleText = PersonalSevenDayDietEngine.evaluateCalorieRuleStatus(dayCalories, core.targetCalories)

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("personal_seven_day_diet_list"),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // 1. Live Consumed vs Remaining Banner (never auto-counts planned meals)
        item {
            HudSystemWindow(
                title = "Today's Intake vs Target",
                accentColor = PrimaryAccent,
                modifier = Modifier.widthIn(max = 760.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CompactTargetPill(
                        label = "Consumed",
                        value = "$consumedCal / ${core.targetCalories} kcal",
                        subValue = "$remainingCal kcal left",
                        progress = (consumedCal.toFloat() / core.targetCalories.coerceAtLeast(1200)).coerceIn(0f, 1f),
                        accent = PrimaryAccent,
                        modifier = Modifier.weight(1f)
                    )
                    CompactTargetPill(
                        label = "Protein",
                        value = "$consumedProtein / ${core.targetProteinG} g",
                        subValue = "$remainingProtein g left",
                        progress = (consumedProtein.toFloat() / core.targetProteinG.coerceAtLeast(40)).coerceIn(0f, 1f),
                        accent = SuccessGreen,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Tap 'Log as Eaten' on any meal when consumed.",
                        style = MaterialTheme.typography.labelSmall,
                        color = SecondaryText,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = onOpenDailyLog,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text("Daily Log", style = MaterialTheme.typography.labelMedium, color = PrimaryAccent)
                    }
                }
            }
        }

        // 2. Day 1 – Day 7 Selector + Selected Day Summary
        item {
            HudSystemWindow(
                title = "7-Day Personal Diet Plan",
                accentColor = PrimaryAccent,
                modifier = Modifier.widthIn(max = 760.dp)
            ) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(plan.days) { day ->
                        val selected = day.dayIndex == selectedDayIndex
                        FilterChip(
                            selected = selected,
                            onClick = { selectedDayIndex = day.dayIndex },
                            label = {
                                Text(
                                    text = "Day ${day.dayIndex}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = SoftLavenderSurface,
                                selectedLabelColor = PrimaryAccent
                            ),
                            modifier = Modifier.testTag("diet_plan_day_${day.dayIndex}_chip")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = SoftLavenderSurface.copy(alpha = 0.5f),
                    border = BorderStroke(1.dp, CardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Day ${activeDay.dayIndex} Planned Total",
                                style = MaterialTheme.typography.labelLarge,
                                color = PrimaryText,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "~₹${dayCost.roundToInt()} est.",
                                style = MaterialTheme.typography.labelLarge,
                                color = PrimaryAccent,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "$dayCalories kcal • ${dayProtein}g P • ${dayCarbs}g C • ${dayFat}g F • ${dayFiber}g Fibre",
                            style = MaterialTheme.typography.bodySmall,
                            color = PrimaryText,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = calorieRuleText,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (dayCalories > PersonalSevenDayDietEngine.UPPER_OCCASIONAL_CALORIE_LIMIT) {
                                WarningAmber
                            } else {
                                SuccessGreen
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { showAddOptionalMealDialog = true },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("diet_plan_add_optional_meal_button"),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        border = BorderStroke(1.dp, CardBorder)
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add Optional Meal", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onResetPlan,
                        modifier = Modifier.testTag("diet_plan_reset_button"),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        border = BorderStroke(1.dp, CardBorder)
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Reset", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                    }
                }
            }
        }

        // 3. Meal Cards (Breakfast, Lunch, Snack, Dinner + Optional)
        itemsIndexed(activeDay.meals) { mealIndex, meal ->
            val statusRaw = plannedMealStatuses[mealStatusKeyFor(activeDay.dayIndex, mealIndex)]
            val mealStatus = PlannedMealStatus.entries.firstOrNull { it.name == statusRaw }
                ?: PlannedMealStatus.PLANNED
            val isOptionalMeal = mealIndex >= 4

            PersonalMealCard(
                dayIndex = activeDay.dayIndex,
                mealIndex = mealIndex,
                meal = meal,
                status = mealStatus,
                isOptional = isOptionalMeal,
                customPrices = customPrices,
                onLogAsEaten = { onLogMealAsEaten(activeDay.dayIndex, mealIndex, meal) },
                onSkipMeal = { onMarkMealSkipped(activeDay.dayIndex, mealIndex, meal.mealTitle) },
                onUndoStatus = { onResetMealStatus(activeDay.dayIndex, mealIndex) },
                onOpenReplaceFood = { mealForFoodSwap = mealIndex to meal },
                onOpenEditQuantity = { mealForQuantityEdit = mealIndex to meal },
                onEditPrice = { ingredientForPriceEdit = it },
                onRemoveOptional = if (isOptionalMeal) {
                    { onRemoveOptionalMeal(activeDay.dayIndex, mealIndex) }
                } else null,
                modifier = Modifier.widthIn(max = 760.dp)
            )
        }
    }

    // Edit Quantity Dialog
    mealForQuantityEdit?.let { (mealIndex, meal) ->
        EditMealQuantitiesDialog(
            meal = meal,
            onDismiss = { mealForQuantityEdit = null },
            onSaveIngredientGrams = { ingIdx, grams ->
                onEditIngredientGrams(activeDay.dayIndex, mealIndex, ingIdx, grams)
            }
        )
    }

    // Replace Food Dialog
    mealForFoodSwap?.let { (mealIndex, meal) ->
        ReplaceMealIngredientDialog(
            meal = meal,
            allowedCatalog = allowedSwapCatalog,
            customPrices = customPrices,
            onDismiss = { mealForFoodSwap = null },
            onConfirmSwap = { ingIdx, replacementFood, grams ->
                onReplaceIngredient(activeDay.dayIndex, mealIndex, ingIdx, replacementFood, grams)
                mealForFoodSwap = null
            }
        )
    }

    // Add Optional Meal Dialog
    if (showAddOptionalMealDialog) {
        AddOptionalMealDialog(
            dayIndex = activeDay.dayIndex,
            catalog = allowedSwapCatalog,
            onDismiss = { showAddOptionalMealDialog = false },
            onAddMeal = { slot, title, food, grams ->
                onAddOptionalMeal(activeDay.dayIndex, slot, title, food, grams)
                showAddOptionalMealDialog = false
            }
        )
    }

    // Edit Food Price Dialog
    ingredientForPriceEdit?.let { ing ->
        EditLocalFoodPriceDialog(
            ingredient = ing,
            currentPricePerKg = ing.pricePerKgInr(customPrices),
            onDismiss = { ingredientForPriceEdit = null },
            onSavePrice = { newPrice ->
                onUpdateFoodPrice(ing.foodId, ing.foodName, newPrice)
                ingredientForPriceEdit = null
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PersonalMealCard(
    dayIndex: Int,
    mealIndex: Int,
    meal: PlannedMealSlot,
    status: PlannedMealStatus,
    isOptional: Boolean,
    customPrices: Map<String, Double>,
    onLogAsEaten: () -> Unit,
    onSkipMeal: () -> Unit,
    onUndoStatus: () -> Unit,
    onOpenReplaceFood: () -> Unit,
    onOpenEditQuantity: () -> Unit,
    onEditPrice: (PlannedMealIngredient) -> Unit,
    onRemoveOptional: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    var showIngredients by remember(dayIndex, mealIndex) { mutableStateOf(false) }
    val mealCost = meal.estimatedMealCostInr(customPrices)
    val imageRes = remember(meal.slot, meal.mealTitle) {
        PersonalSevenDayDietEngine.mealImageResFor(meal.slot, meal.mealTitle)
    }
    val slotHeaderLabel = if (isOptional) "OPTIONAL MEAL" else meal.slot.label.uppercase()
    val statusColor = when (status) {
        PlannedMealStatus.EATEN -> SuccessGreen
        PlannedMealStatus.SKIPPED -> WarningAmber
        PlannedMealStatus.PLANNED -> PrimaryAccent
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("meal_card_day${dayIndex}_slot${mealIndex}"),
        shape = RoundedCornerShape(14.dp),
        color = SecondaryBackground,
        border = BorderStroke(
            width = if (status == PlannedMealStatus.EATEN) 1.5.dp else 1.dp,
            color = if (status == PlannedMealStatus.EATEN) SuccessGreen.copy(alpha = 0.5f) else CardBorder
        )
    ) {
        Column {
            // Meal Photo Header with Slot & Status Pill
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(136.dp)
            ) {
                Image(
                    painter = painterResource(id = imageRes),
                    contentDescription = meal.mealTitle,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color.White.copy(alpha = 0.92f),
                        border = BorderStroke(1.dp, CardBorder)
                    ) {
                        Text(
                            text = slotHeaderLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = PrimaryText,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color.White.copy(alpha = 0.94f),
                        border = BorderStroke(1.dp, statusColor.copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = status.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = statusColor,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Column(modifier = Modifier.padding(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Text(
                        text = meal.mealTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = PrimaryText,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                    if (onRemoveOptional != null) {
                        TextButton(
                            onClick = onRemoveOptional,
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                        ) {
                            Text("Remove", style = MaterialTheme.typography.labelSmall, color = SecondaryText)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Concise Food Items & Exact Quantities
                meal.ingredients.forEach { ing ->
                    Text(
                        text = "• ${ing.portionGrams.roundToInt()} g ${ing.foodName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = PrimaryText
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Nutrition & Estimated Cost Summary Pill
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = SubtleSurface.copy(alpha = 0.65f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${meal.totalCalories} kcal | ${meal.totalProteinG.roundToInt()} g protein",
                            style = MaterialTheme.typography.labelMedium,
                            color = PrimaryText,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "C ${meal.totalCarbsG.roundToInt()}g • F ${meal.totalFatG.roundToInt()}g • ~₹${mealCost.roundToInt()}",
                            style = MaterialTheme.typography.labelSmall,
                            color = SecondaryText
                        )
                    }
                }

                // Expandable Detailed Ingredients Breakdown
                AnimatedVisibility(visible = showIngredients) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        HorizontalDivider(color = CardBorder)
                        Text(
                            text = "Ingredient breakdown (ICMR-NIN / USDA FDC)",
                            style = MaterialTheme.typography.labelSmall,
                            color = SecondaryText,
                            fontWeight = FontWeight.SemiBold
                        )
                        meal.ingredients.forEach { ing ->
                            val ingCost = ing.estimatedCostInr(customPrices)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${ing.foodName} (${ing.portionGrams.roundToInt()} g • ${ing.preparationState})",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = PrimaryText,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        text = "${ing.calories} kcal • ${NutrientEngine.formatNumber(ing.proteinG)}g P • ${NutrientEngine.formatNumber(ing.carbsG)}g C • ${NutrientEngine.formatNumber(ing.fatG)}g F",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SecondaryText
                                    )
                                }
                                TextButton(
                                    onClick = { onEditPrice(ing) },
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = "~₹${NutrientEngine.formatNumber(ingCost)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = PrimaryAccent
                                    )
                                }
                            }
                        }
                        if (meal.affordableSwapSuggestion.isNotBlank()) {
                            Text(
                                text = "Budget tip: ${meal.affordableSwapSuggestion}",
                                style = MaterialTheme.typography.labelSmall,
                                color = SecondaryText
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Primary Action Row: Log as Eaten + Skip/Undo
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onLogAsEaten,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("meal_log_eaten_day${dayIndex}_slot${mealIndex}"),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 7.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (status == PlannedMealStatus.EATEN) SuccessGreen else PrimaryAccent,
                            contentColor = Color.White
                        )
                    ) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = if (status == PlannedMealStatus.EATEN) "Logged Again" else "Log as Eaten",
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1
                        )
                    }
                    if (status == PlannedMealStatus.PLANNED) {
                        OutlinedButton(
                            onClick = onSkipMeal,
                            modifier = Modifier.testTag("meal_skip_day${dayIndex}_slot${mealIndex}"),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 7.dp),
                            border = BorderStroke(1.dp, CardBorder)
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(3.dp))
                            Text("Skip", style = MaterialTheme.typography.labelMedium, color = SecondaryText)
                        }
                    } else {
                        OutlinedButton(
                            onClick = onUndoStatus,
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 7.dp),
                            border = BorderStroke(1.dp, CardBorder)
                        ) {
                            Text("Reset", style = MaterialTheme.typography.labelMedium, color = SecondaryText)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Secondary Action Row: View Ingredients, Replace Food, Edit Quantity
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedButton(
                        onClick = { showIngredients = !showIngredients },
                        modifier = Modifier.testTag("meal_view_ingredients_day${dayIndex}_slot${mealIndex}"),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                        border = BorderStroke(1.dp, CardBorder)
                    ) {
                        Icon(Icons.Filled.Info, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (showIngredients) "Hide Ingredients" else "View Ingredients",
                            style = MaterialTheme.typography.labelSmall,
                            color = PrimaryText
                        )
                    }
                    OutlinedButton(
                        onClick = onOpenReplaceFood,
                        modifier = Modifier.testTag("meal_replace_food_day${dayIndex}_slot${mealIndex}"),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                        border = BorderStroke(1.dp, CardBorder)
                    ) {
                        Icon(Icons.Filled.SwapHoriz, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Replace Food", style = MaterialTheme.typography.labelSmall, color = PrimaryText)
                    }
                    OutlinedButton(
                        onClick = onOpenEditQuantity,
                        modifier = Modifier.testTag("meal_edit_qty_day${dayIndex}_slot${mealIndex}"),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                        border = BorderStroke(1.dp, CardBorder)
                    ) {
                        Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Edit Quantity", style = MaterialTheme.typography.labelSmall, color = PrimaryText)
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactTargetPill(
    label: String,
    value: String,
    subValue: String,
    progress: Float,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = SubtleSurface.copy(alpha = 0.6f),
        border = BorderStroke(1.dp, CardBorder)
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = SecondaryText)
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                color = PrimaryText,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(4.dp))
            LinearProgressIndicator(
                progress = { progress.coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = accent,
                trackColor = Color.White
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(subValue, style = MaterialTheme.typography.labelSmall, color = accent)
        }
    }
}

@Composable
private fun EditMealQuantitiesDialog(
    meal: PlannedMealSlot,
    onDismiss: () -> Unit,
    onSaveIngredientGrams: (Int, Double) -> Unit
) {
    var selectedIdx by remember { mutableIntStateOf(0) }
    val currentIng = meal.ingredients.getOrNull(selectedIdx)
    var gramsText by remember(selectedIdx, currentIng?.portionGrams) {
        mutableStateOf(currentIng?.portionGrams?.roundToInt()?.toString() ?: "100")
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Quantity — ${meal.mealTitle}", style = MaterialTheme.typography.titleMedium) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Select an ingredient to adjust its exact serving weight in grams:",
                    style = MaterialTheme.typography.bodySmall,
                    color = SecondaryText
                )
                meal.ingredients.forEachIndexed { idx, ing ->
                    val selected = idx == selectedIdx
                    Surface(
                        onClick = { selectedIdx = idx },
                        shape = RoundedCornerShape(8.dp),
                        color = if (selected) SoftLavenderSurface else SubtleSurface.copy(alpha = 0.5f),
                        border = BorderStroke(1.dp, if (selected) PrimaryAccent else CardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = ing.foodName,
                                style = MaterialTheme.typography.bodySmall,
                                color = PrimaryText,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "${ing.portionGrams.roundToInt()} g",
                                style = MaterialTheme.typography.labelMedium,
                                color = PrimaryAccent,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = gramsText,
                    onValueChange = { gramsText = it.filter { ch -> ch.isDigit() }.take(4) },
                    label = { Text("New Quantity (grams)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val parsed = gramsText.toDoubleOrNull()?.coerceIn(5.0, 2000.0)
                    if (parsed != null) {
                        onSaveIngredientGrams(selectedIdx, parsed)
                    }
                    onDismiss()
                },
                shape = RoundedCornerShape(8.dp)
            ) {
                Text("Save Quantity")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun ReplaceMealIngredientDialog(
    meal: PlannedMealSlot,
    allowedCatalog: List<FoodCatalogItem>,
    customPrices: Map<String, Double>,
    onDismiss: () -> Unit,
    onConfirmSwap: (Int, FoodCatalogItem, Double?) -> Unit
) {
    var selectedIngredientIdx by remember { mutableIntStateOf(0) }
    val targetIngredient = meal.ingredients.getOrNull(selectedIngredientIdx)
    val recommendations = remember(targetIngredient?.foodId, allowedCatalog) {
        if (targetIngredient == null) emptyList()
        else FoodCompositionCatalog.recommendedSubstitutesFor(targetIngredient.foodId, allowedCatalog)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Replace Food", style = MaterialTheme.typography.titleMedium) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "1. Choose item to replace:",
                    style = MaterialTheme.typography.labelMedium,
                    color = SecondaryText
                )
                meal.ingredients.forEachIndexed { idx, ing ->
                    val selected = idx == selectedIngredientIdx
                    Surface(
                        onClick = { selectedIngredientIdx = idx },
                        shape = RoundedCornerShape(8.dp),
                        color = if (selected) SoftLavenderSurface else SubtleSurface.copy(alpha = 0.5f),
                        border = BorderStroke(1.dp, if (selected) PrimaryAccent else CardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "${ing.foodName} (${ing.portionGrams.roundToInt()} g • ${ing.calories} kcal, ${ing.proteinG.roundToInt()}g P)",
                            style = MaterialTheme.typography.bodySmall,
                            color = PrimaryText,
                            modifier = Modifier.padding(8.dp)
                        )
                    }
                }
                HorizontalDivider(color = CardBorder)
                Text(
                    text = "2. Tap a verified alternative to confirm swap:",
                    style = MaterialTheme.typography.labelMedium,
                    color = SecondaryText
                )
                LazyColumn(
                    modifier = Modifier.height(210.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(recommendations.take(8)) { (altFood, reason) ->
                        val defaultG = altFood.defaultMeasure.gramsPerUnit
                        val scaled = NutrientEngine.scalePer100g(altFood.nutrientsPer100g, defaultG)
                        val cal = (scaled[NutrientKey.CALORIES.key] ?: 0.0).roundToInt()
                        val prot = (scaled[NutrientKey.PROTEIN.key] ?: 0.0).roundToInt()
                        val cost = altFood.costForGramsInr(defaultG, customPrices)
                        Surface(
                            onClick = { onConfirmSwap(selectedIngredientIdx, altFood, defaultG) },
                            shape = RoundedCornerShape(8.dp),
                            color = SecondaryBackground,
                            border = BorderStroke(1.dp, CardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${altFood.name} (${defaultG.roundToInt()} g)",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = PrimaryText,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "~₹${cost.roundToInt()}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = PrimaryAccent
                                    )
                                }
                                Text(
                                    text = "$cal kcal • ${prot}g protein",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SuccessGreen
                                )
                                Text(
                                    text = reason,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SecondaryText
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddOptionalMealDialog(
    dayIndex: Int,
    catalog: List<FoodCatalogItem>,
    onDismiss: () -> Unit,
    onAddMeal: (MealSlot, String, FoodCatalogItem, Double) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var selectedSlot by remember { mutableStateOf(MealSlot.SNACKS) }
    var selectedFood by remember { mutableStateOf(catalog.firstOrNull()) }
    var gramsText by remember(selectedFood?.foodId) {
        mutableStateOf(selectedFood?.defaultMeasure?.gramsPerUnit?.roundToInt()?.toString() ?: "100")
    }
    val filtered = remember(query, catalog) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) catalog.take(12)
        else catalog.filter { it.name.lowercase().contains(q) }.take(12)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Optional Meal (Day $dayIndex)", style = MaterialTheme.typography.titleMedium) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MealSlot.entries.forEach { slot ->
                        FilterChip(
                            selected = selectedSlot == slot,
                            onClick = { selectedSlot = slot },
                            label = { Text(slot.label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("Search food (e.g. Milk, Eggs, Whey, Banana)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyColumn(
                    modifier = Modifier.height(140.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(filtered) { food ->
                        val selected = selectedFood?.foodId == food.foodId
                        Surface(
                            onClick = { selectedFood = food },
                            shape = RoundedCornerShape(8.dp),
                            color = if (selected) SoftLavenderSurface else SubtleSurface.copy(alpha = 0.5f),
                            border = BorderStroke(1.dp, if (selected) PrimaryAccent else CardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "${food.name} (${food.defaultMeasure.label})",
                                style = MaterialTheme.typography.bodySmall,
                                color = PrimaryText,
                                modifier = Modifier.padding(8.dp)
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = gramsText,
                    onValueChange = { gramsText = it.filter { ch -> ch.isDigit() }.take(4) },
                    label = { Text("Quantity (grams)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val food = selectedFood ?: return@Button
                    val grams = gramsText.toDoubleOrNull()?.coerceIn(5.0, 2000.0) ?: food.defaultMeasure.gramsPerUnit
                    onAddMeal(selectedSlot, food.name, food, grams)
                },
                enabled = selectedFood != null,
                shape = RoundedCornerShape(8.dp)
            ) {
                Text("Add to Plan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun EditLocalFoodPriceDialog(
    ingredient: PlannedMealIngredient,
    currentPricePerKg: Double,
    onDismiss: () -> Unit,
    onSavePrice: (Double) -> Unit
) {
    var priceText by remember(currentPricePerKg) { mutableStateOf(currentPricePerKg.roundToInt().toString()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Local Food Price", style = MaterialTheme.typography.titleMedium) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "${ingredient.foodName} — Prices are local retail estimates (₹ per ${ingredient.priceUnitLabel}). Update with your local market price:",
                    style = MaterialTheme.typography.bodySmall,
                    color = SecondaryText
                )
                OutlinedTextField(
                    value = priceText,
                    onValueChange = { priceText = it.filter { ch -> ch.isDigit() }.take(4) },
                    label = { Text("Price (₹ per ${ingredient.priceUnitLabel})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val parsed = priceText.toDoubleOrNull()?.coerceIn(5.0, 5000.0)
                    if (parsed != null) onSavePrice(parsed) else onDismiss()
                },
                shape = RoundedCornerShape(8.dp)
            ) {
                Text("Save Price")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
