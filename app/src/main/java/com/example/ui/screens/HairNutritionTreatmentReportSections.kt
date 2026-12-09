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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.domain.ClinicalAdvisorySeverity
import com.example.domain.FoodCatalogItem
import com.example.domain.HairEvidenceType
import com.example.domain.HairIntelligenceEngine
import com.example.domain.HairMonthlyReport
import com.example.domain.HairNutrientEvaluation
import com.example.domain.HairTreatmentRecord
import com.example.domain.NutrientEngine
import com.example.ui.components.HudSystemWindow
import com.example.ui.theme.AmberAlert
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldVitality
import com.example.ui.theme.SubtleViolet
import com.example.ui.theme.SystemCyan

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HairNutritionIntelligenceSection(
    evaluations: List<HairNutrientEvaluation>,
    onQuickLogSuggestedFood: (FoodCatalogItem) -> Unit
) {
    HudSystemWindow(
        title = "Hair Nutrition Intelligence • 10-Nutrient Database Link",
        accentColor = EmeraldVitality
    ) {
        Text(
            text = "Connected live to your ICMR-NIN, USDA FoodData Central, and Open Food Facts meal logs. Displays daily intake, reference intake, nutritional gaps, suitable whole-food suggestions, and whether clinical evidence relates to biochemical deficiency or normal hair biology.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(12.dp))

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            evaluations.forEach { eval ->
                HairNutrientIntelligenceCard(
                    evaluation = eval,
                    onQuickLogSuggestedFood = onQuickLogSuggestedFood
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HairNutrientIntelligenceCard(
    evaluation: HairNutrientEvaluation,
    onQuickLogSuggestedFood: (FoodCatalogItem) -> Unit
) {
    val progress = (evaluation.completionPercent / 100f).coerceIn(0f, 1f)
    val accent = when {
        evaluation.completionPercent >= 85 -> EmeraldVitality
        evaluation.completionPercent >= 50 -> ElectricBlue
        else -> AmberAlert
    }
    val evidenceBadgeColor = when (evaluation.evidenceType) {
        HairEvidenceType.DEFICIENCY_LINKED -> AmberAlert
        HairEvidenceType.NORMAL_BIOLOGY_STRUCTURAL -> SystemCyan
        HairEvidenceType.BOTH_DEFICIENCY_AND_BIOLOGY -> SubtleViolet
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("hair_nutrient_card_${evaluation.nutrient.key}")
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = evaluation.nutrient.label,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Today: ${evaluation.formattedConsumedToday()} / Ref Target: ${evaluation.formattedReferenceTarget()}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                SmallBadgeChip(
                    text = "${evaluation.completionPercent}% DRI",
                    color = accent
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { progress },
                color = accent,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
            )

            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Nutritional Gap: ${evaluation.formattedGap()}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (evaluation.nutritionalGap > 0.0) AmberAlert else EmeraldVitality
                )
                Text(
                    text = "7-Day Avg: ${evaluation.sevenDayAvgIntake?.let { "${NutrientEngine.formatNumber(it)} ${evaluation.nutrient.unit}" } ?: "Unavailable"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Evidence Classification Badge (Deficiency vs. Normal Hair Biology)
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Filled.Science,
                    contentDescription = null,
                    tint = evidenceBadgeColor,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = evaluation.evidenceType.badgeLabel,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = evidenceBadgeColor
                )
            }
            if (evaluation.isConfirmedDeficiencyInProfile) {
                Spacer(modifier = Modifier.height(4.dp))
                SmallBadgeChip(
                    text = "Clinician-Confirmed Deficiency Logged in Profile",
                    color = MaterialTheme.colorScheme.error
                )
            }

            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = evaluation.biologicalExplanation,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "VERIFIED DATABASE SOURCES:",
                style = MaterialTheme.typography.labelSmall,
                color = SystemCyan
            )
            Text(
                text = evaluation.topCatalogFoodSources.joinToString(" • ") { item ->
                    val perServing = (item.nutrientsPer100g[evaluation.nutrient.key] ?: 0.0) *
                        (item.defaultMeasure.gramsPerUnit / 100.0)
                    "${item.name} (${NutrientEngine.formatNumber(perServing)} ${evaluation.nutrient.unit})"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            if (evaluation.suggestedFoodsForUserDiet.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "SUGGESTED FOODS FOR YOUR DIET & ALLERGY PROFILE (TAP TO LOG):",
                    style = MaterialTheme.typography.labelSmall,
                    color = EmeraldVitality
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    evaluation.suggestedFoodsForUserDiet.forEach { food ->
                        val perServing = (food.nutrientsPer100g[evaluation.nutrient.key] ?: 0.0) *
                            (food.defaultMeasure.gramsPerUnit / 100.0)
                        OutlinedButton(
                            onClick = { onQuickLogSuggestedFood(food) },
                            modifier = Modifier.testTag("log_hair_food_${evaluation.nutrient.key}_${food.foodId}")
                        ) {
                            Icon(
                                Icons.Filled.RestaurantMenu,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "+ ${food.name.substringBefore("(").trim()} (+${NutrientEngine.formatNumber(perServing)} ${evaluation.nutrient.unit})",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HairTreatmentTrackerSection(
    todayDateKey: String,
    treatments: List<HairTreatmentRecord>,
    weeklyAdherencePercent: Int,
    onSaveTreatment: (HairTreatmentRecord) -> Unit,
    onToggleTodayCompletion: (HairTreatmentRecord) -> Unit,
    onDeleteTreatment: (String) -> Unit
) {
    var editingTreatment by remember { mutableStateOf<HairTreatmentRecord?>(null) }
    var showTreatmentDialog by remember { mutableStateOf(false) }

    HudSystemWindow(
        title = "Clinician-Prescribed Treatment Tracker • Adherence $weeklyAdherencePercent%",
        accentColor = ElectricBlue
    ) {
        // Mandatory Medical & Dosage Safety Notice
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = AmberAlert.copy(alpha = 0.12f),
            border = BorderStroke(1.dp, AmberAlert.copy(alpha = 0.7f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("treatment_tracker_safety_notice")
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Filled.LocalHospital,
                        contentDescription = null,
                        tint = AmberAlert,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "CLINICIAN-PRESCRIBED REGIMENS ONLY",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = AmberAlert
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Log only treatments prescribed by your doctor or dermatologist (e.g., Follihair, Minichek-F 5% minoxidil, 8X-KT shampoo). NutriLevel AI never automatically prescribes finasteride, minoxidil, or supplements, never recommends changing prescribed dosages, and never classifies increased shedding as harmless initial shedding.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Button(
            onClick = {
                editingTreatment = HairTreatmentRecord(startDate = todayDateKey)
                showTreatmentDialog = true
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("add_clinician_treatment_button")
        ) {
            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("ADD CLINICIAN-PRESCRIBED TREATMENT")
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (treatments.isEmpty()) {
            Text(
                text = "No clinician-prescribed treatments entered yet. Tap above to add your dermatologist-prescribed regimen and reminder schedule.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
    val borderColor = when {
        hasSideEffects -> MaterialTheme.colorScheme.error
        completedToday -> EmeraldVitality
        else -> ElectricBlue
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, borderColor.copy(alpha = 0.6f)),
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
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Prescribed Frequency: ${record.prescribedFrequency} (${record.weeklyTargetDoses}x/week)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Row {
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Filled.Edit, contentDescription = "Edit treatment", tint = SystemCyan)
                    }
                    IconButton(onClick = onDelete) {
                        Icon(
                            Icons.Filled.Delete,
                            contentDescription = "Delete treatment",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            if (record.activeIngredients.isNotBlank()) {
                Text(
                    text = "Active Ingredients (${if (record.ingredientsVerified) "Verified" else "User-Entered"}): ${record.activeIngredients}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SmallBadgeChip(
                    text = "Start: ${record.startDate}",
                    color = SystemCyan
                )
                SmallBadgeChip(
                    text = if (record.reminderEnabled) "Reminder: ${record.reminderTime} Daily" else "Reminder Off",
                    color = if (record.reminderEnabled) ElectricBlue else MaterialTheme.colorScheme.outline
                )
                SmallBadgeChip(
                    text = "Completed Doses: ${record.completedDates.size}",
                    color = EmeraldVitality
                )
                if (record.nextFollowUpDate.isNotBlank()) {
                    SmallBadgeChip(
                        text = "Follow-Up: ${record.nextFollowUpDate}",
                        color = SubtleViolet
                    )
                }
            }

            if (record.prescribingClinician.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Prescribing Clinician: ${record.prescribingClinician}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (hasSideEffects) {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = "POSSIBLE ADVERSE EFFECTS LOGGED — MEDICAL FOLLOW-UP RECOMMENDED",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.error
                        )
                        Text(
                            text = "Reported: ${(record.reportedSideEffects + listOfNotNull(record.sideEffectNotes.ifBlank { null })).joinToString(", ")}. Contact your prescribing dermatologist promptly. Do not alter dosages without medical guidance.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
                onClick = onToggleToday,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("toggle_treatment_today_${record.productName.lowercase().replace(" ", "_")}")
            ) {
                Icon(
                    imageVector = if (completedToday) Icons.Filled.CheckCircle else Icons.Filled.Alarm,
                    contentDescription = null,
                    tint = if (completedToday) EmeraldVitality else SystemCyan,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (completedToday) {
                        "COMPLETED FOR TODAY ($todayDateKey) • TAP TO UNDO"
                    } else {
                        "MARK TODAY'S PRESCRIBED DOSE COMPLETED (+20 XP)"
                    }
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
                text = if (initialRecord.id.isBlank()) "ENTER CLINICIAN-PRESCRIBED TREATMENT" else "EDIT PRESCRIBED TREATMENT",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "QUICK-FILL EXAMPLE USER-ENTERED TREATMENTS (IF PRESCRIBED BY YOUR DOCTOR):",
                    style = MaterialTheme.typography.labelSmall,
                    color = SystemCyan
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    HairIntelligenceEngine.CLINICIAN_TREATMENT_TEMPLATES.forEach { template ->
                        FilterChip(
                            selected = productName.equals(template.productName, ignoreCase = true),
                            onClick = {
                                productName = template.productName
                                activeIngredients = template.verifiedActiveIngredients
                                ingredientsVerified = template.ingredientsVerified
                                prescribedFrequency = template.examplePrescribedFrequency
                                weeklyDosesText = template.defaultWeeklyDoses.toString()
                                reminderTime = template.defaultReminderTime
                            },
                            label = { Text(template.productName) },
                            modifier = Modifier.testTag("template_chip_${template.productName.lowercase().replace(" ", "_")}")
                        )
                    }
                }

                OutlinedTextField(
                    value = productName,
                    onValueChange = { productName = it.take(100) },
                    label = { Text("Prescribed Product Name *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("treatment_product_name_input")
                )

                OutlinedTextField(
                    value = activeIngredients,
                    onValueChange = { activeIngredients = it.take(200) },
                    label = { Text("Active Ingredients (if verified on label)") },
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
                        text = "Active ingredients verified against clinician prescription / package label",
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                OutlinedTextField(
                    value = prescribedFrequency,
                    onValueChange = { prescribedFrequency = it.take(80) },
                    label = { Text("Doctor-Prescribed Frequency (never change without clinician advice)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("treatment_frequency_input")
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = weeklyDosesText,
                        onValueChange = { weeklyDosesText = it.filter { ch -> ch.isDigit() }.take(2) },
                        label = { Text("Doses / Week (1-21)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("treatment_weekly_doses_input")
                    )
                    OutlinedTextField(
                        value = startDate,
                        onValueChange = { startDate = it.take(10) },
                        label = { Text("Start Date (YYYY-MM-DD)") },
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
                        Text("Reminder", style = MaterialTheme.typography.bodySmall)
                        Spacer(modifier = Modifier.width(6.dp))
                        Switch(
                            checked = reminderEnabled,
                            onCheckedChange = { reminderEnabled = it }
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = prescribingClinician,
                        onValueChange = { prescribingClinician = it.take(100) },
                        label = { Text("Prescribing Doctor (optional)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = nextFollowUpDate,
                        onValueChange = { nextFollowUpDate = it.take(20) },
                        label = { Text("Follow-Up Date (YYYY-MM-DD)") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("treatment_followup_input")
                    )
                }

                HorizontalDivider()

                Text(
                    text = "SIDE EFFECTS & ADVERSE SYMPTOM LOG (TRIGGERS MEDICAL FOLLOW-UP ADVISORY):",
                    style = MaterialTheme.typography.labelSmall,
                    color = AmberAlert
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
                            label = { Text(effect) },
                            modifier = Modifier.testTag("side_effect_chip_${effect.lowercase().take(12).replace(" ", "_")}")
                        )
                    }
                }

                OutlinedTextField(
                    value = sideEffectNotes,
                    onValueChange = { sideEffectNotes = it.take(500) },
                    label = { Text("Side Effect / Adverse Symptom Notes (optional)") },
                    minLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("treatment_side_effects_notes_input")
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
                            productName = productName.trim().ifEmpty { "Clinician-Prescribed Treatment" },
                            activeIngredients = activeIngredients.trim(),
                            ingredientsVerified = ingredientsVerified,
                            prescribedFrequency = prescribedFrequency.trim().ifEmpty { "As prescribed" },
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
                Text("SAVE TREATMENT")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("CANCEL")
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HairMonthlyReportSection(
    availableMonths: List<String>,
    selectedMonth: String,
    report: HairMonthlyReport,
    onSelectMonth: (String) -> Unit
) {
    HudSystemWindow(
        title = "Monthly Hair Progress Report • ${report.yearMonth}",
        accentColor = SystemCyan
    ) {
        Text(
            text = "Synthesizes saved photographs, shedding/scalp observations, 10-nutrient dietary logs, and treatment adherence while strictly distinguishing user-observed changes from clinical conclusions.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(10.dp))

        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            availableMonths.forEach { month ->
                FilterChip(
                    selected = month == selectedMonth,
                    onClick = { onSelectMonth(month) },
                    label = { Text(month) },
                    modifier = Modifier.testTag("report_month_chip_$month")
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Key Monthly Metrics Summary Grid
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ReportMetricBox(
                label = "Journal Logs",
                value = "${report.journalEntriesCount}",
                subtitle = "${report.frontalPhotosCount + report.crownPhotosCount + report.topPhotosCount} Photos",
                color = SubtleViolet,
                modifier = Modifier.weight(1f)
            )
            ReportMetricBox(
                label = "Nutrition Adequacy",
                value = "${report.nutritionAdequacyPercent}%",
                subtitle = "10 Hair Nutrients",
                color = EmeraldVitality,
                modifier = Modifier.weight(1f)
            )
            ReportMetricBox(
                label = "Treatment Adherence",
                value = "${report.treatmentAdherencePercent}%",
                subtitle = "Prescribed Doses",
                color = ElectricBlue,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Section 1: Observed Changes (Fact-based from user logs)
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, SystemCyan.copy(alpha = 0.5f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("monthly_report_observed_changes_card")
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = "1. OBSERVED CHANGES (FROM SAVED PHOTOS, JOURNAL & LOGS)",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = SystemCyan
                )
                Spacer(modifier = Modifier.height(6.dp))
                report.observedChangesSummary.forEach { item ->
                    Text(
                        text = "• $item",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(vertical = 2.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Section 2: Clinical Conclusions & Diagnostic Boundaries
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, SubtleViolet.copy(alpha = 0.6f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("monthly_report_clinical_boundaries_card")
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = "2. CLINICAL CONCLUSIONS & DIAGNOSTIC DISTINCTION",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = SubtleViolet
                )
                Spacer(modifier = Modifier.height(6.dp))
                report.clinicalBoundariesAndConclusions.forEach { item ->
                    Text(
                        text = "• $item",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(vertical = 2.dp)
                    )
                }
            }
        }

        if (report.activeMedicalAdvisories.isNotEmpty()) {
            Spacer(modifier = Modifier.height(10.dp))
            report.activeMedicalAdvisories.forEach { advisory ->
                val color = if (advisory.severity == ClinicalAdvisorySeverity.URGENT_MEDICAL_FOLLOWUP) {
                    MaterialTheme.colorScheme.error
                } else {
                    AmberAlert
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = color.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, color),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Filled.WarningAmber,
                                contentDescription = null,
                                tint = color,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = advisory.title,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = color
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = advisory.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Recommended Action: ${advisory.recommendedAction}",
                            style = MaterialTheme.typography.labelSmall,
                            color = color
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
            }
        }
    }
}

@Composable
private fun ReportMetricBox(
    label: String,
    value: String,
    subtitle: String,
    color: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, color.copy(alpha = 0.5f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = color
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
