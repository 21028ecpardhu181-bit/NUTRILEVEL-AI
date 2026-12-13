package com.example.ui

import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.AiHealthAssistantService
import com.example.data.WorkoutAndAssistantRepository
import com.example.domain.AssistantChatMessage
import com.example.domain.AssistantMessageRole
import com.example.domain.BiologicalSex
import com.example.domain.BodyMetricLog
import com.example.domain.EvaluatedQuestMission
import com.example.domain.FullHealthProfile
import com.example.domain.HairJournalEntry
import com.example.domain.HairTreatmentRecord
import com.example.domain.LevelSystem
import com.example.domain.NutrientEngine
import com.example.domain.PersonalizedWorkoutDayPlan
import com.example.domain.QuestHistoryRecord
import com.example.domain.RpgAttributeType
import com.example.domain.RpgQuestCode
import com.example.domain.RpgXpConfig
import com.example.domain.WorkoutAndAchievementEngine
import com.example.domain.WorkoutFocus
import com.example.domain.WorkoutSessionLog
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

import com.example.domain.AnalyticsAndPlanningEngine
import com.example.domain.AnalyticsTimeframe
import com.example.domain.ComputedDietPlan
import com.example.domain.DailyCheckin
import com.example.domain.FoodLogEntry
import com.example.domain.GroceryCategory
import com.example.domain.NotificationPreferencesDoc
import com.example.domain.SmartGroceryItem
import kotlin.math.roundToInt

data class RpgCelebrationEvent(
    val title: String,
    val subtitle: String,
    val xpDelta: Int,
    val attributeBoosted: RpgAttributeType,
    val leveledUp: Boolean,
    val newLevel: Int,
    val newTierTitle: String,
    val timestampMs: Long = System.currentTimeMillis()
)

data class WorkoutAndAssistantUiState(
    val userId: String = "",
    val todayDateKey: String = "",
    val currentWeekKey: String = "",
    val selectedTabIndex: Int = 0, // Phase 1 clean Activity default tab
    val selectedAnalyticsTimeframe: AnalyticsTimeframe = AnalyticsTimeframe.DAILY,
    val workoutLogs: List<WorkoutSessionLog> = emptyList(),
    val bodyMetrics: List<BodyMetricLog> = emptyList(),
    val assistantMessages: List<AssistantChatMessage> = emptyList(),
    val questHistory: List<QuestHistoryRecord> = emptyList(),
    val groceryItems: List<SmartGroceryItem> = emptyList(),
    val notificationPrefs: NotificationPreferencesDoc = NotificationPreferencesDoc(),
    val xpConfig: RpgXpConfig = RpgXpConfig(),
    val latestCelebration: RpgCelebrationEvent? = null,
    val isAssistantStreaming: Boolean = false,
    val streamingPartialText: String = "",
    val lastFailedQuestion: String? = null,
    val statusBanner: String? = null,
    val errorBanner: String? = null
)

