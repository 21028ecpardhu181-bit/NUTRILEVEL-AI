package com.example.domain

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import kotlin.math.roundToInt

/**
 * The 5 core Solo Leveling RPG Attributes required by Phase 7:
 * - Nutrition
 * - Strength
 * - Endurance
 * - Recovery
 * - Hair-care consistency
 */
enum class RpgAttributeType(val code: String, val label: String) {
    NUTRITION("NUT", "Nutrition"),
    STRENGTH("STR", "Strength"),
    ENDURANCE("END", "Endurance"),
    RECOVERY("REC", "Recovery"),
    HAIR_CARE("HCR", "Hair-Care Consistency");

    companion object {
        fun fromRaw(raw: String): RpgAttributeType =
            entries.firstOrNull { it.name == raw } ?: NUTRITION
    }
}

data class PlayerAttributes(
    val nutrition: Int,
    val strength: Int,
    val endurance: Int,
    val recovery: Int,
    val hairCareConsistency: Int,
    val nutritionDetail: String,
    val strengthDetail: String,
    val enduranceDetail: String,
    val recoveryDetail: String,
    val hairCareDetail: String
) {
    val overallAttributeAverage: Int
        get() = ((nutrition + strength + endurance + recovery + hairCareConsistency) / 5.0).roundToInt()
}

enum class QuestPeriodType {
    DAILY,
    WEEKLY;

    companion object {
        fun fromRaw(raw: String): QuestPeriodType =
            entries.firstOrNull { it.name == raw } ?: DAILY
    }
}

enum class QuestStatus(val label: String) {
    ACTIVE("In Progress"),
    COMPLETED("Completed"),
    MISSED("Missed / Rest Day");

    companion object {
        fun fromRaw(raw: String): QuestStatus =
            entries.firstOrNull { it.name == raw } ?: ACTIVE
    }
}

/**
 * Configurable XP reward catalog for all Daily Quests and Weekly Challenges.
 */
data class RpgXpConfig(
    val completeBreakfastXp: Int = 25,
    val meetProteinTargetXp: Int = 35,
    val eatFruitXp: Int = 20,
    val eatVegetablesXp: Int = 25,
    val completeWorkoutXp: Int = 45,
    val completeHydrationGoalXp: Int = 30,
    val followPrescribedTreatmentXp: Int = 35,
    val consistentSleepScheduleXp: Int = 30,
    val weeklyBalancedNutritionXp: Int = 120,
    val weeklyStrengthSplitXp: Int = 140,
    val weeklyHydrationStreakXp: Int = 110,
    val weeklyHairConsistencyXp: Int = 130
) {
    fun xpForQuest(quest: RpgQuestCode): Int = when (quest) {
        RpgQuestCode.COMPLETE_BREAKFAST -> completeBreakfastXp.coerceIn(10, 100)
        RpgQuestCode.MEET_PROTEIN_TARGET -> meetProteinTargetXp.coerceIn(10, 100)
        RpgQuestCode.EAT_FRUIT -> eatFruitXp.coerceIn(10, 100)
        RpgQuestCode.EAT_VEGETABLES -> eatVegetablesXp.coerceIn(10, 100)
        RpgQuestCode.COMPLETE_WORKOUT -> completeWorkoutXp.coerceIn(10, 100)
        RpgQuestCode.COMPLETE_HYDRATION_GOAL -> completeHydrationGoalXp.coerceIn(10, 100)
        RpgQuestCode.FOLLOW_PRESCRIBED_TREATMENT -> followPrescribedTreatmentXp.coerceIn(10, 100)
        RpgQuestCode.CONSISTENT_SLEEP_SCHEDULE -> consistentSleepScheduleXp.coerceIn(10, 100)
        RpgQuestCode.WEEKLY_BALANCED_NUTRITION -> weeklyBalancedNutritionXp.coerceIn(50, 250)
        RpgQuestCode.WEEKLY_STRENGTH_SPLIT -> weeklyStrengthSplitXp.coerceIn(50, 250)
        RpgQuestCode.WEEKLY_HYDRATION_STREAK -> weeklyHydrationStreakXp.coerceIn(50, 250)
        RpgQuestCode.WEEKLY_HAIR_CONSISTENCY -> weeklyHairConsistencyXp.coerceIn(50, 250)
    }
}

