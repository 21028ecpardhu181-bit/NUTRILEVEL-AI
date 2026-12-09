package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.DailyCheckin
import com.example.domain.FoodLogEntry
import com.example.domain.FullHealthProfile
import com.example.domain.NutrientEngine
import com.example.domain.NutrientKey
import com.example.domain.PlayerLevelInfo
import com.example.domain.WorkoutSessionLog
import com.example.ui.components.HudSystemWindow
import com.example.ui.components.SubtleLevelBadgeCard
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
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Clean, Apple-Health & Notion-inspired Home Dashboard.
 * Organized so a new user understands their daily wellness summary within 5 seconds:
 * 1. Top Section: Personalized greeting, current date, small profile avatar, notification icon
 * 2. Subtle Gamification Bar: "Level 04 | Health Explorer" with compact XP bar
 * 3. Main Section: Daily health summary (Calories, Protein, Water intake, Today's activity)
 * 4. Today's Goals: 4 focused goals (Nutrition, Hydration, Physical activity, Hair-care routine)
 * 5. Quick Actions: Log Food, Scan Food, Add Workout, Hair Journal
 * 6. Weekly Progress Section: Simple 7-day calorie consistency bar chart
 */
@Composable
fun PlayerDashboardScreen(
    fullProfile: FullHealthProfile,
    levelInfo: PlayerLevelInfo,
    todayCheckin: DailyCheckin,
    reducedMotion: Boolean,
    todayAggregated: NutrientEngine.AggregatedNutrientDay = NutrientEngine.AggregatedNutrientDay(emptyMap(), emptyMap(), 0),
    todayEntries: List<FoodLogEntry> = emptyList(),
    sevenDayLogsByDate: Map<String, List<FoodLogEntry>> = emptyMap(),
    todayWorkouts: List<WorkoutSessionLog> = emptyList(),
    onOpenOnboarding: (Int) -> Unit,
    onOpenAiNutrition: () -> Unit = {},
    onOpenFoodScanner: () -> Unit = {},
    onOpenHairRecovery: () -> Unit = {},
    onOpenWorkoutsAndAssistant: () -> Unit = {},
    onOpenProgress: () -> Unit = {},
    onOpenNotifications: () -> Unit = {},
    onOpenProfile: () -> Unit = {},
    onLogWater: (Int) -> Unit,
    onCompleteReadiness: (Double, Int) -> Unit,
    onCompleteHairCheck: () -> Unit,
    modifier: Modifier = Modifier
) {
    val profile = fullProfile.core
    val firstName = remember(profile.displayName) {
        profile.displayName.trim().substringBefore(" ").ifBlank { "there" }
    }
    val formattedDate = remember {
        try {
            LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, MMM d", Locale.ENGLISH))
        } catch (_: Exception) {
            "Today"
        }
    }

    val consumedCalories = (todayAggregated.valueOrNull(NutrientKey.CALORIES) ?: 0.0).roundToInt()
    val consumedProteinG = (todayAggregated.valueOrNull(NutrientKey.PROTEIN) ?: 0.0).roundToInt()
    val targetCalories = profile.targetCalories.coerceAtLeast(1200)
    val targetProteinG = profile.targetProteinG.coerceAtLeast(40)
    val targetWaterMl = profile.targetWaterMl.coerceAtLeast(1500)

    val todayWorkoutMinutes = remember(todayWorkouts) {
        todayWorkouts.sumOf { it.durationMinutes }
    }

    val calorieProgress = (consumedCalories.toFloat() / targetCalories.toFloat()).coerceIn(0f, 1f)
    val proteinProgress = (consumedProteinG.toFloat() / targetProteinG.toFloat()).coerceIn(0f, 1f)
    val waterProgress = (todayCheckin.waterMl.toFloat() / targetWaterMl.toFloat()).coerceIn(0f, 1f)
    val activityProgress = (todayWorkoutMinutes.toFloat() / 30f).coerceIn(0f, 1f)

    val nutritionGoalMet = consumedCalories >= (targetCalories * 0.75).roundToInt() &&
        consumedProteinG >= (targetProteinG * 0.75).roundToInt()
    val hydrationGoalMet = todayCheckin.waterMl >= targetWaterMl || todayCheckin.hydrationQuestDone
    val activityGoalMet = todayWorkoutMinutes >= 20 || todayCheckin.readinessQuestDone
    val hairGoalMet = todayCheckin.hairProtocolCheckDone

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // 1. TOP SECTION: Greeting, Date, Notification Icon, Small Profile Avatar
        item {
            Row(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = formattedDate,
                        style = MaterialTheme.typography.bodySmall,
                        color = SecondaryText
                    )
                    Text(
                        text = "Hello, $firstName",
                        style = MaterialTheme.typography.displaySmall,
                        color = PrimaryText
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = onOpenNotifications,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(SecondaryBackground)
                            .testTag("dashboard_notifications_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.NotificationsNone,
                            contentDescription = "Reminders and notifications",
                            tint = PrimaryText,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Surface(
                        onClick = onOpenProfile,
                        shape = CircleShape,
                        color = SoftLavenderSurface,
                        border = BorderStroke(1.dp, PrimaryAccent.copy(alpha = 0.3f)),
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("dashboard_profile_avatar")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = firstName.take(1).uppercase(),
                                style = MaterialTheme.typography.titleMedium,
                                color = PrimaryAccent,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // 2. SUBTLE GAMIFICATION BAR: "Level 04 | Health Explorer"
        item {
            SubtleLevelBadgeCard(
                level = levelInfo.level,
                tierTitle = levelInfo.levelTierTitle,
                xpIntoLevel = levelInfo.xpIntoLevel,
                xpForNextLevel = levelInfo.xpForNextLevel,
                progress = levelInfo.progress,
                modifier = Modifier.widthIn(max = 720.dp)
            )
        }

        // Onboarding prompt banner if profile calibration is still a draft
        if (!profile.calibrated) {
            item {
                HudSystemWindow(
                    title = "Complete your health profile",
                    accentColor = WarningAmber,
                    modifier = Modifier.widthIn(max = 720.dp)
                ) {
                    Text(
                        text = "Finish setting up your personal metrics, food preferences, and goals to tailor your daily calorie and nutrient targets.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SecondaryText
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = { onOpenOnboarding(profile.onboardingStep) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("open_onboarding_button"),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryAccent)
                    ) {
                        Text(
                            text = if (profile.onboardingStep > 1) {
                                "Continue setup (Step ${profile.onboardingStep} of 7)"
                            } else {
                                "Start profile setup"
                            }
                        )
                    }
                }
            }
        }

        // 3. MAIN SECTION: Daily Health Summary
        item {
            HudSystemWindow(
                title = "Daily health summary",
                modifier = Modifier.widthIn(max = 720.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    SummaryProgressRow(
                        label = "Calories consumed",
                        valueText = "$consumedCalories / $targetCalories kcal",
                        progress = calorieProgress,
                        barColor = PrimaryAccent
                    )
                    SummaryProgressRow(
                        label = "Protein progress",
                        valueText = "$consumedProteinG / $targetProteinG g",
                        progress = proteinProgress,
                        barColor = SuccessGreen
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SummaryProgressRow(
                            label = "Water intake",
                            valueText = "${todayCheckin.waterMl} / $targetWaterMl ml",
                            progress = waterProgress,
                            barColor = Color(0xFF0EA5E9)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onLogWater(250) },
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("add_water_250_button"),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, CardBorder)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.WaterDrop,
                                    contentDescription = null,
                                    tint = Color(0xFF0EA5E9),
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("+250 ml", style = MaterialTheme.typography.labelLarge, color = PrimaryText)
                            }
                            OutlinedButton(
                                onClick = { onLogWater(500) },
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("add_water_500_button"),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, CardBorder)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.WaterDrop,
                                    contentDescription = null,
                                    tint = Color(0xFF0EA5E9),
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("+500 ml", style = MaterialTheme.typography.labelLarge, color = PrimaryText)
                            }
                        }
                    }
                    SummaryProgressRow(
                        label = "Today's activity",
                        valueText = if (todayWorkoutMinutes > 0) {
                            "$todayWorkoutMinutes min logged"
                        } else if (todayCheckin.readinessQuestDone) {
                            "Readiness logged (${todayCheckin.sleepHours}h sleep)"
                        } else {
                            "0 / 30 min target"
                        },
                        progress = if (todayCheckin.readinessQuestDone && todayWorkoutMinutes == 0) 0.5f else activityProgress,
                        barColor = SecondaryAccent
                    )
                }
            }
        }

        // 4. QUICK ACTIONS: Log Food, Scan Food, Add Workout, Hair Journal
        item {
            HudSystemWindow(
                title = "Quick actions",
                modifier = Modifier.widthIn(max = 720.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        QuickActionTile(
                            title = "Log Food",
                            subtitle = "${todayEntries.size} item(s) today",
                            icon = Icons.Filled.Restaurant,
                            accent = PrimaryAccent,
                            onClick = onOpenAiNutrition,
                            testTag = "open_ai_nutrition_hub_button",
                            modifier = Modifier.weight(1f)
                        )
                        QuickActionTile(
                            title = "Scan Food",
                            subtitle = "Camera & barcode",
                            icon = Icons.Filled.QrCodeScanner,
                            accent = SuccessGreen,
                            onClick = onOpenFoodScanner,
                            testTag = "quick_action_scan_food_button",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        QuickActionTile(
                            title = "Add Workout",
                            subtitle = "Exercises & sets",
                            icon = Icons.Filled.FitnessCenter,
                            accent = SecondaryAccent,
                            onClick = onOpenWorkoutsAndAssistant,
                            testTag = "open_workouts_assistant_hub_button",
                            modifier = Modifier.weight(1f)
                        )
                        QuickActionTile(
                            title = "Hair Journal",
                            subtitle = "Photos & routine",
                            icon = Icons.Filled.Spa,
                            accent = WarningAmber,
                            onClick = onOpenHairRecovery,
                            testTag = "open_hair_recovery_hub_button",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // 5. TODAY'S GOALS: 4 focused daily goals (Nutrition, Hydration, Physical activity, Hair-care routine)
        item {
            HudSystemWindow(
                title = "Today's goals",
                modifier = Modifier.widthIn(max = 720.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    GoalChecklistRow(
                        title = "Nutrition",
                        subtitle = "Reach $targetCalories kcal and $targetProteinG g protein",
                        completed = nutritionGoalMet,
                        actionLabel = "Log meal",
                        onActionClick = onOpenAiNutrition,
                        testTag = "goal_nutrition_row"
                    )
                    HorizontalDivider(color = CardBorder)
                    GoalChecklistRow(
                        title = "Hydration",
                        subtitle = "Drink $targetWaterMl ml of water today",
                        completed = hydrationGoalMet,
                        actionLabel = "+250 ml",
                        onActionClick = { onLogWater(250) },
                        testTag = "goal_hydration_row"
                    )
                    HorizontalDivider(color = CardBorder)
                    GoalChecklistRow(
                        title = "Physical activity",
                        subtitle = if (todayCheckin.readinessQuestDone) {
                            "Readiness logged • ${todayWorkoutMinutes} min active"
                        } else {
                            "Complete today's workout or log readiness"
                        },
                        completed = activityGoalMet,
                        actionLabel = if (todayCheckin.readinessQuestDone) "Workouts" else "Check in",
                        onActionClick = {
                            if (todayCheckin.readinessQuestDone) {
                                onOpenWorkoutsAndAssistant()
                            } else {
                                onCompleteReadiness(todayCheckin.sleepHours.coerceIn(6.0, 9.0), todayCheckin.energyScore.coerceIn(6, 10))
                            }
                        },
                        testTag = "complete_readiness_button"
                    )
                    HorizontalDivider(color = CardBorder)
                    GoalChecklistRow(
                        title = "Hair-care routine",
                        subtitle = if (hairGoalMet) {
                            "Daily scalp & treatment check-in completed"
                        } else {
                            "Confirm your daily scalp care or prescribed routine"
                        },
                        completed = hairGoalMet,
                        actionLabel = if (hairGoalMet) "Done" else "Mark done",
                        onActionClick = {
                            if (!hairGoalMet) {
                                onCompleteHairCheck()
                            } else {
                                onOpenHairRecovery()
                            }
                        },
                        testTag = "complete_hair_check_button"
                    )
                }
            }
        }

        // 6. WEEKLY PROGRESS SECTION: Simple weekly calorie consistency chart
        item {
            HudSystemWindow(
                title = "Weekly progress",
                modifier = Modifier.widthIn(max = 720.dp)
            ) {
                val recentDays = remember(sevenDayLogsByDate, todayEntries) {
                    val todayKey = try {
                        LocalDate.now().toString()
                    } catch (_: Exception) {
                        "2026-12-09"
                    }
                    val merged = LinkedHashMap<String, List<FoodLogEntry>>(sevenDayLogsByDate)
                    if (todayEntries.isNotEmpty()) {
                        merged[todayKey] = todayEntries
                    }
                    val sortedKeys = merged.keys.sorted().takeLast(7)
                    if (sortedKeys.isEmpty()) {
                        listOf(todayKey to consumedCalories)
                    } else {
                        sortedKeys.map { dateKey ->
                            val dayKcal = merged[dateKey].orEmpty().sumOf { it.calories }
                            dateKey to dayKcal
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "7-day calorie consistency",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SecondaryText
                    )
                    TextButton(
                        onClick = onOpenProgress,
                        modifier = Modifier.testTag("dashboard_view_progress_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.TrendingUp,
                            contentDescription = null,
                            tint = PrimaryAccent,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("View trends", style = MaterialTheme.typography.labelLarge, color = PrimaryAccent)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(110.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(SubtleSurface.copy(alpha = 0.55f))
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.Bottom
                ) {
                    recentDays.forEach { (dateKey, kcal) ->
                        val ratio = (kcal.toFloat() / targetCalories.toFloat()).coerceIn(0.08f, 1f)
                        val shortLabel = dateKey.takeLast(5)
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Bottom,
                            modifier = Modifier.fillMaxHeight()
                        ) {
                            Text(
                                text = if (kcal > 0) "$kcal" else "—",
                                style = MaterialTheme.typography.bodySmall,
                                color = SecondaryText
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Box(
                                modifier = Modifier
                                    .width(22.dp)
                                    .fillMaxHeight(ratio * 0.65f)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (kcal > 0) PrimaryAccent else CardBorder)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = shortLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = SecondaryText
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Daily target: $targetCalories kcal • ${profile.targetProteinG} g protein",
                        style = MaterialTheme.typography.bodySmall,
                        color = SecondaryText
                    )
                    TextButton(
                        onClick = { onOpenOnboarding(1) },
                        modifier = Modifier.testTag("edit_profile_button")
                    ) {
                        Text("Edit targets", style = MaterialTheme.typography.labelMedium, color = PrimaryAccent)
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryProgressRow(
    label: String,
    valueText: String,
    progress: Float,
    barColor: Color
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = PrimaryText,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.bodyMedium,
                color = SecondaryText
            )
        }
        LinearProgressIndicator(
            progress = { progress.coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp)),
            color = barColor,
            trackColor = SubtleSurface
        )
    }
}

@Composable
private fun QuickActionTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag(testTag),
        shape = RoundedCornerShape(12.dp),
        color = SubtleSurface.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, CardBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = PrimaryText,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = SecondaryText
                )
            }
        }
    }
}

@Composable
private fun GoalChecklistRow(
    title: String,
    subtitle: String,
    completed: Boolean,
    actionLabel: String,
    onActionClick: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onActionClick)
            .padding(vertical = 4.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = if (completed) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                contentDescription = if (completed) "Completed" else "Pending",
                tint = if (completed) SuccessGreen else SecondaryText,
                modifier = Modifier.size(22.dp)
            )
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = PrimaryText,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = SecondaryText
                )
            }
        }
        Surface(
            onClick = onActionClick,
            shape = RoundedCornerShape(8.dp),
            color = if (completed) SuccessGreen.copy(alpha = 0.12f) else SoftLavenderSurface,
            border = BorderStroke(1.dp, if (completed) SuccessGreen.copy(alpha = 0.3f) else CardBorder)
        ) {
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.labelMedium,
                color = if (completed) SuccessGreen else PrimaryAccent,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
            )
        }
    }
}