class WorkoutAndAssistantViewModel(
    private val repository: WorkoutAndAssistantRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        WorkoutAndAssistantUiState(
            todayDateKey = repository.currentDateKey(),
            currentWeekKey = repository.currentWeekKey()
        )
    )
    val uiState: StateFlow<WorkoutAndAssistantUiState> = _uiState.asStateFlow()

    private var listenerJob: Job? = null
    private var planningListenerJob: Job? = null

    fun bindUser(userId: String) {
        if (userId.isBlank() || _uiState.value.userId == userId) return
        _uiState.update {
            it.copy(
                userId = userId,
                todayDateKey = repository.currentDateKey(),
                currentWeekKey = repository.currentWeekKey()
            )
        }
        listenerJob?.cancel()
        listenerJob = viewModelScope.launch {
            combine(
                repository.observeWorkoutLogs(userId),
                repository.observeBodyMetrics(userId),
                repository.observeAssistantMessages(userId),
                repository.observeQuestHistory(userId)
            ) { workouts, metrics, messages, quests ->
                QuadState(workouts, metrics, messages, quests)
            }.catch { e ->
                _uiState.update { it.copy(errorBanner = "Sync issue: ${e.localizedMessage ?: "Unable to read logs"}") }
            }.collect { quad ->
                _uiState.update {
                    it.copy(
                        workoutLogs = quad.workouts,
                        bodyMetrics = quad.metrics,
                        assistantMessages = quad.messages,
                        questHistory = quad.quests
                    )
                }
            }
        }

        planningListenerJob?.cancel()
        planningListenerJob = viewModelScope.launch {
            combine(
                repository.observeGroceryItems(userId),
                repository.observeNotificationPreferences(userId)
            ) { groceries, notifPrefs ->
                groceries to notifPrefs
            }.catch { e ->
                _uiState.update { it.copy(errorBanner = "Planning sync issue: ${e.localizedMessage ?: "Unable to read grocery list"}") }
            }.collect { (groceries, notifPrefs) ->
                _uiState.update {
                    it.copy(
                        groceryItems = groceries,
                        notificationPrefs = notifPrefs
                    )
                }
            }
        }
    }

    private data class QuadState(
        val workouts: List<WorkoutSessionLog>,
        val metrics: List<BodyMetricLog>,
        val messages: List<AssistantChatMessage>,
        val quests: List<QuestHistoryRecord>
    )

    fun selectTab(index: Int) {
        _uiState.update { it.copy(selectedTabIndex = index.coerceIn(0, 5), statusBanner = null, errorBanner = null) }
    }

    fun selectAnalyticsTimeframe(timeframe: AnalyticsTimeframe) {
        _uiState.update { it.copy(selectedAnalyticsTimeframe = timeframe) }
    }

    fun postNotificationFeedback(message: String, isError: Boolean) {
        _uiState.update {
            if (isError) it.copy(errorBanner = message, statusBanner = null)
            else it.copy(statusBanner = message, errorBanner = null)
        }
    }

    fun dismissBanners() {
        _uiState.update { it.copy(statusBanner = null, errorBanner = null) }
    }

    fun dismissCelebration() {
        _uiState.update { it.copy(latestCelebration = null) }
    }

    fun updateXpConfig(newConfig: RpgXpConfig) {
        _uiState.update {
            it.copy(
                xpConfig = newConfig,
                statusBanner = "RPG XP reward configuration updated within backend safety bounds."
            )
        }
    }

    fun claimQuestMission(
        mission: EvaluatedQuestMission,
        currentTotalXp: Int
    ) {
        val uid = _uiState.value.userId
        if (uid.isBlank()) return
        val beforeLevel = LevelSystem.compute(currentTotalXp)
        viewModelScope.launch {
            val res = repository.claimVerifiedQuestMission(uid, mission)
            res.onSuccess { xpAwarded ->
                val afterLevel = LevelSystem.compute(currentTotalXp + xpAwarded)
                val didLevelUp = afterLevel.level > beforeLevel.level
                val celebration = RpgCelebrationEvent(
                    title = if (didLevelUp) "SYSTEM ALERT: LEVEL UP!" else "QUEST COMPLETED!",
                    subtitle = "${mission.code.title} • +$xpAwarded XP • ${mission.code.attribute.label} +4",
                    xpDelta = xpAwarded,
                    attributeBoosted = mission.code.attribute,
                    leveledUp = didLevelUp,
                    newLevel = afterLevel.level,
                    newTierTitle = afterLevel.levelTierTitle
                )
                _uiState.update {
                    it.copy(
                        latestCelebration = celebration,
                        statusBanner = "Quest Cleared: ${mission.code.title} (+$xpAwarded XP verified & saved)",
                        errorBanner = null
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        errorBanner = err.localizedMessage ?: "Unable to claim quest XP."
                    )
                }
            }
        }
    }

    fun markQuestMissed(
        mission: EvaluatedQuestMission,
        reason: String = "Scheduled rest day / legitimate missed task"
    ) {
        val uid = _uiState.value.userId
        if (uid.isBlank()) return
        viewModelScope.launch {
            val res = repository.markQuestMissionMissed(
                userId = uid,
                code = mission.code,
                periodKey = mission.periodKey,
                missedReason = reason
            )
            res.onSuccess {
                _uiState.update {
                    it.copy(
                        statusBanner = "${mission.code.title} marked as Missed / Rest Day (0 XP, no penalty).",
                        errorBanner = null
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        errorBanner = err.localizedMessage ?: "Unable to record missed task state."
                    )
                }
            }
        }
    }

    fun logPrescribedWorkoutDay(
        plan: PersonalizedWorkoutDayPlan,
        userWeightKg: Double,
        durationMinutes: Int,
        rpeScore: Int,
        totalVolumeKg: Double,
        sessionNotes: String
    ) {
        val uid = _uiState.value.userId
        if (uid.isBlank()) return
        val totalSets = plan.exercises.sumOf { it.sets }.coerceAtLeast(1)
        val kcalBurned = WorkoutAndAchievementEngine.calculateWorkoutCaloriesBurned(
            focus = plan.focus,
            weightKg = userWeightKg,
            durationMinutes = durationMinutes,
            rpeScore = rpeScore
        )
        val entry = WorkoutSessionLog(
            userId = uid,
            dateKey = repository.currentDateKey(),
            focusType = plan.focus.name,
            workoutTitle = plan.title,
            durationMinutes = durationMinutes,
            totalSetsCompleted = totalSets,
            totalVolumeKg = totalVolumeKg,
            rpeScore = rpeScore,
            estimatedCaloriesBurned = kcalBurned,
            exercisesCompleted = plan.exercises.map { "${it.name} (${it.sets}x ${it.repsOrDuration})" },
            sessionNotes = sessionNotes
        )
        viewModelScope.launch {
            val res = repository.logWorkoutSession(uid, entry)
            res.onSuccess { xp ->
                _uiState.update {
                    it.copy(
                        statusBanner = "Workout logged (${kcalBurned} kcal est. expenditure) • +$xp XP awarded!",
                        errorBanner = null
                    )
                }
            }.onFailure { err ->
                _uiState.update { it.copy(errorBanner = err.localizedMessage ?: "Failed to log workout.") }
            }
        }
    }

    fun logCustomWorkoutSession(
        focus: WorkoutFocus,
        title: String,
        userWeightKg: Double,
        durationMinutes: Int,
        totalSets: Int,
        totalVolumeKg: Double,
        rpeScore: Int,
        exercisesList: List<String>,
        notes: String
    ) {
        val uid = _uiState.value.userId
        if (uid.isBlank()) return
        val kcalBurned = WorkoutAndAchievementEngine.calculateWorkoutCaloriesBurned(
            focus = focus,
            weightKg = userWeightKg,
            durationMinutes = durationMinutes,
            rpeScore = rpeScore
        )
        val entry = WorkoutSessionLog(
            userId = uid,
            dateKey = repository.currentDateKey(),
            focusType = focus.name,
            workoutTitle = title.ifBlank { focus.label },
            durationMinutes = durationMinutes,
            totalSetsCompleted = totalSets,
            totalVolumeKg = totalVolumeKg,
            rpeScore = rpeScore,
            estimatedCaloriesBurned = kcalBurned,
            exercisesCompleted = exercisesList.ifEmpty { listOf(focus.label) },
            sessionNotes = notes
        )
        viewModelScope.launch {
            val res = repository.logWorkoutSession(uid, entry)
            res.onSuccess {
                _uiState.update {
                    it.copy(
                        statusBanner = "Workout logged (~$kcalBurned kcal est.)",
                        errorBanner = null
                    )
                }
            }.onFailure { err ->
                _uiState.update { it.copy(errorBanner = err.localizedMessage ?: "Failed to save workout session.") }
            }
        }
    }

    fun deleteWorkout(workoutId: String) {
        val uid = _uiState.value.userId
        if (uid.isBlank() || workoutId.isBlank()) return
        viewModelScope.launch {
            repository.deleteWorkoutSession(uid, workoutId)
        }
    }

    fun logBodyMetricCheckin(
        weightKg: Double,
        heightCm: Double,
        waistCm: Double,
        sex: BiologicalSex,
        manualBodyFatPercent: Double?,
        notes: String
    ) {
        val uid = _uiState.value.userId
        if (uid.isBlank()) return
        val (bfPercent, leanMassKg) = WorkoutAndAchievementEngine.estimateBodyComposition(
            weightKg = weightKg,
            heightCm = heightCm,
            waistCm = waistCm,
            sex = sex,
            manualBodyFatPercent = manualBodyFatPercent
        )
        val metric = BodyMetricLog(
            userId = uid,
            dateKey = repository.currentDateKey(),
            weightKg = weightKg,
            waistCm = waistCm,
            bodyFatPercent = bfPercent,
            leanMassKg = leanMassKg,
            notes = notes
        )
        viewModelScope.launch {
            val res = repository.logBodyMetricCheckin(uid, metric)
            res.onSuccess { xp ->
                _uiState.update {
                    it.copy(
                        statusBanner = "Lean Body Check-In saved (${bfPercent}% BF, ${leanMassKg} kg lean mass) • +$xp XP!",
                        errorBanner = null
                    )
                }
            }.onFailure { err ->
                _uiState.update { it.copy(errorBanner = err.localizedMessage ?: "Failed to save body metric.") }
            }
        }
    }

    fun deleteBodyMetric(metricId: String) {
        val uid = _uiState.value.userId
        if (uid.isBlank() || metricId.isBlank()) return
        viewModelScope.launch {
            repository.deleteBodyMetric(uid, metricId)
        }
    }

    fun askAiHealthAssistant(
        question: String,
        fullProfile: FullHealthProfile,
        todayAggregated: NutrientEngine.AggregatedNutrientDay?,
        latestHairJournal: HairJournalEntry?,
        activeTreatments: List<HairTreatmentRecord>,
        todayEntries: List<FoodLogEntry> = emptyList(),
        sevenDayLogsByDate: Map<String, List<FoodLogEntry>> = emptyMap(),
        allHairJournalEntries: List<HairJournalEntry> = emptyList(),
        activeDietPlan: ComputedDietPlan? = null,
        todayCheckin: DailyCheckin? = null,
        isRetry: Boolean = false,
        domainMode: String = "GENERAL",
        attachedImages: List<Bitmap> = emptyList()
    ) {
        val uid = _uiState.value.userId
        val trimmed = question.trim()
        if (uid.isBlank() || trimmed.isBlank() || _uiState.value.isAssistantStreaming) return

        val domainTag = when (domainMode.uppercase()) {
            "NUTRITION" -> "DOMAIN_NUTRITION"
            "HAIR" -> "DOMAIN_HAIR"
            else -> "DOMAIN_GENERAL"
        }

        val stateSnapshot = _uiState.value
        val scopedHistory = stateSnapshot.assistantMessages.filter { msg ->
            domainMode.equals("GENERAL", ignoreCase = true) ||
                msg.safetyTags.contains(domainTag)
        }
        val groundedContext = AiHealthAssistantService.buildGroundedContextSummary(
            fullProfile = fullProfile,
            todayAggregated = todayAggregated,
            recentWorkouts = stateSnapshot.workoutLogs,
            recentBodyMetrics = stateSnapshot.bodyMetrics,
            latestHairJournal = latestHairJournal,
            activeTreatments = activeTreatments,
            todayEntries = todayEntries,
            sevenDayLogsByDate = sevenDayLogsByDate,
            allHairJournalEntries = allHairJournalEntries,
            activeDietPlan = activeDietPlan,
            todayCheckin = todayCheckin
        )

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isAssistantStreaming = true,
                    streamingPartialText = "",
                    lastFailedQuestion = null,
                    errorBanner = null
                )
            }

            // Avoid duplicating the user message in Firestore if retrying the exact last user message
            val lastMsg = scopedHistory.lastOrNull()
            val shouldSaveUserMessage = !isRetry ||
                lastMsg == null ||
                lastMsg.roleEnum() != AssistantMessageRole.USER ||
                lastMsg.content != trimmed

            if (shouldSaveUserMessage) {
                val userMsg = AssistantChatMessage(
                    userId = uid,
                    role = AssistantMessageRole.USER.name,
                    content = trimmed,
                    safetyTags = listOf("USER_QUERY", domainTag)
                )
                repository.saveAssistantMessage(uid, userMsg)
            }

            val responseResult = AiHealthAssistantService.streamAssistantResponse(
                userQuestion = trimmed,
                groundedContext = groundedContext,
                recentHistory = scopedHistory,
                onPartialUpdate = { partial ->
                    _uiState.update { it.copy(streamingPartialText = partial) }
                },
                domainMode = domainMode,
                attachedImages = attachedImages
            )

            responseResult.onSuccess { (finalText, safetyTags) ->
                val assistantMsg = AssistantChatMessage(
                    userId = uid,
                    role = AssistantMessageRole.ASSISTANT.name,
                    content = finalText,
                    safetyTags = (safetyTags + domainTag).distinct()
                )
                repository.saveAssistantMessage(uid, assistantMsg)
                _uiState.update {
                    it.copy(
                        isAssistantStreaming = false,
                        streamingPartialText = "",
                        lastFailedQuestion = null
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isAssistantStreaming = false,
                        streamingPartialText = "",
                        lastFailedQuestion = trimmed,
                        errorBanner = "AI Assistant error: ${err.localizedMessage ?: "Network or model timeout"}. Tap Retry to resend."
                    )
                }
            }
        }
    }

    fun clearChatHistory(domainTag: String? = null) {
        val uid = _uiState.value.userId
        val msgs = if (domainTag.isNullOrBlank()) {
            _uiState.value.assistantMessages
        } else {
            _uiState.value.assistantMessages.filter { it.safetyTags.contains(domainTag) }
        }
        if (uid.isBlank() || msgs.isEmpty()) return
        viewModelScope.launch {
            repository.clearAssistantHistory(uid, msgs)
            _uiState.update {
                it.copy(
                    lastFailedQuestion = null,
                    statusBanner = "Conversation history cleared."
                )
            }
        }
    }

    // ========================================================================
    // PHASE 9: SMART GROCERY PLANNER & NOTIFICATION PREFERENCES ACTIONS
    // ========================================================================

    fun generateSmartGroceryListFromPlan(
        fullProfile: FullHealthProfile,
        activeDietPlan: ComputedDietPlan?
    ) {
        val uid = _uiState.value.userId
        if (uid.isBlank()) return
        val existing = _uiState.value.groceryItems
        val generated = AnalyticsAndPlanningEngine.generateSmartGroceryList(
            userId = uid,
            fullProfile = fullProfile,
            activeDietPlan = activeDietPlan
        )
        viewModelScope.launch {
            val res = repository.replaceGroceryList(uid, existing, generated)
            res.onSuccess { count ->
                val srcLabel = if (activeDietPlan != null) {
                    "from ${activeDietPlan.planMode.label} (${activeDietPlan.focusPreset.label})"
                } else {
                    "from your ${fullProfile.lifestyle.dietType} profile & verified ICMR-NIN / USDA catalog"
                }
                _uiState.update {
                    it.copy(
                        statusBanner = "Generated $count Smart Grocery items $srcLabel.",
                        errorBanner = null
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(errorBanner = err.localizedMessage ?: "Failed to generate grocery list.")
                }
            }
        }
    }

    fun addCustomGroceryItem(
        foodName: String,
        category: GroceryCategory,
        dailyQuantityGrams: Double,
        estimatedWeeklyCost: Double?,
        currencySymbol: String
    ) {
        val uid = _uiState.value.userId
        val cleanName = foodName.trim()
        if (uid.isBlank() || cleanName.isBlank()) return
        val safeDaily = dailyQuantityGrams.coerceIn(5.0, 10000.0)
        val safeWeekly = NutrientEngine.round2(safeDaily * 7.0)
        val hasCost = estimatedWeeklyCost != null && estimatedWeeklyCost > 0.0
        val item = SmartGroceryItem(
            userId = uid,
            foodId = "custom_${cleanName.lowercase().replace(Regex("[^a-z0-9]"), "_").take(40)}",
            foodName = cleanName,
            category = category.name,
            dailyQuantityGrams = safeDaily,
            weeklyQuantityGrams = safeWeekly,
            quantityDisplayLabel = "${safeDaily.roundToInt()} g/day • ${safeWeekly.roundToInt()} g/week",
            estimatedWeeklyCost = if (estimatedWeeklyCost != null && estimatedWeeklyCost > 0.0) estimatedWeeklyCost else 0.0,
            costSupported = hasCost,
            currencySymbol = currencySymbol,
            purchased = false,
            sourcePlanLabel = "Custom User Item"
        )
        viewModelScope.launch {
            val res = repository.upsertGroceryItem(uid, item)
            res.onSuccess {
                _uiState.update {
                    it.copy(
                        statusBanner = "Added '$cleanName' to Smart Grocery Planner.",
                        errorBanner = null
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(errorBanner = err.localizedMessage ?: "Unable to add custom grocery item.")
                }
            }
        }
    }

    fun updateGroceryItemQuantity(
        item: SmartGroceryItem,
        newDailyQuantityGrams: Double
    ) {
        val uid = _uiState.value.userId
        if (uid.isBlank() || item.id.isBlank()) return
        val oldDaily = item.dailyQuantityGrams.coerceAtLeast(1.0)
        val safeDaily = newDailyQuantityGrams.coerceIn(5.0, 10000.0)
        val safeWeekly = NutrientEngine.round2(safeDaily * 7.0)
        val scaleRatio = safeDaily / oldDaily
        val scaledCost = if (item.costSupported) {
            NutrientEngine.round2(item.estimatedWeeklyCost * scaleRatio)
        } else {
            0.0
        }
        val updated = item.copy(
            dailyQuantityGrams = safeDaily,
            weeklyQuantityGrams = safeWeekly,
            quantityDisplayLabel = "${safeDaily.roundToInt()} g/day • ${safeWeekly.roundToInt()} g/week",
            estimatedWeeklyCost = scaledCost
        )
        viewModelScope.launch {
            repository.upsertGroceryItem(uid, updated)
        }
    }

    fun toggleGroceryItemPurchased(item: SmartGroceryItem) {
        val uid = _uiState.value.userId
        if (uid.isBlank() || item.id.isBlank()) return
        val updated = item.copy(purchased = !item.purchased)
        viewModelScope.launch {
            repository.upsertGroceryItem(uid, updated)
        }
    }

    fun removeGroceryItem(itemId: String) {
        val uid = _uiState.value.userId
        if (uid.isBlank() || itemId.isBlank()) return
        viewModelScope.launch {
            repository.deleteGroceryItem(uid, itemId)
        }
    }

    fun updateNotificationPreferences(newPrefs: NotificationPreferencesDoc) {
        val uid = _uiState.value.userId
        if (uid.isBlank()) return
        viewModelScope.launch {
            val res = repository.saveNotificationPreferences(uid, newPrefs.copy(userId = uid))
            res.onSuccess {
                val statusMsg = if (!newPrefs.masterRemindersEnabled) {
                    "All reminders disabled per your preference."
                } else {
                    "Notification & reminder preferences saved."
                }
                _uiState.update {
                    it.copy(
                        notificationPrefs = newPrefs.copy(userId = uid),
                        statusBanner = statusMsg,
                        errorBanner = null
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(errorBanner = err.localizedMessage ?: "Failed to save notification settings.")
                }
            }
        }
    }

    class Factory(
        private val repository: WorkoutAndAssistantRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return WorkoutAndAssistantViewModel(repository) as T
        }
    }
}
