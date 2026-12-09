package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.domain.BiologicalSex
import com.example.domain.DietType
import com.example.domain.FitnessLevel
import com.example.domain.HealthGoalOption
import com.example.domain.NutritionCalculator
import com.example.domain.UnitSystem
import com.example.domain.WorkoutSetting
import com.example.ui.components.HudSystemWindow

private val COMMON_COUNTRIES = listOf("India", "United States", "United Kingdom", "Canada", "Australia", "Singapore")
private val COMMON_ALLERGIES = listOf("Peanuts", "Tree nuts", "Dairy", "Eggs", "Soy", "Wheat / Gluten", "Shellfish", "Sesame")
private val COMMON_INTOLERANCES = listOf("Lactose", "Gluten sensitivity", "Fructose", "Histamine")
private val COMMON_CUISINES = listOf("Flexible / Mixed", "North Indian", "South Indian", "Mediterranean", "East Asian", "Continental", "American")
private val COMMON_BUDGETS = listOf("Budget / Economy", "Moderate", "Flexible")
private val COMMON_EQUIPMENT = listOf(
    "Bodyweight",
    "Dumbbells",
    "Resistance Bands",
    "Pull-up Bar",
    "Barbell & Rack",
    "Full Gym Machines",
    "Kettlebells",
    "Cardio Machines"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PersonalProfileStep(
    displayName: String,
    onDisplayNameChange: (String) -> Unit,
    ageText: String,
    onAgeChange: (String) -> Unit,
    unitSystem: UnitSystem,
    onUnitSystemChange: (UnitSystem) -> Unit,
    heightCmText: String,
    onHeightCmChange: (String) -> Unit,
    heightFeetText: String,
    onHeightFeetChange: (String) -> Unit,
    heightInchesText: String,
    onHeightInchesChange: (String) -> Unit,
    weightText: String,
    onWeightChange: (String) -> Unit,
    selectedSex: BiologicalSex,
    onSexChange: (BiologicalSex) -> Unit,
    country: String,
    onCountryChange: (String) -> Unit
) {
    HudSystemWindow(title = "Step 1 • Personal Profile") {
        OutlinedTextField(
            value = displayName,
            onValueChange = { onDisplayNameChange(it.take(50)) },
            label = { Text("Full Name or Player Handle *") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("onboarding_name_input")
        )

        Spacer(modifier = Modifier.height(12.dp))
        Text("MEASUREMENT UNITS", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.height(6.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            UnitSystem.entries.forEach { system ->
                FilterChip(
                    selected = unitSystem == system,
                    onClick = { onUnitSystemChange(system) },
                    label = { Text(system.label) },
                    leadingIcon = if (unitSystem == system) {
                        { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    } else null,
                    modifier = Modifier.testTag("unit_${system.name.lowercase()}")
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = ageText,
                onValueChange = { onAgeChange(it.filter { ch -> ch.isDigit() }.take(3)) },
                label = { Text("Age (13-110) *") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier
                    .weight(1f)
                    .testTag("onboarding_age_input")
            )

            OutlinedTextField(
                value = weightText,
                onValueChange = { onWeightChange(it.filter { ch -> ch.isDigit() || ch == '.' }.take(5)) },
                label = {
                    Text(if (unitSystem == UnitSystem.METRIC) "Weight (kg) *" else "Weight (lbs) *")
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier
                    .weight(1f)
                    .testTag("onboarding_weight_input")
            )
        }

        Spacer(modifier = Modifier.height(10.dp))
        if (unitSystem == UnitSystem.METRIC) {
            OutlinedTextField(
                value = heightCmText,
                onValueChange = { onHeightCmChange(it.filter { ch -> ch.isDigit() || ch == '.' }.take(5)) },
                label = { Text("Height (cm, 100-250) *") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("onboarding_height_cm_input")
            )
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = heightFeetText,
                    onValueChange = { onHeightFeetChange(it.filter { ch -> ch.isDigit() }.take(1)) },
                    label = { Text("Height (ft) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("onboarding_height_ft_input")
                )
                OutlinedTextField(
                    value = heightInchesText,
                    onValueChange = { onHeightInchesChange(it.filter { ch -> ch.isDigit() }.take(2)) },
                    label = { Text("Inches (0-11) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("onboarding_height_in_input")
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = "BIOLOGICAL REFERENCE FOR NUTRITIONAL CALCULATIONS *",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = "Used strictly for Mifflin-St Jeor resting energy and DRI iron/zinc reference ranges.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(6.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BiologicalSex.entries.forEach { sex ->
                FilterChip(
                    selected = selectedSex == sex,
                    onClick = { onSexChange(sex) },
                    label = { Text(sex.label) },
                    leadingIcon = if (selectedSex == sex) {
                        { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    } else null
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        Text("COUNTRY / REGION *", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.height(6.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            COMMON_COUNTRIES.forEach { option ->
                FilterChip(
                    selected = country.equals(option, ignoreCase = true),
                    onClick = { onCountryChange(option) },
                    label = { Text(option) }
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
            value = country,
            onValueChange = { onCountryChange(it.take(60)) },
            label = { Text("Country") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("onboarding_country_input")
        )
    }
}

@Composable
fun HealthGoalsStep(
    selectedGoals: List<HealthGoalOption>,
    onToggleGoal: (HealthGoalOption) -> Unit
) {
    HudSystemWindow(title = "Step 2 • Health Goals (Multi-Select)") {
        Text(
            text = "Select one or more objectives. NutriLevel AI balances energy and protein targets without extreme calorie deficits.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(12.dp))

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            HealthGoalOption.entries.forEach { goal ->
                val isSelected = goal in selectedGoals
                Surface(
                    onClick = { onToggleGoal(goal) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("goal_${goal.name.lowercase()}"),
                    shape = RoundedCornerShape(10.dp),
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLow
                    },
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = goal.label,
                                style = MaterialTheme.typography.titleMedium,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = goal.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = "Selected",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FoodPreferencesStep(
    selectedDiet: DietType,
    onDietChange: (DietType) -> Unit,
    allergies: MutableList<String>,
    intolerances: MutableList<String>,
    dislikedIngredients: MutableList<String>,
    regionalCuisine: String,
    onRegionalCuisineChange: (String) -> Unit,
    dailyBudget: String,
    onDailyBudgetChange: (String) -> Unit
) {
    HudSystemWindow(title = "Step 3 • Food Preferences") {
        Text("DIETARY PATTERN *", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.height(6.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DietType.entries.forEach { diet ->
                FilterChip(
                    selected = selectedDiet == diet,
                    onClick = { onDietChange(diet) },
                    label = { Text(diet.label) },
                    leadingIcon = if (selectedDiet == diet) {
                        { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    } else null,
                    modifier = Modifier.testTag("diet_${diet.name.lowercase()}")
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        TagChipSection(
            title = "FOOD ALLERGIES",
            placeholder = "Add allergy (e.g. Shellfish)",
            suggestions = COMMON_ALLERGIES,
            items = allergies,
            maxItems = 15,
            maxLen = 40,
            testTagPrefix = "allergy"
        )

        Spacer(modifier = Modifier.height(14.dp))
        TagChipSection(
            title = "FOOD INTOLERANCES",
            placeholder = "Add intolerance (e.g. Lactose)",
            suggestions = COMMON_INTOLERANCES,
            items = intolerances,
            maxItems = 15,
            maxLen = 40,
            testTagPrefix = "intolerance"
        )

        Spacer(modifier = Modifier.height(14.dp))
        TagChipSection(
            title = "DISLIKED INGREDIENTS",
            placeholder = "Add disliked ingredient (e.g. Mushrooms)",
            suggestions = emptyList(),
            items = dislikedIngredients,
            maxItems = 20,
            maxLen = 40,
            testTagPrefix = "disliked"
        )

        Spacer(modifier = Modifier.height(14.dp))
        Text("REGIONAL CUISINE PREFERENCE", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.height(6.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            COMMON_CUISINES.forEach { cuisine ->
                FilterChip(
                    selected = regionalCuisine.equals(cuisine, ignoreCase = true),
                    onClick = { onRegionalCuisineChange(cuisine) },
                    label = { Text(cuisine) }
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        OutlinedTextField(
            value = regionalCuisine,
            onValueChange = { onRegionalCuisineChange(it.take(60)) },
            label = { Text("Preferred Regional Cuisine") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(14.dp))
        Text("DAILY FOOD BUDGET", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.height(6.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            COMMON_BUDGETS.forEach { budget ->
                FilterChip(
                    selected = dailyBudget.equals(budget, ignoreCase = true),
                    onClick = { onDailyBudgetChange(budget) },
                    label = { Text(budget) }
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        OutlinedTextField(
            value = dailyBudget,
            onValueChange = { onDailyBudgetChange(it.take(40)) },
            label = { Text("Daily Food Budget (e.g. Moderate or $15/day)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FitnessProfileStep(
    fitnessLevel: FitnessLevel,
    onFitnessLevelChange: (FitnessLevel) -> Unit,
    workoutSetting: WorkoutSetting,
    onWorkoutSettingChange: (WorkoutSetting) -> Unit,
    availableEquipment: MutableList<String>,
    weeklyWorkoutDays: Int,
    onWeeklyWorkoutDaysChange: (Int) -> Unit,
    physicalLimitations: String,
    onPhysicalLimitationsChange: (String) -> Unit
) {
    val derivedActivity = NutritionCalculator.deriveActivityLevel(weeklyWorkoutDays)

    HudSystemWindow(title = "Step 4 • Fitness Profile") {
        Text("EXPERIENCE LEVEL", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.height(6.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FitnessLevel.entries.forEach { level ->
                FilterChip(
                    selected = fitnessLevel == level,
                    onClick = { onFitnessLevelChange(level) },
                    label = { Text(level.label) },
                    leadingIcon = if (fitnessLevel == level) {
                        { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    } else null
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        Text("TRAINING ENVIRONMENT", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.height(6.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            WorkoutSetting.entries.forEach { setting ->
                FilterChip(
                    selected = workoutSetting == setting,
                    onClick = { onWorkoutSettingChange(setting) },
                    label = { Text(setting.label) },
                    leadingIcon = if (workoutSetting == setting) {
                        { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    } else null
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        TagChipSection(
            title = "AVAILABLE EQUIPMENT",
            placeholder = "Add custom equipment",
            suggestions = COMMON_EQUIPMENT,
            items = availableEquipment,
            maxItems = 15,
            maxLen = 50,
            testTagPrefix = "equipment"
        )

        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = "WEEKLY WORKOUT AVAILABILITY: $weeklyWorkoutDays DAYS / WEEK",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = "Mapped Energy Activity Tier: ${derivedActivity.label}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Slider(
            value = weeklyWorkoutDays.toFloat(),
            onValueChange = { onWeeklyWorkoutDaysChange(it.toInt().coerceIn(0, 7)) },
            valueRange = 0f..7f,
            steps = 6,
            modifier = Modifier.testTag("weekly_workout_days_slider")
        )

        Spacer(modifier = Modifier.height(10.dp))
        OutlinedTextField(
            value = physicalLimitations,
            onValueChange = { onPhysicalLimitationsChange(it.take(300)) },
            label = { Text("Physical Limitations or Joint Considerations (Optional)") },
            minLines = 2,
            maxLines = 4,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TagChipSection(
    title: String,
    placeholder: String,
    suggestions: List<String>,
    items: MutableList<String>,
    maxItems: Int,
    maxLen: Int,
    testTagPrefix: String
) {
    var input by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        if (suggestions.isNotEmpty()) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                suggestions.forEach { suggestion ->
                    val selected = items.any { it.equals(suggestion, ignoreCase = true) }
                    FilterChip(
                        selected = selected,
                        onClick = {
                            if (selected) {
                                items.removeAll { it.equals(suggestion, ignoreCase = true) }
                            } else if (items.size < maxItems) {
                                items.add(suggestion)
                            }
                        },
                        label = { Text(suggestion) }
                    )
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it.take(maxLen) },
                label = { Text(placeholder) },
                singleLine = true,
                modifier = Modifier
                    .weight(1f)
                    .testTag("${testTagPrefix}_input")
            )
            IconButton(
                onClick = {
                    val trimmed = input.trim()
                    if (trimmed.isNotEmpty() && items.size < maxItems && items.none { it.equals(trimmed, ignoreCase = true) }) {
                        items.add(trimmed)
                        input = ""
                    }
                },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("${testTagPrefix}_add_button")
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Add $title")
            }
        }
        val customOnly = items.filter { item -> suggestions.none { it.equals(item, ignoreCase = true) } }
        if (customOnly.isNotEmpty()) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                customOnly.forEach { item ->
                    InputChip(
                        selected = true,
                        onClick = { items.remove(item) },
                        label = { Text(item) },
                        trailingIcon = {
                            Icon(Icons.Filled.Close, contentDescription = "Remove $item", modifier = Modifier.size(16.dp))
                        }
                    )
                }
            }
        }
    }
}
