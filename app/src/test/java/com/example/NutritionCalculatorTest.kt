package com.example

import com.example.domain.ActivityLevel
import com.example.domain.BiologicalSex
import com.example.domain.DietType
import com.example.domain.HealthGoalOption
import com.example.domain.NutritionCalculator
import com.example.domain.PrimaryGoal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NutritionCalculatorTest {

    @Test
    fun safeFatLoss_neverDropsBelowSexSpecificFloor() {
        val femaleTargets = NutritionCalculator.calculateTargets(
            age = 35,
            sex = BiologicalSex.FEMALE,
            heightCm = 152.0,
            weightKg = 45.0,
            activityLevel = ActivityLevel.SEDENTARY,
            goal = PrimaryGoal.SAFE_FAT_LOSS,
            dietType = DietType.NON_VEGETARIAN,
            healthGoals = listOf(HealthGoalOption.FAT_LOSS)
        )
        assertTrue(femaleTargets.calories >= 1200)
        assertTrue(femaleTargets.safetyNote.contains("Safe minimum calorie floor"))

        val maleTargets = NutritionCalculator.calculateTargets(
            age = 40,
            sex = BiologicalSex.MALE,
            heightCm = 160.0,
            weightKg = 52.0,
            activityLevel = ActivityLevel.SEDENTARY,
            goal = PrimaryGoal.SAFE_FAT_LOSS,
            dietType = DietType.NON_VEGETARIAN,
            healthGoals = listOf(HealthGoalOption.FAT_LOSS)
        )
        assertTrue(maleTargets.calories >= 1500)
    }

    @Test
    fun ironTarget_accountsForSexAgeAndVegetarianBioavailability() {
        val nonVegMale = NutritionCalculator.calculateTargets(
            age = 28,
            sex = BiologicalSex.MALE,
            heightCm = 178.0,
            weightKg = 74.0,
            activityLevel = ActivityLevel.MODERATE,
            goal = PrimaryGoal.LEAN_RECOMP,
            dietType = DietType.NON_VEGETARIAN
        )
        val vegFemale = NutritionCalculator.calculateTargets(
            age = 28,
            sex = BiologicalSex.FEMALE,
            heightCm = 164.0,
            weightKg = 58.0,
            activityLevel = ActivityLevel.MODERATE,
            goal = PrimaryGoal.HAIR_VITALITY,
            dietType = DietType.VEGETARIAN
        )

        assertEquals(8.0, nonVegMale.ironMg, 0.1)
        assertTrue(vegFemale.ironMg > 18.0)
    }

    @Test
    fun muscleGain_addsControlledSurplusAndHighProtein() {
        val targets = NutritionCalculator.calculateTargets(
            age = 24,
            sex = BiologicalSex.MALE,
            heightCm = 180.0,
            weightKg = 75.0,
            activityLevel = ActivityLevel.ACTIVE,
            goal = PrimaryGoal.MUSCLE_GAIN,
            dietType = DietType.NON_VEGETARIAN,
            healthGoals = listOf(HealthGoalOption.LEAN_MUSCLE, HealthGoalOption.STRENGTH)
        )

        assertEquals(targets.tdee + 250, targets.calories)
        assertTrue(targets.proteinG >= 130)
    }

    @Test
    fun calculateBmi_classifiesStandardCategoriesAndUnitConversionsMatch() {
        val underweight = NutritionCalculator.calculateBmi(weightKg = 48.0, heightCm = 175.0)
        assertEquals("Underweight", underweight.category)

        val normal = NutritionCalculator.calculateBmi(weightKg = 68.0, heightCm = 175.0)
        assertEquals(22.2, normal.value, 0.2)
        assertEquals("Normal range", normal.category)

        val overweight = NutritionCalculator.calculateBmi(weightKg = 84.0, heightCm = 175.0)
        assertEquals("Overweight", overweight.category)

        val lbs = NutritionCalculator.kgToLbs(70.0)
        assertEquals(154.3, lbs, 0.2)
        assertEquals(70.0, NutritionCalculator.lbsToKg(lbs), 0.2)

        val cm = NutritionCalculator.feetInchesToCm(5, 10)
        assertEquals(177.8, cm, 0.3)
        val (ft, inch) = NutritionCalculator.cmToFeetInches(cm)
        assertEquals(5, ft)
        assertEquals(10, inch)
    }

    @Test
    fun noConfirmedDeficiencies_neverClaimsDiagnosedDeficiency() {
        val targets = NutritionCalculator.calculateTargets(
            age = 29,
            sex = BiologicalSex.FEMALE,
            heightCm = 165.0,
            weightKg = 60.0,
            activityLevel = ActivityLevel.MODERATE,
            goal = PrimaryGoal.HAIR_VITALITY,
            dietType = DietType.EGGETARIAN,
            confirmedDeficiencies = emptyList(),
            healthGoals = listOf(HealthGoalOption.HAIR_HEALTH)
        )
        assertFalse(targets.safetyNote.contains("Clinician-confirmed deficiencies"))
        assertTrue(targets.safetyNote.contains("never infers deficiencies from symptoms"))
    }
}
