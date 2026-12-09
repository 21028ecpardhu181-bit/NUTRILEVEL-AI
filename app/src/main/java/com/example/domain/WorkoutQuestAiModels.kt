package com.example.domain

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import kotlin.math.log10
import kotlin.math.roundToInt

enum class WorkoutFocus(val label: String, val metValue: Double) {
    UPPER_PUSH("Upper Body Push (Chest, Shoulders, Triceps)", 5.0),
    UPPER_PULL("Upper Body Pull (Back, Rear Delts, Biceps)", 5.0),
    LOWER_BODY("Lower Body Strength (Quads, Glutes, Hamstrings)", 5.8),
    FULL_BODY_METABOLIC("Full-Body Recomposition Circuit", 6.2),
    CORE_MOBILITY("Core Stability, Posture & Active Recovery", 3.8);

    companion object {
        fun fromRaw(raw: String): WorkoutFocus =
            entries.firstOrNull { it.name == raw } ?: FULL_BODY_METABOLIC
    }
}

data class PrescribedExerciseItem(
    val name: String,
    val sets: Int,
    val repsOrDuration: String,
    val equipmentNeeded: String,
    val formAndSafetyCue: String
)

data class PersonalizedWorkoutDayPlan(
    val dayNumber: Int,
    val focus: WorkoutFocus,
    val title: String,
    val targetDurationMinutes: Int,
    val exercises: List<PrescribedExerciseItem>,
    val limitationAdaptationNote: String
)

/**
 * Firestore document at `/users/{userId}/workout_logs/{workoutId}`.
 */
@Keep
@IgnoreExtraProperties
data class WorkoutSessionLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = "",
    val focusType: String = WorkoutFocus.FULL_BODY_METABOLIC.name,
    val workoutTitle: String = "",
    val durationMinutes: Int = 45,
    val totalSetsCompleted: Int = 12,
    val totalVolumeKg: Double = 1200.0,
    val rpeScore: Int = 7,
    val estimatedCaloriesBurned: Int = 250,
    val exercisesCompleted: List<String> = emptyList(),
    val sessionNotes: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun focusEnum(): WorkoutFocus = WorkoutFocus.fromRaw(focusType)

    fun toCreateMap(uid: String): Map<String, Any> = toUpdateMap().toMutableMap().apply {
        put("userId", uid)
        put("createdAt", FieldValue.serverTimestamp())
    }

    fun toUpdateMap(): Map<String, Any> = mapOf(
        "dateKey" to dateKey.trim().take(10).ifEmpty { "2026-12-08" },
        "focusType" to focusEnum().name,
        "workoutTitle" to workoutTitle.trim().take(100).ifEmpty { focusEnum().label },
        "durationMinutes" to durationMinutes.coerceIn(5, 300),
        "totalSetsCompleted" to totalSetsCompleted.coerceIn(1, 100),
        "totalVolumeKg" to NutrientEngine.round2(totalVolumeKg.coerceIn(0.0, 100000.0)),
        "rpeScore" to rpeScore.coerceIn(1, 10),
        "estimatedCaloriesBurned" to estimatedCaloriesBurned.coerceIn(10, 3000),
        "exercisesCompleted" to sanitizeStringList(exercisesCompleted, 20, 80),
        "sessionNotes" to sessionNotes.trim().take(400),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

/**
 * Firestore document at `/users/{userId}/body_metrics/{metricId}` for Lean Body Transformation tracking.
 */
@Keep
@IgnoreExtraProperties
data class BodyMetricLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = "",
    val weightKg: Double = 70.0,
    val waistCm: Double = 80.0,
    val bodyFatPercent: Double = 18.0,
    val leanMassKg: Double = 57.4,
    val notes: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = toUpdateMap().toMutableMap().apply {
        put("userId", uid)
        put("createdAt", FieldValue.serverTimestamp())
    }

    fun toUpdateMap(): Map<String, Any> = mapOf(
        "dateKey" to dateKey.trim().take(10).ifEmpty { "2026-12-08" },
        "weightKg" to NutrientEngine.round2(weightKg.coerceIn(30.0, 300.0)),
        "waistCm" to NutrientEngine.round2(waistCm.coerceIn(40.0, 200.0)),
        "bodyFatPercent" to NutrientEngine.round2(bodyFatPercent.coerceIn(3.0, 65.0)),
        "leanMassKg" to NutrientEngine.round2(leanMassKg.coerceIn(20.0, 220.0)),
        "notes" to notes.trim().take(300),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

enum class AssistantMessageRole {
    USER,
    ASSISTANT;

    companion object {
        fun fromRaw(raw: String): AssistantMessageRole =
            entries.firstOrNull { it.name == raw } ?: ASSISTANT
    }
}

/**
 * Firestore document at `/users/{userId}/assistant_messages/{messageId}` for AI Personal Health Assistant history.
 */
@Keep
@IgnoreExtraProperties
data class AssistantChatMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val role: String = AssistantMessageRole.USER.name,
    val content: String = "",
    val safetyTags: List<String> = emptyList(),
    val createdAt: Timestamp? = null
) {
    fun roleEnum(): AssistantMessageRole = AssistantMessageRole.fromRaw(role)

    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "role" to roleEnum().name,
        "content" to content.trim().take(6000).ifEmpty { "..." },
        "safetyTags" to sanitizeStringList(safetyTags, 10, 60),
        "createdAt" to FieldValue.serverTimestamp()
    )
}

