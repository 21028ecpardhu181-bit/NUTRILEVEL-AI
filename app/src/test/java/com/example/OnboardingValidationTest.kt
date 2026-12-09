package com.example

import com.example.domain.ActivityLevel
import com.example.domain.ClinicalProfile
import com.example.domain.DietType
import com.example.domain.HealthGoalOption
import com.example.domain.LifestyleProfile
import com.example.domain.NutritionCalculator
import com.example.domain.PlayerProfile
import com.example.domain.PrimaryGoal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OnboardingValidationTest {

    @Test
    fun validatePersonalProfile_rejectsInvalidFieldsAndAcceptsValidInput() {
        assertNotNull(
            NutritionCalculator.validatePersonalProfile(
                name = "   ",
                age = 25,
                heightCm = 170.0,
                weightKg = 68.0,
                country = "India"
            )
        )
        assertNotNull(
            NutritionCalculator.validatePersonalProfile(
                name = "Aarav",
                age = 11,
                heightCm = 170.0,
                weightKg = 68.0,
                country = "India"
            )
        )
        assertNotNull(
            NutritionCalculator.validatePersonalProfile(
                name = "Aarav",
                age = 25,
                heightCm = 85.0,
                weightKg = 68.0,
                country = "India"
            )
        )
        assertNotNull(
            NutritionCalculator.validatePersonalProfile(
                name = "Aarav",
                age = 25,
                heightCm = 170.0,
                weightKg = 25.0,
                country = "India"
            )
        )
        assertNotNull(
            NutritionCalculator.validatePersonalProfile(
                name = "Aarav",
                age = 25,
                heightCm = 170.0,
                weightKg = 68.0,
                country = ""
            )
        )
        assertNull(
            NutritionCalculator.validatePersonalProfile(
                name = "Aarav",
                age = 25,
                heightCm = 170.0,
                weightKg = 68.0,
                country = "India"
            )
        )
    }

    @Test
    fun deriveActivityAndPrimaryGoal_mapOnboardingChoicesAccurately() {
        assertEquals(ActivityLevel.SEDENTARY, NutritionCalculator.deriveActivityLevel(0))
        assertEquals(ActivityLevel.LIGHT, NutritionCalculator.deriveActivityLevel(2))
        assertEquals(ActivityLevel.MODERATE, NutritionCalculator.deriveActivityLevel(4))
        assertEquals(ActivityLevel.ACTIVE, NutritionCalculator.deriveActivityLevel(6))
        assertEquals(ActivityLevel.ATHLETE, NutritionCalculator.deriveActivityLevel(7))

        assertEquals(
            PrimaryGoal.SAFE_FAT_LOSS,
            NutritionCalculator.derivePrimaryGoal(listOf(HealthGoalOption.FAT_LOSS, HealthGoalOption.HAIR_HEALTH))
        )
        assertEquals(
            PrimaryGoal.LEAN_RECOMP,
            NutritionCalculator.derivePrimaryGoal(listOf(HealthGoalOption.FAT_LOSS, HealthGoalOption.LEAN_MUSCLE))
        )
        assertEquals(
            PrimaryGoal.MUSCLE_GAIN,
            NutritionCalculator.derivePrimaryGoal(listOf(HealthGoalOption.STRENGTH))
        )
        assertEquals(
            PrimaryGoal.HAIR_VITALITY,
            NutritionCalculator.derivePrimaryGoal(listOf(HealthGoalOption.HAIR_HEALTH))
        )
    }

    @Test
    fun profileModels_sanitizeListsAndNeverInferDeficienciesFromHairConcerns() {
        val clinical = ClinicalProfile(
            userId = "u1",
            hairConcerns = listOf("Hair thinning", "  Crown thinning  ", "Hair thinning"),
            confirmedDeficiencies = emptyList(),
            existingSupplements = listOf(" ", "Omega-3")
        )
        val clinicalMap = clinical.toUpdateMap()
        val savedConcerns = clinicalMap["hairConcerns"] as List<*>
        val savedDeficiencies = clinicalMap["confirmedDeficiencies"] as List<*>
        val savedSupplements = clinicalMap["existingSupplements"] as List<*>

        assertEquals(listOf("Hair thinning", "Crown thinning"), savedConcerns)
        assertTrue(savedDeficiencies.isEmpty())
        assertEquals(listOf("Omega-3"), savedSupplements)

        val lifestyle = LifestyleProfile(
            userId = "u1",
            dietType = DietType.EGGETARIAN.name,
            allergies = listOf("Peanuts", "Peanuts", " "),
            weeklyWorkoutDays = 10
        )
        val lifestyleMap = lifestyle.toUpdateMap()
        assertEquals(listOf("Peanuts"), lifestyleMap["allergies"])
        assertEquals(7, lifestyleMap["weeklyWorkoutDays"])

        val core = PlayerProfile(
            userId = "u1",
            age = 150,
            onboardingStep = 9,
            calibrated = false
        )
        val coreMap = core.toUpdateMap(newTotalXp = 0)
        assertEquals(110, coreMap["age"])
        assertEquals(7, coreMap["onboardingStep"])
    }
}
