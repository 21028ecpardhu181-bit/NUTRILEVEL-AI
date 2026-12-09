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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MonitorWeight
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Refresh
import com.example.data.AiHealthAssistantService
import com.example.domain.AssistantChatMessage
import com.example.domain.AssistantMessageRole
import com.example.domain.BodyMetricLog
import com.example.domain.FullHealthProfile
import com.example.domain.PersonalizedWorkoutDayPlan
import com.example.domain.WorkoutAndAchievementEngine
import com.example.domain.WorkoutFocus
import com.example.domain.WorkoutSessionLog
import com.example.ui.components.HudSystemWindow
import com.example.ui.theme.AmberAlert
import com.example.ui.theme.CrimsonDanger
import com.example.ui.theme.EmeraldVitality
import com.example.ui.theme.SubtleViolet
import com.example.ui.theme.SystemCyan
import java.text.SimpleDateFormat
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LeanBodyAndWorkoutsSection(
    fullProfile: FullHealthProfile,
    workoutProgram: List<PersonalizedWorkoutDayPlan>,
    workoutLogs: List<WorkoutSessionLog>,
    bodyMetrics: List<BodyMetricLog>,
    onLogPrescribedDay: (
        plan: PersonalizedWorkoutDayPlan,
        durationMinutes: Int,
        rpeScore: Int,
        totalVolumeKg: Double,
        notes: String
    ) -> Unit,
    onLogCustomWorkout: (
        focus: WorkoutFocus,
        title: String,
        durationMinutes: Int,
        totalSets: Int,
        totalVolumeKg: Double,
        rpeScore: Int,
        notes: String
    ) -> Unit,
    onDeleteWorkout: (String) -> Unit,
    onLogBodyMetric: (
        weightKg: Double,
        waistCm: Double,
        manualBfPercent: Double?,
        notes: String
    ) -> Unit,
    onDeleteBodyMetric: (String) -> Unit
) {
    var showCustomWorkoutForm by rememberSaveable { mutableStateOf(false) }
    var showBodyMetricForm by rememberSaveable { mutableStateOf(false) }

    val latestMetric = bodyMetrics.firstOrNull()
    val currentWeight = latestMetric?.weightKg ?: fullProfile.core.weightKg
    val (estBf, estLeanMass) = remember(currentWeight, fullProfile.core.heightCm, latestMetric) {
        if (latestMetric != null) {
            latestMetric.bodyFatPercent to latestMetric.leanMassKg
        } else {
            WorkoutAndAchievementEngine.estimateBodyComposition(
                weightKg = fullProfile.core.weightKg,
                heightCm = fullProfile.core.heightCm,
                waistCm = 82.0,
                sex = fullProfile.core.sexEnum(),
                manualBodyFatPercent = null
            )
        }
    }

    val weeklyKcalBurned = remember(workoutLogs) {
        workoutLogs.take(7).sumOf { it.estimatedCaloriesBurned }
    }

    // 1. Lean Body Recomposition Summary & Check-In Window
    HudSystemWindow(
        title = "Lean Body Transformation & Composition",
        accentColor = SystemCyan,
        modifier = Modifier.widthIn(max = 720.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "${currentWeight} kg • Est. Lean Mass ${estLeanMass} kg",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Est. Body Fat: ${estBf}% • 7-Session Burn: $weeklyKcalBurned kcal",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SystemCyan
                    )
                }
                Button(
                    onClick = { showBodyMetricForm = !showBodyMetricForm },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = SystemCyan
                    ),
                    modifier = Modifier.testTag("toggle_body_metric_form_btn")
                ) {
                    Icon(Icons.Filled.MonitorWeight, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (showBodyMetricForm) "Close" else "Check-In (+20 XP)")
                }
            }

            if (showBodyMetricForm) {
                var weightText by rememberSaveable { mutableStateOf(currentWeight.toString()) }
                var waistText by rememberSaveable { mutableStateOf((latestMetric?.waistCm ?: 81.0).toString()) }
                var bfText by rememberSaveable { mutableStateOf("") }
                var notesText by rememberSaveable { mutableStateOf("") }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, SystemCyan.copy(alpha = 0.45f))
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Log Lean Body Check-In",
                            style = MaterialTheme.typography.titleSmall,
                            color = SystemCyan
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = weightText,
                                onValueChange = { weightText = it },
                                label = { Text("Weight (kg)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("body_metric_weight_input")
                            )
                            OutlinedTextField(
                                value = waistText,
                                onValueChange = { waistText = it },
                                label = { Text("Waist (cm)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("body_metric_waist_input")
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = bfText,
                                onValueChange = { bfText = it },
                                label = { Text("Body Fat % (Optional)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = notesText,
                                onValueChange = { notesText = it },
                                label = { Text("Notes") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Button(
                            onClick = {
                                val w = weightText.toDoubleOrNull() ?: currentWeight
                                val wst = waistText.toDoubleOrNull() ?: 81.0
                                val bf = bfText.toDoubleOrNull()
                                onLogBodyMetric(w, wst, bf, notesText)
                                showBodyMetricForm = false
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("save_body_metric_btn")
                        ) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Save Body Composition Check-In (+20 XP)")
                        }
                    }
                }
            }

            if (bodyMetrics.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                Text(
                    text = "Recent Body Composition Logs",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                bodyMetrics.take(4).forEach { metric ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${metric.dateKey} • ${metric.weightKg} kg • Waist ${metric.waistCm} cm",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Body Fat: ${metric.bodyFatPercent}% • Lean Mass: ${metric.leanMassKg} kg" +
                                    if (metric.notes.isNotBlank()) " • ${metric.notes}" else "",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { onDeleteBodyMetric(metric.id) }) {
                            Icon(
                                imageVector = Icons.Filled.DeleteOutline,
                                contentDescription = "Delete body metric log",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }

    // 2. Personalized Weekly Workout Split
    HudSystemWindow(
        title = "Personalized Weekly Workout Split (${fullProfile.lifestyle.weeklyWorkoutDays} Days/Wk)",
        accentColor = EmeraldVitality,
        modifier = Modifier.widthIn(max = 720.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            val adaptationNote = workoutProgram.firstOrNull()?.limitationAdaptationNote.orEmpty()
            if (adaptationNote.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, EmeraldVitality.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Shield,
                            contentDescription = null,
                            tint = EmeraldVitality,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = adaptationNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            workoutProgram.forEach { dayPlan ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = dayPlan.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Target: ${dayPlan.targetDurationMinutes} min • MET ${dayPlan.focus.metValue}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SystemCyan
                                )
                            }
                            Button(
                                onClick = {
                                    onLogPrescribedDay(
                                        dayPlan,
                                        dayPlan.targetDurationMinutes,
                                        7,
                                        dayPlan.exercises.sumOf { it.sets } * 45.0,
                                        "Completed prescribed Day ${dayPlan.dayNumber} session"
                                    )
                                },
                                modifier = Modifier.testTag("complete_workout_day_${dayPlan.dayNumber}_btn")
                            ) {
                                Icon(Icons.Filled.FitnessCenter, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Log (+45 XP)")
                            }
                        }

                        dayPlan.exercises.forEach { ex ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "• ${ex.name} (${ex.sets} sets × ${ex.repsOrDuration})",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "   [${ex.equipmentNeeded}] ${ex.formAndSafetyCue}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = { showCustomWorkoutForm = !showCustomWorkoutForm },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("toggle_custom_workout_btn")
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (showCustomWorkoutForm) "Cancel Custom Session" else "Log Custom Workout Session (+45 XP)")
            }

            if (showCustomWorkoutForm) {
                var selectedFocus by remember { mutableStateOf(WorkoutFocus.FULL_BODY_METABOLIC) }
                var titleText by rememberSaveable { mutableStateOf("Custom Hypertrophy & Conditioning") }
                var durationText by rememberSaveable { mutableStateOf("45") }
                var setsText by rememberSaveable { mutableStateOf("14") }
                var volumeText by rememberSaveable { mutableStateOf("1650") }
                var rpeScore by rememberSaveable { mutableIntStateOf(7) }
                var notesText by rememberSaveable { mutableStateOf("") }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, EmeraldVitality.copy(alpha = 0.5f))
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Custom Workout Logger",
                            style = MaterialTheme.typography.titleSmall,
                            color = EmeraldVitality
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            WorkoutFocus.entries.forEach { focus ->
                                FilterChip(
                                    selected = selectedFocus == focus,
                                    onClick = { selectedFocus = focus },
                                    label = { Text(focus.name.replace('_', ' ')) }
                                )
                            }
                        }
                        OutlinedTextField(
                            value = titleText,
                            onValueChange = { titleText = it },
                            label = { Text("Workout Title") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = durationText,
                                onValueChange = { durationText = it },
                                label = { Text("Duration (min)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = setsText,
                                onValueChange = { setsText = it },
                                label = { Text("Total Sets") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = volumeText,
                                onValueChange = { volumeText = it },
                                label = { Text("Volume (kg)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        OutlinedTextField(
                            value = notesText,
                            onValueChange = { notesText = it },
                            label = { Text("Session Notes") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = {
                                onLogCustomWorkout(
                                    selectedFocus,
                                    titleText,
                                    durationText.toIntOrNull() ?: 45,
                                    setsText.toIntOrNull() ?: 12,
                                    volumeText.toDoubleOrNull() ?: 1200.0,
                                    rpeScore,
                                    notesText
                                )
                                showCustomWorkoutForm = false
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("save_custom_workout_btn")
                        ) {
                            Text("Save Custom Session (+45 XP)")
                        }
                    }
                }
            }
        }
    }

    // 3. Logged Workout History
    HudSystemWindow(
        title = "Logged Workout Sessions (${workoutLogs.size})",
        accentColor = SubtleViolet,
        modifier = Modifier.widthIn(max = 720.dp)
    ) {
        if (workoutLogs.isEmpty()) {
            Text(
                text = "No workout sessions logged yet. Tap 'Log (+45 XP)' on any prescribed day above to record your training session and calculate MET energy expenditure.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                workoutLogs.take(10).forEach { log ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${log.dateKey} • ${log.workoutTitle}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${log.durationMinutes} min • ${log.totalSetsCompleted} sets • Volume ${log.totalVolumeKg.toInt()} kg • RPE ${log.rpeScore}/10",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Filled.LocalFireDepartment,
                                        contentDescription = null,
                                        tint = AmberAlert,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "${log.estimatedCaloriesBurned} kcal est. expenditure",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = AmberAlert
                                    )
                                }
                            }
                            IconButton(onClick = { onDeleteWorkout(log.id) }) {
                                Icon(
                                    imageVector = Icons.Filled.DeleteOutline,
                                    contentDescription = "Delete workout log",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiHealthAssistantSection(
    fullProfile: FullHealthProfile,
    todayMealsCount: Int,
    todayCaloriesConsumed: Int,
    todayProteinG: Int,
    workoutsCount: Int,
    hairJournalCount: Int,
    activeTreatmentsCount: Int,
    hasActiveMealPlan: Boolean,
    messages: List<AssistantChatMessage>,
    isStreaming: Boolean,
    streamingPartialText: String,
    lastFailedQuestion: String?,
    onSendQuestion: (String) -> Unit,
    onRetryQuestion: (String) -> Unit,
    onClearHistory: () -> Unit
) {
    var inputQuery by rememberSaveable { mutableStateOf("") }

    val exampleQuestions = remember {
        AiHealthAssistantService.canonicalExampleQuestions
    }

    HudSystemWindow(
        title = "AI Personal Health, Nutrition & Hair Assistant",
        accentColor = SystemCyan,
        modifier = Modifier.widthIn(max = 720.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // 1. Live Grounded Records Status Banner
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, SystemCyan.copy(alpha = 0.55f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Shield,
                            contentDescription = null,
                            tint = SystemCyan,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "LIVE GROUNDED CONTEXT • 10 CAPABILITIES ACTIVE",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = SystemCyan
                        )
                    }
                    Text(
                        text = "Connected to ${fullProfile.core.displayName}'s profile (${fullProfile.lifestyle.dietType}, ${fullProfile.lifestyle.dailyFoodBudget} budget) • Today: $todayMealsCount meal logs ($todayCaloriesConsumed/${fullProfile.core.targetCalories} kcal, ${todayProteinG}/${fullProfile.core.targetProteinG}g protein) • Meal Plan: ${if (hasActiveMealPlan) "Active" else "Catalog Ready"} • Workouts: $workoutsCount • Hair Journal: $hairJournalCount • Prescribed Treatments: $activeTreatmentsCount • Lab Notes: ${if (fullProfile.clinical.labResultsSummary.isNotBlank() || fullProfile.clinical.confirmedDeficiencies.isNotEmpty()) "Synced" else "None entered"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Safety & Evidence Protocol: References ICMR-NIN, USDA FDC & Open Food Facts • Identifies estimates • Never fabricates lab values, never diagnoses hair loss, never prescribes medication, and never modifies clinician treatment schedules.",
                        style = MaterialTheme.typography.labelSmall,
                        color = AmberAlert
                    )
                }
            }

            // 2. 1-Tap Comprehensive Weekly Health Report Action
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, EmeraldVitality.copy(alpha = 0.6f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Weekly Health, Nutrition & Hair Report",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = EmeraldVitality
                        )
                        Text(
                            text = "Synthesizes your 7-day macros, 35-nutrient gaps, workouts, hair journal & treatment adherence.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Button(
                        onClick = { onSendQuestion(AiHealthAssistantService.WEEKLY_HEALTH_REPORT_PROMPT) },
                        enabled = !isStreaming,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldVitality,
                            contentColor = MaterialTheme.colorScheme.surface
                        ),
                        modifier = Modifier.testTag("ai_generate_weekly_report_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Assessment,
                            contentDescription = "Generate Weekly Health Report",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Generate Report")
                    }
                }
            }

            // 3. All 9 Canonical Example Questions from Phase 8 Specification
            Text(
                text = "Example Questions (Tap to Ask Using Your Live Records):",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                exampleQuestions.forEachIndexed { idx, prompt ->
                    FilterChip(
                        selected = false,
                        enabled = !isStreaming,
                        onClick = { onSendQuestion(prompt) },
                        label = { Text(prompt) },
                        modifier = Modifier.testTag("ai_quick_prompt_$idx")
                    )
                }
            }

            // 4. Retry Banner for Failed / Interrupted Request
            if (lastFailedQuestion != null && !isStreaming) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, CrimsonDanger)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Message Delivery Interrupted",
                                style = MaterialTheme.typography.titleSmall,
                                color = CrimsonDanger
                            )
                            Text(
                                text = "Last query: \"$lastFailedQuestion\"",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = { onRetryQuestion(lastFailedQuestion) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CrimsonDanger,
                                contentColor = MaterialTheme.colorScheme.onError
                            ),
                            modifier = Modifier.testTag("ai_assistant_retry_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = "Retry failed message",
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Retry")
                        }
                    }
                }
            }

            // 5. Persistent Conversation History & Live Streaming Output
            if (messages.isEmpty() && !isStreaming) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = SystemCyan,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "NutriLevel AI System Ready • Cloud Conversation Persistence Active",
                                style = MaterialTheme.typography.titleSmall,
                                color = SystemCyan
                            )
                        }
                        Text(
                            text = "Tap any example question above, generate a Weekly Health Report, or type your own question about your meals, nutrient gaps, vegetarian alternatives, workout performance, hair photo comparisons, or lab results.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    messages.takeLast(16).forEachIndexed { index, msg ->
                        val isUser = msg.roleEnum() == AssistantMessageRole.USER
                        val timeText = msg.createdAt?.toDate()?.let { date ->
                            SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(date)
                        } ?: "Synced"

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isUser) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainer
                            },
                            border = BorderStroke(
                                1.dp,
                                if (isUser) SystemCyan else MaterialTheme.colorScheme.outline
                            )
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (isUser) {
                                            "HUNTER QUERY • $timeText"
                                        } else {
                                            "NUTRILEVEL AI SYSTEM • $timeText"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isUser) SystemCyan else EmeraldVitality
                                    )
                                    if (isUser && !isStreaming) {
                                        OutlinedButton(
                                            onClick = { onRetryQuestion(msg.content) },
                                            modifier = Modifier.testTag("ai_msg_retry_$index")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Refresh,
                                                contentDescription = "Retry this question",
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Re-ask", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                                Text(
                                    text = msg.content,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (!isUser && msg.safetyTags.isNotEmpty()) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        msg.safetyTags.forEach { tag ->
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                                border = BorderStroke(1.dp, SubtleViolet.copy(alpha = 0.5f))
                                            ) {
                                                Text(
                                                    text = tag,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = SubtleViolet,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (isStreaming) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, SystemCyan),
                            modifier = Modifier.testTag("ai_assistant_loading_card")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "NUTRILEVEL AI SYSTEM • ANALYZING GROUNDED RECORDS & STREAMING",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SystemCyan
                                )
                                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                                if (streamingPartialText.isNotBlank()) {
                                    Text(
                                        text = streamingPartialText,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 6. Message Input Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = inputQuery,
                    onValueChange = { inputQuery = it },
                    label = { Text("Ask about your meals, nutrients, workouts, hair journal, or labs...") },
                    enabled = !isStreaming,
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ai_assistant_input")
                )
                Button(
                    onClick = {
                        if (inputQuery.isNotBlank()) {
                            onSendQuestion(inputQuery)
                            inputQuery = ""
                        }
                    },
                    enabled = !isStreaming && inputQuery.isNotBlank(),
                    modifier = Modifier.testTag("ai_assistant_send_btn")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Send question",
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            if (messages.isNotEmpty() && !isStreaming) {
                OutlinedButton(
                    onClick = onClearHistory,
                    modifier = Modifier
                        .align(Alignment.End)
                        .testTag("ai_assistant_clear_history_btn")
                ) {
                    Icon(Icons.Filled.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Clear Chat History")
                }
            }
        }
    }
}
