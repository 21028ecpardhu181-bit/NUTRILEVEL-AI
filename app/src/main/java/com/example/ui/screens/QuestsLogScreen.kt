package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material.icons.filled.Analytics
import com.example.domain.AnalyticsAndPlanningEngine
import com.example.domain.ComputedDietPlan
import com.example.domain.DailyCheckin
import com.example.domain.FoodLogEntry
import com.example.domain.FullHealthProfile
import com.example.domain.HairJournalEntry
import com.example.domain.HairTreatmentRecord
import com.example.domain.NutrientEngine
import com.example.domain.NutrientKey
import com.example.domain.PlayerLevelInfo
import com.example.domain.QuestStatus
import com.example.domain.RpgGamificationEngine
import com.example.domain.WorkoutAndAchievementEngine
import com.example.domain.XpEvent
import com.example.ui.WorkoutAndAssistantUiState
import com.example.ui.WorkoutAndAssistantViewModel
import com.example.ui.components.HudSystemWindow
import com.example.ui.theme.AmberAlert
import com.example.ui.theme.CrimsonDanger
import com.example.ui.theme.EmeraldVitality
import com.example.ui.theme.SubtleViolet
import com.example.ui.theme.SystemCyan
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuestsLogScreen(
    fullProfile: FullHealthProfile,
    levelInfo: PlayerLevelInfo,
    todayCheckin: DailyCheckin,
    xpEvents: List<XpEvent>,
    todayEntries: List<FoodLogEntry>,
    todayAggregated: NutrientEngine.AggregatedNutrientDay,
    sevenDayLogsByDate: Map<String, List<FoodLogEntry>>,
    hairJournalEntries: List<HairJournalEntry>,
    hairTreatments: List<HairTreatmentRecord>,
    workoutUiState: WorkoutAndAssistantUiState,
    workoutViewModel: WorkoutAndAssistantViewModel,
    activeDietPlan: ComputedDietPlan? = null,
    reducedMotion: Boolean = false,
    modifier: Modifier = Modifier
) {
    val workoutProgram = remember(fullProfile.lifestyle) {
        WorkoutAndAchievementEngine.generatePersonalizedWorkoutProgram(fullProfile)
    }

    val playerAttributes = remember(
        fullProfile,
        levelInfo,
        todayEntries,
        todayAggregated,
        sevenDayLogsByDate,
        todayCheckin,
        workoutUiState.workoutLogs,
        hairJournalEntries,
        hairTreatments,
        workoutUiState.questHistory
    ) {
        RpgGamificationEngine.computePlayerAttributes(
            fullProfile = fullProfile,
            levelInfo = levelInfo,
            todayEntries = todayEntries,
            todayAggregated = todayAggregated,
            sevenDayLogsByDate = sevenDayLogsByDate,
            todayCheckin = todayCheckin,
            workoutLogs = workoutUiState.workoutLogs,
            hairJournalEntries = hairJournalEntries,
            hairTreatments = hairTreatments,
            questHistory = workoutUiState.questHistory
        )
    }

    val dailyMissions = remember(
        workoutUiState.todayDateKey,
        fullProfile,
        todayEntries,
        todayAggregated,
        todayCheckin,
        workoutUiState.workoutLogs,
        hairTreatments,
        workoutUiState.questHistory,
        workoutUiState.xpConfig
    ) {
        RpgGamificationEngine.evaluateDailyMissions(
            todayDateKey = workoutUiState.todayDateKey.ifBlank { todayCheckin.dateKey },
            fullProfile = fullProfile,
            todayEntries = todayEntries,
            todayAggregated = todayAggregated,
            todayCheckin = todayCheckin,
            workoutLogs = workoutUiState.workoutLogs,
            hairTreatments = hairTreatments,
            questHistory = workoutUiState.questHistory,
            xpConfig = workoutUiState.xpConfig
        )
    }

    val weeklyChallenges = remember(
        workoutUiState.currentWeekKey,
        sevenDayLogsByDate,
        workoutUiState.workoutLogs,
        hairJournalEntries,
        hairTreatments,
        xpEvents,
        workoutUiState.questHistory,
        workoutUiState.xpConfig
    ) {
        RpgGamificationEngine.evaluateWeeklyChallenges(
            currentWeekKey = workoutUiState.currentWeekKey.ifBlank { "2026-W50" },
            sevenDayLogsByDate = sevenDayLogsByDate,
            workoutLogs = workoutUiState.workoutLogs,
            hairJournalEntries = hairJournalEntries,
            hairTreatments = hairTreatments,
            xpEvents = xpEvents,
            questHistory = workoutUiState.questHistory,
            xpConfig = workoutUiState.xpConfig
        )
    }

    val completedQuestHistoryCount = remember(workoutUiState.questHistory) {
        workoutUiState.questHistory.count { it.statusEnum() == QuestStatus.COMPLETED }
    }

    val achievements = remember(
        fullProfile.core,
        levelInfo,
        xpEvents,
        workoutUiState.workoutLogs.size,
        hairJournalEntries.size,
        hairTreatments.size,
        completedQuestHistoryCount
    ) {
        WorkoutAndAchievementEngine.evaluateAchievements(
            profile = fullProfile.core,
            levelInfo = levelInfo,
            xpEvents = xpEvents,
            workoutLogsCount = workoutUiState.workoutLogs.size,
            hairJournalCount = hairJournalEntries.size,
            activeTreatmentsCount = hairTreatments.size,
            completedQuestsCount = completedQuestHistoryCount
        )
    }

    val unlockedCount = achievements.count { it.isUnlocked }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Top Sub-Navigation Bar (Workouts, Progress & Grocery, AI Assistant, Daily Goals & XP)
        item {
            Surface(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = workoutUiState.selectedTabIndex == 0,
                        onClick = { workoutViewModel.selectTab(0) },
                        label = { Text("Workouts") },
                        leadingIcon = {
                            Icon(Icons.Filled.FitnessCenter, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        modifier = Modifier.testTag("subtab_workouts")
                    )
                    FilterChip(
                        selected = workoutUiState.selectedTabIndex == 3,
                        onClick = { workoutViewModel.selectTab(3) },
                        label = { Text("Progress & Grocery") },
                        leadingIcon = {
                            Icon(Icons.Filled.Analytics, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        modifier = Modifier.testTag("subtab_analytics_planning")
                    )
                    FilterChip(
                        selected = workoutUiState.selectedTabIndex == 2,
                        onClick = { workoutViewModel.selectTab(2) },
                        label = { Text("AI Assistant") },
                        leadingIcon = {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        modifier = Modifier.testTag("subtab_ai_assistant")
                    )
                    FilterChip(
                        selected = workoutUiState.selectedTabIndex == 1,
                        onClick = { workoutViewModel.selectTab(1) },
                        label = { Text("Goals & XP") },
                        leadingIcon = {
                            Icon(Icons.Filled.EmojiEvents, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        modifier = Modifier.testTag("subtab_quests_achievements")
                    )
                }
            }
        }

        // Holographic RPG Celebration Overlay (Quest Completed / XP Reward / Level Up)
        item {
            HolographicRpgCelebrationOverlay(
                celebration = workoutUiState.latestCelebration,
                reducedMotion = reducedMotion,
                onDismiss = { workoutViewModel.dismissCelebration() }
            )
        }

        // Status / Error Feedback Banners
        if (workoutUiState.statusBanner != null) {
            item {
                Surface(
                    modifier = Modifier
                        .widthIn(max = 720.dp)
                        .fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, EmeraldVitality)
                ) {
                    Text(
                        text = workoutUiState.statusBanner,
                        style = MaterialTheme.typography.bodyMedium,
                        color = EmeraldVitality,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }

        if (workoutUiState.errorBanner != null) {
            item {
                Surface(
                    modifier = Modifier
                        .widthIn(max = 720.dp)
                        .fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, CrimsonDanger)
                ) {
                    Text(
                        text = workoutUiState.errorBanner,
                        style = MaterialTheme.typography.bodyMedium,
                        color = CrimsonDanger,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }

        when (workoutUiState.selectedTabIndex) {
            0 -> {
                item {
                    LeanBodyAndWorkoutsSection(
                        fullProfile = fullProfile,
                        workoutProgram = workoutProgram,
                        workoutLogs = workoutUiState.workoutLogs,
                        bodyMetrics = workoutUiState.bodyMetrics,
                        onLogPrescribedDay = { plan, duration, rpe, volume, notes ->
                            workoutViewModel.logPrescribedWorkoutDay(
                                plan = plan,
                                userWeightKg = fullProfile.core.weightKg,
                                durationMinutes = duration,
                                rpeScore = rpe,
                                totalVolumeKg = volume,
                                sessionNotes = notes
                            )
                        },
                        onLogCustomWorkout = { focus, title, duration, sets, volume, rpe, notes ->
                            workoutViewModel.logCustomWorkoutSession(
                                focus = focus,
                                title = title,
                                userWeightKg = fullProfile.core.weightKg,
                                durationMinutes = duration,
                                totalSets = sets,
                                totalVolumeKg = volume,
                                rpeScore = rpe,
                                exercisesList = listOf(title),
                                notes = notes
                            )
                        },
                        onDeleteWorkout = { workoutViewModel.deleteWorkout(it) },
                        onLogBodyMetric = { weight, waist, manualBf, notes ->
                            workoutViewModel.logBodyMetricCheckin(
                                weightKg = weight,
                                heightCm = fullProfile.core.heightCm,
                                waistCm = waist,
                                sex = fullProfile.core.sexEnum(),
                                manualBodyFatPercent = manualBf,
                                notes = notes
                            )
                        },
                        onDeleteBodyMetric = { workoutViewModel.deleteBodyMetric(it) }
                    )
                }
            }

            1 -> {
                // 1. Solo Leveling Player Status & 5 Core RPG Attributes
                item {
                    SoloLevelingPlayerStatusWindow(
                        playerName = fullProfile.core.displayName,
                        levelInfo = levelInfo,
                        attributes = playerAttributes,
                        reducedMotion = reducedMotion
                    )
                }

                // 2. 8 Daily Quests & 4 Weekly Challenges + Configurable XP Engine
                item {
                    DailyMissionsAndWeeklyChallengesSection(
                        todayDateKey = workoutUiState.todayDateKey.ifBlank { todayCheckin.dateKey },
                        currentWeekKey = workoutUiState.currentWeekKey.ifBlank { "2026-W50" },
                        dailyMissions = dailyMissions,
                        weeklyChallenges = weeklyChallenges,
                        xpConfig = workoutUiState.xpConfig,
                        onUpdateXpConfig = { newCfg -> workoutViewModel.updateXpConfig(newCfg) },
                        onClaimMissionXp = { mission ->
                            workoutViewModel.claimQuestMission(
                                mission = mission,
                                currentTotalXp = fullProfile.core.totalXp
                            )
                        },
                        onMarkMissionMissed = { mission ->
                            workoutViewModel.markQuestMissed(mission)
                        }
                    )
                }

                // 3. RPG Achievements Hall (First Healthy Week, First 10 Workouts, Nutrition Consistency, Hydration Streak, First Monthly Hair Journal, 30-Day Consistency)
                item {
                    HudSystemWindow(
                        title = "Hunter Achievements Hall ($unlockedCount / ${achievements.size} Unlocked)",
                        accentColor = AmberAlert,
                        modifier = Modifier.widthIn(max = 720.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "Every badge unlocks deterministically from real logged meals, workouts, hair journal entries, and verified daily quests.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            achievements.forEach { ach ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    border = BorderStroke(
                                        1.dp,
                                        if (ach.isUnlocked) EmeraldVitality else MaterialTheme.colorScheme.outline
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
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(
                                                    imageVector = if (ach.isUnlocked) Icons.Filled.EmojiEvents else Icons.Filled.Lock,
                                                    contentDescription = null,
                                                    tint = if (ach.isUnlocked) EmeraldVitality else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(
                                                    text = ach.title,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                            Text(
                                                text = "${ach.currentCount}/${ach.targetCount} • ${ach.xpRewardLabel}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (ach.isUnlocked) EmeraldVitality else SystemCyan
                                            )
                                        }
                                        Text(
                                            text = ach.description,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        LinearProgressIndicator(
                                            progress = { ach.progressFraction },
                                            modifier = Modifier.fillMaxWidth(),
                                            color = if (ach.isUnlocked) EmeraldVitality else SystemCyan
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 4. Persistent Quest History
                item {
                    QuestHistorySection(questHistory = workoutUiState.questHistory)
                }

                // 5. Verified XP Ledger
                item {
                    HudSystemWindow(
                        title = "Verified XP Ledger (${xpEvents.size})",
                        accentColor = SubtleViolet,
                        modifier = Modifier.widthIn(max = 720.dp)
                    ) {
                        if (xpEvents.isEmpty()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.History,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(36.dp)
                                )
                                Text(
                                    text = "No verified XP records yet",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Complete your System Calibration, log a workout, or clear any Daily Quest to record verified XP here.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            Text(
                                text = "Every entry below is persisted in Firestore from verified completed activities.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                items(xpEvents, key = { it.id.ifEmpty { "${it.source}_${it.dateKey}_${it.title}" } }) { event ->
                    val timeLabel = event.createdAt?.toDate()?.let { date ->
                        SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(date)
                    } ?: event.dateKey

                    Surface(
                        modifier = Modifier
                            .widthIn(max = 720.dp)
                            .fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = EmeraldVitality,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = event.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "${event.sourceEnum().label} • $timeLabel",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.Bolt,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "+${event.xpDelta} XP",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }

            2 -> {
                item {
                    val calToday = (todayAggregated.valueOrNull(NutrientKey.CALORIES) ?: 0.0).roundToInt()
                    val protToday = (todayAggregated.valueOrNull(NutrientKey.PROTEIN) ?: 0.0).roundToInt()

                    AiHealthAssistantSection(
                        fullProfile = fullProfile,
                        todayMealsCount = todayEntries.size,
                        todayCaloriesConsumed = calToday,
                        todayProteinG = protToday,
                        workoutsCount = workoutUiState.workoutLogs.size,
                        hairJournalCount = hairJournalEntries.size,
                        activeTreatmentsCount = hairTreatments.size,
                        hasActiveMealPlan = activeDietPlan != null,
                        messages = workoutUiState.assistantMessages,
                        isStreaming = workoutUiState.isAssistantStreaming,
                        streamingPartialText = workoutUiState.streamingPartialText,
                        lastFailedQuestion = workoutUiState.lastFailedQuestion,
                        onSendQuestion = { query ->
                            workoutViewModel.askAiHealthAssistant(
                                question = query,
                                fullProfile = fullProfile,
                                todayAggregated = todayAggregated,
                                latestHairJournal = hairJournalEntries.firstOrNull(),
                                activeTreatments = hairTreatments,
                                todayEntries = todayEntries,
                                sevenDayLogsByDate = sevenDayLogsByDate,
                                allHairJournalEntries = hairJournalEntries,
                                activeDietPlan = activeDietPlan,
                                todayCheckin = todayCheckin,
                                isRetry = false
                            )
                        },
                        onRetryQuestion = { retryQuery ->
                            workoutViewModel.askAiHealthAssistant(
                                question = retryQuery,
                                fullProfile = fullProfile,
                                todayAggregated = todayAggregated,
                                latestHairJournal = hairJournalEntries.firstOrNull(),
                                activeTreatments = hairTreatments,
                                todayEntries = todayEntries,
                                sevenDayLogsByDate = sevenDayLogsByDate,
                                allHairJournalEntries = hairJournalEntries,
                                activeDietPlan = activeDietPlan,
                                todayCheckin = todayCheckin,
                                isRetry = true
                            )
                        },
                        onClearHistory = { workoutViewModel.clearChatHistory() }
                    )
                }
            }

            3 -> {
                val effectiveDateKey = workoutUiState.todayDateKey.ifBlank { todayCheckin.dateKey }
                val currencySymbol = if (fullProfile.core.country.contains("India", ignoreCase = true)) "₹" else "$"

                item {
                    val dailyReport = remember(
                        effectiveDateKey,
                        fullProfile,
                        todayEntries,
                        todayAggregated,
                        todayCheckin,
                        workoutUiState.workoutLogs
                    ) {
                        AnalyticsAndPlanningEngine.buildDailyReport(
                            todayDateKey = effectiveDateKey,
                            fullProfile = fullProfile,
                            todayEntries = todayEntries,
                            todayAggregated = todayAggregated,
                            todayCheckin = todayCheckin,
                            workoutLogs = workoutUiState.workoutLogs
                        )
                    }

                    val weeklyReport = remember(
                        fullProfile,
                        todayEntries,
                        sevenDayLogsByDate,
                        workoutUiState.workoutLogs,
                        workoutUiState.bodyMetrics,
                        workoutUiState.questHistory
                    ) {
                        AnalyticsAndPlanningEngine.buildWeeklyReport(
                            fullProfile = fullProfile,
                            todayEntries = todayEntries,
                            sevenDayLogsByDate = sevenDayLogsByDate,
                            workoutLogs = workoutUiState.workoutLogs,
                            bodyMetrics = workoutUiState.bodyMetrics,
                            questHistory = workoutUiState.questHistory
                        )
                    }

                    val monthlyReport = remember(
                        fullProfile,
                        todayEntries,
                        sevenDayLogsByDate,
                        workoutUiState.workoutLogs,
                        workoutUiState.bodyMetrics,
                        hairJournalEntries,
                        hairTreatments,
                        xpEvents,
                        workoutUiState.questHistory
                    ) {
                        AnalyticsAndPlanningEngine.buildMonthlyReport(
                            fullProfile = fullProfile,
                            todayEntries = todayEntries,
                            sevenDayLogsByDate = sevenDayLogsByDate,
                            workoutLogs = workoutUiState.workoutLogs,
                            bodyMetrics = workoutUiState.bodyMetrics,
                            hairJournalEntries = hairJournalEntries,
                            hairTreatments = hairTreatments,
                            xpEvents = xpEvents,
                            questHistory = workoutUiState.questHistory
                        )
                    }

                    AnalyticsDashboardWindow(
                        selectedTimeframe = workoutUiState.selectedAnalyticsTimeframe,
                        onSelectTimeframe = { tf -> workoutViewModel.selectAnalyticsTimeframe(tf) },
                        dailyReport = dailyReport,
                        weeklyReport = weeklyReport,
                        monthlyReport = monthlyReport
                    )
                }

                item {
                    SmartGroceryPlannerWindow(
                        groceryItems = workoutUiState.groceryItems,
                        hasActiveMealPlan = activeDietPlan != null,
                        currencySymbol = currencySymbol,
                        onGenerateNewList = {
                            workoutViewModel.generateSmartGroceryListFromPlan(
                                fullProfile = fullProfile,
                                activeDietPlan = activeDietPlan
                            )
                        },
                        onAddCustomItem = { name, cat, dailyG, weeklyCost ->
                            workoutViewModel.addCustomGroceryItem(
                                foodName = name,
                                category = cat,
                                dailyQuantityGrams = dailyG,
                                estimatedWeeklyCost = weeklyCost,
                                currencySymbol = currencySymbol
                            )
                        },
                        onUpdateQuantity = { item, newDailyG ->
                            workoutViewModel.updateGroceryItemQuantity(item, newDailyG)
                        },
                        onTogglePurchased = { item ->
                            workoutViewModel.toggleGroceryItemPurchased(item)
                        },
                        onRemoveItem = { itemId ->
                            workoutViewModel.removeGroceryItem(itemId)
                        }
                    )
                }

                item {
                    SmartNotificationsWindow(
                        prefs = workoutUiState.notificationPrefs,
                        activeTreatments = hairTreatments,
                        onUpdatePrefs = { newPrefs ->
                            workoutViewModel.updateNotificationPreferences(newPrefs)
                        },
                        onNotificationFeedback = { msg, isErr ->
                            workoutViewModel.postNotificationFeedback(msg, isErr)
                        }
                    )
                }
            }
        }
    }
}
