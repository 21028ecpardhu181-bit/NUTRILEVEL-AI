package com.example

import com.example.data.AiHealthAssistantService
import com.example.domain.BiologicalSex
import com.example.domain.ClinicalProfile
import com.example.domain.DailyCheckin
import com.example.domain.FoodLogEntry
import com.example.domain.FullHealthProfile
import com.example.domain.HairJournalEntry
import com.example.domain.HairTreatmentRecord
import com.example.domain.LevelSystem
import com.example.domain.LifestyleProfile
import com.example.domain.MealSlot
import com.example.domain.NutrientEngine
import com.example.domain.NutrientKey
import com.example.domain.PlayerProfile
import com.example.domain.QuestHistoryRecord
import com.example.domain.QuestStatus
import com.example.domain.RpgGamificationEngine
import com.example.domain.RpgQuestCode
import com.example.domain.WorkoutAndAchievementEngine
import com.example.domain.WorkoutFocus
import com.example.domain.WorkoutSessionLog
import com.example.domain.XpEvent
import com.example.domain.XpSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WorkoutQuestAiTest {

    @Test
    fun `MET workout calorie expenditure scales deterministically with weight duration and RPE`() {
        val moderatePushKcal = WorkoutAndAchievementEngine.calculateWorkoutCaloriesBurned(
            focus = WorkoutFocus.UPPER_PUSH,
            weightKg = 74.0,
            durationMinutes = 45,
            rpeScore = 7
        )
        val highIntensityLowerKcal = WorkoutAndAchievementEngine.calculateWorkoutCaloriesBurned(
            focus = WorkoutFocus.LOWER_BODY,
            weightKg = 74.0,
            durationMinutes = 60,
            rpeScore = 9
        )
        assertTrue(moderatePushKcal in 220..360)
        assertTrue(highIntensityLowerKcal > moderatePushKcal)
    }

    @Test
    fun `estimateBodyComposition computes waist-to-height body fat and lean mass accurately`() {
        val (bfMale, leanMale) = WorkoutAndAchievementEngine.estimateBodyComposition(
            weightKg = 75.0,
            heightCm = 178.0,
            waistCm = 80.0,
            sex = BiologicalSex.MALE,
            manualBodyFatPercent = null
        )
        assertTrue(bfMale in 12.0..20.0)
        assertEquals(75.0 * (1.0 - bfMale / 100.0), leanMale, 0.15)

        val (manualBf, manualLean) = WorkoutAndAchievementEngine.estimateBodyComposition(
            weightKg = 70.0,
            heightCm = 175.0,
            waistCm = 78.0,
            sex = BiologicalSex.MALE,
            manualBodyFatPercent = 15.0
        )
        assertEquals(15.0, manualBf, 0.01)
        assertEquals(59.5, manualLean, 0.05)
    }

    @Test
    fun `generatePersonalizedWorkoutProgram adapts exercises for knee back and shoulder limitations`() {
        val fullProfile = FullHealthProfile(
            core = PlayerProfile(userId = "u1", weightKg = 74.0, heightCm = 178.0),
            lifestyle = LifestyleProfile(
                userId = "u1",
                fitnessLevel = "INTERMEDIATE",
                workoutSetting = "GYM",
                availableEquipment = listOf("Dumbbells", "Barbell"),
                weeklyWorkoutDays = 3,
                physicalLimitations = "Left knee soreness and mild rotator cuff shoulder impingement"
            ),
            clinical = ClinicalProfile(userId = "u1")
        )

        val program = WorkoutAndAchievementEngine.generatePersonalizedWorkoutProgram(fullProfile)
        assertEquals(3, program.size)
        val pushDay = program.first { it.focus == WorkoutFocus.UPPER_PUSH }
        val lowerDay = program.first { it.focus == WorkoutFocus.LOWER_BODY }

        assertTrue(pushDay.limitationAdaptationNote.contains("Knee-friendly", ignoreCase = true))
        assertTrue(pushDay.limitationAdaptationNote.contains("Shoulder-safe", ignoreCase = true))
        assertTrue(pushDay.exercises.any { it.name.contains("Neutral-Grip Scapular", ignoreCase = true) })
        assertTrue(lowerDay.exercises.any { it.name.contains("Glute Bridge", ignoreCase = true) })
    }

    @Test
    fun `evaluateAchievements unlocks Phase 7 badges strictly from real user activity`() {
        val uncalibratedProfile = PlayerProfile(userId = "u1", calibrated = false, totalXp = 0)
        val lvl1 = LevelSystem.compute(0)
        val initialAchievements = WorkoutAndAchievementEngine.evaluateAchievements(
            profile = uncalibratedProfile,
            levelInfo = lvl1,
            xpEvents = emptyList(),
            workoutLogsCount = 0,
            hairJournalCount = 0,
            activeTreatmentsCount = 0
        )
        assertTrue(initialAchievements.none { it.isUnlocked })

        val calibratedProfile = PlayerProfile(userId = "u1", calibrated = true, totalXp = 1500)
        val lvl5 = LevelSystem.compute(1500)
        val events = buildList {
            repeat(5) { idx ->
                add(XpEvent(source = XpSource.FOOD_LOG.name, xpDelta = 15, dateKey = "2026-12-0${idx + 1}"))
            }
            repeat(3) { idx ->
                add(XpEvent(source = XpSource.HYDRATION_QUEST.name, xpDelta = 30, dateKey = "2026-12-0${idx + 1}"))
            }
        }
        val activeAchievements = WorkoutAndAchievementEngine.evaluateAchievements(
            profile = calibratedProfile,
            levelInfo = lvl5,
            xpEvents = events,
            workoutLogsCount = 10,
            hairJournalCount = 1,
            activeTreatmentsCount = 1,
            completedQuestsCount = 7
        )
        assertTrue(activeAchievements.first { it.id == "ach_first_healthy_week" }.isUnlocked)
        assertTrue(activeAchievements.first { it.id == "ach_first_10_workouts" }.isUnlocked)
        assertTrue(activeAchievements.first { it.id == "ach_nutrition_consistency" }.isUnlocked)
        assertTrue(activeAchievements.first { it.id == "ach_hydration_streak" }.isUnlocked)
        assertTrue(activeAchievements.first { it.id == "ach_first_monthly_hair_journal" }.isUnlocked)
        assertTrue(activeAchievements.first { it.id == "ach_system_awakened" }.isUnlocked)
        assertTrue(activeAchievements.first { it.id == "ach_clinician_protocol" }.isUnlocked)
        assertFalse(activeAchievements.first { it.id == "ach_30_day_consistency" }.isUnlocked)
    }

    @Test
    fun `Phase 7 LevelSystem maps levels to Solo Leveling RPG titles accurately`() {
        assertEquals("Beginner", LevelSystem.tierTitleForLevel(1))
        assertEquals("Beginner", LevelSystem.tierTitleForLevel(4))
        assertEquals("Health Explorer", LevelSystem.tierTitleForLevel(5))
        assertEquals("Health Explorer", LevelSystem.tierTitleForLevel(9))
        assertEquals("Nutrition Warrior", LevelSystem.tierTitleForLevel(10))
        assertEquals("Nutrition Warrior", LevelSystem.tierTitleForLevel(19))
        assertEquals("Fitness Elite", LevelSystem.tierTitleForLevel(20))
        assertEquals("Fitness Elite", LevelSystem.tierTitleForLevel(29))
        assertEquals("Health Master", LevelSystem.tierTitleForLevel(30))
        assertEquals("Health Master", LevelSystem.tierTitleForLevel(49))
        assertEquals("Legendary", LevelSystem.tierTitleForLevel(50))
        assertEquals("Legendary", LevelSystem.tierTitleForLevel(75))
    }

    @Test
    fun `Phase 7 RpgGamificationEngine computes 5 player attributes and enforces health guardrails and anti-duplication`() {
        val todayKey = "2026-12-08"
        val profile = FullHealthProfile(
            core = PlayerProfile(
                userId = "u1",
                targetCalories = 2200,
                targetProteinG = 120,
                targetWaterMl = 2500
            ),
            lifestyle = LifestyleProfile(userId = "u1"),
            clinical = ClinicalProfile(userId = "u1")
        )
        val breakfastEntry = FoodLogEntry(
            id = "f1",
            dateKey = todayKey,
            mealSlot = MealSlot.BREAKFAST.name,
            foodName = "Masala Oats with Guava Fruit",
            calories = 380,
            proteinG = 18.0,
            scaledNutrients = mapOf(
                NutrientKey.CALORIES.key to 380.0,
                NutrientKey.PROTEIN.key to 18.0,
                NutrientKey.VITAMIN_C.key to 48.0
            )
        )
        val lunchEntry = FoodLogEntry(
            id = "f2",
            dateKey = todayKey,
            mealSlot = MealSlot.LUNCH.name,
            foodName = "Grilled Chicken Breast with Palak Spinach Sabzi",
            calories = 960,
            proteinG = 95.0,
            scaledNutrients = mapOf(
                NutrientKey.CALORIES.key to 960.0,
                NutrientKey.PROTEIN.key to 95.0,
                NutrientKey.DIETARY_FIBER.key to 14.0
            )
        )
        val todayEntries = listOf(breakfastEntry, lunchEntry)
        val aggregated = NutrientEngine.aggregateFoodEntries(todayEntries)

        val safeCheckin = DailyCheckin(
            dateKey = todayKey,
            waterMl = 2600,
            sleepHours = 7.5,
            energyScore = 8,
            hydrationQuestDone = true,
            readinessQuestDone = true,
            hairProtocolCheckDone = true
        )
        val safeWorkouts = listOf(
            WorkoutSessionLog(
                id = "w1",
                dateKey = todayKey,
                workoutTitle = "Upper Body Push",
                durationMinutes = 50,
                totalSetsCompleted = 14
            )
        )
        val activeTreatment = listOf(
            HairTreatmentRecord(
                id = "t1",
                productName = "Minichek-F 5% minoxidil",
                completedDates = listOf(todayKey)
            )
        )

        // 1. Verify all 5 RPG attributes are calculated within 10..100
        val attributes = RpgGamificationEngine.computePlayerAttributes(
            fullProfile = profile,
            levelInfo = LevelSystem.compute(800),
            todayEntries = todayEntries,
            todayAggregated = aggregated,
            sevenDayLogsByDate = mapOf(todayKey to todayEntries),
            todayCheckin = safeCheckin,
            workoutLogs = safeWorkouts,
            hairJournalEntries = listOf(HairJournalEntry(dateKey = todayKey)),
            hairTreatments = activeTreatment,
            questHistory = emptyList()
        )
        assertTrue(attributes.nutrition > 20)
        assertTrue(attributes.strength > 15)
        assertTrue(attributes.endurance > 25)
        assertTrue(attributes.recovery > 35)
        assertTrue(attributes.hairCareConsistency > 25)

        // 2. Verify all 8 daily missions validate when healthy requirements are met
        val evaluatedHealthy = RpgGamificationEngine.evaluateDailyMissions(
            todayDateKey = todayKey,
            fullProfile = profile,
            todayEntries = todayEntries,
            todayAggregated = aggregated,
            todayCheckin = safeCheckin,
            workoutLogs = safeWorkouts,
            hairTreatments = activeTreatment,
            questHistory = emptyList()
        )
        assertEquals(8, evaluatedHealthy.size)
        assertTrue(evaluatedHealthy.all { it.canClaimXpNow })

        // 3. Anti-duplication check: once a quest is recorded in questHistory, canClaimXpNow becomes false
        val completedBreakfastRecord = QuestHistoryRecord(
            id = RpgGamificationEngine.deterministicRecordId(todayKey, RpgQuestCode.COMPLETE_BREAKFAST),
            userId = "u1",
            periodKey = todayKey,
            questCode = RpgQuestCode.COMPLETE_BREAKFAST.name,
            status = QuestStatus.COMPLETED.name,
            xpAwarded = 25
        )
        val evaluatedAfterClaim = RpgGamificationEngine.evaluateDailyMissions(
            todayDateKey = todayKey,
            fullProfile = profile,
            todayEntries = todayEntries,
            todayAggregated = aggregated,
            todayCheckin = safeCheckin,
            workoutLogs = safeWorkouts,
            hairTreatments = activeTreatment,
            questHistory = listOf(completedBreakfastRecord)
        )
        val breakfastMission = evaluatedAfterClaim.first { it.code == RpgQuestCode.COMPLETE_BREAKFAST }
        assertEquals(QuestStatus.COMPLETED, breakfastMission.status)
        assertFalse(breakfastMission.canClaimXpNow)

        // 4. Health safety guardrail check: severe calorie restriction (< 1,200 kcal) or overtraining (> 180 min) blocks XP claim
        val restrictedEntry = listOf(
            FoodLogEntry(
                id = "f_low",
                dateKey = todayKey,
                mealSlot = MealSlot.LUNCH.name,
                foodName = "Whey Isolate Shake",
                calories = 600,
                proteinG = 115.0,
                scaledNutrients = mapOf(
                    NutrientKey.CALORIES.key to 600.0,
                    NutrientKey.PROTEIN.key to 115.0
                )
            )
        )
        val overtrainingWorkouts = listOf(
            WorkoutSessionLog(
                id = "w_over",
                dateKey = todayKey,
                workoutTitle = "Extreme Marathon Session",
                durationMinutes = 210
            )
        )
        val evaluatedUnsafe = RpgGamificationEngine.evaluateDailyMissions(
            todayDateKey = todayKey,
            fullProfile = profile,
            todayEntries = restrictedEntry,
            todayAggregated = NutrientEngine.aggregateFoodEntries(restrictedEntry),
            todayCheckin = safeCheckin.copy(sleepHours = 4.5),
            workoutLogs = overtrainingWorkouts,
            hairTreatments = emptyList(),
            questHistory = emptyList()
        )
        val proteinMission = evaluatedUnsafe.first { it.code == RpgQuestCode.MEET_PROTEIN_TARGET }
        val workoutMission = evaluatedUnsafe.first { it.code == RpgQuestCode.COMPLETE_WORKOUT }
        val sleepMission = evaluatedUnsafe.first { it.code == RpgQuestCode.CONSISTENT_SLEEP_SCHEDULE }
        assertFalse(proteinMission.healthyGuardrailPassed)
        assertFalse(proteinMission.canClaimXpNow)
        assertFalse(workoutMission.healthyGuardrailPassed)
        assertFalse(workoutMission.canClaimXpNow)
        assertFalse(sleepMission.healthyGuardrailPassed)
        assertFalse(sleepMission.canClaimXpNow)
    }

    @Test
    fun `AI assistant context grounding and clinical safety guardrails enforce non-prescriptive boundaries`() {
        assertEquals(9, AiHealthAssistantService.canonicalExampleQuestions.size)
        assertTrue(AiHealthAssistantService.canonicalExampleQuestions.contains("What should I eat today?"))
        assertTrue(AiHealthAssistantService.canonicalExampleQuestions.contains("How much protein have I consumed?"))
        assertTrue(AiHealthAssistantService.canonicalExampleQuestions.contains("Suggest an affordable high-protein dinner."))
        assertTrue(AiHealthAssistantService.canonicalExampleQuestions.contains("Which nutrients am I not getting enough of?"))
        assertTrue(AiHealthAssistantService.canonicalExampleQuestions.contains("Suggest a vegetarian alternative to eggs."))
        assertTrue(AiHealthAssistantService.canonicalExampleQuestions.contains("Summarize my last seven days of workouts."))
        assertTrue(AiHealthAssistantService.canonicalExampleQuestions.contains("Compare my latest hair photographs with the previous month."))
        assertTrue(AiHealthAssistantService.canonicalExampleQuestions.contains("Prepare a weekly grocery list."))
        assertTrue(AiHealthAssistantService.canonicalExampleQuestions.contains("Help me understand my ferritin result."))

        val fullProfile = FullHealthProfile(
            core = PlayerProfile(
                userId = "u1",
                displayName = "Sung Jinwoo",
                weightKg = 74.0,
                heightCm = 178.0,
                targetCalories = 2400,
                targetProteinG = 148
            ),
            lifestyle = LifestyleProfile(
                userId = "u1",
                dietType = "VEGETARIAN",
                regionalCuisine = "Indian",
                dailyFoodBudget = "Affordable",
                weeklyWorkoutDays = 4
            ),
            clinical = ClinicalProfile(
                userId = "u1",
                labResultsSummary = "Serum Ferritin: 34 ng/mL, 25(OH) Vitamin D: 22 ng/mL",
                confirmedDeficiencies = listOf("VITAMIN D")
            )
        )

        val todayFood = listOf(
            FoodLogEntry(
                id = "f1",
                dateKey = "2026-12-08",
                mealSlot = MealSlot.BREAKFAST.name,
                foodName = "Moong Dal Chilla with Paneer",
                portionGrams = 220.0,
                calories = 420,
                proteinG = 28.0,
                scaledNutrients = mapOf(
                    NutrientKey.CALORIES.key to 420.0,
                    NutrientKey.PROTEIN.key to 28.0,
                    NutrientKey.IRON.key to 4.2
                )
            )
        )

        val hairEntries = listOf(
            HairJournalEntry(
                dateKey = "2026-12-08",
                hairlineVisualScore = 4,
                crownVisualScore = 4,
                densityAppearanceScore = 4,
                generalNotes = "Reduced shedding after 4 weeks"
            ),
            HairJournalEntry(
                dateKey = "2026-11-08",
                hairlineVisualScore = 3,
                crownVisualScore = 3,
                densityAppearanceScore = 3,
                generalNotes = "Baseline photograph"
            )
        )

        val contextSummary = AiHealthAssistantService.buildGroundedContextSummary(
            fullProfile = fullProfile,
            todayAggregated = NutrientEngine.aggregateFoodEntries(todayFood),
            recentWorkouts = listOf(
                WorkoutSessionLog(
                    dateKey = "2026-12-08",
                    workoutTitle = "Day 1 • Upper Body Push",
                    durationMinutes = 45,
                    totalSetsCompleted = 14,
                    totalVolumeKg = 2450.0,
                    estimatedCaloriesBurned = 310
                )
            ),
            recentBodyMetrics = emptyList(),
            latestHairJournal = hairEntries.first(),
            activeTreatments = listOf(
                HairTreatmentRecord(
                    productName = "Minichek-F 5% minoxidil",
                    prescribedFrequency = "Once daily",
                    weeklyTargetDoses = 7,
                    completedDates = listOf("2026-12-08")
                )
            ),
            todayEntries = todayFood,
            sevenDayLogsByDate = mapOf("2026-12-08" to todayFood),
            allHairJournalEntries = hairEntries
        )

        assertTrue(contextSummary.contains("Sung Jinwoo"))
        assertTrue(contextSummary.contains("VEGETARIAN"))
        assertTrue(contextSummary.contains("Affordable"))
        assertTrue(contextSummary.contains("Moong Dal Chilla with Paneer"))
        assertTrue(contextSummary.contains("Serum Ferritin: 34 ng/mL"))
        assertTrue(contextSummary.contains("Minichek-F 5% minoxidil"))
        assertTrue(contextSummary.contains("Day 1 • Upper Body Push"))
        assertTrue(contextSummary.contains("2026-11-08"))

        val (safeText, tags) = AiHealthAssistantService.enforceClinicalSafetyOutput(
            "Your clinician-entered Minichek-F 5% minoxidil regimen, hairline photograph comparison, and ferritin blood test results are logged."
        )
        assertTrue(safeText.contains("Clinical Reminder:"))
        assertTrue(safeText.contains("Evidence Note:"))
        assertTrue(safeText.contains("Medical Assessment Note:"))
        assertTrue(tags.contains("CLINICIAN_REGIMEN_BOUNDARY"))
        assertTrue(tags.contains("LAB_VERIFICATION_REQUIRED"))
        assertTrue(tags.contains("NON_DIAGNOSTIC_VISUAL_TRACKING"))
    }

    @Test
    fun `Phase 9 AnalyticsAndPlanningEngine derives Daily Weekly and Monthly reports strictly from real logs and generates Smart Grocery lists`() {
        val todayKey = "2026-12-08"
        val profile = FullHealthProfile(
            core = PlayerProfile(
                userId = "u1",
                country = "India",
                weightKg = 74.0,
                targetCalories = 2200,
                targetProteinG = 130,
                targetCarbsG = 240,
                targetFatG = 65,
                targetWaterMl = 2500
            ),
            lifestyle = LifestyleProfile(
                userId = "u1",
                dietType = "VEGETARIAN",
                weeklyWorkoutDays = 4
            ),
            clinical = ClinicalProfile(userId = "u1")
        )

        val entries = listOf(
            FoodLogEntry(
                id = "f1",
                dateKey = todayKey,
                mealSlot = MealSlot.BREAKFAST.name,
                foodName = "Paneer Bhurji",
                calories = 520,
                proteinG = 32.0,
                scaledNutrients = mapOf(
                    NutrientKey.CALORIES.key to 520.0,
                    NutrientKey.PROTEIN.key to 32.0,
                    NutrientKey.CARBS.key to 18.0,
                    NutrientKey.TOTAL_FAT.key to 34.0,
                    NutrientKey.IRON.key to 3.2
                )
            ),
            FoodLogEntry(
                id = "f2",
                dateKey = todayKey,
                mealSlot = MealSlot.LUNCH.name,
                foodName = "Moong Dal with Brown Rice",
                calories = 680,
                proteinG = 26.0,
                scaledNutrients = mapOf(
                    NutrientKey.CALORIES.key to 680.0,
                    NutrientKey.PROTEIN.key to 26.0,
                    NutrientKey.CARBS.key to 110.0,
                    NutrientKey.TOTAL_FAT.key to 12.0,
                    NutrientKey.IRON.key to 4.8
                )
            )
        )
        val aggregated = NutrientEngine.aggregateFoodEntries(entries)
        val checkin = DailyCheckin(dateKey = todayKey, waterMl = 2000)
        val workouts = listOf(
            WorkoutSessionLog(
                id = "w1",
                dateKey = todayKey,
                workoutTitle = "Upper Body Push",
                durationMinutes = 50,
                totalSetsCompleted = 15,
                totalVolumeKg = 2800.0,
                estimatedCaloriesBurned = 340
            )
        )

        // 1. Daily Report
        val daily = com.example.domain.AnalyticsAndPlanningEngine.buildDailyReport(
            todayDateKey = todayKey,
            fullProfile = profile,
            todayEntries = entries,
            todayAggregated = aggregated,
            todayCheckin = checkin,
            workoutLogs = workouts
        )
        assertEquals(1200, daily.caloriesConsumed)
        assertEquals(58.0, daily.proteinConsumedG, 0.01)
        assertEquals(2000, daily.waterConsumedMl)
        assertEquals(listOf(MealSlot.BREAKFAST, MealSlot.LUNCH), daily.completedMealSlots)
        assertTrue(daily.workoutCompletedToday)
        assertEquals(50, daily.todayWorkoutMinutes)

        // 2. Weekly Report
        val bodyMetrics = listOf(
            com.example.domain.BodyMetricLog(dateKey = "2026-12-08", weightKg = 73.2, waistCm = 79.0, bodyFatPercent = 15.2, leanMassKg = 62.1),
            com.example.domain.BodyMetricLog(dateKey = "2026-12-01", weightKg = 74.0, waistCm = 80.5, bodyFatPercent = 16.0, leanMassKg = 62.16)
        )
        val weekly = com.example.domain.AnalyticsAndPlanningEngine.buildWeeklyReport(
            fullProfile = profile,
            todayEntries = entries,
            sevenDayLogsByDate = mapOf(todayKey to entries),
            workoutLogs = workouts,
            bodyMetrics = bodyMetrics,
            questHistory = listOf(
                QuestHistoryRecord(
                    id = "2026-12-08_COMPLETE_BREAKFAST",
                    periodKey = todayKey,
                    questCode = RpgQuestCode.COMPLETE_BREAKFAST.name,
                    status = QuestStatus.COMPLETED.name,
                    xpAwarded = 25
                )
            )
        )
        assertEquals(1, weekly.activeNutritionDaysCount)
        assertEquals(1200, weekly.averageCaloriesPerActiveDay)
        assertEquals(58.0, weekly.averageProteinPerActiveDayG, 0.01)
        assertEquals(-0.8, weekly.weightDeltaKg, 0.01)
        val ironStat = weekly.micronutrientStats.first { it.key == NutrientKey.IRON }
        assertEquals(8.0, ironStat.dailyAverageValue ?: 0.0, 0.01)

        // 3. Monthly Report
        val monthly = com.example.domain.AnalyticsAndPlanningEngine.buildMonthlyReport(
            fullProfile = profile,
            todayEntries = entries,
            sevenDayLogsByDate = mapOf(todayKey to entries),
            workoutLogs = workouts,
            bodyMetrics = bodyMetrics,
            hairJournalEntries = listOf(
                HairJournalEntry(dateKey = "2026-11-08", hairlineVisualScore = 3, crownVisualScore = 3),
                HairJournalEntry(dateKey = "2026-12-08", hairlineVisualScore = 4, crownVisualScore = 4)
            ),
            hairTreatments = listOf(
                HairTreatmentRecord(
                    productName = "Minichek-F 5% minoxidil",
                    weeklyTargetDoses = 7,
                    completedDates = (1..14).map { "2026-12-%02d".format(it) }
                )
            ),
            xpEvents = emptyList(),
            questHistory = emptyList()
        )
        assertEquals(-0.8, monthly.weightChangeKg, 0.01)
        assertEquals(-1.5, monthly.waistChangeCm ?: 0.0, 0.01)
        assertEquals(2, monthly.hairJournalTimeline.size)
        assertEquals(50, monthly.overallTreatmentAdherencePercent)

        // 4. Smart Grocery List generation from Meal Plan
        val plan = com.example.domain.ComputedDietPlan(
            planMode = com.example.domain.MealPlanMode.DAILY,
            focusPreset = com.example.domain.DietPlanPreset.HIGH_PROTEIN,
            safeDailyCalorieTarget = 2100,
            aiCoachSummary = "High-protein vegetarian plan",
            safetyNotice = "Deterministic ICMR-NIN nutrients",
            days = listOf(
                com.example.domain.PlannedDayPlan(
                    dayIndex = 1,
                    dayTitle = "Day 1",
                    meals = listOf(
                        com.example.domain.PlannedMealSlot(
                            slot = MealSlot.LUNCH,
                            mealTitle = "Paneer & Moong Dal Bowl",
                            rationale = "Complete amino acids",
                            ingredients = listOf(
                                com.example.domain.PlannedMealIngredient(
                                    foodId = "icmr_paneer_bhurji",
                                    foodName = "Paneer Bhurji",
                                    sourceLabel = "ICMR-NIN",
                                    portionGrams = 150.0,
                                    householdNote = "1 bowl (150 g)",
                                    scaledNutrients = emptyMap(),
                                    dataConfidenceNote = "Verified"
                                )
                            ),
                            affordableSwapSuggestion = "Roasted Chana Sattu"
                        )
                    )
                )
            )
        )
        val groceryList = com.example.domain.AnalyticsAndPlanningEngine.generateSmartGroceryList(
            userId = "u1",
            fullProfile = profile,
            activeDietPlan = plan
        )
        assertEquals(1, groceryList.size)
        val paneerGrocery = groceryList.first()
        assertEquals("Paneer Bhurji", paneerGrocery.foodName)
        assertEquals(150.0, paneerGrocery.dailyQuantityGrams, 0.01)
        assertEquals(1050.0, paneerGrocery.weeklyQuantityGrams, 0.01)
        assertTrue(paneerGrocery.costSupported)
        assertTrue(paneerGrocery.estimatedWeeklyCost > 0.0)

        // 5. Notification preference respect check
        val enabledPrefs = com.example.domain.NotificationPreferencesDoc(
            masterRemindersEnabled = true,
            mealRemindersEnabled = true,
            treatmentRemindersEnabled = false
        )
        assertTrue(com.example.core.HealthReminderNotificationHelper.isCategoryEnabled(enabledPrefs, com.example.domain.ReminderCategory.MEAL))
        assertFalse(com.example.core.HealthReminderNotificationHelper.isCategoryEnabled(enabledPrefs, com.example.domain.ReminderCategory.TREATMENT))
        val mutedMaster = enabledPrefs.copy(masterRemindersEnabled = false)
        assertFalse(com.example.core.HealthReminderNotificationHelper.isCategoryEnabled(mutedMaster, com.example.domain.ReminderCategory.MEAL))
    }
}
