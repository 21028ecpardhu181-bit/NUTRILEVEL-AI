package com.example.domain

import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Evidence-based personal nutrition, BMI, EER, and micronutrient target calculator.
 *
 * Uses Mifflin-St Jeor resting energy expenditure, standard activity multipliers,
 * safe non-extreme calorie floors (never extreme deficits), and NIH DRI / ICMR-NIN
 * reference ranges adjusted for age, biological sex, diet bioavailability, and
 * clinician-confirmed context. Never diagnoses or infers deficiencies from symptoms,
 * and never prescribes supplements or medications.
 */
object NutritionCalculator {

    fun kgToLbs(kg: Double): Double = ((kg * 2.20462) * 10.0).roundToInt() / 10.0

    fun lbsToKg(lbs: Double): Double = ((lbs / 2.20462) * 10.0).roundToInt() / 10.0

    fun cmToFeetInches(cm: Double): Pair<Int, Int> {
        val totalInches = (cm / 2.54).roundToInt()
        return (totalInches / 12) to (totalInches % 12)
    }

    fun feetInchesToCm(feet: Int, inches: Int): Double {
        val totalInches = (feet * 12) + inches
        return ((totalInches * 2.54) * 10.0).roundToInt() / 10.0
    }

    fun calculateBmi(weightKg: Double, heightCm: Double): BmiResult {
        val safeWeight = weightKg.coerceIn(30.0, 300.0)
        val safeHeightM = heightCm.coerceIn(100.0, 250.0) / 100.0
        val rawBmi = safeWeight / safeHeightM.pow(2)
        val bmi = (rawBmi * 10.0).roundToInt() / 10.0
        val category = when {
            bmi < 18.5 -> "Underweight"
            bmi < 25.0 -> "Normal range"
            bmi < 30.0 -> "Overweight"
            else -> "Obesity range"
        }
        return BmiResult(
            value = bmi,
            category = category,
            note = "BMI is a general height-to-weight screening metric and does not distinguish lean muscle from body fat."
        )
    }

    fun derivePrimaryGoal(goals: List<HealthGoalOption>): PrimaryGoal {
        return when {
            HealthGoalOption.WEIGHT_MAINTENANCE in goals && HealthGoalOption.FAT_LOSS !in goals -> PrimaryGoal.LEAN_RECOMP
            HealthGoalOption.FAT_LOSS in goals && HealthGoalOption.LEAN_MUSCLE in goals -> PrimaryGoal.LEAN_RECOMP
            HealthGoalOption.FAT_LOSS in goals -> PrimaryGoal.SAFE_FAT_LOSS
            HealthGoalOption.LEAN_MUSCLE in goals || HealthGoalOption.STRENGTH in goals -> PrimaryGoal.MUSCLE_GAIN
            HealthGoalOption.HAIR_HEALTH in goals -> PrimaryGoal.HAIR_VITALITY
            else -> PrimaryGoal.LEAN_RECOMP
        }
    }

    fun deriveActivityLevel(weeklyWorkoutDays: Int): ActivityLevel {
        return when {
            weeklyWorkoutDays <= 0 -> ActivityLevel.SEDENTARY
            weeklyWorkoutDays <= 2 -> ActivityLevel.LIGHT
            weeklyWorkoutDays <= 4 -> ActivityLevel.MODERATE
            weeklyWorkoutDays <= 6 -> ActivityLevel.ACTIVE
            else -> ActivityLevel.ATHLETE
        }
    }

    fun validatePersonalProfile(
        name: String,
        age: Int?,
        heightCm: Double?,
        weightKg: Double?,
        country: String
    ): String? {
        return when {
            name.trim().isEmpty() -> "Please enter your name."
            age == null || age !in 13..110 -> "Age must be between 13 and 110 years."
            heightCm == null || heightCm !in 100.0..250.0 -> "Height must be between 100 and 250 cm."
            weightKg == null || weightKg !in 30.0..300.0 -> "Weight must be between 30 and 300 kg."
            country.trim().isEmpty() -> "Please enter your country."
            else -> null
        }
    }

