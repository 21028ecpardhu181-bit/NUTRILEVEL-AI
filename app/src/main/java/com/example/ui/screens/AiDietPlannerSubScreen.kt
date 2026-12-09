package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.DietPlanPreset
import com.example.domain.FoodCatalogItem
import com.example.domain.FullHealthProfile
import com.example.domain.MealPlanMode
import com.example.domain.MealSlot
import com.example.domain.NutrientKey
import com.example.domain.PlannedMealSlot
import com.example.ui.AiPlannerUiState
import com.example.ui.components.HudSystemWindow
import com.example.ui.components.NutrientTargetChip
import com.example.ui.theme.AmberAlert
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldVitality
import com.example.ui.theme.SubtleViolet
import kotlin.math.roundToInt

private data class SwapRequest(
    val dayIndex: Int,
    val slot: MealSlot,
    val ingredientIndex: Int,
    val currentFoodName: String
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiDietPlannerSubScreen(
    fullProfile: FullHealthProfile,
    aiPlannerState: AiPlannerUiState,
    allowedSwapFoods: (DietPlanPreset) -> List<FoodCatalogItem>,
    onGeneratePlan: (MealPlanMode, DietPlanPreset, String?) -> Unit,
    onSwapIngredient: (Int, MealSlot, Int, FoodCatalogItem) -> Unit,
    onLogPlannedMealToToday: (PlannedMealSlot) -> Unit
) {
    var selectedMode by remember { mutableStateOf(MealPlanMode.DAILY) }
    var selectedPreset by remember { mutableStateOf(DietPlanPreset.LEAN_BODY) }
    var selectedDayIndex by remember { mutableIntStateOf(1) }
    var activeSwapRequest by remember { mutableStateOf<SwapRequest?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            HudSystemWindow(
                title = "AI Diet Planner • Deterministic Nutrient Engine",
                modifier = Modifier.widthIn(max = 760.dp)
            ) {
                Text(
                    text = "Gemini curates meals from verified ICMR-NIN & USDA FoodData Central foods tailored to your allergies (${fullProfile.lifestyle.allergies.joinToString(", ").ifEmpty { "None" }}), diet (${fullProfile.lifestyle.dietEnum().label}), and safe calorie target (${fullProfile.core.targetCalories} kcal/day). All nutrient math is computed deterministically by the backend.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(10.dp))
                Text("PLAN HORIZON", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MealPlanMode.entries.forEach { mode ->
                        FilterChip(
                            selected = selectedMode == mode,
                            onClick = {
                                selectedMode = mode
                                selectedDayIndex = 1
                            },
                            label = { Text(mode.label) },
                            modifier = Modifier.testTag("plan_mode_${mode.name.lowercase()}")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                Text("PROTOCOL PRESET", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    DietPlanPreset.entries.forEach { preset ->
                        FilterChip(
                            selected = selectedPreset == preset,
                            onClick = { selectedPreset = preset },
                            label = { Text(preset.label) },
                            modifier = Modifier.testTag("plan_preset_${preset.name.lowercase()}")
                        )
                    }
                }
                Text(
                    text = selectedPreset.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = SubtleViolet
                )

                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = {
                        selectedDayIndex = 1
                        onGeneratePlan(selectedMode, selectedPreset, null)
                    },
                    enabled = aiPlannerState !is AiPlannerUiState.Generating,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("generate_ai_meal_plan_button"),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    if (aiPlannerState is AiPlannerUiState.Generating) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("SYNTHESIZING & VERIFYING NUTRIENTS...")
                    } else {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("GENERATE ${selectedMode.label.uppercase()} (${selectedPreset.label.uppercase()})")
                    }
                }
            }
        }

        when (aiPlannerState) {
            AiPlannerUiState.Idle -> {
                item {
                    HudSystemWindow(
                        title = "Ready for Diet Synthesis",
                        accentColor = SubtleViolet,
                        modifier = Modifier.widthIn(max = 760.dp)
                    ) {
                        Text(
                            text = "Select a 1-Day or 7-Day horizon and a protocol preset above, then tap Generate to create an editable, allergy-safe meal plan.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            AiPlannerUiState.Generating -> Unit

            is AiPlannerUiState.Error -> {
                item {
                    HudSystemWindow(
                        title = "AI Planner Status",
                        accentColor = MaterialTheme.colorScheme.error,
                        modifier = Modifier.widthIn(max = 760.dp)
                    ) {
                        Text(
                            text = aiPlannerState.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = { onGeneratePlan(selectedMode, selectedPreset, null) },
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("RETRY GENERATION")
                        }
                    }
                }
            }

            is AiPlannerUiState.Ready -> {
                val plan = aiPlannerState.plan
                val activeDay = plan.days.firstOrNull { it.dayIndex == selectedDayIndex }
                    ?: plan.days.firstOrNull()

                item {
                    HudSystemWindow(
                        title = "Verified AI Plan • ${plan.focusPreset.label}",
                        accentColor = EmeraldVitality,
                        modifier = Modifier.widthIn(max = 760.dp)
                    ) {
                        Text(
                            text = plan.aiCoachSummary,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.Shield, contentDescription = null, tint = AmberAlert, modifier = Modifier.size(16.dp))
                            Text(
                                text = plan.safetyNotice,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        if (plan.days.size > 1) {
                            Spacer(modifier = Modifier.height(10.dp))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                plan.days.forEach { day ->
                                    FilterChip(
                                        selected = activeDay?.dayIndex == day.dayIndex,
                                        onClick = { selectedDayIndex = day.dayIndex },
                                        label = { Text("Day ${day.dayIndex}") }
                                    )
                                }
                            }
                        }
                    }
                }

                if (activeDay != null) {
                    item {
                        HudSystemWindow(
                            title = "${activeDay.dayTitle} • Deterministic Totals",
                            modifier = Modifier.widthIn(max = 760.dp)
                        ) {
                            val dayMap = activeDay.dayTotalNutrients
                            val fe = dayMap[NutrientKey.IRON.key]?.let { "${it} mg" } ?: "Unavailable"
                            val zn = dayMap[NutrientKey.ZINC.key]?.let { "${it} mg" } ?: "Unavailable"
                            val b9 = dayMap[NutrientKey.VITAMIN_B9.key]?.let { "${it.roundToInt()} mcg" } ?: "Unavailable"

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                NutrientTargetChip(
                                    label = "Day Calories",
                                    value = "${activeDay.dayCalories} / ${plan.safeDailyCalorieTarget} kcal",
                                    accentColor = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.weight(1.2f)
                                )
                                NutrientTargetChip(
                                    label = "Day Protein",
                                    value = "${activeDay.dayProteinG} g",
                                    accentColor = EmeraldVitality,
                                    modifier = Modifier.weight(1f)
                                )
                                NutrientTargetChip(
                                    label = "Fe / Zn / Folate",
                                    value = "$fe / $zn / $b9",
                                    accentColor = SubtleViolet,
                                    modifier = Modifier.weight(1.4f)
                                )
                            }
                        }
                    }

                    activeDay.meals.forEach { meal ->
                        item(key = "${activeDay.dayIndex}_${meal.slot.name}") {
                            HudSystemWindow(
                                title = "${meal.slot.label} • ${meal.mealTitle}",
                                accentColor = ElectricBlue,
                                modifier = Modifier.widthIn(max = 760.dp)
                            ) {
                                Text(
                                    text = "${meal.totalCalories} kcal • Protein ${meal.totalProteinG}g • Carbs ${meal.totalCarbsG}g • Fat ${meal.totalFatG}g • Fibre ${meal.totalFiberG}g",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = meal.rationale,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                Spacer(modifier = Modifier.height(10.dp))
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    meal.ingredients.forEachIndexed { ingIdx, ing ->
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = "${ing.foodName} • ${ing.householdNote}",
                                                        style = MaterialTheme.typography.bodyLarge,
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                    val ikcal = ing.scaledNutrients[NutrientKey.CALORIES.key]?.roundToInt() ?: 0
                                                    val iprot = ing.scaledNutrients[NutrientKey.PROTEIN.key] ?: 0.0
                                                    Text(
                                                        text = "${ing.sourceLabel} • $ikcal kcal, ${iprot}g protein (${ing.dataConfidenceNote})",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                OutlinedButton(
                                                    onClick = {
                                                        activeSwapRequest = SwapRequest(
                                                            dayIndex = activeDay.dayIndex,
                                                            slot = meal.slot,
                                                            ingredientIndex = ingIdx,
                                                            currentFoodName = ing.foodName
                                                        )
                                                    },
                                                    shape = RoundedCornerShape(8.dp)
                                                ) {
                                                    Icon(Icons.Filled.SwapHoriz, contentDescription = "Replace ingredient", modifier = Modifier.size(16.dp))
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text("SWAP", style = MaterialTheme.typography.labelSmall)
                                                }
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Affordable Alternative: ${meal.affordableSwapSuggestion}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = EmeraldVitality
                                )

                                Spacer(modifier = Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            onGeneratePlan(
                                                plan.planMode,
                                                plan.focusPreset,
                                                "Regenerate ${meal.slot.label} with a different whole-food combination."
                                            )
                                        },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("REGENERATE MEAL", style = MaterialTheme.typography.labelSmall)
                                    }
                                    Button(
                                        onClick = { onLogPlannedMealToToday(meal) },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Icon(Icons.Filled.AddCircleOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("LOG TO TODAY", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    activeSwapRequest?.let { req ->
        val safeOptions = remember(req, selectedPreset) {
            allowedSwapFoods(selectedPreset)
        }
        AlertDialog(
            onDismissRequest = { activeSwapRequest = null },
            title = {
                Text("Replace ${req.currentFoodName}", style = MaterialTheme.typography.titleLarge)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Select an allergy-safe replacement from the verified catalog. Portion grams will automatically adjust to match the calorie target.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    safeOptions.take(8).forEach { candidate ->
                        Surface(
                            onClick = {
                                onSwapIngredient(req.dayIndex, req.slot, req.ingredientIndex, candidate)
                                activeSwapRequest = null
                            },
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(candidate.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                    Text(candidate.subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                }
                                Text("SELECT", style = MaterialTheme.typography.labelSmall, color = EmeraldVitality)
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { activeSwapRequest = null }) {
                    Text("CLOSE")
                }
            }
        )
    }
}
