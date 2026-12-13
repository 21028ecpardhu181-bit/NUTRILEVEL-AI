package com.example.ui.screens

import android.Manifest
import android.app.TimePickerDialog
import android.content.Intent
import android.os.Build
import android.provider.Settings
import java.util.Locale
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import com.example.ui.icons.Logout
import com.example.ui.icons.NotificationsActive
import com.example.ui.icons.NotificationsNone
import com.example.ui.icons.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.DailyReminderScheduler
import com.example.core.ExactReminderSchedule
import com.example.core.HealthReminderNotificationHelper
import com.example.core.PreferencesManager
import com.example.domain.FullHealthProfile
import com.example.domain.NotificationPreferencesDoc
import com.example.domain.NutritionCalculator
import com.example.domain.PlayerLevelInfo
import com.example.domain.ReminderCategory
import com.example.domain.UnitSystem
import com.example.ui.components.HudSystemWindow
import com.example.ui.components.SubtleLevelBadgeCard
import com.example.ui.theme.CardBorder
import com.example.ui.theme.PrimaryAccent
import com.example.ui.theme.PrimaryText
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.SoftLavenderSurface
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber

private val QUICK_STEP_LINKS = listOf(
    1 to "Personal",
    2 to "Goals",
    3 to "Food & Diet",
    4 to "Fitness",
    5 to "Hair Health",
    6 to "Medical & Labs",
    7 to "Summary"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CalibrationProfileScreen(
    fullProfile: FullHealthProfile,
    reducedMotion: Boolean,
    levelInfo: PlayerLevelInfo? = null,
    onLaunchOnboardingStep: (Int) -> Unit,
    onOpenNotifications: () -> Unit = {},
    onUpdateNutritionTargets: (Int, Int, Int, Int, Int, Int?) -> Unit = { _, _, _, _, _, _ -> },
    onToggleReducedMotion: (Boolean) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val core = fullProfile.core
    val lifestyle = fullProfile.lifestyle
    val clinical = fullProfile.clinical
    val bmi = NutritionCalculator.calculateBmi(core.weightKg, core.heightCm)
    var showEditTargetsDialog by remember { mutableStateOf(false) }

    val displayHeight = if (core.unitSystemEnum() == UnitSystem.METRIC) {
        "${core.heightCm.toInt()} cm"
    } else {
        val (ft, inch) = NutritionCalculator.cmToFeetInches(core.heightCm)
        "${ft}'${inch}\""
    }
    val displayWeight = if (core.unitSystemEnum() == UnitSystem.METRIC) {
        "${core.weightKg} kg"
    } else {
        "${NutritionCalculator.kgToLbs(core.weightKg)} lbs"
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // 1. User Header Card
        item {
            HudSystemWindow(
                modifier = Modifier.widthIn(max = 720.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = SoftLavenderSurface,
                        border = BorderStroke(1.dp, PrimaryAccent.copy(alpha = 0.25f)),
                        modifier = Modifier.size(56.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = core.displayName.trim().take(1).uppercase().ifEmpty { "U" },
                                style = MaterialTheme.typography.headlineMedium,
                                color = PrimaryAccent,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = core.displayName,
                            style = MaterialTheme.typography.headlineMedium,
                            color = PrimaryText
                        )
                        Text(
                            text = "${core.country} • ${if (core.calibrated) "Profile active" else "Setup in progress (Step ${core.onboardingStep}/7)"}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (core.calibrated) SuccessGreen else SecondaryText
                        )
                    }
                }

                if (levelInfo != null) {
                    Spacer(modifier = Modifier.height(14.dp))
                    SubtleLevelBadgeCard(
                        level = levelInfo.level,
                        tierTitle = levelInfo.levelTierTitle,
                        xpIntoLevel = levelInfo.xpIntoLevel,
                        xpForNextLevel = levelInfo.xpForNextLevel,
                        progress = levelInfo.progress
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { onLaunchOnboardingStep(if (core.calibrated) 1 else core.onboardingStep) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("launch_onboarding_wizard_button"),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (core.calibrated) "Edit Profile" else "Setup (${core.onboardingStep}/7)",
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1
                        )
                    }
                    OutlinedButton(
                        onClick = { showEditTargetsDialog = true },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("profile_edit_nutrition_targets_button"),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "Targets (${core.targetCalories} kcal)",
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Edit a specific section",
                    style = MaterialTheme.typography.bodySmall,
                    color = SecondaryText
                )
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    QUICK_STEP_LINKS.forEach { (stepNum, label) ->
                        OutlinedButton(
                            onClick = { onLaunchOnboardingStep(stepNum) },
                            modifier = Modifier.testTag("jump_step_${stepNum}_button"),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            border = BorderStroke(1.dp, CardBorder)
                        ) {
                            Text(label, style = MaterialTheme.typography.labelSmall, color = PrimaryText, maxLines = 1)
                        }
                    }
                }
            }
        }

        // 2. Saved Health Summary
        item {
            HudSystemWindow(
                title = "Health profile summary",
                modifier = Modifier.widthIn(max = 720.dp)
            ) {
                ProfileDetailRow("Personal", "Age ${core.age} • $displayHeight • $displayWeight")
                HorizontalDivider(color = CardBorder)
                ProfileDetailRow("Goal", core.goalEnum().label)
                HorizontalDivider(color = CardBorder)
                ProfileDetailRow("BMI & Energy", "${bmi.value} (${bmi.category}) • ${core.targetCalories} kcal/day")
                HorizontalDivider(color = CardBorder)
                ProfileDetailRow("Daily Macros", "Protein ${core.targetProteinG}g • Carbs ${core.targetCarbsG}g • Fat ${core.targetFatG}g • Fibre ${core.targetFiberG}g")
                HorizontalDivider(color = CardBorder)
                ProfileDetailRow("Diet & Cuisine", "${lifestyle.dietEnum().label} • ${lifestyle.regionalCuisine} (${lifestyle.dailyFoodBudget})")
                HorizontalDivider(color = CardBorder)
                ProfileDetailRow("Allergies", (lifestyle.allergies + lifestyle.intolerances).joinToString(", ").ifEmpty { "None listed" })
                HorizontalDivider(color = CardBorder)
                ProfileDetailRow("Workout Plan", "${lifestyle.fitnessEnum().label} • ${lifestyle.settingEnum().label} (${lifestyle.weeklyWorkoutDays} days/wk)")
                HorizontalDivider(color = CardBorder)
                ProfileDetailRow(
                    "Hair & Clinical",
                    clinical.hairConcerns.joinToString(", ").ifEmpty { "General care" } +
                        if (clinical.confirmedDeficiencies.isNotEmpty()) " • Deficiencies: ${clinical.confirmedDeficiencies.joinToString(", ")}" else ""
                )
            }
        }

        // 3. Tools & Preferences
        item {
            HudSystemWindow(
                title = "Settings & preferences",
                modifier = Modifier.widthIn(max = 720.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenNotifications,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_open_notifications_button"),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    border = BorderStroke(1.dp, CardBorder)
                ) {
                    Icon(Icons.Filled.NotificationsNone, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Reminder preferences", style = MaterialTheme.typography.labelMedium, color = PrimaryText, maxLines = 1)
                }

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = CardBorder)
                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Reduced motion",
                            style = MaterialTheme.typography.titleSmall,
                            color = PrimaryText,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Minimize progress bar and transition animations.",
                            style = MaterialTheme.typography.bodySmall,
                            color = SecondaryText
                        )
                    }
                    Switch(
                        checked = reducedMotion,
                        onCheckedChange = onToggleReducedMotion,
                        modifier = Modifier.testTag("reduced_motion_switch")
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                OutlinedButton(
                    onClick = onSignOut,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sign_out_button"),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f))
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Logout,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Sign out",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.error,
                        maxLines = 1
                    )
                }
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
            initialDailyBudgetInr = lifestyle.dailyFoodBudget
                .filter { ch -> ch.isDigit() }
                .toIntOrNull() ?: 150,
            onDismiss = { showEditTargetsDialog = false },
            onSaveTargets = { cal, prot, fat, carbs, fib, budgetInr ->
                onUpdateNutritionTargets(cal, prot, fat, carbs, fib, budgetInr)
                showEditTargetsDialog = false
            }
        )
    }
}