    fun calculateTargets(
        age: Int,
        sex: BiologicalSex,
        heightCm: Double,
        weightKg: Double,
        activityLevel: ActivityLevel,
        goal: PrimaryGoal,
        dietType: DietType,
        confirmedDeficiencies: List<String> = emptyList(),
        healthGoals: List<HealthGoalOption> = emptyList()
    ): NutritionTargets {
        val safeAge = age.coerceIn(13, 110)
        val safeHeight = heightCm.coerceIn(100.0, 250.0)
        val safeWeight = weightKg.coerceIn(30.0, 300.0)
        val bmi = calculateBmi(safeWeight, safeHeight)

        val sexOffset = when (sex) {
            BiologicalSex.MALE -> 5.0
            BiologicalSex.FEMALE -> -161.0
            BiologicalSex.OTHER -> -78.0
        }

        val rawBmr = (10.0 * safeWeight) + (6.25 * safeHeight) - (5.0 * safeAge) + sexOffset
        val bmr = rawBmr.roundToInt().coerceAtLeast(1000)
        val tdee = (rawBmr * activityLevel.multiplier).roundToInt().coerceAtLeast(1200)

        val calorieFloor = when (sex) {
            BiologicalSex.MALE -> 1500
            BiologicalSex.FEMALE -> 1200
            BiologicalSex.OTHER -> 1350
        }

        val effectiveGoal = if (healthGoals.isNotEmpty()) derivePrimaryGoal(healthGoals) else goal
        val wantsFatLoss = HealthGoalOption.FAT_LOSS in healthGoals || effectiveGoal == PrimaryGoal.SAFE_FAT_LOSS
        val wantsMuscleOrStrength = HealthGoalOption.LEAN_MUSCLE in healthGoals ||
            HealthGoalOption.STRENGTH in healthGoals ||
            effectiveGoal == PrimaryGoal.MUSCLE_GAIN
        val wantsMaintenance = HealthGoalOption.WEIGHT_MAINTENANCE in healthGoals

        val rawTargetCalories = when {
            wantsFatLoss && wantsMuscleOrStrength -> (tdee * 0.90).roundToInt() // Gentle recomp deficit
            wantsFatLoss && !wantsMaintenance -> (tdee * 0.85).roundToInt() // Max 15% deficit
            wantsMuscleOrStrength && !wantsMaintenance -> tdee + 250
            else -> tdee
        }

        val targetCalories = rawTargetCalories.coerceIn(calorieFloor, 6000)

        val baseProteinPerKg = when {
            wantsFatLoss && wantsMuscleOrStrength -> 1.9
            wantsFatLoss -> 1.8
            wantsMuscleOrStrength -> 1.8
            else -> 1.5
        }
        val dietProteinFactor = if (dietType == DietType.VEGAN) 1.08 else 1.0
        val proteinG = (safeWeight * baseProteinPerKg * dietProteinFactor)
            .roundToInt()
            .coerceIn(45, 350)

        val minFatFromWeight = (safeWeight * 0.7).roundToInt()
        val fatFromCalories = ((targetCalories * 0.28) / 9.0).roundToInt()
        val fatG = maxOf(minFatFromWeight, fatFromCalories).coerceIn(30, 220)

        val remainingCalories = (targetCalories - (proteinG * 4) - (fatG * 9)).coerceAtLeast(160)
        val carbsG = (remainingCalories / 4.0).roundToInt().coerceIn(40, 750)

        val fiberG = ((targetCalories / 1000.0) * 14.0).roundToInt().coerceIn(20, 70)

        val activityWaterBonus = when (activityLevel) {
            ActivityLevel.SEDENTARY -> 0
            ActivityLevel.LIGHT -> 250
            ActivityLevel.MODERATE -> 450
            ActivityLevel.ACTIVE -> 700
            ActivityLevel.ATHLETE -> 950
        }
        val waterMl = ((safeWeight * 35.0).roundToInt() + activityWaterBonus).coerceIn(1800, 5000)

        // Iron RDA (NIH/ICMR-NIN) adjusted for plant-based non-heme bioavailability ONLY (never inferred from symptoms)
        val baseIronMg = when {
            sex == BiologicalSex.FEMALE && safeAge in 19..50 -> 18.0
            sex == BiologicalSex.FEMALE && safeAge in 14..18 -> 15.0
            safeAge in 14..18 -> 11.0
            else -> 8.0
        }
        val ironBioavailabilityFactor = if (dietType == DietType.VEGAN || dietType == DietType.VEGETARIAN) 1.35 else 1.0
        val ironMg = ((baseIronMg * ironBioavailabilityFactor) * 10.0).roundToInt() / 10.0

        val baseZincMg = when (sex) {
            BiologicalSex.MALE -> 11.0
            BiologicalSex.FEMALE -> 8.0
            BiologicalSex.OTHER -> 9.5
        }
        val zincMg = ((baseZincMg * (if (dietType == DietType.VEGAN) 1.25 else 1.0)) * 10.0).roundToInt() / 10.0

        val vitaminDIu = if (safeAge > 70) 800 else 600
        val biotinMcg = if (safeAge < 19) 25 else 30

        val deficiencyNote = if (confirmedDeficiencies.isNotEmpty()) {
            "Clinician-confirmed deficiencies (${confirmedDeficiencies.joinToString(", ")}) recorded for food awareness only. Follow your clinician's guidance; NutriLevel AI does not recommend supplements or medications."
        } else {
            "Initial targets use Mifflin-St Jeor EER and standard DRI ranges. NutriLevel AI never infers deficiencies from symptoms or prescribes supplements."
        }

        val safetyFloorApplied = rawTargetCalories < calorieFloor
        val safetyNote = buildString {
            if (safetyFloorApplied) {
                append("Safe minimum calorie floor ($calorieFloor kcal) enforced to avoid extreme deficits. ")
            }
            append(deficiencyNote)
        }

        return NutritionTargets(
            bmr = bmr,
            tdee = tdee,
            bmi = bmi,
            calories = targetCalories,
            proteinG = proteinG,
            carbsG = carbsG,
            fatG = fatG,
            fiberG = fiberG,
            waterMl = waterMl,
            ironMg = ironMg.coerceIn(5.0, 45.0),
            zincMg = zincMg.coerceIn(5.0, 35.0),
            vitaminDIu = vitaminDIu,
            biotinMcg = biotinMcg,
            safetyNote = safetyNote
        )
    }