enum class RpgQuestCode(
    val title: String,
    val description: String,
    val periodType: QuestPeriodType,
    val attribute: RpgAttributeType
) {
    // 8 Daily Quests from Phase 7 Spec
    COMPLETE_BREAKFAST(
        title = "Complete breakfast",
        description = "Log a balanced morning meal in the Breakfast slot.",
        periodType = QuestPeriodType.DAILY,
        attribute = RpgAttributeType.NUTRITION
    ),
    MEET_PROTEIN_TARGET(
        title = "Meet protein target",
        description = "Reach at least 85% of your daily protein target while maintaining a safe >= 1,200 kcal energy intake.",
        periodType = QuestPeriodType.DAILY,
        attribute = RpgAttributeType.NUTRITION
    ),
    EAT_FRUIT(
        title = "Eat fruit",
        description = "Log whole fruit (e.g., guava, banana, citrus, berries, apple, papaya) or vitamin-C rich produce.",
        periodType = QuestPeriodType.DAILY,
        attribute = RpgAttributeType.NUTRITION
    ),
    EAT_VEGETABLES(
        title = "Eat vegetables",
        description = "Log leafy greens or vegetables (e.g., palak/spinach, methi, broccoli, mixed vegetables, salad).",
        periodType = QuestPeriodType.DAILY,
        attribute = RpgAttributeType.NUTRITION
    ),
    COMPLETE_WORKOUT(
        title = "Complete workout",
        description = "Complete a safe resistance, conditioning, or mobility workout session (15–120 min; never rewards overtraining > 180 min/day).",
        periodType = QuestPeriodType.DAILY,
        attribute = RpgAttributeType.STRENGTH
    ),
    COMPLETE_HYDRATION_GOAL(
        title = "Complete hydration goal",
        description = "Reach your daily water intake target on the Hydration tracker.",
        periodType = QuestPeriodType.DAILY,
        attribute = RpgAttributeType.ENDURANCE
    ),
    FOLLOW_PRESCRIBED_TREATMENT(
        title = "Follow prescribed treatment schedule",
        description = "Complete your doctor-prescribed treatment dose or daily scalp-care protocol check-in (never rewards unprescribed medication).",
        periodType = QuestPeriodType.DAILY,
        attribute = RpgAttributeType.HAIR_CARE
    ),
    CONSISTENT_SLEEP_SCHEDULE(
        title = "Maintain a consistent sleep schedule",
        description = "Log a restorative 6.0–10.0 hour sleep duration in your Daily Readiness check-in.",
        periodType = QuestPeriodType.DAILY,
        attribute = RpgAttributeType.RECOVERY
    ),

    // 4 Weekly Challenges from Phase 7 Spec
    WEEKLY_BALANCED_NUTRITION(
        title = "Weekly Challenge: 5-Day Balanced Nutrition",
        description = "Log balanced meals on at least 5 days this week without severe calorie restriction.",
        periodType = QuestPeriodType.WEEKLY,
        attribute = RpgAttributeType.NUTRITION
    ),
    WEEKLY_STRENGTH_SPLIT(
        title = "Weekly Challenge: Safe Workout Consistency",
        description = "Complete 3 to 6 safe workout sessions this week with proper recovery days.",
        periodType = QuestPeriodType.WEEKLY,
        attribute = RpgAttributeType.STRENGTH
    ),
    WEEKLY_HYDRATION_STREAK(
        title = "Weekly Challenge: Cellular Hydration Mastery",
        description = "Complete at least 3 hydration quests or log 5+ daily check-ins this week.",
        periodType = QuestPeriodType.WEEKLY,
        attribute = RpgAttributeType.ENDURANCE
    ),
    WEEKLY_HAIR_CONSISTENCY(
        title = "Weekly Challenge: Hair & Regimen Discipline",
        description = "Log a Hair Progress Journal entry or maintain >= 70% prescribed treatment adherence this week.",
        periodType = QuestPeriodType.WEEKLY,
        attribute = RpgAttributeType.HAIR_CARE
    );

    companion object {
        fun fromRaw(raw: String): RpgQuestCode =
            entries.firstOrNull { it.name == raw } ?: COMPLETE_BREAKFAST

        val dailyMissions: List<RpgQuestCode>
            get() = entries.filter { it.periodType == QuestPeriodType.DAILY }

        val weeklyChallenges: List<RpgQuestCode>
            get() = entries.filter { it.periodType == QuestPeriodType.WEEKLY }
    }
}

