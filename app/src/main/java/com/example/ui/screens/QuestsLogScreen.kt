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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
import com.example.ui.icons.AddCircleOutline
import com.example.ui.icons.BarChart
import com.example.ui.icons.CalendarMonth
import com.example.ui.icons.ExpandLess
import com.example.ui.icons.ExpandMore
import com.example.ui.icons.FitnessCenter
import com.example.ui.icons.History
import com.example.ui.icons.MenuBook
import com.example.ui.icons.SelfImprovement
import com.example.ui.icons.Today
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.ExerciseTargetOverride
import com.example.domain.FullHealthProfile
import com.example.domain.PersonalWorkoutRoutine
import com.example.domain.WeeklyWorkoutDay
import com.example.domain.WorkoutSessionLog
import com.example.ui.WorkoutAndAssistantUiState
import com.example.ui.WorkoutAndAssistantViewModel
import com.example.ui.components.HudSystemWindow
import com.example.ui.components.NutrientTargetChip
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
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.roundToInt

private enum class ActivitySectionTab(val index: Int, val label: String, val icon: ImageVector) {
    WEEKLY_PLAN(0, "Weekly Plan", Icons.Filled.CalendarMonth),
    TODAYS_WORKOUT(1, "Today", Icons.Filled.Today),
    INSTRUCTIONS(2, "Instructions", Icons.Filled.MenuBook),
    TRACKER(3, "Tracker", Icons.Filled.AddCircleOutline),
    HISTORY(4, "History", Icons.Filled.History),
    SUMMARY(5, "Summary", Icons.Filled.BarChart)
}