data class GamifiedAchievement(
    val id: String,
    val title: String,
    val description: String,
    val categoryLabel: String,
    val currentCount: Int,
    val targetCount: Int,
    val xpRewardLabel: String
) {
    val isUnlocked: Boolean
        get() = currentCount >= targetCount

    val progressFraction: Float
        get() = if (targetCount <= 0) 1f else (currentCount.toFloat() / targetCount.toFloat()).coerceIn(0f, 1f)
}

/**
 * Deterministic Lean Body Transformation & Workout Engine + RPG Achievement Evaluator.
 */
object WorkoutAndAchievementEngine {

    /**
     * Deterministically calculates estimated workout energy expenditure using validated MET formula:
     * kcal = MET * weightKg * (durationMinutes / 60.0), adjusted slightly by RPE intensity.
     */
    fun calculateWorkoutCaloriesBurned(
        focus: WorkoutFocus,
        weightKg: Double,
        durationMinutes: Int,
        rpeScore: Int
    ): Int {
        val safeWeight = weightKg.coerceIn(35.0, 250.0)
        val safeDurationHours = durationMinutes.coerceIn(5, 300) / 60.0
        val rpeFactor = 0.85 + (rpeScore.coerceIn(1, 10) * 0.03) // 0.88x at RPE 1 .. 1.15x at RPE 10
        val rawKcal = focus.metValue * safeWeight * safeDurationHours * rpeFactor
        return rawKcal.roundToInt().coerceIn(15, 2500)
    }

    /**
     * Calculates lean body mass in kg from weightKg and bodyFatPercent, or estimates bodyFatPercent
     * from waistCm, heightCm, age, and biological sex if the user does not have a DEXA/caliper reading.
     */
    fun estimateBodyComposition(
        weightKg: Double,
        heightCm: Double,
        waistCm: Double,
        sex: BiologicalSex,
        manualBodyFatPercent: Double? = null
    ): Pair<Double, Double> {
        val safeWeight = weightKg.coerceIn(30.0, 300.0)
        val safeHeight = heightCm.coerceIn(120.0, 240.0)
        val safeWaist = waistCm.coerceIn(45.0, 180.0)

        val bfPercent = manualBodyFatPercent?.coerceIn(4.0, 60.0) ?: run {
            // Waist-to-height ratio based anthropometric estimate
            val whtr = safeWaist / safeHeight
            val baseBf = (whtr * 62.0) - 12.5
            val sexOffset = when (sex) {
                BiologicalSex.MALE -> 0.0
                BiologicalSex.FEMALE -> 7.5
                BiologicalSex.OTHER -> 3.5
            }
            NutrientEngine.round2((baseBf + sexOffset).coerceIn(6.0, 52.0))
        }
        val leanMass = NutrientEngine.round2(safeWeight * (1.0 - (bfPercent / 100.0))).coerceIn(20.0, 220.0)
        return bfPercent to leanMass
    }

