package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import com.example.ui.icons.Alarm
import com.example.ui.icons.LocalHospital
import com.example.ui.icons.NotificationsNone
import com.example.ui.icons.Restaurant
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.FoodCompositionCatalog
import com.example.domain.FoodCatalogItem
import com.example.domain.FoodLogEntry
import com.example.domain.FullHealthProfile
import com.example.domain.HairIntelligenceEngine
import com.example.domain.HairNutrientEvaluation
import com.example.domain.HairTreatmentRecord
import com.example.domain.MealSlot
import com.example.domain.NutrientEngine
import com.example.domain.NutrientKey
import com.example.ui.components.HudSystemWindow
import com.example.ui.theme.CardBorder
import com.example.ui.theme.ErrorRose
import com.example.ui.theme.PrimaryAccent
import com.example.ui.theme.PrimaryText
import com.example.ui.theme.SecondaryAccent
import com.example.ui.theme.SecondaryBackground
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.SoftLavenderSurface
import com.example.ui.theme.SubtleSurface
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber
import kotlin.math.roundToInt

/**
 * 3. Hair Nutrition Log — Clean log showing today's meals, protein intake vs goal,
 *    important hair-supporting nutrients, and quick meal logging directly from Hair Health.
 */
@Composable
fun HairNutritionLogSection(
    fullProfile: FullHealthProfile,
    todayEntries: List<FoodLogEntry>,
    todayAggregated: NutrientEngine.AggregatedNutrientDay,
    evaluations: List<HairNutrientEvaluation>,
    onLogFood: (MealSlot, FoodCatalogItem, Double, String, Double) -> Unit
) {
    var showQuickMealPicker by remember { mutableStateOf(false) }
    var selectedFoodForPortion by remember { mutableStateOf<FoodCatalogItem?>(null) }

    val consumedProteinG = (todayAggregated.valueOrNull(NutrientKey.PROTEIN) ?: 0.0)
    val targetProteinG = fullProfile.core.targetProteinG.coerceAtLeast(45)
    val proteinProgress = (consumedProteinG / targetProteinG.toDouble()).toFloat().coerceIn(0f, 1f)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Daily Protein & Meals Summary Card
        HudSystemWindow(
            title = "Hair Nutrition Log",
            accentColor = PrimaryAccent
        ) {
            Text(
                text = "Track daily meals, protein intake, and key hair-supporting nutrients against your nutrition goals.",
                style = MaterialTheme.typography.bodySmall,
                color = SecondaryText
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Protein Intake Today",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = PrimaryText
                )
                Text(
                    text = "${NutrientEngine.formatNumber(consumedProteinG)} / ${targetProteinG} g",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = PrimaryAccent
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { proteinProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = SuccessGreen,
                trackColor = SubtleSurface
            )

            Spacer(modifier = Modifier.height(12.dp))

            Button(
                onClick = { showQuickMealPicker = true },
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 9.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = PrimaryAccent,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("hair_nutrition_log_meal_button")
            ) {
                Icon(Icons.Filled.Restaurant, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Log a Meal", style = MaterialTheme.typography.labelMedium)
            }

            if (todayEntries.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Today's Logged Meals (${todayEntries.size})",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = PrimaryText
                )
                Spacer(modifier = Modifier.height(6.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    todayEntries.forEach { entry ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = SubtleSurface.copy(alpha = 0.55f),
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
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = entry.foodName,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Medium,
                                        color = PrimaryText
                                    )
                                    Text(
                                        text = "${entry.slotEnum().label} • ${entry.portionGrams.roundToInt()} g",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SecondaryText
                                    )
                                }
                                Text(
                                    text = "${entry.proteinG}g protein",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SuccessGreen,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }

        // Hair-Supporting Nutrients Card
        HudSystemWindow(
            title = "Key Hair-Supporting Nutrients",
            accentColor = SecondaryAccent
        ) {
            Text(
                text = "Derived from your logged meals today. Missing label values remain marked Unavailable rather than zero.",
                style = MaterialTheme.typography.bodySmall,
                color = SecondaryText
            )
            Spacer(modifier = Modifier.height(10.dp))

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                evaluations.forEach { eval ->
                    val progress = (eval.completionPercent / 100f).coerceIn(0f, 1f)
                    val barColor = when {
                        eval.completionPercent >= 85 -> SuccessGreen
                        eval.completionPercent >= 50 -> PrimaryAccent
                        else -> WarningAmber
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = SecondaryBackground,
                        border = BorderStroke(1.dp, CardBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("hair_nutrient_card_${eval.nutrient.key}")
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = eval.nutrient.label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = PrimaryText
                                )
                                Text(
                                    text = "${eval.formattedConsumedToday()} / ${eval.formattedReferenceTarget()}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SecondaryText
                                )
                            }
                            LinearProgressIndicator(
                                progress = { progress },
                                color = barColor,
                                trackColor = SubtleSurface,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(3.dp))
                            )
                            Text(
                                text = eval.evidenceType.badgeLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = PrimaryAccent
                            )
                        }
                    }
                }
            }
        }
    }

    if (showQuickMealPicker) {
        QuickFoodPickerDialog(
            onDismiss = { showQuickMealPicker = false },
            onSelectFood = { item ->
                showQuickMealPicker = false
                selectedFoodForPortion = item
            }
        )
    }

    selectedFoodForPortion?.let { foodItem ->
        PortionSelectionDialog(
            food = foodItem,
            onDismiss = { selectedFoodForPortion = null },
            onConfirmLog = { slot, grams, measureLbl, qty ->
                onLogFood(slot, foodItem, grams, measureLbl, qty)
                selectedFoodForPortion = null
            }
        )
    }
}