/**
 * Phase 2 — Personal Activity & Workout System containing the 6 core features:
 * 1. Weekly Workout Plan (exact Monday–Sunday Push/Pull/Legs/Abs+Cardio/Calisthenics/Cardio/Recovery)
 * 2. Today's Workout (auto-matches today's weekday routine + today's saved sessions)
 * 3. Exercise Instructions (clean biomechanical form diagrams, steps, mistakes, editable weight & reps)
 * 4. Interactive Workout Tracker (manual set checkboxes, weights, skip, rest timer, Firestore save)
 * 5. Workout History (real saved Firestore workout_logs)
 * 6. Weekly Activity Summary (7-day metrics derived strictly from saved workout_logs)
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuestsLogScreen(
    fullProfile: FullHealthProfile,
    workoutUiState: WorkoutAndAssistantUiState,
    workoutViewModel: WorkoutAndAssistantViewModel,
    exerciseOverrides: Map<String, ExerciseTargetOverride> = emptyMap(),
    onSaveExerciseOverride: (String, String, String) -> Unit = { _, _, _ -> },
    modifier: Modifier = Modifier
) {
    val activeTab = ActivitySectionTab.entries.firstOrNull {
        it.index == workoutUiState.selectedTabIndex
    } ?: ActivitySectionTab.WEEKLY_PLAN

    val todayDayOfWeek = remember {
        try {
            LocalDate.now().dayOfWeek.value.coerceIn(1, 7)
        } catch (_: Exception) {
            1
        }
    }
    var trackerDayOfWeek by remember { mutableIntStateOf(todayDayOfWeek) }
    var requestedInstructionQuery by remember { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("activity_module_root"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Minimal white/lavender top navigation strip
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
                ActivitySectionTab.entries.forEach { tab ->
                    FilterChip(
                        selected = activeTab == tab,
                        onClick = { workoutViewModel.selectTab(tab.index) },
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
                        modifier = Modifier.testTag("activity_tab_${tab.name.lowercase()}")
                    )
                }
            }
        }
        HorizontalDivider(thickness = 1.dp, color = CardBorder)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (workoutUiState.errorBanner != null) {
                item {
                    Surface(
                        modifier = Modifier
                            .widthIn(max = 760.dp)
                            .fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        color = ErrorRose.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, ErrorRose.copy(alpha = 0.4f))
                    ) {
                        Text(
                            text = workoutUiState.errorBanner,
                            style = MaterialTheme.typography.bodySmall,
                            color = ErrorRose,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }

            when (activeTab) {
                ActivitySectionTab.WEEKLY_PLAN -> item {
                    WeeklyWorkoutPlanSection(
                        todayDayOfWeek = todayDayOfWeek,
                        exerciseOverrides = exerciseOverrides,
                        onStartDayInTracker = { dayOfWeek ->
                            trackerDayOfWeek = dayOfWeek
                            workoutViewModel.selectTab(ActivitySectionTab.TRACKER.index)
                        },
                        onInspectExercise = { exerciseName ->
                            requestedInstructionQuery = exerciseName
                            workoutViewModel.selectTab(ActivitySectionTab.INSTRUCTIONS.index)
                        },
                        modifier = Modifier.widthIn(max = 760.dp)
                    )
                }

                ActivitySectionTab.TODAYS_WORKOUT -> item {
                    TodaysWorkoutSection(
                        todayDay = PersonalWorkoutRoutine.dayFor(todayDayOfWeek),
                        todayDateKey = workoutUiState.todayDateKey,
                        todayWorkouts = workoutUiState.workoutLogs.filter { it.dateKey == workoutUiState.todayDateKey },
                        exerciseOverrides = exerciseOverrides,
                        onStartTodaysTracker = {
                            trackerDayOfWeek = todayDayOfWeek
                            workoutViewModel.selectTab(ActivitySectionTab.TRACKER.index)
                        },
                        onInspectExercise = { exerciseName ->
                            requestedInstructionQuery = exerciseName
                            workoutViewModel.selectTab(ActivitySectionTab.INSTRUCTIONS.index)
                        },
                        modifier = Modifier.widthIn(max = 760.dp)
                    )
                }

                ActivitySectionTab.INSTRUCTIONS -> item {
                    ExerciseInstructionsDirectorySection(
                        initialSearchQuery = requestedInstructionQuery,
                        exerciseOverrides = exerciseOverrides,
                        onSaveExerciseOverride = onSaveExerciseOverride,
                        modifier = Modifier.widthIn(max = 760.dp)
                    )
                }

                ActivitySectionTab.TRACKER -> item {
                    InteractiveWorkoutTrackerSection(
                        selectedDayOfWeek = trackerDayOfWeek,
                        onSelectDayOfWeek = { trackerDayOfWeek = it },
                        userWeightKg = fullProfile.core.weightKg,
                        exerciseOverrides = exerciseOverrides,
                        onOpenInstructionsFor = { exName ->
                            requestedInstructionQuery = exName
                            workoutViewModel.selectTab(ActivitySectionTab.INSTRUCTIONS.index)
                        },
                        onSaveSession = { focus, title, duration, sets, volume, rpe, exercisesList, notes ->
                            workoutViewModel.logCustomWorkoutSession(
                                focus = focus,
                                title = title,
                                userWeightKg = fullProfile.core.weightKg,
                                durationMinutes = duration,
                                totalSets = sets,
                                totalVolumeKg = volume,
                                rpeScore = rpe,
                                exercisesList = exercisesList,
                                notes = notes
                            )
                        },
                        modifier = Modifier.widthIn(max = 760.dp)
                    )
                }

                ActivitySectionTab.HISTORY -> item {
                    WorkoutHistorySection(
                        workoutLogs = workoutUiState.workoutLogs,
                        onDeleteWorkout = { workoutViewModel.deleteWorkout(it) },
                        onOpenTracker = { workoutViewModel.selectTab(ActivitySectionTab.TRACKER.index) },
                        modifier = Modifier.widthIn(max = 760.dp)
                    )
                }

                ActivitySectionTab.SUMMARY -> item {
                    WeeklyActivitySummarySection(
                        workoutLogs = workoutUiState.workoutLogs,
                        modifier = Modifier.widthIn(max = 760.dp)
                    )
                }
            }
        }
    }
}

/**
 * 1. Weekly Workout Plan — Exact Monday–Sunday personal training split.
 */