    /**
     * Generates a personalized weekly workout split based on the user's onboarding profile:
     * - Fitness level (`BEGINNER`, `INTERMEDIATE`, `ADVANCED`)
     * - Workout setting (`GYM`, `HOME`, `HYBRID`)
     * - Available equipment
     * - Weekly workout availability (`weeklyWorkoutDays`)
     * - Physical limitations (automatically adapts knee, lower-back, or shoulder exercises)
     */
    fun generatePersonalizedWorkoutProgram(fullProfile: FullHealthProfile): List<PersonalizedWorkoutDayPlan> {
        val lifestyle = fullProfile.lifestyle
        val days = lifestyle.weeklyWorkoutDays.coerceIn(1, 6)
        val level = lifestyle.fitnessEnum()
        val setting = lifestyle.settingEnum()
        val equipmentList = lifestyle.availableEquipment.map { it.lowercase() }
        val hasBarbell = setting == WorkoutSetting.GYM || equipmentList.any { it.contains("barbell") }
        val hasDumbbells = setting != WorkoutSetting.HOME || equipmentList.any { it.contains("dumbbell") }
        val hasBands = equipmentList.any { it.contains("band") }
        val limitationsLower = lifestyle.physicalLimitations.lowercase()

        val hasKneeLimitation = limitationsLower.contains("knee") || limitationsLower.contains("meniscus")
        val hasBackLimitation = limitationsLower.contains("back") || limitationsLower.contains("spine") || limitationsLower.contains("lumbar")
        val hasShoulderLimitation = limitationsLower.contains("shoulder") || limitationsLower.contains("rotator")

        val baseSets = when (level) {
            FitnessLevel.BEGINNER -> 3
            FitnessLevel.INTERMEDIATE -> 4
            FitnessLevel.ADVANCED -> 5
        }
        val durationMin = when (level) {
            FitnessLevel.BEGINNER -> 35
            FitnessLevel.INTERMEDIATE -> 45
            FitnessLevel.ADVANCED -> 55
        }

        val adaptationNote = buildList {
            if (hasKneeLimitation) add("Knee-friendly adaptation active: deep high-shear knee flexion replaced with glute-dominant hip hinges and controlled ROM.")
            if (hasBackLimitation) add("Spine-sparing adaptation active: axial spinal loading replaced with chest-supported and core-braced movements.")
            if (hasShoulderLimitation) add("Shoulder-safe adaptation active: overhead pressing replaced with neutral-grip landmine/scapular-plane movements.")
            if (isEmpty()) add("Standard biomechanical progression for ${level.label} (${setting.label}).")
        }.joinToString(" ")

        val focusSequence = when (days) {
            1 -> listOf(WorkoutFocus.FULL_BODY_METABOLIC)
            2 -> listOf(WorkoutFocus.FULL_BODY_METABOLIC, WorkoutFocus.CORE_MOBILITY)
            3 -> listOf(WorkoutFocus.UPPER_PUSH, WorkoutFocus.UPPER_PULL, WorkoutFocus.LOWER_BODY)
            4 -> listOf(WorkoutFocus.UPPER_PUSH, WorkoutFocus.LOWER_BODY, WorkoutFocus.UPPER_PULL, WorkoutFocus.FULL_BODY_METABOLIC)
            5 -> listOf(WorkoutFocus.UPPER_PUSH, WorkoutFocus.UPPER_PULL, WorkoutFocus.LOWER_BODY, WorkoutFocus.FULL_BODY_METABOLIC, WorkoutFocus.CORE_MOBILITY)
            else -> listOf(
                WorkoutFocus.UPPER_PUSH,
                WorkoutFocus.UPPER_PULL,
                WorkoutFocus.LOWER_BODY,
                WorkoutFocus.UPPER_PUSH,
                WorkoutFocus.UPPER_PULL,
                WorkoutFocus.CORE_MOBILITY
            )
        }

        return focusSequence.mapIndexed { idx, focus ->
            val exercises = when (focus) {
                WorkoutFocus.UPPER_PUSH -> listOf(
                    PrescribedExerciseItem(
                        name = when {
                            hasBarbell -> "Incline Barbell or Dumbbell Bench Press"
                            hasDumbbells -> "Floor or Bench Dumbbell Chest Press"
                            else -> "Tempo Push-Ups (3s Eccentric)"
                        },
                        sets = baseSets,
                        repsOrDuration = "8-12 reps",
                        equipmentNeeded = if (hasBarbell) "Barbell / Bench" else if (hasDumbbells) "Dumbbells" else "Bodyweight",
                        formAndSafetyCue = "Retract shoulder blades and maintain 45-degree elbow tuck."
                    ),
                    PrescribedExerciseItem(
                        name = if (hasShoulderLimitation) {
                            "Neutral-Grip Scapular Plane Lateral Raise"
                        } else if (hasDumbbells) {
                            "Seated Dumbbell Overhead Shoulder Press"
                        } else {
                            "Pike Shoulder Push-Ups"
                        },
                        sets = baseSets,
                        repsOrDuration = "10-14 reps",
                        equipmentNeeded = if (hasDumbbells) "Dumbbells" else "Bodyweight",
                        formAndSafetyCue = if (hasShoulderLimitation) "Shoulder-safe neutral grip below 90° elevation." else "Brace core to avoid lumbar hyperextension."
                    ),
                    PrescribedExerciseItem(
                        name = if (hasDumbbells || hasBands) "Overhead Triceps Extension" else "Diamond Triceps Push-Ups",
                        sets = 3,
                        repsOrDuration = "12-15 reps",
                        equipmentNeeded = if (hasDumbbells) "Dumbbell" else if (hasBands) "Resistance Band" else "Bodyweight",
                        formAndSafetyCue = "Keep elbows stable and lock out smoothly at the top."
                    )
                )

                WorkoutFocus.UPPER_PULL -> listOf(
                    PrescribedExerciseItem(
                        name = when {
                            hasBackLimitation && hasDumbbells -> "Chest-Supported Incline Dumbbell Row"
                            hasBarbell -> "Pendlay or Bent-Over Barbell Row"
                            hasDumbbells -> "Single-Arm Supported Dumbbell Row"
                            else -> "Inverted Table / Doorway Row or Prone Y-W-T"
                        },
                        sets = baseSets,
                        repsOrDuration = "8-12 reps",
                        equipmentNeeded = if (hasDumbbells) "Dumbbells" else "Bodyweight",
                        formAndSafetyCue = "Drive elbows toward hips and pause 1 second at peak contraction."
                    ),
                    PrescribedExerciseItem(
                        name = if (setting == WorkoutSetting.GYM) "Lat Pulldown or Assisted Pull-Ups" else "Resistance Band / Towel Lat Pulldown",
                        sets = baseSets,
                        repsOrDuration = "10-12 reps",
                        equipmentNeeded = if (setting == WorkoutSetting.GYM) "Cable / Pull-Up Bar" else "Band / Bodyweight",
                        formAndSafetyCue = "Initiate pull by depressing scapulae before bending elbows."
                    ),
                    PrescribedExerciseItem(
                        name = if (hasDumbbells) "Incline Dumbbell Curl + Face Pulls" else "Isometric Bicep & Rear Delt Hold",
                        sets = 3,
                        repsOrDuration = "12-15 reps",
                        equipmentNeeded = if (hasDumbbells) "Dumbbells" else "Bodyweight / Band",
                        formAndSafetyCue = "Control the lowering phase for 2 full seconds."
                    )
                )

                WorkoutFocus.LOWER_BODY -> listOf(
                    PrescribedExerciseItem(
                        name = when {
                            hasKneeLimitation -> "Glute Bridge / Hip Thrust (Knee-Friendly)"
                            hasBarbell -> "Barbell Back or Front Squat"
                            hasDumbbells -> "Goblet Dumbbell Squat"
                            else -> "Tempo Bodyweight Squat (3s Pause)"
                        },
                        sets = baseSets,
                        repsOrDuration = "8-12 reps",
                        equipmentNeeded = if (hasBarbell) "Barbell" else if (hasDumbbells) "Dumbbell" else "Bodyweight",
                        formAndSafetyCue = if (hasKneeLimitation) "Vertical shin angle minimizes patellofemoral shear." else "Track knees over mid-foot with neutral spine."
                    ),
                    PrescribedExerciseItem(
                        name = when {
                            hasBackLimitation -> "Single-Leg Glute Bridge & Hamstring Slider"
                            hasDumbbells || hasBarbell -> "Romanian Deadlift (RDL)"
                            else -> "Single-Leg Bodyweight Romanian Hinge"
                        },
                        sets = baseSets,
                        repsOrDuration = "10-12 reps",
                        equipmentNeeded = if (hasDumbbells) "Dumbbells" else "Bodyweight",
                        formAndSafetyCue = "Hinge at the hips while maintaining a flat neutral back."
                    ),
                    PrescribedExerciseItem(
                        name = "Standing Calf Raises + Tibialis Raises",
                        sets = 3,
                        repsOrDuration = "15-20 reps",
                        equipmentNeeded = "Bodyweight / Step",
                        formAndSafetyCue = "Full stretch at bottom and 1-second hold at peak."
                    )
                )

                WorkoutFocus.FULL_BODY_METABOLIC -> listOf(
                    PrescribedExerciseItem(
                        name = if (hasKneeLimitation) "Hip Hinge Swings / Glute March" else "Goblet Squat or Thruster",
                        sets = baseSets,
                        repsOrDuration = "12 reps",
                        equipmentNeeded = if (hasDumbbells) "Dumbbells" else "Bodyweight",
                        formAndSafetyCue = "Maintain steady breathing cadence throughout the set."
                    ),
                    PrescribedExerciseItem(
                        name = "Renegade Row or Push-Up to Plank Tap",
                        sets = baseSets,
                        repsOrDuration = "10 reps per side",
                        equipmentNeeded = if (hasDumbbells) "Dumbbells" else "Bodyweight",
                        formAndSafetyCue = "Prevent hip rotation by bracing obliques and glutes."
                    ),
                    PrescribedExerciseItem(
                        name = "Loaded Carry / Farmer's Walk or High-Knee March",
                        sets = 3,
                        repsOrDuration = "45 seconds",
                        equipmentNeeded = if (hasDumbbells) "Dumbbells" else "Bodyweight",
                        formAndSafetyCue = "Tall posture, ribs stacked over pelvis."
                    )
                )

                WorkoutFocus.CORE_MOBILITY -> listOf(
                    PrescribedExerciseItem(
                        name = "Dead Bug & McGill Bird-Dog Progression",
                        sets = 3,
                        repsOrDuration = "10 reps per side",
                        equipmentNeeded = "Mat / Bodyweight",
                        formAndSafetyCue = "Press lower back gently into the floor with zero lumbar arch."
                    ),
                    PrescribedExerciseItem(
                        name = "Side Plank + Thoracic Spine Openers",
                        sets = 3,
                        repsOrDuration = "35 seconds per side",
                        equipmentNeeded = "Mat / Bodyweight",
                        formAndSafetyCue = "Keep head, torso, and hips in a straight line."
                    ),
                    PrescribedExerciseItem(
                        name = "Scalp & Cervical Posture Decompression Stretch",
                        sets = 2,
                        repsOrDuration = "60 seconds",
                        equipmentNeeded = "Bodyweight",
                        formAndSafetyCue = "Relieves neck/trapezius tension and supports healthy posture."
                    )
                )
            }

            PersonalizedWorkoutDayPlan(
                dayNumber = idx + 1,
                focus = focus,
                title = "Day ${idx + 1} • ${focus.label}",
                targetDurationMinutes = durationMin,
                exercises = exercises,
                limitationAdaptationNote = adaptationNote
            )
        }
    }