/**
 * Firestore document at `/users/{userId}/quest_history/{questRecordId}`.
 *
 * ANTI-DUPLICATION DESIGN:
 * `questRecordId` is deterministically formatted as `${periodKey}_${questCode}`
 * (e.g., `2026-12-08_COMPLETE_BREAKFAST` or `2026-W50_WEEKLY_STRENGTH_SPLIT`).
 * And the corresponding XP ledger entry in `/users/{userId}/xp_events/qxp_${periodKey}_${questCode}`
 * uses the matching deterministic ID with `allow update, delete: if false`.
 * This guarantees at the database level that duplicate XP can never be awarded for the same mission.
 */
@Keep
@IgnoreExtraProperties
data class QuestHistoryRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val periodKey: String = "",
    val questCode: String = RpgQuestCode.COMPLETE_BREAKFAST.name,
    val questTitle: String = "",
    val periodType: String = QuestPeriodType.DAILY.name,
    val status: String = QuestStatus.COMPLETED.name,
    val xpAwarded: Int = 0,
    val attributeTarget: String = RpgAttributeType.NUTRITION.name,
    val verifiedActivitySummary: String = "",
    val healthyGuardrailPassed: Boolean = true,
    val completedAtEpochMs: Long = 0L,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun questEnum(): RpgQuestCode = RpgQuestCode.fromRaw(questCode)
    fun statusEnum(): QuestStatus = QuestStatus.fromRaw(status)
    fun attributeEnum(): RpgAttributeType = RpgAttributeType.fromRaw(attributeTarget)
    fun periodTypeEnum(): QuestPeriodType = QuestPeriodType.fromRaw(periodType)

    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "periodKey" to periodKey.trim().take(12),
        "questCode" to questEnum().name,
        "questTitle" to questTitle.trim().take(100).ifEmpty { questEnum().title },
        "periodType" to periodTypeEnum().name,
        "status" to statusEnum().name,
        "xpAwarded" to xpAwarded.coerceIn(0, 250),
        "attributeTarget" to attributeEnum().name,
        "verifiedActivitySummary" to verifiedActivitySummary.trim().take(300).ifEmpty { "Verified activity" },
        "healthyGuardrailPassed" to healthyGuardrailPassed,
        "completedAtEpochMs" to completedAtEpochMs.coerceAtLeast(0L),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

data class EvaluatedQuestMission(
    val code: RpgQuestCode,
    val periodKey: String,
    val xpReward: Int,
    val status: QuestStatus,
    val isActivityVerified: Boolean,
    val healthyGuardrailPassed: Boolean,
    val verifiedSummary: String,
    val guardrailWarning: String?,
    val persistedRecord: QuestHistoryRecord?
) {
    val canClaimXpNow: Boolean
        get() = status == QuestStatus.ACTIVE && isActivityVerified && healthyGuardrailPassed && persistedRecord == null

    val canMarkMissedNow: Boolean
        get() = status == QuestStatus.ACTIVE && persistedRecord == null
}

/**
 * Deterministic Solo Leveling RPG Gamification Engine:
 * - Computes the 5 Player Attributes (Nutrition, Strength, Endurance, Recovery, Hair-Care Consistency)
 * - Evaluates the 8 Daily Missions & 4 Weekly Challenges from real user logs
 * - Enforces strict health guardrails (never rewards severe calorie restriction, overtraining, or unprescribed medication)
 */
