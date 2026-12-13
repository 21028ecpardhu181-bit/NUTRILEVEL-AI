package com.example.domain

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties

enum class BiologicalSex(val label: String) {
    MALE("Male"),
    FEMALE("Female"),
    OTHER("Other / Unspecified");

    companion object {
        fun fromRaw(raw: String): BiologicalSex =
            entries.firstOrNull { it.name == raw } ?: OTHER
    }
}

enum class UnitSystem(val label: String) {
    METRIC("Metric (cm, kg)"),
    IMPERIAL("Imperial (ft/in, lbs)");

    companion object {
        fun fromRaw(raw: String): UnitSystem =
            entries.firstOrNull { it.name == raw } ?: METRIC
    }
}

enum class ActivityLevel(val label: String, val multiplier: Double) {
    SEDENTARY("Sedentary (desk, minimal exercise)", 1.2),
    LIGHT("Light (1-3 sessions/week)", 1.375),
    MODERATE("Moderate (3-5 sessions/week)", 1.55),
    ACTIVE("Active (6-7 sessions/week)", 1.725),
    ATHLETE("Athlete (intense daily training)", 1.9);

    companion object {
        fun fromRaw(raw: String): ActivityLevel =
            entries.firstOrNull { it.name == raw } ?: MODERATE
    }
}

enum class PrimaryGoal(val label: String, val subtitle: String) {
    LEAN_RECOMP("Lean Aesthetic Physique (Six-Pack Deficit)", "Maintenance 2,200–2,300 kcal • 300 kcal deficit (~1,950 kcal) & 140g protein"),
    SAFE_FAT_LOSS("Safe Fat Loss", "Gentle, evidence-based 15% deficit with muscle & hair protection"),
    MUSCLE_GAIN("Lean Muscle Gain", "Controlled +250 kcal surplus for strength & recovery"),
    HAIR_VITALITY("Hair & Vitality", "Maintenance calories with hair-supporting nutrient focus");

    companion object {
        fun fromRaw(raw: String): PrimaryGoal =
            entries.firstOrNull { it.name == raw } ?: LEAN_RECOMP
    }
}

enum class HealthGoalOption(val label: String, val description: String) {
    HAIR_HEALTH("Hair health", "Track follicle-supporting nutrients & scalp care"),
    FAT_LOSS("Fat loss", "Sustainable, non-extreme calorie deficit"),
    LEAN_MUSCLE("Lean muscle development", "Higher protein & resistance recovery support"),
    STRENGTH("Strength improvement", "Performance fueling & progressive training"),
    GENERAL_HEALTH("General health", "Balanced macro, fiber, and micronutrient habits"),
    WEIGHT_MAINTENANCE("Weight maintenance", "Energy-balanced daily intake");

    companion object {
        fun fromRaw(raw: String): HealthGoalOption? =
            entries.firstOrNull { it.name == raw }
    }
}

enum class DietType(val label: String) {
    VEGETARIAN("Vegetarian"),
    EGGETARIAN("Eggetarian"),
    NON_VEGETARIAN("Non-vegetarian"),
    VEGAN("Vegan");

    companion object {
        fun fromRaw(raw: String): DietType = when (raw) {
            "OMNIVORE", "PESCATARIAN" -> NON_VEGETARIAN
            else -> entries.firstOrNull { it.name == raw } ?: NON_VEGETARIAN
        }
    }
}

enum class FitnessLevel(val label: String) {
    BEGINNER("Beginner"),
    INTERMEDIATE("Intermediate"),
    ADVANCED("Advanced");

    companion object {
        fun fromRaw(raw: String): FitnessLevel =
            entries.firstOrNull { it.name == raw } ?: BEGINNER
    }
}

enum class WorkoutSetting(val label: String) {
    GYM("Gym"),
    HOME("Home Workout"),
    HYBRID("Gym + Home");

    companion object {
        fun fromRaw(raw: String): WorkoutSetting =
            entries.firstOrNull { it.name == raw } ?: HOME
    }
}

enum class HunterRank(val code: String, val title: String, val minLevel: Int) {
    E("E", "Awakened Novice", 1),
    D("D", "Disciplined Tracker", 3),
    C("C", "Vitality Vanguard", 6),
    B("B", "Metabolic Striker", 10),
    A("A", "Apex Bio-Architect", 15),
    S("S", "Sovereign Level", 22);
}

enum class XpSource(val label: String) {
    CALIBRATION("System Calibration"),
    HYDRATION_QUEST("Hydration Protocol"),
    READINESS_QUEST("Daily Readiness Check"),
    HAIR_PROTOCOL_CHECK("Hair Care Check-In"),
    FOOD_LOG("Nutrition Log"),
    RECIPE_CREATE("Homemade Recipe Created"),
    MEAL_PLAN_ADOPT("Meal Plan Adopted"),
    HAIR_JOURNAL_LOG("Hair Progress Journal Entry"),
    TREATMENT_ADHERENCE("Clinician Treatment Logged"),
    WORKOUT_COMPLETE("Resistance Workout Completed"),
    BODY_METRIC_LOG("Body Transformation Check-In"),
    DAILY_QUEST_CLEAR("Daily Quest Completed"),
    WEEKLY_CHALLENGE_CLEAR("Weekly Challenge Completed");

