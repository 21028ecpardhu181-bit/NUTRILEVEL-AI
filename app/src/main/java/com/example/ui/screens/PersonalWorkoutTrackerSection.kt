package com.example.ui.screens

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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import com.example.ui.icons.FitnessCenter
import com.example.ui.icons.Pause
import com.example.ui.icons.SkipNext
import com.example.ui.icons.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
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
import com.example.core.ExerciseTargetOverride
import com.example.domain.PersonalWorkoutRoutine
import com.example.domain.PrescribedExercise
import com.example.domain.WeeklyWorkoutDay
import com.example.domain.WorkoutFocus
import com.example.ui.components.ExerciseFormIllustration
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
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

/**
 * Interactive Phase 2 Workout Tracker:
 * - Select any day of the weekly plan (defaults to today)
 * - Manual set-by-set completion checkboxes (NEVER auto-marked complete)
 * - Editable actual weight (kg) per exercise
 * - Skip option per exercise
 * - Built-in countdown Rest Timer (30s / 45s / 60s / 90s)
 * - Live completion % progress indicator & form safety banner
 * - Saves finished workout session directly to Firestore workout_logs
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InteractiveWorkoutTrackerSection(
    selectedDayOfWeek: Int,
    onSelectDayOfWeek: (Int) -> Unit,
    userWeightKg: Double,
    exerciseOverrides: Map<String, ExerciseTargetOverride>,
    onOpenInstructionsFor: (String) -> Unit,
    onSaveSession: (WorkoutFocus, String, Int, Int, Double, Int, List<String>, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeDay = remember(selectedDayOfWeek) {
        PersonalWorkoutRoutine.dayFor(selectedDayOfWeek)
    }

    // Track per-set completion manually (key = "${exerciseId}_$setIndex")
    val completedSets = remember(selectedDayOfWeek) { mutableStateMapOf<String, Boolean>() }
    // Track skipped exercises (key = exerciseId)
    val skippedExercises = remember(selectedDayOfWeek) { mutableStateMapOf<String, Boolean>() }
    // Track actual weight entered per exercise (key = exerciseId)
    val actualWeights = remember(selectedDayOfWeek, exerciseOverrides) {
        mutableStateMapOf<String, String>().apply {
            activeDay.exercises.forEach { ex ->
                val override = exerciseOverrides[ex.id]
                val initial = override?.customWeight?.filter { it.isDigit() || it == '.' }
                    ?.takeIf { it.isNotBlank() }
                    ?: if (ex.defaultNumericWeightKg > 0.0) {
                        if (ex.defaultNumericWeightKg % 1.0 == 0.0) ex.defaultNumericWeightKg.toInt().toString()
                        else ex.defaultNumericWeightKg.toString()
                    } else {
                        "0"
                    }
                put(ex.id, initial)
            }
        }
    }

    var durationMinutesText by remember(selectedDayOfWeek) {
        mutableStateOf(activeDay.estimatedMinutes.toString())
    }
    var rpeText by remember(selectedDayOfWeek) { mutableStateOf("7") }
    var sessionNotes by remember(selectedDayOfWeek) { mutableStateOf("") }

    // Rest timer state
    var restSecondsRemaining by remember { mutableIntStateOf(60) }
    var restTimerRunning by remember { mutableStateOf(false) }

    LaunchedEffect(restTimerRunning) {
        while (restTimerRunning && restSecondsRemaining > 0) {
            delay(1000L)
            restSecondsRemaining = (restSecondsRemaining - 1).coerceAtLeast(0)
            if (restSecondsRemaining == 0) {
                restTimerRunning = false
            }
        }
    }

    // Completion progress calculations (excluding skipped exercises from denominator, never auto-completed)
    val nonSkippedExercises = activeDay.exercises.filter { skippedExercises[it.id] != true }
    val totalPlannedSets = nonSkippedExercises.sumOf { it.sets }
    val totalCheckedSets = nonSkippedExercises.sumOf { ex ->
        (1..ex.sets).count { setNum -> completedSets["${ex.id}_$setNum"] == true }
    }
    val completionPercent = if (totalPlannedSets > 0) {
        ((totalCheckedSets.toDouble() / totalPlannedSets.toDouble()) * 100.0).roundToInt().coerceIn(0, 100)
    } else {
        0
    }

    // Estimate volume lifted across checked sets
    val computedVolumeKg = nonSkippedExercises.sumOf { ex ->
        val checkedCount = (1..ex.sets).count { setNum -> completedSets["${ex.id}_$setNum"] == true }
        val weightKg = actualWeights[ex.id]?.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
        val approxReps = parseApproxReps(ex.repsDisplay)
        checkedCount * approxReps * weightKg
    }

    HudSystemWindow(
        title = "Workout Tracker — ${activeDay.dayName} (${activeDay.splitTitle})",
        accentColor = PrimaryAccent,
        modifier = modifier.testTag("activity_workout_tracker_section")
    ) {
        // Day switcher chips (Mon-Sun)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            PersonalWorkoutRoutine.weeklySchedule.forEach { day ->
                FilterChip(
                    selected = day.dayOfWeek == activeDay.dayOfWeek,
                    onClick = { onSelectDayOfWeek(day.dayOfWeek) },
                    label = {
                        Text(
                            text = "${day.dayName.take(3)} • ${day.splitTitle.take(10)}",
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = SoftLavenderSurface,
                        selectedLabelColor = PrimaryAccent
                    ),
                    modifier = Modifier.testTag("tracker_day_chip_${day.dayOfWeek}")
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Safety & Form Banner
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = SoftLavenderSurface.copy(alpha = 0.55f),
            border = BorderStroke(1.dp, PrimaryAccent.copy(alpha = 0.25f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Info,
                    contentDescription = "Safety guidance",
                    tint = PrimaryAccent,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = activeDay.safetyTip,
                    style = MaterialTheme.typography.bodySmall,
                    color = PrimaryText
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Live Completion Progress Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Session Progress: $totalCheckedSets / $totalPlannedSets sets",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = PrimaryText
            )
            Text(
                text = "$completionPercent%",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = if (completionPercent >= 80) SuccessGreen else PrimaryAccent
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { completionPercent / 100f },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp)),
            color = if (completionPercent >= 80) SuccessGreen else PrimaryAccent,
            trackColor = SubtleSurface
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Compact Countdown Rest Timer Card
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = SubtleSurface.copy(alpha = 0.7f),
            border = BorderStroke(1.dp, CardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Timer,
                            contentDescription = "Rest timer",
                            tint = PrimaryAccent,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Rest Timer",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = PrimaryText
                        )
                    }
                    Text(
                        text = formatSecondsClock(restSecondsRemaining),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (restSecondsRemaining == 0) SuccessGreen else PrimaryAccent,
                        modifier = Modifier.testTag("workout_rest_timer_readout")
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(30, 45, 60, 90).forEach { sec ->
                        OutlinedButton(
                            onClick = {
                                restSecondsRemaining = sec
                                restTimerRunning = true
                            },
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                            border = BorderStroke(1.dp, CardBorder),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("${sec}s", style = MaterialTheme.typography.labelSmall, color = PrimaryText, maxLines = 1)
                        }
                    }
                    Button(
                        onClick = {
                            if (restSecondsRemaining == 0) restSecondsRemaining = 60
                            restTimerRunning = !restTimerRunning
                        },
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (restTimerRunning) WarningAmber else PrimaryAccent,
                            contentColor = Color.White
                        ),
                        modifier = Modifier.testTag("workout_rest_timer_toggle")
                    ) {
                        Icon(
                            imageVector = if (restTimerRunning) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (restTimerRunning) "Pause timer" else "Start timer",
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Exercise Checklist Cards
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            activeDay.exercises.forEach { ex ->
                val isSkipped = skippedExercises[ex.id] == true
                val override = exerciseOverrides[ex.id]
                val displayReps = override?.customReps?.takeIf { it.isNotBlank() } ?: ex.repsDisplay
                val displayWeight = override?.customWeight?.takeIf { it.isNotBlank() } ?: ex.defaultWeightLabel
                val checkedInEx = (1..ex.sets).count { completedSets["${ex.id}_$it"] == true }
                val allSetsDone = !isSkipped && checkedInEx == ex.sets

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = when {
                        isSkipped -> SubtleSurface.copy(alpha = 0.45f)
                        allSetsDone -> SuccessGreen.copy(alpha = 0.08f)
                        else -> SecondaryBackground
                    },
                    border = BorderStroke(
                        1.dp,
                        when {
                            allSetsDone -> SuccessGreen.copy(alpha = 0.45f)
                            else -> CardBorder
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tracker_exercise_card_${ex.id}")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = ex.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isSkipped) SecondaryText else PrimaryText
                                )
                                Text(
                                    text = "${ex.sets} sets × $displayReps • Target: $displayWeight • Rest ${ex.restSeconds}s",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SecondaryText
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                TextButton(
                                    onClick = { onOpenInstructionsFor(ex.name) },
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text("Guide", style = MaterialTheme.typography.labelSmall, color = PrimaryAccent)
                                }
                                TextButton(
                                    onClick = {
                                        val nextSkipped = !isSkipped
                                        skippedExercises[ex.id] = nextSkipped
                                        if (nextSkipped) {
                                            (1..ex.sets).forEach { setNum ->
                                                completedSets["${ex.id}_$setNum"] = false
                                            }
                                        }
                                    },
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                                    modifier = Modifier.testTag("skip_exercise_${ex.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.SkipNext,
                                        contentDescription = null,
                                        tint = if (isSkipped) PrimaryAccent else SecondaryText,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = if (isSkipped) "Undo" else "Skip",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isSkipped) PrimaryAccent else SecondaryText
                                    )
                                }
                            }
                        }

                        if (isSkipped) {
                            Text(
                                text = "Skipped for this session (not counted in completion).",
                                style = MaterialTheme.typography.labelSmall,
                                color = SecondaryText
                            )
                        } else {
                            // Actual weight input for weighted exercises
                            if (!ex.isTimedOrCardio) {
                                OutlinedTextField(
                                    value = actualWeights[ex.id].orEmpty(),
                                    onValueChange = { raw ->
                                        actualWeights[ex.id] = raw.filter { it.isDigit() || it == '.' }.take(5)
                                    },
                                    label = { Text("Actual Weight (kg, 0 = bodyweight)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            // Per-set manual checkboxes (never pre-checked!)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                (1..ex.sets).forEach { setNum ->
                                    val setKey = "${ex.id}_$setNum"
                                    val checked = completedSets[setKey] == true
                                    Surface(
                                        onClick = {
                                            val nextChecked = !checked
                                            completedSets[setKey] = nextChecked
                                            if (nextChecked && ex.restSeconds > 0) {
                                                restSecondsRemaining = ex.restSeconds
                                                restTimerRunning = true
                                            }
                                        },
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (checked) SuccessGreen.copy(alpha = 0.14f) else SubtleSurface.copy(alpha = 0.7f),
                                        border = BorderStroke(
                                            1.dp,
                                            if (checked) SuccessGreen else CardBorder
                                        ),
                                        modifier = Modifier.testTag("set_checkbox_${ex.id}_$setNum")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Checkbox(
                                                checked = checked,
                                                onCheckedChange = null,
                                                colors = CheckboxDefaults.colors(checkedColor = SuccessGreen),
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = if (ex.sets == 1) "Done" else "Set $setNum",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = if (checked) FontWeight.SemiBold else FontWeight.Normal,
                                                color = if (checked) SuccessGreen else PrimaryText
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

        Spacer(modifier = Modifier.height(12.dp))
        HorizontalDivider(color = CardBorder)
        Spacer(modifier = Modifier.height(10.dp))

        // Session Duration, Effort (RPE) & Optional Notes
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = durationMinutesText,
                onValueChange = { durationMinutesText = it.filter { ch -> ch.isDigit() }.take(3) },
                label = { Text("Duration (min)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier
                    .weight(1f)
                    .testTag("workout_tracker_duration_input")
            )
            OutlinedTextField(
                value = rpeText,
                onValueChange = { rpeText = it.filter { ch -> ch.isDigit() }.take(2) },
                label = { Text("Effort (1–10)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
            value = sessionNotes,
            onValueChange = { sessionNotes = it.take(300) },
            label = { Text("Session Notes (optional)") },
            minLines = 2,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(12.dp))

        val completedExerciseNames = nonSkippedExercises.mapNotNull { ex ->
            val doneSets = (1..ex.sets).count { completedSets["${ex.id}_$it"] == true }
            if (doneSets > 0) "${ex.name} ($doneSets/${ex.sets} sets)" else null
        }

        Button(
            onClick = {
                val safeDuration = durationMinutesText.toIntOrNull()?.coerceIn(5, 240) ?: activeDay.estimatedMinutes
                val safeRpe = rpeText.toIntOrNull()?.coerceIn(1, 10) ?: 7
                val title = "${activeDay.dayName} — ${activeDay.splitTitle}"
                val skippedNames = activeDay.exercises.filter { skippedExercises[it.id] == true }.map { it.name }
                val autoSummary = buildString {
                    append("Completion: $completionPercent% ($totalCheckedSets/$totalPlannedSets sets)")
                    if (skippedNames.isNotEmpty()) append(" • Skipped: ${skippedNames.joinToString()}")
                    if (sessionNotes.isNotBlank()) append(" • ${sessionNotes.trim()}")
                }
                onSaveSession(
                    activeDay.workoutFocus,
                    title,
                    safeDuration,
                    totalCheckedSets,
                    computedVolumeKg,
                    safeRpe,
                    completedExerciseNames.ifEmpty { listOf(title) },
                    autoSummary
                )
                // Reset checkboxes cleanly after saving
                completedSets.clear()
                skippedExercises.clear()
                sessionNotes = ""
                restTimerRunning = false
            },
            enabled = totalCheckedSets > 0 || activeDay.isRecoveryDay,
            shape = RoundedCornerShape(10.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = SuccessGreen,
                contentColor = Color.White
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("workout_tracker_save_button")
        ) {
            Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = if (activeDay.isRecoveryDay && totalCheckedSets == 0) {
                    "Log Sunday Recovery Check-In"
                } else {
                    "Finish & Save Workout ($totalCheckedSets sets • ${computedVolumeKg.roundToInt()} kg)"
                },
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1
            )
        }

        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Check off each completed set manually. Calories burned are estimated via MET formulas for your body weight (${userWeightKg.roundToInt()} kg).",
            style = MaterialTheme.typography.labelSmall,
            color = SecondaryText
        )
    }
}

/**
 * Beginner-Friendly Exercise Instructions Directory with clean biomechanical Canvas illustrations,
 * step-by-step technique cues, common mistakes, and editable target weight & reps.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExerciseInstructionsDirectorySection(
    initialSearchQuery: String,
    exerciseOverrides: Map<String, ExerciseTargetOverride>,
    onSaveExerciseOverride: (String, String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember(initialSearchQuery) { mutableStateOf(initialSearchQuery) }
    var selectedDayFilter by remember { mutableIntStateOf(0) } // 0 = All days
    var editingExercise by remember { mutableStateOf<PrescribedExercise?>(null) }

    val allItems = remember { PersonalWorkoutRoutine.allExercises() }
    val filtered = remember(searchQuery, selectedDayFilter, allItems) {
        allItems.filter { (day, ex) ->
            val dayOk = selectedDayFilter == 0 || day.dayOfWeek == selectedDayFilter
            val q = searchQuery.trim()
            val qOk = q.isEmpty() ||
                ex.name.contains(q, ignoreCase = true) ||
                ex.musclesTargeted.contains(q, ignoreCase = true) ||
                day.splitTitle.contains(q, ignoreCase = true)
            dayOk && qOk
        }
    }

    HudSystemWindow(
        title = "Exercise Instructions (${filtered.size})",
        accentColor = SecondaryAccent,
        modifier = modifier.testTag("activity_instructions_section")
    ) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            label = { Text("Search exercise or muscle group...") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("exercise_instructions_search_input")
        )

        Spacer(modifier = Modifier.height(8.dp))

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            FilterChip(
                selected = selectedDayFilter == 0,
                onClick = { selectedDayFilter = 0 },
                label = { Text("All", style = MaterialTheme.typography.labelSmall) }
            )
            PersonalWorkoutRoutine.weeklySchedule.forEach { day ->
                FilterChip(
                    selected = selectedDayFilter == day.dayOfWeek,
                    onClick = { selectedDayFilter = day.dayOfWeek },
                    label = { Text(day.dayName.take(3), style = MaterialTheme.typography.labelSmall) }
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            filtered.forEach { (day, ex) ->
                val override = exerciseOverrides[ex.id]
                val effectiveWeight = override?.customWeight?.takeIf { it.isNotBlank() } ?: ex.defaultWeightLabel
                val effectiveReps = override?.customReps?.takeIf { it.isNotBlank() } ?: ex.repsDisplay

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SecondaryBackground,
                    border = BorderStroke(1.dp, CardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = ex.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = PrimaryText
                                )
                                Text(
                                    text = "${day.dayName} (${day.splitTitle}) • ${ex.sets} sets × $effectiveReps • $effectiveWeight • Rest ${ex.restSeconds}s",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PrimaryAccent
                                )
                            }
                            OutlinedButton(
                                onClick = { editingExercise = ex },
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                border = BorderStroke(1.dp, CardBorder),
                                modifier = Modifier.testTag("edit_exercise_targets_${ex.id}")
                            ) {
                                Icon(Icons.Filled.Edit, contentDescription = null, tint = PrimaryAccent, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Edit", style = MaterialTheme.typography.labelSmall, color = PrimaryText)
                            }
                        }

                        // Accurate vector biomechanical form diagram
                        ExerciseFormIllustration(
                            diagramType = ex.diagramType,
                            musclesTargeted = ex.musclesTargeted
                        )

                        InstructionFieldRow("Muscles Targeted", ex.musclesTargeted)
                        InstructionFieldRow("Starting Position", ex.startingPosition)

                        Text(
                            text = "Step-by-Step Instructions",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = PrimaryText
                        )
                        ex.stepByStep.forEachIndexed { idx, step ->
                            Text(
                                text = "${idx + 1}. $step",
                                style = MaterialTheme.typography.bodySmall,
                                color = PrimaryText
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = SuccessGreen.copy(alpha = 0.08f),
                            border = BorderStroke(1.dp, SuccessGreen.copy(alpha = 0.3f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(8.dp)) {
                                Text(
                                    text = "Correct Technique",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = SuccessGreen
                                )
                                Text(
                                    text = ex.correctTechnique,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = PrimaryText
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = WarningAmber.copy(alpha = 0.09f),
                            border = BorderStroke(1.dp, WarningAmber.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(8.dp)) {
                                Text(
                                    text = "Common Mistakes to Avoid",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = WarningAmber
                                )
                                Text(
                                    text = ex.commonMistakes,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = PrimaryText
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    editingExercise?.let { ex ->
        val existing = exerciseOverrides[ex.id]
        var weightInput by remember(ex.id) {
            mutableStateOf(existing?.customWeight?.takeIf { it.isNotBlank() } ?: ex.defaultWeightLabel)
        }
        var repsInput by remember(ex.id) {
            mutableStateOf(existing?.customReps?.takeIf { it.isNotBlank() } ?: ex.repsDisplay)
        }
        AlertDialog(
            onDismissRequest = { editingExercise = null },
            title = { Text("Edit ${ex.name}", style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Customize your working weight and target reps for progressive overload.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SecondaryText
                    )
                    OutlinedTextField(
                        value = weightInput,
                        onValueChange = { weightInput = it.take(30) },
                        label = { Text("Working Weight (e.g. 25 kg, 10 kg each)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = repsInput,
                        onValueChange = { repsInput = it.take(30) },
                        label = { Text("Target Reps / Duration (e.g. 12 reps, 60 sec)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveExerciseOverride(ex.id, weightInput.trim(), repsInput.trim())
                        editingExercise = null
                    }
                ) {
                    Text("Save Changes")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingExercise = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun InstructionFieldRow(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = PrimaryText
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            color = SecondaryText
        )
    }
}

private fun formatSecondsClock(totalSeconds: Int): String {
    val safe = totalSeconds.coerceAtLeast(0)
    val mins = safe / 60
    val secs = safe % 60
    return String.format("%d:%02d", mins, secs)
}

private fun parseApproxReps(repsDisplay: String): Int {
    val match = Regex("(\\d+)").find(repsDisplay)
    return match?.groupValues?.getOrNull(1)?.toIntOrNull()?.coerceIn(1, 50) ?: 10
}