object RpgGamificationEngine {

    private val FRUIT_KEYWORDS = listOf(
        "fruit", "banana", "guava", "apple", "orange", "citrus", "berry", "berries",
        "papaya", "mango", "pomegranate", "amla", "watermelon", "pear", "kiwi", "grape"
    )

    private val VEGETABLE_KEYWORDS = listOf(
        "spinach", "palak", "methi", "broccoli", "vegetable", "sabzi", "saag", "salad",
        "carrot", "tomato", "gourd", "lauki", "bhindi", "okra", "cabbage", "cauliflower",
        "greens", "beans", "peas", "kale", "cucumber", "beetroot"
    )

    fun deterministicRecordId(periodKey: String, code: RpgQuestCode): String =
        "${periodKey.trim()}_${code.name}"

    fun deterministicXpEventId(periodKey: String, code: RpgQuestCode): String =
        "qxp_${periodKey.trim()}_${code.name}"

    /**
     * Deterministically computes the 5 Solo Leveling player attributes on a 10..100 scale
     * based on verified user nutrition, workouts, hydration, readiness/sleep, and hair-care records.
     */
    fun computePlayerAttributes(
        fullProfile: FullHealthProfile,
        levelInfo: PlayerLevelInfo,
        todayEntries: List<FoodLogEntry>,
        todayAggregated: NutrientEngine.AggregatedNutrientDay,
        sevenDayLogsByDate: Map<String, List<FoodLogEntry>>,
        todayCheckin: DailyCheckin,
        workoutLogs: List<WorkoutSessionLog>,
        hairJournalEntries: List<HairJournalEntry>,
        hairTreatments: List<HairTreatmentRecord>,
        questHistory: List<QuestHistoryRecord>
    ): PlayerAttributes {
        val core = fullProfile.core
        val baseFromLevel = (10 + (levelInfo.level - 1) * 2).coerceIn(10, 40)

        // 1. NUTRITION ATTRIBUTE
        val loggedDaysCount = sevenDayLogsByDate.values.count { it.isNotEmpty() }
        val proteinToday = todayAggregated.valueOrNull(NutrientKey.PROTEIN) ?: 0.0
        val proteinRatio = (proteinToday / core.targetProteinG.coerceAtLeast(30).toDouble()).coerceIn(0.0, 1.2)
        val completedNutritionQuests = questHistory.count {
            it.statusEnum() == QuestStatus.COMPLETED && it.attributeEnum() == RpgAttributeType.NUTRITION
        }
        val nutritionScore = (
            baseFromLevel +
                (loggedDaysCount * 5) +
                (proteinRatio * 20.0).roundToInt() +
                (completedNutritionQuests * 4) +
                (if (todayEntries.isNotEmpty()) 6 else 0)
            ).coerceIn(10, 100)

        // 2. STRENGTH ATTRIBUTE
        val safeWorkouts = workoutLogs.filter { it.durationMinutes in 15..180 }
        val completedStrengthQuests = questHistory.count {
            it.statusEnum() == QuestStatus.COMPLETED && it.attributeEnum() == RpgAttributeType.STRENGTH
        }
        val totalSetsRecent = safeWorkouts.take(7).sumOf { it.totalSetsCompleted }
        val strengthScore = (
            baseFromLevel +
                (safeWorkouts.size.coerceAtMost(12) * 5) +
                (totalSetsRecent.coerceAtMost(60) / 3) +
                (completedStrengthQuests * 4)
            ).coerceIn(10, 100)

        // 3. ENDURANCE ATTRIBUTE
        val waterRatio = (todayCheckin.waterMl.toDouble() / core.targetWaterMl.coerceAtLeast(1000).toDouble()).coerceIn(0.0, 1.2)
        val totalWorkoutMinutesRecent = safeWorkouts.take(7).sumOf { it.durationMinutes }
        val completedEnduranceQuests = questHistory.count {
            it.statusEnum() == QuestStatus.COMPLETED && it.attributeEnum() == RpgAttributeType.ENDURANCE
        }
        val enduranceScore = (
            baseFromLevel +
                (waterRatio * 22.0).roundToInt() +
                (totalWorkoutMinutesRecent.coerceAtMost(300) / 10) +
                (completedEnduranceQuests * 4) +
                (if (todayCheckin.hydrationQuestDone) 6 else 0)
            ).coerceIn(10, 100)

        // 4. RECOVERY ATTRIBUTE
        val healthySleepBonus = if (todayCheckin.sleepHours in 6.5..9.5) 18 else if (todayCheckin.sleepHours in 5.5..10.5) 10 else 2
        val readinessBonus = if (todayCheckin.readinessQuestDone) 12 else 0
        val completedRecoveryQuests = questHistory.count {
            it.statusEnum() == QuestStatus.COMPLETED && it.attributeEnum() == RpgAttributeType.RECOVERY
        }
        val recoveryScore = (
            baseFromLevel +
                healthySleepBonus +
                readinessBonus +
                (todayCheckin.energyScore.coerceIn(1, 10) * 2) +
                (completedRecoveryQuests * 4)
            ).coerceIn(10, 100)

        // 5. HAIR-CARE CONSISTENCY ATTRIBUTE
        val treatmentDosesCount = hairTreatments.sumOf { it.completedDates.size }
        val completedHairQuests = questHistory.count {
            it.statusEnum() == QuestStatus.COMPLETED && it.attributeEnum() == RpgAttributeType.HAIR_CARE
        }
        val hairCareScore = (
            baseFromLevel +
                (hairJournalEntries.size.coerceAtMost(10) * 6) +
                (treatmentDosesCount.coerceAtMost(14) * 3) +
                (if (todayCheckin.hairProtocolCheckDone) 10 else 0) +
                (completedHairQuests * 4)
            ).coerceIn(10, 100)

        return PlayerAttributes(
            nutrition = nutritionScore,
            strength = strengthScore,
            endurance = enduranceScore,
            recovery = recoveryScore,
            hairCareConsistency = hairCareScore,
            nutritionDetail = "$loggedDaysCount/7 active food log days • Protein ${(proteinRatio * 100).roundToInt()}% of target",
            strengthDetail = "${safeWorkouts.size} safe workouts logged • $totalSetsRecent sets in last 7 sessions",
            enduranceDetail = "Hydration ${todayCheckin.waterMl}/${core.targetWaterMl} ml • $totalWorkoutMinutesRecent min conditioning",
            recoveryDetail = "Sleep ${todayCheckin.sleepHours}h • Readiness Energy ${todayCheckin.energyScore}/10",
            hairCareDetail = "${hairJournalEntries.size} journal entries • $treatmentDosesCount prescribed treatment doses"
        )
    }