    companion object {
        fun fromRaw(raw: String): XpSource =
            entries.firstOrNull { it.name == raw } ?: CALIBRATION
    }
}

data class BmiResult(
    val value: Double,
    val category: String,
    val note: String
)

data class NutritionTargets(
    val bmr: Int,
    val tdee: Int,
    val bmi: BmiResult,
    val calories: Int,
    val proteinG: Int,
    val carbsG: Int,
    val fatG: Int,
    val fiberG: Int,
    val waterMl: Int,
    val ironMg: Double,
    val zincMg: Double,
    val vitaminDIu: Int,
    val biotinMcg: Int,
    val safetyNote: String
)

data class PlayerLevelInfo(
    val level: Int,
    val rank: HunterRank,
    val totalXp: Int,
    val xpIntoLevel: Int,
    val xpForNextLevel: Int,
    val progress: Float,
    val levelTierTitle: String = "Beginner"
)

internal fun sanitizeStringList(items: List<String>, maxItems: Int, maxLen: Int): List<String> =
    items.mapNotNull { it.trim().take(maxLen).ifEmpty { null } }.distinct().take(maxItems)

@Keep
@IgnoreExtraProperties
data class PlayerProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Player",
    val age: Int = 25,
    val biologicalSex: String = BiologicalSex.MALE.name,
    val heightCm: Double = 172.0,
    val weightKg: Double = 70.0,
    val country: String = "India",
    val unitSystem: String = UnitSystem.METRIC.name,
    val activityLevel: String = ActivityLevel.MODERATE.name,
    val primaryGoal: String = PrimaryGoal.LEAN_RECOMP.name,
    val healthGoals: List<String> = listOf(
        HealthGoalOption.FAT_LOSS.name,
        HealthGoalOption.LEAN_MUSCLE.name,
        HealthGoalOption.HAIR_HEALTH.name
    ),
    val onboardingStep: Int = 1,
    val reducedMotion: Boolean = false,
    val calibrated: Boolean = false,
    val totalXp: Int = 0,
    val targetCalories: Int = 1950,
    val targetProteinG: Int = 140,
    val targetCarbsG: Int = 213,
    val targetFatG: Int = 60,
    val targetFiberG: Int = 30,
    val targetWaterMl: Int = 2800,
    val targetIronMg: Double = 12.0,
    val targetZincMg: Double = 11.0,
    val targetVitaminDIu: Int = 600,
    val targetBiotinMcg: Int = 30,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun sexEnum(): BiologicalSex = BiologicalSex.fromRaw(biologicalSex)
    fun unitSystemEnum(): UnitSystem = UnitSystem.fromRaw(unitSystem)
    fun activityEnum(): ActivityLevel = ActivityLevel.fromRaw(activityLevel)
    fun goalEnum(): PrimaryGoal = PrimaryGoal.fromRaw(primaryGoal)

    fun healthGoalEnums(): List<HealthGoalOption> =
        healthGoals.mapNotNull { HealthGoalOption.fromRaw(it) }
            .ifEmpty { listOf(HealthGoalOption.GENERAL_HEALTH) }

    fun toCreateMap(uid: String): Map<String, Any> = toUpdateMap(totalXp.coerceIn(0, 500)).toMutableMap().apply {
        put("userId", uid)
        put("createdAt", FieldValue.serverTimestamp())
    }

    fun toUpdateMap(newTotalXp: Int): Map<String, Any> = mapOf(
        "displayName" to displayName.trim().take(50).ifEmpty { "Player" },
        "age" to age.coerceIn(13, 110),
        "biologicalSex" to sexEnum().name,
        "heightCm" to heightCm.coerceIn(100.0, 250.0),
        "weightKg" to weightKg.coerceIn(30.0, 300.0),
        "country" to country.trim().take(60).ifEmpty { "India" },
        "unitSystem" to unitSystemEnum().name,
        "activityLevel" to activityEnum().name,
        "primaryGoal" to goalEnum().name,
        "healthGoals" to healthGoalEnums().map { it.name }.take(6),
        "onboardingStep" to onboardingStep.coerceIn(1, 7),
        "reducedMotion" to reducedMotion,
        "calibrated" to calibrated,
        "totalXp" to newTotalXp.coerceAtLeast(0),
        "targetCalories" to targetCalories.coerceIn(1200, 6000),
        "targetProteinG" to targetProteinG.coerceIn(20, 400),
        "targetCarbsG" to targetCarbsG.coerceIn(20, 800),
        "targetFatG" to targetFatG.coerceIn(20, 250),
        "targetFiberG" to targetFiberG.coerceIn(10, 100),
        "targetWaterMl" to targetWaterMl.coerceIn(1000, 6000),
        "targetIronMg" to targetIronMg.coerceIn(5.0, 60.0),
        "targetZincMg" to targetZincMg.coerceIn(5.0, 40.0),
        "targetVitaminDIu" to targetVitaminDIu.coerceIn(400, 4000),
        "targetBiotinMcg" to targetBiotinMcg.coerceIn(15, 100),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class LifestyleProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dietType: String = DietType.NON_VEGETARIAN.name,
    val allergies: List<String> = emptyList(),
    val intolerances: List<String> = emptyList(),
    val dislikedIngredients: List<String> = emptyList(),
    val regionalCuisine: String = "Andhra Pradesh / South Indian",
    val dailyFoodBudget: String = "₹150/day",
    val fitnessLevel: String = FitnessLevel.BEGINNER.name,
    val workoutSetting: String = WorkoutSetting.HOME.name,
    val availableEquipment: List<String> = listOf("Bodyweight"),
    val weeklyWorkoutDays: Int = 4,
    val physicalLimitations: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun dietEnum(): DietType = DietType.fromRaw(dietType)
    fun fitnessEnum(): FitnessLevel = FitnessLevel.fromRaw(fitnessLevel)
    fun settingEnum(): WorkoutSetting = WorkoutSetting.fromRaw(workoutSetting)

    fun toUpdateMap(): Map<String, Any> = mapOf(
        "dietType" to dietEnum().name,
        "allergies" to sanitizeStringList(allergies, 15, 40),
        "intolerances" to sanitizeStringList(intolerances, 15, 40),
        "dislikedIngredients" to sanitizeStringList(dislikedIngredients, 20, 40),
        "regionalCuisine" to regionalCuisine.trim().take(60).ifEmpty { "Flexible / Mixed" },
        "dailyFoodBudget" to dailyFoodBudget.trim().take(40).ifEmpty { "Moderate" },
        "fitnessLevel" to fitnessEnum().name,
        "workoutSetting" to settingEnum().name,
        "availableEquipment" to sanitizeStringList(availableEquipment, 15, 50),
        "weeklyWorkoutDays" to weeklyWorkoutDays.coerceIn(0, 7),
        "physicalLimitations" to physicalLimitations.trim().take(300),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun toCreateMap(uid: String): Map<String, Any> = toUpdateMap().toMutableMap().apply {
        put("userId", uid)
        put("createdAt", FieldValue.serverTimestamp())
    }
}

@Keep
@IgnoreExtraProperties
data class ClinicalProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val hairConcerns: List<String> = emptyList(),
    val hairPhotoRefs: List<String> = emptyList(),
    val dermatologistDiagnosis: String = "",
    val labResultsSummary: String = "",
    val confirmedDeficiencies: List<String> = emptyList(),
    val existingSupplements: List<String> = emptyList(),
    val prescribedMedications: List<String> = emptyList(),
    val dietaryRestrictions: List<String> = emptyList(),
    val medicalContext: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toUpdateMap(): Map<String, Any> = mapOf(
        "hairConcerns" to sanitizeStringList(hairConcerns, 10, 50),
        "hairPhotoRefs" to sanitizeStringList(hairPhotoRefs, 10, 200),
        "dermatologistDiagnosis" to dermatologistDiagnosis.trim().take(300),
        "labResultsSummary" to labResultsSummary.trim().take(500),
        "confirmedDeficiencies" to sanitizeStringList(confirmedDeficiencies, 15, 40),
        "existingSupplements" to sanitizeStringList(existingSupplements, 15, 60),
        "prescribedMedications" to sanitizeStringList(prescribedMedications, 15, 60),
        "dietaryRestrictions" to sanitizeStringList(dietaryRestrictions, 15, 50),
        "medicalContext" to medicalContext.trim().take(500),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun toCreateMap(uid: String): Map<String, Any> = toUpdateMap().toMutableMap().apply {
        put("userId", uid)
        put("createdAt", FieldValue.serverTimestamp())
    }
}

data class FullHealthProfile(
    val core: PlayerProfile,
    val lifestyle: LifestyleProfile,
    val clinical: ClinicalProfile
)

@Keep
@IgnoreExtraProperties
data class DailyCheckin(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = "",
    val waterMl: Int = 0,
    val hydrationQuestDone: Boolean = false,
    val readinessQuestDone: Boolean = false,
    val hairProtocolCheckDone: Boolean = false,
    val sleepHours: Double = 7.5,
    val energyScore: Int = 7,
    val xpEarnedToday: Int = 0,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String, dateKey: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "dateKey" to dateKey,
        "waterMl" to waterMl.coerceIn(0, 10000),
        "hydrationQuestDone" to hydrationQuestDone,
        "readinessQuestDone" to readinessQuestDone,
        "hairProtocolCheckDone" to hairProtocolCheckDone,
        "sleepHours" to sleepHours.coerceIn(0.0, 24.0),
        "energyScore" to energyScore.coerceIn(1, 10),
        "xpEarnedToday" to xpEarnedToday.coerceIn(0, 2000),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class XpEvent(
    @DocumentId val id: String = "",
    val userId: String = "",
    val source: String = XpSource.CALIBRATION.name,
    val title: String = "",
    val xpDelta: Int = 0,
    val dateKey: String = "",
    val createdAt: Timestamp? = null
) {
    fun sourceEnum(): XpSource = XpSource.fromRaw(source)
}