@Composable
private fun QuickFoodPickerDialog(
    onDismiss: () -> Unit,
    onSelectFood: (FoodCatalogItem) -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(query) {
        FoodCompositionCatalog.searchLocal(query, null, null).take(20)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Select a Food to Log", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it.take(60) },
                    label = { Text("Search food catalog") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                filtered.forEach { item ->
                    val prot = item.nutrientsPer100g[NutrientKey.PROTEIN.key] ?: 0.0
                    val kcal = item.nutrientsPer100g[NutrientKey.CALORIES.key]?.roundToInt() ?: 0
                    Surface(
                        onClick = { onSelectFood(item) },
                        shape = RoundedCornerShape(8.dp),
                        color = SubtleSurface.copy(alpha = 0.6f),
                        border = BorderStroke(1.dp, CardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = item.name,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = PrimaryText
                            )
                            Text(
                                text = "$kcal kcal • ${prot}g protein per 100g",
                                style = MaterialTheme.typography.labelSmall,
                                color = SecondaryText
                            )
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

/**
 * 4. Hair Care Routine — Manually add dermatologist-recommended treatments and schedules,
 *    toggle daily completion, and configure treatment reminders.
 */
@Composable
fun HairTreatmentTrackerSection(
    todayDateKey: String,
    treatments: List<HairTreatmentRecord>,
    weeklyAdherencePercent: Int,
    treatmentRemindersEnabled: Boolean = true,
    onToggleTreatmentReminders: (Boolean) -> Unit = {},
    onSaveTreatment: (HairTreatmentRecord) -> Unit,
    onToggleTodayCompletion: (HairTreatmentRecord) -> Unit,
    onDeleteTreatment: (String) -> Unit
) {
    var editingTreatment by remember { mutableStateOf<HairTreatmentRecord?>(null) }
    var showTreatmentDialog by remember { mutableStateOf(false) }

    HudSystemWindow(
        title = "Hair Care Routine • $weeklyAdherencePercent% Weekly",
        accentColor = PrimaryAccent
    ) {
        // Medical boundary notice
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = SoftLavenderSurface.copy(alpha = 0.6f),
            border = BorderStroke(1.dp, CardBorder),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("treatment_tracker_safety_notice")
        ) {
            Row(
                modifier = Modifier.padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(
                    imageVector = Icons.Filled.LocalHospital,
                    contentDescription = null,
                    tint = PrimaryAccent,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Manually record dermatologist-recommended treatments and schedules. NutriLevel AI never prescribes medications or recommends changing prescribed doses.",
                    style = MaterialTheme.typography.bodySmall,
                    color = PrimaryText
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Treatment Reminders Toggle
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = SubtleSurface.copy(alpha = 0.5f),
            border = BorderStroke(1.dp, CardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.NotificationsNone, contentDescription = null, tint = PrimaryAccent, modifier = Modifier.size(18.dp))
                    Column {
                        Text("Routine Reminders", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = PrimaryText)
                        Text("Reminders follow your manually entered schedule", style = MaterialTheme.typography.labelSmall, color = SecondaryText)
                    }
                }
                Switch(
                    checked = treatmentRemindersEnabled,
                    onCheckedChange = onToggleTreatmentReminders,
                    modifier = Modifier.testTag("hair_routine_reminders_switch")
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Button(
            onClick = {
                editingTreatment = HairTreatmentRecord(startDate = todayDateKey)
                showTreatmentDialog = true
            },
            shape = RoundedCornerShape(10.dp),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 9.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = PrimaryAccent,
                contentColor = Color.White
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("add_clinician_treatment_button")
        ) {
            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Add Treatment or Routine Step", style = MaterialTheme.typography.labelMedium, maxLines = 1)
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (treatments.isEmpty()) {
            Text(
                text = "No treatments added yet. Tap above to add your dermatologist-recommended routine and reminder time.",
                style = MaterialTheme.typography.bodySmall,
                color = SecondaryText
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                treatments.forEach { record ->
                    TreatmentRecordCard(
                        todayDateKey = todayDateKey,
                        record = record,
                        onToggleToday = { onToggleTodayCompletion(record) },
                        onEdit = {
                            editingTreatment = record
                            showTreatmentDialog = true
                        },
                        onDelete = { onDeleteTreatment(record.id) }
                    )
                }
            }
        }
    }

    if (showTreatmentDialog) {
        val initial = editingTreatment ?: HairTreatmentRecord(startDate = todayDateKey)
        HairTreatmentDialog(
            initialRecord = initial,
            onDismiss = { showTreatmentDialog = false },
            onConfirm = { saved ->
                onSaveTreatment(saved)
                showTreatmentDialog = false
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TreatmentRecordCard(
    todayDateKey: String,
    record: HairTreatmentRecord,
    onToggleToday: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val completedToday = record.isCompletedOn(todayDateKey)
    val hasSideEffects = record.reportedSideEffects.isNotEmpty() || record.sideEffectNotes.isNotBlank()

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = SecondaryBackground,
        border = BorderStroke(
            1.dp,
            when {
                hasSideEffects -> ErrorRose.copy(alpha = 0.6f)
                completedToday -> SuccessGreen.copy(alpha = 0.5f)
                else -> CardBorder
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("treatment_card_${record.productName.lowercase().replace(" ", "_")}")
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = record.productName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = PrimaryText
                    )
                    Text(
                        text = "${record.prescribedFrequency} • ${record.weeklyTargetDoses}x/week",
                        style = MaterialTheme.typography.labelSmall,
                        color = PrimaryAccent
                    )
                }
                Row {
                    IconButton(onClick = onEdit, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Filled.Edit, contentDescription = "Edit treatment", tint = PrimaryAccent, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Filled.Delete, contentDescription = "Delete treatment", tint = ErrorRose, modifier = Modifier.size(18.dp))
                    }
                }
            }

            if (record.activeIngredients.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = record.activeIngredients,
                    style = MaterialTheme.typography.bodySmall,
                    color = SecondaryText
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                SmallBadgeChip(
                    text = if (record.reminderEnabled) "Reminder: ${record.reminderTime}" else "Reminder Off",
                    color = if (record.reminderEnabled) PrimaryAccent else SecondaryText
                )
                SmallBadgeChip(
                    text = "${record.completedDates.size} logged",
                    color = SuccessGreen
                )
                if (record.nextFollowUpDate.isNotBlank()) {
                    SmallBadgeChip(text = "Follow-up: ${record.nextFollowUpDate}", color = SecondaryAccent)
                }
            }

            if (hasSideEffects) {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = ErrorRose.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, ErrorRose.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Reported symptoms: ${(record.reportedSideEffects + listOfNotNull(record.sideEffectNotes.ifBlank { null })).joinToString(", ")}. Contact your dermatologist; do not alter dosages on your own.",
                        style = MaterialTheme.typography.bodySmall,
                        color = ErrorRose,
                        modifier = Modifier.padding(8.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
                onClick = onToggleToday,
                shape = RoundedCornerShape(8.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                border = BorderStroke(1.dp, if (completedToday) SuccessGreen.copy(alpha = 0.5f) else CardBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("toggle_treatment_today_${record.productName.lowercase().replace(" ", "_")}")
            ) {
                Icon(
                    imageVector = if (completedToday) Icons.Filled.CheckCircle else Icons.Filled.Alarm,
                    contentDescription = null,
                    tint = if (completedToday) SuccessGreen else PrimaryAccent,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (completedToday) "Completed Today • Tap to Undo" else "Mark Done Today",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (completedToday) SuccessGreen else PrimaryText,
                    maxLines = 1
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HairTreatmentDialog(
    initialRecord: HairTreatmentRecord,
    onDismiss: () -> Unit,
    onConfirm: (HairTreatmentRecord) -> Unit
) {
    var productName by remember(initialRecord) { mutableStateOf(initialRecord.productName) }
    var activeIngredients by remember(initialRecord) { mutableStateOf(initialRecord.activeIngredients) }
    var ingredientsVerified by remember(initialRecord) { mutableStateOf(initialRecord.ingredientsVerified) }
    var prescribedFrequency by remember(initialRecord) { mutableStateOf(initialRecord.prescribedFrequency) }
    var weeklyDosesText by remember(initialRecord) { mutableStateOf(initialRecord.weeklyTargetDoses.toString()) }
    var startDate by remember(initialRecord) { mutableStateOf(initialRecord.startDate) }
    var reminderTime by remember(initialRecord) { mutableStateOf(initialRecord.reminderTime) }
    var reminderEnabled by remember(initialRecord) { mutableStateOf(initialRecord.reminderEnabled) }
    var nextFollowUpDate by remember(initialRecord) { mutableStateOf(initialRecord.nextFollowUpDate) }
    var prescribingClinician by remember(initialRecord) { mutableStateOf(initialRecord.prescribingClinician) }
    val selectedSideEffects = remember(initialRecord) {
        mutableStateListOf(*initialRecord.reportedSideEffects.toTypedArray())
    }
    var sideEffectNotes by remember(initialRecord) { mutableStateOf(initialRecord.sideEffectNotes) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initialRecord.id.isBlank()) "Add Dermatologist Treatment" else "Edit Treatment",
                style = MaterialTheme.typography.titleLarge,
                color = PrimaryText
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = productName,
                    onValueChange = { productName = it.take(100) },
                    label = { Text("Treatment or Product Name *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("treatment_product_name_input")
                )

                OutlinedTextField(
                    value = activeIngredients,
                    onValueChange = { activeIngredients = it.take(200) },
                    label = { Text("Active Ingredients (optional)") },
                    minLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("treatment_ingredients_input")
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = ingredientsVerified,
                        onCheckedChange = { ingredientsVerified = it }
                    )
                    Text(
                        text = "Matches dermatologist prescription or label",
                        style = MaterialTheme.typography.bodySmall,
                        color = SecondaryText
                    )
                }

                OutlinedTextField(
                    value = prescribedFrequency,
                    onValueChange = { prescribedFrequency = it.take(80) },
                    label = { Text("Recommended Schedule (e.g. Once daily)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("treatment_frequency_input")
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = weeklyDosesText,
                        onValueChange = { weeklyDosesText = it.filter { ch -> ch.isDigit() }.take(2) },
                        label = { Text("Times / Week") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("treatment_weekly_doses_input")
                    )
                    OutlinedTextField(
                        value = startDate,
                        onValueChange = { startDate = it.take(10) },
                        label = { Text("Start Date") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("treatment_start_date_input")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = reminderTime,
                        onValueChange = { reminderTime = it.take(5) },
                        label = { Text("Reminder (HH:MM)") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("treatment_reminder_time_input")
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Remind", style = MaterialTheme.typography.bodySmall)
                        Spacer(modifier = Modifier.width(6.dp))
                        Switch(checked = reminderEnabled, onCheckedChange = { reminderEnabled = it })
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = prescribingClinician,
                        onValueChange = { prescribingClinician = it.take(100) },
                        label = { Text("Dermatologist (opt.)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = nextFollowUpDate,
                        onValueChange = { nextFollowUpDate = it.take(20) },
                        label = { Text("Follow-up Date") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("treatment_followup_input")
                    )
                }

                HorizontalDivider(color = CardBorder)

                Text(
                    text = "Side Effects Log (optional — triggers follow-up reminder)",
                    style = MaterialTheme.typography.labelSmall,
                    color = WarningAmber
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    HairIntelligenceEngine.COMMON_SIDE_EFFECT_OPTIONS.forEach { effect ->
                        val selected = selectedSideEffects.contains(effect)
                        FilterChip(
                            selected = selected,
                            onClick = {
                                if (selected) selectedSideEffects.remove(effect)
                                else selectedSideEffects.add(effect)
                            },
                            label = { Text(effect, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                OutlinedTextField(
                    value = sideEffectNotes,
                    onValueChange = { sideEffectNotes = it.take(500) },
                    label = { Text("Symptom notes (optional)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val safeDoses = weeklyDosesText.toIntOrNull()?.coerceIn(1, 21) ?: 7
                    val safeReminder = if (reminderTime.trim().length == 5) reminderTime.trim() else "09:00"
                    val safeStart = if (startDate.trim().length == 10) startDate.trim() else "2026-12-08"
                    onConfirm(
                        initialRecord.copy(
                            productName = productName.trim().ifEmpty { "Dermatologist Treatment" },
                            activeIngredients = activeIngredients.trim(),
                            ingredientsVerified = ingredientsVerified,
                            prescribedFrequency = prescribedFrequency.trim().ifEmpty { "As recommended" },
                            weeklyTargetDoses = safeDoses,
                            startDate = safeStart,
                            reminderTime = safeReminder,
                            reminderEnabled = reminderEnabled,
                            reportedSideEffects = selectedSideEffects.toList(),
                            sideEffectNotes = sideEffectNotes.trim(),
                            nextFollowUpDate = nextFollowUpDate.trim(),
                            prescribingClinician = prescribingClinician.trim()
                        )
                    )
                },
                enabled = productName.isNotBlank(),
                modifier = Modifier.testTag("save_treatment_confirm_button")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