@Composable
private fun ProfileDetailRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = SecondaryText,
            modifier = Modifier.width(120.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = PrimaryText,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
fun RemindersSettingsDialog(
    preferences: NotificationPreferencesDoc,
    exactSchedule: ExactReminderSchedule = ExactReminderSchedule(),
    activeHairTreatments: List<String> = emptyList(),
    onDismiss: () -> Unit,
    onSave: (NotificationPreferencesDoc) -> Unit,
    onSaveExactSchedule: (ExactReminderSchedule) -> Unit = {},
    onFeedbackMessage: (String, Boolean) -> Unit = { _, _ -> }
) {
    val context = LocalContext.current
    var hasPermission by remember {
        mutableStateOf(HealthReminderNotificationHelper.hasNotificationPermission(context))
    }
    val canExact = remember { DailyReminderScheduler.canScheduleExact(context) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPermission = granted || HealthReminderNotificationHelper.hasNotificationPermission(context)
        if (!granted) {
            onFeedbackMessage("Notification permission denied. Enable notifications in Android Settings to receive reminders.", true)
        }
    }

    var masterEnabled by remember(preferences) { mutableStateOf(preferences.masterRemindersEnabled) }
    var mealEnabled by remember(preferences) { mutableStateOf(preferences.mealRemindersEnabled) }
    var hydrationEnabled by remember(preferences) { mutableStateOf(preferences.hydrationRemindersEnabled) }
    var workoutEnabled by remember(preferences) { mutableStateOf(preferences.workoutRemindersEnabled) }
    var treatmentEnabled by remember(preferences) { mutableStateOf(preferences.treatmentRemindersEnabled) }
    var weeklyReportEnabled by remember(preferences) { mutableStateOf(preferences.weeklyReportRemindersEnabled) }

    var breakfastTime by remember(exactSchedule) { mutableStateOf(exactSchedule.breakfastTime) }
    var breakfastOn by remember(exactSchedule) { mutableStateOf(exactSchedule.breakfastEnabled) }
    var lunchTime by remember(exactSchedule) { mutableStateOf(exactSchedule.lunchTime) }
    var lunchOn by remember(exactSchedule) { mutableStateOf(exactSchedule.lunchEnabled) }
    var snackTime by remember(exactSchedule) { mutableStateOf(exactSchedule.snackTime) }
    var snackOn by remember(exactSchedule) { mutableStateOf(exactSchedule.snackEnabled) }
    var dinnerTime by remember(exactSchedule) { mutableStateOf(exactSchedule.dinnerTime) }
    var dinnerOn by remember(exactSchedule) { mutableStateOf(exactSchedule.dinnerEnabled) }
    var workoutTime by remember(exactSchedule) { mutableStateOf(exactSchedule.workoutTime) }
    var hairMorningTime by remember(exactSchedule) { mutableStateOf(exactSchedule.hairMorningTime) }
    var hairMorningOn by remember(exactSchedule) { mutableStateOf(exactSchedule.hairMorningEnabled) }
    var hairEveningTime by remember(exactSchedule) { mutableStateOf(exactSchedule.hairRoutineTime) }
    var hairEveningOn by remember(exactSchedule) { mutableStateOf(exactSchedule.hairEveningEnabled) }

    val treatmentsSummary = remember(activeHairTreatments, exactSchedule.activeHairTreatmentsSummary) {
        activeHairTreatments.filter { it.isNotBlank() }.take(3).joinToString(", ")
            .ifBlank { exactSchedule.activeHairTreatmentsSummary }
    }

    fun openTimePicker(currentHHmm: String, onPicked: (String) -> Unit) {
        val clean = PreferencesManager.sanitizeTime(currentHHmm, "08:00")
        val parts = clean.split(":")
        val h = parts.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 23) ?: 8
        val m = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: 0
        TimePickerDialog(
            context,
            { _, selectedHour, selectedMinute ->
                onPicked(String.format(Locale.US, "%02d:%02d", selectedHour, selectedMinute))
            },
            h,
            m,
            false
        ).show()
    }

    val draftSchedule = ExactReminderSchedule(
        breakfastTime = PreferencesManager.sanitizeTime(breakfastTime, "08:00"),
        lunchTime = PreferencesManager.sanitizeTime(lunchTime, "13:00"),
        snackTime = PreferencesManager.sanitizeTime(snackTime, "17:00"),
        dinnerTime = PreferencesManager.sanitizeTime(dinnerTime, "20:30"),
        workoutTime = PreferencesManager.sanitizeTime(workoutTime, "18:00"),
        hairRoutineTime = PreferencesManager.sanitizeTime(hairEveningTime, "21:30"),
        hairMorningTime = PreferencesManager.sanitizeTime(hairMorningTime, "08:30"),
        breakfastEnabled = breakfastOn,
        lunchEnabled = lunchOn,
        snackEnabled = snackOn,
        dinnerEnabled = dinnerOn,
        workoutEnabled = workoutEnabled,
        hairMorningEnabled = hairMorningOn,
        hairEveningEnabled = hairEveningOn,
        hydrationEnabled = hydrationEnabled,
        masterEnabledCached = masterEnabled,
        mealCategoryEnabledCached = mealEnabled,
        workoutCategoryEnabledCached = workoutEnabled,
        treatmentCategoryEnabledCached = treatmentEnabled,
        activeHairTreatmentsSummary = treatmentsSummary
    )
    val draftPrefs = preferences.copy(
        masterRemindersEnabled = masterEnabled,
        mealRemindersEnabled = mealEnabled,
        mealReminderTime = draftSchedule.breakfastTime,
        hydrationRemindersEnabled = hydrationEnabled,
        workoutRemindersEnabled = workoutEnabled,
        workoutReminderTime = draftSchedule.workoutTime,
        treatmentRemindersEnabled = treatmentEnabled,
        treatmentReminderTime = draftSchedule.hairRoutineTime,
        weeklyReportRemindersEnabled = weeklyReportEnabled
    )
    val nextAlertText = DailyReminderScheduler.nextUpcomingReminderSummary(draftPrefs, draftSchedule)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Daily Push Reminders",
                    style = MaterialTheme.typography.titleLarge,
                    color = PrimaryText
                )
                Text(
                    text = if (nextAlertText != null) "Next: $nextAlertText" else "All reminders paused",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (nextAlertText != null) PrimaryAccent else SecondaryText
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Tap any time pill to set exact-minute alerts for meals, workouts, and hair care. Persists across phone restarts.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SecondaryText
                )

                if (!hasPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = WarningAmber.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, WarningAmber.copy(alpha = 0.45f)),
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
                                text = "Allow push notifications so reminders fire on time.",
                                style = MaterialTheme.typography.labelSmall,
                                color = PrimaryText,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(
                                onClick = {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                modifier = Modifier.testTag("request_notification_permission_button")
                            ) {
                                Text("Allow", style = MaterialTheme.typography.labelSmall, color = PrimaryAccent)
                            }
                        }
                    }
                }

                if (!canExact && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    OutlinedButton(
                        onClick = {
                            try {
                                val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
                                context.startActivity(intent)
                            } catch (_: Exception) {
                            }
                        },
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        border = BorderStroke(1.dp, CardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Enable Exact-Minute Alarm Timing (Android Settings)",
                            style = MaterialTheme.typography.labelSmall,
                            color = PrimaryAccent
                        )
                    }
                }

                ReminderToggleRow(
                    title = "All reminders",
                    subtitle = if (canExact) "Exact-minute alarms active" else "Master switch for scheduled alerts",
                    checked = masterEnabled,
                    onCheckedChange = { enabled ->
                        masterEnabled = enabled
                        if (enabled && !hasPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    },
                    testTag = "reminder_master_switch"
                )
                HorizontalDivider(color = CardBorder)

                // MEALS
                ReminderToggleRow(
                    title = "Meal Reminders",
                    subtitle = "Breakfast, Lunch, Snack & Dinner",
                    checked = masterEnabled && mealEnabled,
                    enabled = masterEnabled,
                    onCheckedChange = { mealEnabled = it },
                    testTag = "reminder_meal_switch"
                )
                if (masterEnabled && mealEnabled) {
                    ExactTimeSlotRow(
                        label = "Breakfast",
                        timeHHmm = breakfastTime,
                        checked = breakfastOn,
                        onCheckedChange = { breakfastOn = it },
                        onPickTime = { openTimePicker(breakfastTime) { breakfastTime = it } },
                        testTag = "reminder_time_breakfast"
                    )
                    ExactTimeSlotRow(
                        label = "Lunch",
                        timeHHmm = lunchTime,
                        checked = lunchOn,
                        onCheckedChange = { lunchOn = it },
                        onPickTime = { openTimePicker(lunchTime) { lunchTime = it } },
                        testTag = "reminder_time_lunch"
                    )
                    ExactTimeSlotRow(
                        label = "Afternoon / Pre-Workout Snack",
                        timeHHmm = snackTime,
                        checked = snackOn,
                        onCheckedChange = { snackOn = it },
                        onPickTime = { openTimePicker(snackTime) { snackTime = it } },
                        testTag = "reminder_time_snack"
                    )
                    ExactTimeSlotRow(
                        label = "Dinner",
                        timeHHmm = dinnerTime,
                        checked = dinnerOn,
                        onCheckedChange = { dinnerOn = it },
                        onPickTime = { openTimePicker(dinnerTime) { dinnerTime = it } },
                        testTag = "reminder_time_dinner"
                    )
                }

                HorizontalDivider(color = CardBorder)

                // WORKOUT
                ReminderToggleRow(
                    title = "Workout Reminder",
                    subtitle = "Alerts you with today's exact Push/Pull/Legs/Core split",
                    checked = masterEnabled && workoutEnabled,
                    enabled = masterEnabled,
                    onCheckedChange = { workoutEnabled = it },
                    testTag = "reminder_workout_switch"
                )
                if (masterEnabled && workoutEnabled) {
                    ExactTimeSlotRow(
                        label = "Daily Training Session",
                        timeHHmm = workoutTime,
                        checked = true,
                        showCheckbox = false,
                        onCheckedChange = {},
                        onPickTime = { openTimePicker(workoutTime) { workoutTime = it } },
                        testTag = "reminder_time_workout"
                    )
                }

                HorizontalDivider(color = CardBorder)

                // HAIR CARE & TREATMENTS
                ReminderToggleRow(
                    title = "Hair Care & Treatments",
                    subtitle = if (treatmentsSummary.isNotBlank()) "Synced: $treatmentsSummary" else "Morning & evening scalp/regimen alerts",
                    checked = masterEnabled && treatmentEnabled,
                    enabled = masterEnabled,
                    onCheckedChange = { treatmentEnabled = it },
                    testTag = "reminder_treatment_switch"
                )
                if (masterEnabled && treatmentEnabled) {
                    ExactTimeSlotRow(
                        label = "Morning Hair Care / AM Dose",
                        timeHHmm = hairMorningTime,
                        checked = hairMorningOn,
                        onCheckedChange = { hairMorningOn = it },
                        onPickTime = { openTimePicker(hairMorningTime) { hairMorningTime = it } },
                        testTag = "reminder_time_hair_morning"
                    )
                    ExactTimeSlotRow(
                        label = "Evening Hair Care / PM Dose",
                        timeHHmm = hairEveningTime,
                        checked = hairEveningOn,
                        onCheckedChange = { hairEveningOn = it },
                        onPickTime = { openTimePicker(hairEveningTime) { hairEveningTime = it } },
                        testTag = "reminder_time_hair"
                    )
                }

                HorizontalDivider(color = CardBorder)

                ReminderToggleRow(
                    title = "Hydration Check-ins",
                    subtitle = "11:00 AM & 3:30 PM water reminders",
                    checked = masterEnabled && hydrationEnabled,
                    enabled = masterEnabled,
                    onCheckedChange = { hydrationEnabled = it },
                    testTag = "reminder_hydration_switch"
                )
                ReminderToggleRow(
                    title = "Weekly summary",
                    subtitle = "Every ${preferences.weeklyReportDay.lowercase().replaceFirstChar { it.uppercase() }}",
                    checked = masterEnabled && weeklyReportEnabled,
                    enabled = masterEnabled,
                    onCheckedChange = { weeklyReportEnabled = it },
                    testTag = "reminder_weekly_switch"
                )

                HorizontalDivider(color = CardBorder)
                Text(
                    text = "Test Push Notifications",
                    style = MaterialTheme.typography.labelMedium,
                    color = SecondaryText
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val res = HealthReminderNotificationHelper.dispatchReminderNow(
                                context = context,
                                prefs = draftPrefs.copy(masterRemindersEnabled = true, mealRemindersEnabled = true),
                                category = ReminderCategory.MEAL,
                                customBody = "Meal reminders active — Breakfast ${HealthReminderNotificationHelper.formatDisplayTime12h(breakfastTime)}, Lunch ${HealthReminderNotificationHelper.formatDisplayTime12h(lunchTime)}."
                            )
                            res.onSuccess { onFeedbackMessage(it, false) }
                                .onFailure { onFeedbackMessage(it.localizedMessage ?: "Enable notifications first.", true) }
                        },
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                        border = BorderStroke(1.dp, CardBorder),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("send_test_reminder_button")
                    ) {
                        Text("Meal", style = MaterialTheme.typography.labelSmall, color = PrimaryText)
                    }
                    OutlinedButton(
                        onClick = {
                            val res = HealthReminderNotificationHelper.dispatchReminderNow(
                                context = context,
                                prefs = draftPrefs.copy(masterRemindersEnabled = true, workoutRemindersEnabled = true),
                                category = ReminderCategory.WORKOUT,
                                customBody = DailyReminderScheduler.bodyForSlot(com.example.core.DailyReminderSlot.WORKOUT)
                            )
                            res.onSuccess { onFeedbackMessage(it, false) }
                                .onFailure { onFeedbackMessage(it.localizedMessage ?: "Enable notifications first.", true) }
                        },
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                        border = BorderStroke(1.dp, CardBorder),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("send_test_workout_reminder_button")
                    ) {
                        Text("Workout", style = MaterialTheme.typography.labelSmall, color = PrimaryText)
                    }
                    OutlinedButton(
                        onClick = {
                            val res = HealthReminderNotificationHelper.dispatchReminderNow(
                                context = context,
                                prefs = draftPrefs.copy(masterRemindersEnabled = true, treatmentRemindersEnabled = true),
                                category = ReminderCategory.TREATMENT,
                                customBody = DailyReminderScheduler.bodyForSlot(
                                    com.example.core.DailyReminderSlot.HAIR_ROUTINE,
                                    treatmentsSummary
                                )
                            )
                            res.onSuccess { onFeedbackMessage(it, false) }
                                .onFailure { onFeedbackMessage(it.localizedMessage ?: "Enable notifications first.", true) }
                        },
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                        border = BorderStroke(1.dp, CardBorder),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("send_test_hair_reminder_button")
                    ) {
                        Text("Hair Care", style = MaterialTheme.typography.labelSmall, color = PrimaryText)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSaveExactSchedule(draftSchedule)
                    onSave(draftPrefs)
                    val count = DailyReminderScheduler.scheduleAll(context, draftPrefs, draftSchedule)
                    onFeedbackMessage(
                        if (count > 0) "Scheduled $count exact daily reminders (meals, workout & hair care)."
                        else "All daily reminders paused.",
                        false
                    )
                },
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.testTag("save_reminders_button")
            ) {
                Text("Save & Schedule", style = MaterialTheme.typography.labelMedium)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", style = MaterialTheme.typography.labelMedium)
            }
        }
    )
}

@Composable
private fun ExactTimeSlotRow(
    label: String,
    timeHHmm: String,
    checked: Boolean,
    showCheckbox: Boolean = true,
    onCheckedChange: (Boolean) -> Unit,
    onPickTime: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            if (showCheckbox) {
                Checkbox(
                    checked = checked,
                    onCheckedChange = onCheckedChange,
                    colors = CheckboxDefaults.colors(checkedColor = PrimaryAccent)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = if (checked) PrimaryText else SecondaryText
            )
        }
        Surface(
            onClick = onPickTime,
            enabled = checked,
            shape = RoundedCornerShape(8.dp),
            color = if (checked) SoftLavenderSurface else MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(1.dp, if (checked) PrimaryAccent.copy(alpha = 0.45f) else CardBorder),
            modifier = Modifier.testTag(testTag)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Schedule,
                    contentDescription = "Pick time for $label",
                    tint = if (checked) PrimaryAccent else SecondaryText,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = HealthReminderNotificationHelper.formatDisplayTime12h(timeHHmm),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (checked) PrimaryAccent else SecondaryText,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun ReminderToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = if (enabled) PrimaryText else SecondaryText,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = SecondaryText
            )
        }
        Switch(
            checked = checked,
            enabled = enabled,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}