    /**
     * Calculates remaining carbohydrate target in grams given total calories, protein, and fat.
     * Protein = 4 kcal/g, Fat = 9 kcal/g, Carbohydrates = 4 kcal/g.
     */
    fun calculateRemainingCarbsG(calories: Int, proteinG: Int, fatG: Int): Int {
        val remainingCalories = (calories - (proteinG * 4) - (fatG * 9)).coerceAtLeast(160)
        return (remainingCalories / 4.0).roundToInt().coerceIn(40, 750)
    }

    /**
     * Default fitness targets for Lean Aesthetic Physique with Visible Six-Pack Abs:
     * - Maintenance calories: 2,200–2,300 kcal (2,250 kcal midpoint)
     * - Daily calorie deficit: 300 kcal
     * - Target calories: 1,900–2,000 kcal (Default: 1,950 kcal)
     * - Daily protein target: 140 g
     * - Fat: ~55–65 g (Default: 60 g)
     * - Carbohydrates: Remaining calories ((1950 - 560 - 540) / 4 ≈ 213 g)
     * - Fibre: 25–35 g (Default: 30 g)
     */
    fun leanAestheticSixPackTargets(
        weightKg: Double = 70.0,
        heightCm: Double = 172.0
    ): NutritionTargets {
        val bmi = calculateBmi(weightKg, heightCm)
        val targetCalories = 1950
        val proteinG = 140
        val fatG = 60
        val carbsG = calculateRemainingCarbsG(targetCalories, proteinG, fatG) // 213 g
        val fiberG = 30
        return NutritionTargets(
            bmr = 1650,
            tdee = 2250, // 2,200–2,300 kcal maintenance
            bmi = bmi,
            calories = targetCalories,
            proteinG = proteinG,
            carbsG = carbsG,
            fatG = fatG,
            fiberG = fiberG,
            waterMl = 3000,
            ironMg = 10.0,
            zincMg = 11.0,
            vitaminDIu = 600,
            biotinMcg = 30,
            safetyNote = "Goal: Lean aesthetic physique with visible six-pack abs • Maintenance: 2,200–2,300 kcal • Deficit: 300 kcal/day • Target: 1,950 kcal (1,900–2,000 kcal), 140 g protein, 55–65 g fat, remaining carbs, 25–35 g fibre."
        )
    }
}