    /**
     * Evaluates deterministic RPG Achievements from real user activity (never fake or hardcoded progress).
     * Includes all Phase 7 mandatory achievements:
     * - First Healthy Week
     * - First 10 Workouts
     * - Nutrition Consistency
     * - Hydration Streak
     * - First Monthly Hair Journal
     * - 30-Day Consistency
     */
    fun evaluateAchievements(
        profile: PlayerProfile,
        levelInfo: PlayerLevelInfo,
        xpEvents: List<XpEvent>,
        workoutLogsCount: Int,
        hairJournalCount: Int,
        activeTreatmentsCount: Int,
        completedQuestsCount: Int = 0
    ): List<GamifiedAchievement> {
        val calibrationCount = if (profile.calibrated) 1 else 0
        val mealLogEvents = xpEvents.count {
            it.sourceEnum() == XpSource.FOOD_LOG || it.sourceEnum() == XpSource.DAILY_QUEST_CLEAR
        }
        val hydrationEvents = xpEvents.count {
            it.sourceEnum() == XpSource.HYDRATION_QUEST ||
                (it.sourceEnum() == XpSource.DAILY_QUEST_CLEAR && it.title.contains("Hydration", ignoreCase = true))
        }
        val distinctActiveDates = (
            xpEvents.mapNotNull { it.dateKey.takeIf { d -> d.length == 10 } }
            ).distinct().size.coerceAtLeast(if (completedQuestsCount > 0) 1 else 0)

        val hairEvents = maxOf(
            hairJournalCount,
            xpEvents.count {
                it.sourceEnum() == XpSource.HAIR_JOURNAL_LOG || it.sourceEnum() == XpSource.HAIR_PROTOCOL_CHECK
            }
        )
        val treatmentEvents = maxOf(
            activeTreatmentsCount,
            xpEvents.count { it.sourceEnum() == XpSource.TREATMENT_ADHERENCE }
        )
        val workoutEvents = maxOf(
            workoutLogsCount,
            xpEvents.count { it.sourceEnum() == XpSource.WORKOUT_COMPLETE }
        )
        val healthyWeekProgress = maxOf(distinctActiveDates, completedQuestsCount)

        return listOf(
            GamifiedAchievement(
                id = "ach_first_healthy_week",
                title = "First Healthy Week",
                description = "Complete 7 verified daily health quests or active balanced logging days without extreme restriction.",
                categoryLabel = "CONSISTENCY",
                currentCount = healthyWeekProgress,
                targetCount = 7,
                xpRewardLabel = "+120 XP Milestone"
            ),
            GamifiedAchievement(
                id = "ach_first_10_workouts",
                title = "First 10 Workouts",
                description = "Complete and log 10 safe resistance or conditioning workout sessions.",
                categoryLabel = "FITNESS",
                currentCount = workoutEvents,
                targetCount = 10,
                xpRewardLabel = "Strength Vanguard"
            ),
            GamifiedAchievement(
                id = "ach_nutrition_consistency",
                title = "Nutrition Consistency",
                description = "Log 5 verified whole-food meals or nutrition quests to your 35-nutrient dashboard.",
                categoryLabel = "NUTRITION",
                currentCount = mealLogEvents,
                targetCount = 5,
                xpRewardLabel = "Nutrition Warrior"
            ),
            GamifiedAchievement(
                id = "ach_hydration_streak",
                title = "Hydration Streak",
                description = "Complete your daily hydration goal 3 times.",
                categoryLabel = "HYDRATION",
                currentCount = hydrationEvents,
                targetCount = 3,
                xpRewardLabel = "Cellular Hydration"
            ),
            GamifiedAchievement(
                id = "ach_first_monthly_hair_journal",
                title = "First Monthly Hair Journal",
                description = "Record your Hair Progress Journal entry with multi-angle photos or scalp care check-ins.",
                categoryLabel = "HAIR RECOVERY",
                currentCount = hairEvents,
                targetCount = 1,
                xpRewardLabel = "Follicle Chronographer"
            ),
            GamifiedAchievement(
                id = "ach_30_day_consistency",
                title = "30-Day Consistency",
                description = "Accumulate 30 verified daily health actions across nutrition, hydration, workouts, and hair care.",
                categoryLabel = "LEGENDARY",
                currentCount = xpEvents.size + completedQuestsCount,
                targetCount = 30,
                xpRewardLabel = "Health Master"
            ),
            GamifiedAchievement(
                id = "ach_system_awakened",
                title = "System Awakened",
                description = "Complete the 7-Step Health, Nutrition & Hair Calibration Profile.",
                categoryLabel = "ONBOARDING",
                currentCount = calibrationCount,
                targetCount = 1,
                xpRewardLabel = "+100 XP Milestone"
            ),
            GamifiedAchievement(
                id = "ach_clinician_protocol",
                title = "Clinician Protocol Discipline",
                description = "Track or complete a doctor-prescribed treatment dose in the Treatment Tracker.",
                categoryLabel = "TREATMENT",
                currentCount = treatmentEvents,
                targetCount = 1,
                xpRewardLabel = "Regimen Adherence"
            )
        )
    }
}