@Composable
private fun WeeklyWorkoutPlanSection(
    todayDayOfWeek: Int,
    exerciseOverrides: Map<String, ExerciseTargetOverride>,
    onStartDayInTracker: (Int) -> Unit,
    onInspectExercise: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var expandedDayOfWeek by remember { mutableIntStateOf(todayDayOfWeek) }

    HudSystemWindow(
        title = "Weekly Workout Plan",
        accentColor = PrimaryAccent,
        modifier = modifier.testTag("activity_weekly_plan_section")
    ) {
        Text(
            text = "Your 7-day aesthetic lean-physique routine. Tap any day to inspect exercises, review beginner form guides, or start tracking.",
            style = MaterialTheme.typography.bodySmall,
            color = SecondaryText
        )

        Spacer(modifier = Modifier.height(10.dp))

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            PersonalWorkoutRoutine.weeklySchedule.forEach { day ->
                val isToday = day.dayOfWeek == todayDayOfWeek
                val isExpanded = expandedDayOfWeek == day.dayOfWeek

                Surface(
                    onClick = {
                        expandedDayOfWeek = if (isExpanded) -1 else day.dayOfWeek
                    },
                    shape = RoundedCornerShape(12.dp),
                    color = if (isToday) SoftLavenderSurface.copy(alpha = 0.55f) else SecondaryBackground,
                    border = BorderStroke(
                        1.dp,
                        if (isToday) PrimaryAccent.copy(alpha = 0.45f) else CardBorder
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("weekly_plan_day_${day.dayOfWeek}")
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "${day.dayName} – ${day.splitTitle}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = PrimaryText
                                    )
                                    if (isToday) {
                                        Surface(
                                            shape = RoundedCornerShape(5.dp),
                                            color = PrimaryAccent
                                        ) {
                                            Text(
                                                text = "TODAY",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = "${day.muscleFocus} • ${day.exercises.size} exercises • ~${day.estimatedMinutes} min",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SecondaryText
                                )
                            }
                            Icon(
                                imageVector = if (isExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                contentDescription = if (isExpanded) "Collapse" else "Expand",
                                tint = SecondaryText
                            )
                        }

                        AnimatedVisibility(visible = isExpanded) {
                            Column(
                                modifier = Modifier.padding(top = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                HorizontalDivider(color = CardBorder)
                                day.exercises.forEach { ex ->
                                    val override = exerciseOverrides[ex.id]
                                    val reps = override?.customReps?.takeIf { it.isNotBlank() } ?: ex.repsDisplay
                                    val wt = override?.customWeight?.takeIf { it.isNotBlank() } ?: ex.defaultWeightLabel
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = ex.name,
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.Medium,
                                                color = PrimaryText
                                            )
                                            Text(
                                                text = "${ex.sets} × $reps • $wt",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = SecondaryText
                                            )
                                        }
                                        TextButton(
                                            onClick = { onInspectExercise(ex.name) },
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                        ) {
                                            Text("Guide", style = MaterialTheme.typography.labelSmall, color = PrimaryAccent)
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Button(
                                    onClick = { onStartDayInTracker(day.dayOfWeek) },
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = PrimaryAccent,
                                        contentColor = Color.White
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("start_day_tracker_${day.dayOfWeek}")
                                ) {
                                    Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (day.isRecoveryDay) "Open Sunday Recovery Check-In" else "Start ${day.dayName} in Tracker",
                                        style = MaterialTheme.typography.labelMedium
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

/**
 * 2. Today's Workout — Automatically highlights today's scheduled routine + today's logged sessions.
 */
@Composable
private fun TodaysWorkoutSection(
    todayDay: WeeklyWorkoutDay,
    todayDateKey: String,
    todayWorkouts: List<WorkoutSessionLog>,
    exerciseOverrides: Map<String, ExerciseTargetOverride>,
    onStartTodaysTracker: () -> Unit,
    onInspectExercise: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    HudSystemWindow(
        title = "Today's Workout — ${todayDay.dayName} (${todayDay.splitTitle})",
        accentColor = if (todayDay.isRecoveryDay) SuccessGreen else PrimaryAccent,
        modifier = modifier.testTag("activity_todays_workout_section")
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = SoftLavenderSurface.copy(alpha = 0.55f),
            border = BorderStroke(1.dp, PrimaryAccent.copy(alpha = 0.25f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (todayDay.isRecoveryDay) Icons.Filled.SelfImprovement else Icons.Filled.FitnessCenter,
                        contentDescription = null,
                        tint = PrimaryAccent,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "${todayDay.splitTitle} • ${todayDay.muscleFocus}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = PrimaryText
                    )
                }
                Text(
                    text = todayDay.safetyTip,
                    style = MaterialTheme.typography.bodySmall,
                    color = SecondaryText
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            todayDay.exercises.forEachIndexed { idx, ex ->
                val override = exerciseOverrides[ex.id]
                val reps = override?.customReps?.takeIf { it.isNotBlank() } ?: ex.repsDisplay
                val wt = override?.customWeight?.takeIf { it.isNotBlank() } ?: ex.defaultWeightLabel
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = SecondaryBackground,
                    border = BorderStroke(1.dp, CardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${idx + 1}. ${ex.name}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = PrimaryText
                            )
                            Text(
                                text = "${ex.sets} sets × $reps • $wt • Rest ${ex.restSeconds}s",
                                style = MaterialTheme.typography.labelSmall,
                                color = SecondaryText
                            )
                        }
                        TextButton(
                            onClick = { onInspectExercise(ex.name) },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text("Form", style = MaterialTheme.typography.labelSmall, color = PrimaryAccent)
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Button(
            onClick = onStartTodaysTracker,
            shape = RoundedCornerShape(10.dp),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = PrimaryAccent,
                contentColor = Color.White
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("today_open_tracker_button")
        ) {
            Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = if (todayDay.isRecoveryDay) "Log Recovery & Mobility" else "Start Today's Workout Tracker",
                style = MaterialTheme.typography.labelLarge
            )
        }

        if (todayWorkouts.isNotEmpty()) {
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "Completed today ($todayDateKey)",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = PrimaryText
            )
            Spacer(modifier = Modifier.height(6.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                todayWorkouts.forEach { log ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = SubtleSurface.copy(alpha = 0.6f),
                        border = BorderStroke(1.dp, CardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = "Completed",
                                tint = SuccessGreen,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = log.workoutTitle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = PrimaryText
                                )
                                Text(
                                    text = "${log.durationMinutes} min • ${log.totalSetsCompleted} sets • ~${log.estimatedCaloriesBurned} kcal est.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SecondaryText
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * 5. Workout History — Real saved workout_logs from Firestore.
 */
@Composable
private fun WorkoutHistorySection(
    workoutLogs: List<WorkoutSessionLog>,
    onDeleteWorkout: (String) -> Unit,
    onOpenTracker: () -> Unit,
    modifier: Modifier = Modifier
) {
    HudSystemWindow(
        title = "Workout History (${workoutLogs.size})",
        accentColor = PrimaryAccent,
        modifier = modifier.testTag("activity_workout_history_section")
    ) {
        if (workoutLogs.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.History,
                    contentDescription = null,
                    tint = SecondaryText,
                    modifier = Modifier.size(32.dp)
                )
                Text(
                    text = "No workouts logged yet",
                    style = MaterialTheme.typography.titleSmall,
                    color = PrimaryText,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Sessions you record in the Workout Tracker will appear here.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SecondaryText
                )
                OutlinedButton(
                    onClick = onOpenTracker,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, CardBorder)
                ) {
                    Text("Open Workout Tracker", style = MaterialTheme.typography.labelMedium, color = PrimaryAccent)
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                workoutLogs.forEach { log ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = SubtleSurface.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, CardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = log.workoutTitle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = PrimaryText
                                )
                                Text(
                                    text = "${log.dateKey} • ${log.focusEnum().label}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PrimaryAccent
                                )
                                Text(
                                    text = buildString {
                                        append("${log.durationMinutes} min • ${log.totalSetsCompleted} sets • RPE ${log.rpeScore}/10 • ~${log.estimatedCaloriesBurned} kcal est.")
                                        if (log.totalVolumeKg > 0.0) {
                                            append(" • ${log.totalVolumeKg.roundToInt()} kg vol")
                                        }
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SecondaryText
                                )
                                if (log.sessionNotes.isNotBlank()) {
                                    Text(
                                        text = log.sessionNotes,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SecondaryText
                                    )
                                }
                            }
                            IconButton(
                                onClick = { onDeleteWorkout(log.id) },
                                modifier = Modifier.testTag("delete_workout_${log.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Delete,
                                    contentDescription = "Delete workout session",
                                    tint = ErrorRose,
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

/**
 * 6. Weekly Activity Summary — Derived strictly from real workout_logs over the past 7 days.
 */
@Composable
private fun WeeklyActivitySummarySection(
    workoutLogs: List<WorkoutSessionLog>,
    modifier: Modifier = Modifier
) {
    val last7Dates = remember {
        try {
            val today = LocalDate.now()
            (6 downTo 0).map { offset -> today.minusDays(offset.toLong()) }
        } catch (_: Exception) {
            emptyList()
        }
    }
    val dateKeySet = remember(last7Dates) { last7Dates.map { it.toString() }.toSet() }
    val weeklyLogs = remember(workoutLogs, dateKeySet) {
        if (dateKeySet.isEmpty()) workoutLogs.take(7)
        else workoutLogs.filter { it.dateKey in dateKeySet }
    }

    val sessionsCount = weeklyLogs.size
    val totalMinutes = weeklyLogs.sumOf { it.durationMinutes }
    val totalSets = weeklyLogs.sumOf { it.totalSetsCompleted }
    val totalEstimatedKcal = weeklyLogs.sumOf { it.estimatedCaloriesBurned }

    HudSystemWindow(
        title = "Weekly Activity Summary",
        accentColor = PrimaryAccent,
        modifier = modifier.testTag("activity_weekly_summary_section")
    ) {
        Text(
            text = "Summary of your recorded workout sessions over the past 7 days.",
            style = MaterialTheme.typography.bodySmall,
            color = SecondaryText
        )

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            NutrientTargetChip(
                label = "Sessions (7d)",
                value = "$sessionsCount",
                accentColor = PrimaryAccent,
                modifier = Modifier.weight(1f)
            )
            NutrientTargetChip(
                label = "Active Time",
                value = "$totalMinutes min",
                accentColor = SuccessGreen,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            NutrientTargetChip(
                label = "Total Sets",
                value = "$totalSets",
                accentColor = SecondaryAccent,
                modifier = Modifier.weight(1f)
            )
            NutrientTargetChip(
                label = "Est. Burn (MET)",
                value = "~$totalEstimatedKcal kcal",
                accentColor = PrimaryAccent,
                modifier = Modifier.weight(1f)
            )
        }

        if (last7Dates.isNotEmpty()) {
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "Last 7 Days",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = PrimaryText
            )
            Spacer(modifier = Modifier.height(8.dp))
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = SubtleSurface.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, CardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    last7Dates.forEach { date ->
                        val key = date.toString()
                        val mins = weeklyLogs.filter { it.dateKey == key }.sumOf { it.durationMinutes }
                        val active = mins > 0
                        val dayShort = date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.ENGLISH).take(3)
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(if (active) PrimaryAccent else CardBorder),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (active) "${mins}m" else "—",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (active) Color.White else SecondaryText
                                )
                            }
                            Text(
                                text = dayShort,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) PrimaryText else SecondaryText
                            )
                        }
                    }
                }
            }
        }
    }
}