    /**
     * Evaluates all 8 Daily Quests for `todayDateKey` against the user's real logs and health guardrails.
     */
    fun evaluateDailyMissions(
        todayDateKey: String,
        fullProfile: FullHealthProfile,
        todayEntries: List<FoodLogEntry>,
        todayAggregated: NutrientEngine.AggregatedNutrientDay,
        todayCheckin: DailyCheckin,
        workoutLogs: List<WorkoutSessionLog>,
        hairTreatments: List<HairTreatmentRecord>,
        questHistory: List<QuestHistoryRecord>,
        xpConfig: RpgXpConfig = RpgXpConfig()
    ): List<EvaluatedQuestMission> {
        val core = fullProfile.core
        val todayWorkouts = workoutLogs.filter { it.dateKey == todayDateKey }
        val totalWorkoutMinutesToday = todayWorkouts.sumOf { it.durationMinutes }
        val caloriesToday = todayAggregated.valueOrNull(NutrientKey.CALORIES) ?: 0.0
        val proteinToday = todayAggregated.valueOrNull(NutrientKey.PROTEIN) ?: 0.0
        val fiberToday = todayAggregated.valueOrNull(NutrientKey.DIETARY_FIBER) ?: 0.0
        val vitCToday = todayAggregated.valueOrNull(NutrientKey.VITAMIN_C) ?: 0.0
        val folateToday = todayAggregated.valueOrNull(NutrientKey.VITAMIN_B9) ?: 0.0

        return RpgQuestCode.dailyMissions.map { code ->
            val recId = deterministicRecordId(todayDateKey, code)
            val existingRecord = questHistory.firstOrNull {
                it.id == recId || (it.periodKey == todayDateKey && it.questCode == code.name)
            }

            val (verified, guardrailOk, summary, warning) = when (code) {
                RpgQuestCode.COMPLETE_BREAKFAST -> {
                    val breakfastItems = todayEntries.filter { it.slotEnum() == MealSlot.BREAKFAST }
                    val breakfastKcal = breakfastItems.sumOf { it.calories }
                    if (breakfastItems.isNotEmpty() && breakfastKcal >= 150) {
                        Quad(
                            true,
                            true,
                            "Verified Breakfast: ${breakfastItems.joinToString { it.foodName }} ($breakfastKcal kcal)",
                            null
                        )
                    } else {
                        Quad(
                            false,
                            true,
                            "Log a breakfast meal (>= 150 kcal) in the Nutrition Hub or Scanner to unlock.",
                            null
                        )
                    }
                }

                RpgQuestCode.MEET_PROTEIN_TARGET -> {
                    val minProtein = (core.targetProteinG * 0.85).roundToInt().coerceAtLeast(35)
                    val proteinMet = proteinToday >= minProtein
                    val safeCalories = caloriesToday >= 1200.0
                    if (proteinMet && safeCalories) {
                        Quad(
                            true,
                            true,
                            "Verified Protein: ${proteinToday.roundToInt()}g / ${core.targetProteinG}g with safe energy (${caloriesToday.roundToInt()} kcal)",
                            null
                        )
                    } else if (proteinMet && !safeCalories) {
                        Quad(
                            false,
                            false,
                            "Protein met (${proteinToday.roundToInt()}g), but total calories (${caloriesToday.roundToInt()} kcal) are below the 1,200 kcal safe floor.",
                            "Health Safety Guardrail: NutriLevel AI never rewards severe calorie restriction (< 1,200 kcal/day)."
                        )
                    } else {
                        Quad(
                            false,
                            true,
                            "Current protein: ${proteinToday.roundToInt()}g / ${minProtein}g required (with >= 1,200 kcal safe intake).",
                            null
                        )
                    }
                }

                RpgQuestCode.EAT_FRUIT -> {
                    val fruitEntry = todayEntries.firstOrNull { entry ->
                        val lower = entry.foodName.lowercase()
                        FRUIT_KEYWORDS.any { kw -> lower.contains(kw) }
                    }
                    val vitCRich = todayEntries.isNotEmpty() && vitCToday >= 30.0
                    if (fruitEntry != null || vitCRich) {
                        val label = fruitEntry?.foodName ?: "Vitamin-C rich produce (${vitCToday.roundToInt()} mg Vit C)"
                        Quad(true, true, "Verified Fruit Intake: $label", null)
                    } else {
                        Quad(false, true, "Log a fruit serving (e.g., guava, banana, citrus, apple, papaya) in your food log.", null)
                    }
                }

                RpgQuestCode.EAT_VEGETABLES -> {
                    val vegEntry = todayEntries.firstOrNull { entry ->
                        val lower = entry.foodName.lowercase()
                        VEGETABLE_KEYWORDS.any { kw -> lower.contains(kw) }
                    }
                    val greensNutrientRich = todayEntries.isNotEmpty() && (folateToday >= 120.0 || fiberToday >= 12.0)
                    if (vegEntry != null || greensNutrientRich) {
                        val label = vegEntry?.foodName ?: "Fibre & Folate rich vegetables (${fiberToday.roundToInt()}g fibre)"
                        Quad(true, true, "Verified Vegetable Intake: $label", null)
                    } else {
                        Quad(false, true, "Log leafy greens or vegetables (e.g., palak/spinach, broccoli, mixed veg, salad).", null)
                    }
                }

                RpgQuestCode.COMPLETE_WORKOUT -> {
                    when {
                        totalWorkoutMinutesToday > 180 || todayWorkouts.size > 2 -> {
                            Quad(
                                false,
                                false,
                                "Logged $totalWorkoutMinutesToday min across ${todayWorkouts.size} sessions today.",
                                "Health Safety Guardrail: Excessive daily training (> 180 min or > 2 sessions/day) is not rewarded to prevent overtraining."
                            )
                        }
                        todayWorkouts.isNotEmpty() && totalWorkoutMinutesToday in 15..180 -> {
                            val first = todayWorkouts.first()
                            Quad(
                                true,
                                true,
                                "Verified Safe Workout: ${first.workoutTitle} ($totalWorkoutMinutesToday min, ${todayWorkouts.sumOf { it.estimatedCaloriesBurned }} kcal)",
                                null
                            )
                        }
                        else -> {
                            Quad(
                                false,
                                true,
                                "Complete and log a safe workout session (15–180 min) in the Workouts tab.",
                                null
                            )
                        }
                    }
                }

                RpgQuestCode.COMPLETE_HYDRATION_GOAL -> {
                    val met = todayCheckin.hydrationQuestDone || todayCheckin.waterMl >= core.targetWaterMl
                    if (met) {
                        Quad(
                            true,
                            true,
                            "Verified Hydration: ${todayCheckin.waterMl} / ${core.targetWaterMl} ml",
                            null
                        )
                    } else {
                        Quad(
                            false,
                            true,
                            "Current Hydration: ${todayCheckin.waterMl} / ${core.targetWaterMl} ml on Player HUD.",
                            null
                        )
                    }
                }

                RpgQuestCode.FOLLOW_PRESCRIBED_TREATMENT -> {
                    val completedTreatment = hairTreatments.firstOrNull { it.isCompletedOn(todayDateKey) }
                    if (completedTreatment != null) {
                        Quad(
                            true,
                            true,
                            "Verified Clinician Regimen: ${completedTreatment.productName} completed on $todayDateKey",
                            null
                        )
                    } else if (todayCheckin.hairProtocolCheckDone) {
                        Quad(
                            true,
                            true,
                            "Verified Scalp & Hair Care Protocol check-in completed on $todayDateKey",
                            null
                        )
                    } else {
                        Quad(
                            false,
                            true,
                            "Mark your clinician-prescribed treatment dose in Hair Health or complete the Scalp Care check-in.",
                            null
                        )
                    }
                }

                RpgQuestCode.CONSISTENT_SLEEP_SCHEDULE -> {
                    val sleep = todayCheckin.sleepHours
                    if (todayCheckin.readinessQuestDone && sleep in 6.0..10.0) {
                        Quad(
                            true,
                            true,
                            "Verified Restorative Sleep: ${sleep}h logged in Daily Readiness",
                            null
                        )
                    } else if (todayCheckin.readinessQuestDone && (sleep < 6.0 || sleep > 10.0)) {
                        Quad(
                            false,
                            false,
                            "Logged sleep (${sleep}h) is outside the 6.0–10.0h restorative window.",
                            "Health Safety Guardrail: Sleep deprivation (< 6h) is not rewarded; prioritize recovery tonight."
                        )
                    } else {
                        Quad(
                            false,
                            true,
                            "Log your Daily Readiness with 6.0–10.0h sleep on the Player HUD.",
                            null
                        )
                    }
                }

                else -> Quad(false, true, "", null)
            }

            val effectiveStatus = existingRecord?.statusEnum() ?: QuestStatus.ACTIVE
            EvaluatedQuestMission(
                code = code,
                periodKey = todayDateKey,
                xpReward = xpConfig.xpForQuest(code),
                status = effectiveStatus,
                isActivityVerified = verified,
                healthyGuardrailPassed = guardrailOk,
                verifiedSummary = existingRecord?.verifiedActivitySummary?.ifBlank { summary } ?: summary,
                guardrailWarning = warning,
                persistedRecord = existingRecord
            )
        }
    }

