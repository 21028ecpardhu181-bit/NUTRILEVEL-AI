package com.example

import com.example.core.DailyReminderScheduler
import com.example.core.DailyReminderSlot
import com.example.core.ExactReminderSchedule
import com.example.core.ExerciseTargetOverride
import com.example.core.HealthReminderNotificationHelper
import com.example.core.PreferencesManager
import com.example.data.AiHealthAssistantService
import com.example.data.FoodCompositionCatalog
import com.example.domain.ClinicalProfile
import com.example.domain.DietType
import com.example.domain.FullHealthProfile
import com.example.domain.LifestyleProfile
import com.example.domain.NotificationPreferencesDoc
import com.example.domain.PersonalSevenDayDietEngine
import com.example.domain.PersonalWorkoutRoutine
import com.example.domain.PlayerProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class Phase2PersonalSystemTest {

    @Test
    fun personalSevenDayDietPlan_nonVeg_meetsCalorieAndProteinGuardrails() {
        val profile = FullHealthProfile(
            core = PlayerProfile(
                targetCalories = 1950,
                targetProteinG = 140,
                targetFatG = 60,
                targetFiberG = 30
            ),
            lifestyle = LifestyleProfile(
                dietType = DietType.NON_VEGETARIAN.name
            ),
            clinical = ClinicalProfile()
        )

        val plan = PersonalSevenDayDietEngine.buildDefaultSevenDayPlan(profile)

        assertEquals(7, plan.days.size)
        assertTrue(
            "Safe daily calorie target must stay <= 2200 kcal",
            plan.safeDailyCalorieTarget <= PersonalSevenDayDietEngine.UPPER_OCCASIONAL_CALORIE_LIMIT
        )
        assertEquals(
            PersonalSevenDayDietEngine.UPPER_OCCASIONAL_CALORIE_LIMIT,
            PersonalSevenDayDietEngine.clampSafePlanCalorieTarget(2500)
        )

        plan.days.forEach { day ->
            assertTrue("${day.dayTitle} should have at least 4 meals", day.meals.size >= 4)
            assertTrue(
                "${day.dayTitle} calories (${day.dayCalories}) must never exceed 2200 kcal",
                day.dayCalories <= 2200
            )
            assertTrue(
                "${day.dayTitle} calories (${day.dayCalories}) should be realistic for deficit (>= 1650 kcal)",
                day.dayCalories >= 1650
            )
            assertTrue(
                "${day.dayTitle} protein (${day.dayProteinG}g) should be high-protein (>= 120g)",
                day.dayProteinG >= 120.0
            )
            assertTrue(
                "${day.dayTitle} estimated INR cost should be positive",
                day.dayEstimatedCostInr() > 0.0
            )
            day.meals.forEach { meal ->
                assertTrue("${meal.mealTitle} should have ingredients", meal.ingredients.isNotEmpty())
                meal.ingredients.forEach { ingredient ->
                    assertTrue(
                        "Ingredient ${ingredient.foodId} must exist in FoodCompositionCatalog",
                        FoodCompositionCatalog.findById(ingredient.foodId) != null
                    )
                }
            }
        }
    }

    @Test
    fun personalSevenDayDietPlan_vegetarian_adaptsProteinAndMeetsGuardrails() {
        val profile = FullHealthProfile(
            core = PlayerProfile(targetCalories = 1950, targetProteinG = 140),
            lifestyle = LifestyleProfile(dietType = DietType.VEGETARIAN.name),
            clinical = ClinicalProfile()
        )

        val plan = PersonalSevenDayDietEngine.buildDefaultSevenDayPlan(profile)

        assertEquals(7, plan.days.size)
        plan.days.forEach { day ->
            assertTrue("${day.dayTitle} veg calories (${day.dayCalories}) must stay <= 2200 kcal", day.dayCalories <= 2200)
            assertTrue("${day.dayTitle} veg protein (${day.dayProteinG}g) should be >= 110g", day.dayProteinG >= 110.0)
            day.meals.flatMap { it.ingredients }.forEach { ing ->
                val lower = ing.foodName.lowercase()
                assertFalse("Vegetarian plan should not contain chicken: ${ing.foodName}", lower.contains("chicken"))
                assertFalse("Vegetarian plan should not contain salmon: ${ing.foodName}", lower.contains("salmon"))
                assertFalse("Vegetarian plan should not contain shrimp: ${ing.foodName}", lower.contains("shrimp"))
                assertFalse("Vegetarian plan should not contain egg: ${ing.foodName}", lower.contains("egg"))
            }
        }
    }

    @Test
    fun personalWorkoutRoutine_matchesExactSevenDayScheduleAndInstructions() {
        val schedule = PersonalWorkoutRoutine.weeklySchedule
        assertEquals(7, schedule.size)

        val expectedCounts = mapOf(
            "Monday" to 6,
            "Tuesday" to 6,
            "Wednesday" to 6,
            "Thursday" to 7,
            "Friday" to 6,
            "Saturday" to 3,
            "Sunday" to 2
        )

        schedule.forEach { day ->
            assertEquals(
                "Exercise count mismatch for ${day.dayName}",
                expectedCounts[day.dayName],
                day.exercises.size
            )
            assertTrue(day.safetyTip.isNotBlank())
            day.exercises.forEach { ex ->
                assertTrue("${ex.name} missing musclesTargeted", ex.musclesTargeted.isNotBlank())
                assertTrue("${ex.name} missing startingPosition", ex.startingPosition.isNotBlank())
                assertTrue("${ex.name} missing stepByStep", ex.stepByStep.isNotEmpty())
                assertTrue("${ex.name} missing correctTechnique", ex.correctTechnique.isNotBlank())
                assertTrue("${ex.name} missing commonMistakes", ex.commonMistakes.isNotBlank())
                assertTrue("${ex.name} must have >= 1 set", ex.sets >= 1)
            }
        }

        val allNames = PersonalWorkoutRoutine.allExercises().map { it.second.name }
        assertTrue(allNames.any { it.contains("Bench Press", ignoreCase = true) })
        assertTrue(allNames.any { it.contains("Pull-ups", ignoreCase = true) })
        assertTrue(allNames.any { it.contains("Barbell Squat", ignoreCase = true) })
        assertTrue(allNames.any { it.contains("Treadmill", ignoreCase = true) })
        assertTrue(allNames.any { it.contains("Burpees", ignoreCase = true) })
        assertTrue(allNames.any { it.contains("HIIT", ignoreCase = true) })
        assertTrue(allNames.any { it.contains("Walking", ignoreCase = true) })
        assertTrue(PersonalWorkoutRoutine.dayFor(7).isRecoveryDay)
    }

    @Test
    fun dailyReminderScheduler_computesExactNextTriggerAndPreferencesRoundTrip() {
        val baseCal = Calendar.getInstance().apply {
            set(Calendar.YEAR, 2026)
            set(Calendar.MONTH, Calendar.JUNE)
            set(Calendar.DAY_OF_MONTH, 10)
            set(Calendar.HOUR_OF_DAY, 10)
            set(Calendar.MINUTE, 15)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val nowMillis = baseCal.timeInMillis

        // Future time today (18:30) should stay on June 10 at 18:30
        val eveningTrigger = DailyReminderScheduler.computeNextTriggerMillis("18:30", nowMillis)
        val eveningCal = Calendar.getInstance().apply { timeInMillis = eveningTrigger }
        assertEquals(10, eveningCal.get(Calendar.DAY_OF_MONTH))
        assertEquals(18, eveningCal.get(Calendar.HOUR_OF_DAY))
        assertEquals(30, eveningCal.get(Calendar.MINUTE))

        // Past time today (08:00) should roll over to June 11 at 08:00
        val morningTrigger = DailyReminderScheduler.computeNextTriggerMillis("08:00", nowMillis)
        val morningCal = Calendar.getInstance().apply { timeInMillis = morningTrigger }
        assertEquals(11, morningCal.get(Calendar.DAY_OF_MONTH))
        assertEquals(8, morningCal.get(Calendar.HOUR_OF_DAY))
        assertEquals(0, morningCal.get(Calendar.MINUTE))

        // Sanitizer & exercise target overrides serialization
        assertEquals("07:45", PreferencesManager.sanitizeTime("07:45", "08:00"))
        assertEquals("08:00", PreferencesManager.sanitizeTime("25:99", "08:00"))

        val overrides = mapOf(
            "mon_bench_press" to ExerciseTargetOverride("mon_bench_press", "30 kg", "10 reps"),
            "wed_barbell_squat" to ExerciseTargetOverride("wed_barbell_squat", "35 kg", "12 reps")
        )
        val encoded = PreferencesManager.encodeExerciseOverrides(overrides)
        val decoded = PreferencesManager.parseExerciseOverrides(encoded)
        assertEquals(overrides, decoded)
    }

    @Test
    fun reminderNotifications_formatsTimeComputesNextCountdownAndChannels() {
        assertEquals("12:05 AM", HealthReminderNotificationHelper.formatDisplayTime12h("00:05"))
        assertEquals("8:00 AM", HealthReminderNotificationHelper.formatDisplayTime12h("08:00"))
        assertEquals("12:00 PM", HealthReminderNotificationHelper.formatDisplayTime12h("12:00"))
        assertEquals("1:30 PM", HealthReminderNotificationHelper.formatDisplayTime12h("13:30"))
        assertEquals("9:30 PM", HealthReminderNotificationHelper.formatDisplayTime12h("21:30"))

        assertEquals(
            HealthReminderNotificationHelper.CHANNEL_MEALS,
            HealthReminderNotificationHelper.channelIdForSlot(DailyReminderSlot.BREAKFAST)
        )
        assertEquals(
            HealthReminderNotificationHelper.CHANNEL_WORKOUTS,
            HealthReminderNotificationHelper.channelIdForSlot(DailyReminderSlot.WORKOUT)
        )
        assertEquals(
            HealthReminderNotificationHelper.CHANNEL_HAIR_CARE,
            HealthReminderNotificationHelper.channelIdForSlot(DailyReminderSlot.HAIR_MORNING)
        )
        assertEquals(
            HealthReminderNotificationHelper.CHANNEL_HAIR_CARE,
            HealthReminderNotificationHelper.channelIdForSlot(DailyReminderSlot.HAIR_ROUTINE)
        )
        assertEquals(
            HealthReminderNotificationHelper.CHANNEL_ID,
            HealthReminderNotificationHelper.channelIdForSlot(DailyReminderSlot.HYDRATION_MIDDAY)
        )

        val morningHairBody = DailyReminderScheduler.bodyForSlot(
            DailyReminderSlot.HAIR_MORNING,
            treatmentsSummary = "Minoxidil 5% • Ketoconazole"
        )
        assertTrue(morningHairBody.contains("Minoxidil 5% • Ketoconazole"))
        assertTrue(morningHairBody.contains("dermatologist-prescribed"))

        val eveningHairBody = DailyReminderScheduler.bodyForSlot(
            DailyReminderSlot.HAIR_ROUTINE,
            treatmentsSummary = "Topical Serum"
        )
        assertTrue(eveningHairBody.contains("Topical Serum"))
        assertEquals(
            DailyReminderSlot.HAIR_MORNING.defaultBody,
            DailyReminderScheduler.bodyForSlot(DailyReminderSlot.HAIR_MORNING, "")
        )

        val nowCal = Calendar.getInstance().apply {
            set(Calendar.YEAR, 2026)
            set(Calendar.MONTH, Calendar.JUNE)
            set(Calendar.DAY_OF_MONTH, 10)
            set(Calendar.HOUR_OF_DAY, 11)
            set(Calendar.MINUTE, 30)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val schedule = ExactReminderSchedule(
            breakfastTime = "08:00",
            lunchTime = "13:00",
            snackTime = "16:30",
            dinnerTime = "20:00",
            workoutTime = "18:00",
            hairMorningTime = "08:30",
            hairRoutineTime = "21:30",
            hydrationEnabled = false
        )
        val activePrefs = NotificationPreferencesDoc(
            masterRemindersEnabled = true,
            mealRemindersEnabled = true,
            workoutRemindersEnabled = true,
            treatmentRemindersEnabled = true,
            hydrationRemindersEnabled = false
        )
        val nextSummary = DailyReminderScheduler.nextUpcomingReminderSummary(
            prefs = activePrefs,
            schedule = schedule,
            nowMillis = nowCal.timeInMillis
        )
        assertNotNull(nextSummary)
        assertTrue("Expected Lunch at 1:00 PM (in 1h 30m) but got $nextSummary", nextSummary!!.contains("Lunch at 1:00 PM"))
        assertTrue("Expected countdown in 1h 30m but got $nextSummary", nextSummary.contains("in 1h 30m"))

        val pausedSummary = DailyReminderScheduler.nextUpcomingReminderSummary(
            prefs = activePrefs.copy(masterRemindersEnabled = false),
            schedule = schedule,
            nowMillis = nowCal.timeInMillis
        )
        assertNull(pausedSummary)
    }

    @Test
    fun aiHealthAssistant_groundsSevenDayPlanPricesAndClinicalSafety() {
        val profile = FullHealthProfile(
            core = PlayerProfile(targetCalories = 1950, targetProteinG = 140),
            lifestyle = LifestyleProfile(dietType = DietType.NON_VEGETARIAN.name),
            clinical = ClinicalProfile()
        )
        val plan = PersonalSevenDayDietEngine.buildDefaultSevenDayPlan(profile)

        val context = AiHealthAssistantService.buildGroundedContextSummary(
            fullProfile = profile,
            todayAggregated = null,
            recentWorkouts = emptyList(),
            recentBodyMetrics = emptyList(),
            latestHairJournal = null,
            activeTreatments = emptyList(),
            activeDietPlan = plan
        )

        assertTrue(context.contains("1950 kcal"))
        assertTrue(context.contains("140 g"))
        assertTrue(context.contains("Active 7-Day Personal Plan"))
        assertTrue(context.contains("VERIFIED CATALOG REFERENCE PRICES"))
        assertTrue("Catalog price references should be populated", context.contains("₹"))
        assertTrue(context.contains("Bench Press"))

        val (safeText, tags) = AiHealthAssistantService.enforceClinicalSafetyOutput(
            "Comparing your latest hairline and crown photo with last month's photograph shows similar visual coverage; continue your dermatologist's minoxidil schedule."
        )
        assertTrue(tags.contains("NON_DIAGNOSTIC_VISUAL_TRACKING"))
        assertTrue(tags.contains("CLINICIAN_REGIMEN_BOUNDARY"))
        assertTrue(safeText.contains("Clinical Reminder:"))
        assertTrue(safeText.contains("Medical Assessment Note:"))
    }
}