    /**
     * Evaluates the 4 Weekly Challenges for `currentWeekKey` (e.g. `2026-W50`).
     */
    fun evaluateWeeklyChallenges(
        currentWeekKey: String,
        sevenDayLogsByDate: Map<String, List<FoodLogEntry>>,
        workoutLogs: List<WorkoutSessionLog>,
        hairJournalEntries: List<HairJournalEntry>,
        hairTreatments: List<HairTreatmentRecord>,
        xpEvents: List<XpEvent>,
        questHistory: List<QuestHistoryRecord>,
        xpConfig: RpgXpConfig = RpgXpConfig()
    ): List<EvaluatedQuestMission> {
        val balancedNutritionDays = sevenDayLogsByDate.values.count { entries ->
            entries.sumOf { it.calories } >= 1200
        }
        val safeWeeklyWorkouts = workoutLogs.take(7).count { it.durationMinutes in 15..180 }
        val hydrationCompletions = xpEvents.count {
            it.sourceEnum() == XpSource.HYDRATION_QUEST ||
                (it.sourceEnum() == XpSource.DAILY_QUEST_CLEAR && it.title.contains("hydration", ignoreCase = true))
        }
        val hairLoggedThisWeek = hairJournalEntries.isNotEmpty() || hairTreatments.any { it.completedDates.isNotEmpty() }

        return RpgQuestCode.weeklyChallenges.map { code ->
            val recId = deterministicRecordId(currentWeekKey, code)
            val existingRecord = questHistory.firstOrNull {
                it.id == recId || (it.periodKey == currentWeekKey && it.questCode == code.name)
            }

            val (verified, guardrailOk, summary, warning) = when (code) {
                RpgQuestCode.WEEKLY_BALANCED_NUTRITION -> {
                    val ok = balancedNutritionDays >= 5
                    Quad(
                        ok,
                        true,
                        "Balanced >= 1,200 kcal days this week: $balancedNutritionDays / 5 days",
                        null
                    )
                }
                RpgQuestCode.WEEKLY_STRENGTH_SPLIT -> {
                    if (safeWeeklyWorkouts > 6) {
                        Quad(
                            false,
                            false,
                            "$safeWeeklyWorkouts workouts logged without a rest day.",
                            "Health Safety Guardrail: At least 1 weekly recovery day is required."
                        )
                    } else {
                        val ok = safeWeeklyWorkouts >= 3
                        Quad(
                            ok,
                            true,
                            "Safe workout sessions completed this week: $safeWeeklyWorkouts / 3 sessions",
                            null
                        )
                    }
                }
                RpgQuestCode.WEEKLY_HYDRATION_STREAK -> {
                    val ok = hydrationCompletions >= 3
                    Quad(
                        ok,
                        true,
                        "Hydration goal completions: $hydrationCompletions / 3 days",
                        null
                    )
                }
                RpgQuestCode.WEEKLY_HAIR_CONSISTENCY -> {
                    Quad(
                        hairLoggedThisWeek,
                        true,
                        if (hairLoggedThisWeek) {
                            "Verified Hair Journal (${hairJournalEntries.size}) & Treatment Doses (${hairTreatments.sumOf { it.completedDates.size }})"
                        } else {
                            "Log 1 Hair Progress Journal entry or 1 clinician-prescribed treatment dose this week."
                        },
                        null
                    )
                }
                else -> Quad(false, true, "", null)
            }

            val effectiveStatus = existingRecord?.statusEnum() ?: QuestStatus.ACTIVE
            EvaluatedQuestMission(
                code = code,
                periodKey = currentWeekKey,
                xpReward = xpConfig.xpForQuest(code),
                status = effectiveStatus,
                isActivityVerified = verified,
                healthyGuardrailPassed = guardrailOk,
                verifiedSummary = existingRecord?.verifiedActivitySummary?.ifBlank { summary } ?: summary,
                guardrailWarning = warning,
                persistedRecord = existingRecord
            )
        }
    }

    private data class Quad(
        val verified: Boolean,
        val guardrailOk: Boolean,
        val summary: String,
        val warning: String?
    )
}
