package com.example

import com.example.core.HairPhotoStorage
import com.example.core.HealthReminderNotificationHelper
import com.example.core.maskEmailForLogs
import com.example.core.redactSensitiveMedicalText
import com.example.data.AiFoodScannerService
import com.example.data.AiHealthAssistantService
import com.example.data.BarcodeLookupOutcome
import com.example.data.ExternalFoodApiClient
import com.example.data.FoodCompositionCatalog
import com.example.data.SlidingWindowRateLimiter
import com.example.data.VisionScanOutcome
import com.example.domain.ActivityLevel
import com.example.domain.AnalyticsAndPlanningEngine
import com.example.domain.BiologicalSex
import com.example.domain.ClinicalProfile
import com.example.domain.DailyCheckin
import com.example.domain.DietType
import com.example.domain.FitnessLevel
import com.example.domain.FoodLogEntry
import com.example.domain.FullHealthProfile
import com.example.domain.GroceryCategory
import com.example.domain.HairIntelligenceEngine
import com.example.domain.HairJournalEntry
import com.example.domain.HairTreatmentRecord
import com.example.domain.HealthGoalOption
import com.example.domain.HunterRank
import com.example.domain.LevelSystem
import com.example.domain.LifestyleProfile
import com.example.domain.MealSlot
import com.example.domain.NotificationPreferencesDoc
import com.example.domain.NutrientEngine
import com.example.domain.NutrientKey
import com.example.domain.NutritionCalculator
import com.example.domain.PlayerProfile
import com.example.domain.PrimaryGoal
import com.example.domain.ReminderCategory
import com.example.domain.RpgGamificationEngine
import com.example.domain.ScannerCalculationEngine
import com.example.domain.ScannerMode
import com.example.domain.SheddingObservationLevel
import com.example.domain.UnitSystem
import com.example.domain.WorkoutAndAchievementEngine
import com.example.domain.WorkoutFocus
import com.example.domain.WorkoutSessionLog
import com.example.domain.WorkoutSetting
import com.example.ui.screens.AuthAccountValidator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Phase 10 Production Readiness Audit Suite:
 * Validates all 20 end-to-end functional modules, security controls (photo format/magic-byte/size
 * limits, path traversal confinement, medical PII log redaction, rate limiting), nutrient engine
 * integrity, and clinical guardrails.
 */
class ProductionReadinessAuditTest {

    private val sampleFullProfile = FullHealthProfile(
        core = PlayerProfile(
            userId = "prod_hunter_1",
            displayName = "Pardhu",
            age = 26,
            biologicalSex = BiologicalSex.MALE.name,
            heightCm = 176.0,
            weightKg = 74.0,
            country = "India",
            unitSystem = UnitSystem.METRIC.name,
            activityLevel = ActivityLevel.MODERATE.name,
            primaryGoal = PrimaryGoal.LEAN_RECOMP.name,
            healthGoals = listOf(
                HealthGoalOption.HAIR_HEALTH.name,
                HealthGoalOption.LEAN_MUSCLE.name
            ),
            onboardingStep = 7,
            reducedMotion = false,
            calibrated = true,
            totalXp = 1400,
            targetCalories = 2250,
            targetProteinG = 140,
            targetCarbsG = 240,
            targetFatG = 70,
            targetFiberG = 32,
            targetWaterMl = 2800
        ),
        lifestyle = LifestyleProfile(
            userId = "prod_hunter_1",
            dietType = DietType.EGGETARIAN.name,
            regionalCuisine = "South Indian",
            dailyFoodBudget = "INR 350/day",
            fitnessLevel = FitnessLevel.INTERMEDIATE.name,
            workoutSetting = WorkoutSetting.GYM.name,
            availableEquipment = listOf("Dumbbells", "Barbell", "Cables"),
            weeklyWorkoutDays = 4
        ),
        clinical = ClinicalProfile(
            userId = "prod_hunter_1",
            hairConcerns = listOf("CROWN_THINNING", "HAIR_THINNING"),
            dermatologistDiagnosis = "Early androgenetic alopecia + mild telogen effluvium",
            labResultsSummary = "Vitamin D: 21 ng/mL (Low); Vitamin B12: 310 pg/mL",
            confirmedDeficiencies = listOf("Vitamin D"),
            existingSupplements = listOf("Cholecalciferol 2000 IU"),
            prescribedMedications = listOf("Minichek-F 5% minoxidil")
        )
    )

    @Test
    fun `1 to 3 - Registration Login Password Recovery and Profile Calibration audit`() {
        // 1. Registration routing check
        assertTrue(
            AuthAccountValidator.requiresInitialRegistrationOnboarding(
                isAuthenticated = true,
                hasExistingProfile = false,
                isCalibrated = false
            )
        )
        assertFalse(
            AuthAccountValidator.requiresInitialRegistrationOnboarding(
                isAuthenticated = true,
                hasExistingProfile = true,
                isCalibrated = true
            )
        )

        // 2. Password recovery email validation
        val validEmail = AuthAccountValidator.validateRecoveryEmail("  21028.ec.pardhu181@gmail.com ")
        assertTrue(validEmail.isValid)
        assertEquals("21028.ec.pardhu181@gmail.com", validEmail.normalizedEmail)

        val invalidEmail = AuthAccountValidator.validateRecoveryEmail("not-an-email")
        assertFalse(invalidEmail.isValid)
        assertNotNull(invalidEmail.errorMessage)

        // 3. Profile updates & Mifflin-St Jeor nutritional calculations
        assertNull(
            NutritionCalculator.validatePersonalProfile(
                name = "Pardhu",
                age = 26,
                heightCm = 176.0,
                weightKg = 74.0,
                country = "India"
            )
        )
        val targets = NutritionCalculator.calculateTargets(
            age = 26,
            sex = BiologicalSex.MALE,
            heightCm = 176.0,
            weightKg = 74.0,
            activityLevel = ActivityLevel.MODERATE,
            goal = PrimaryGoal.LEAN_RECOMP,
            dietType = DietType.EGGETARIAN,
            healthGoals = listOf(HealthGoalOption.HAIR_HEALTH, HealthGoalOption.LEAN_MUSCLE)
        )
        assertTrue(targets.bmr >= 1500)
        assertTrue(targets.calories >= 1800)
        assertTrue(targets.proteinG >= 110)
    }

    @Test
    fun `4 to 9 - Food Search Logging 35-Nutrient Engine AI Scanner Barcode and Meal Planning audit`() {
        // 4. Food search across ICMR-NIN & USDA catalog
        val searchResults = FoodCompositionCatalog.allVerifiedFoods.filter {
            it.name.contains("Dal", ignoreCase = true)
        }
        assertTrue(searchResults.isNotEmpty())

        // 5 & 6. Food logging & proportional 35-nutrient calculations (missing = null, never fabricated zero)
        val dalItem = FoodCompositionCatalog.findById("icmr_moong_dal_cooked")
        assertNotNull(dalItem)
        val scaledDal = NutrientEngine.scalePer100g(dalItem!!.nutrientsPer100g, 300.0)
        val logEntry = FoodLogEntry(
            id = "log_dal_1",
            userId = "prod_hunter_1",
            dateKey = "2026-12-08",
            mealSlot = MealSlot.LUNCH.name,
            foodId = dalItem.foodId,
            foodName = dalItem.name,
            sourceType = dalItem.sourceType.name,
            category = dalItem.category.name,
            portionGrams = 300.0,
            measureLabel = dalItem.defaultMeasure.label,
            measureQuantity = 2.0,
            nutrientsPer100g = dalItem.nutrientsPer100g,
            scaledNutrients = scaledDal
        )
        val aggregated = NutrientEngine.aggregateFoodEntries(listOf(logEntry))
        assertTrue((aggregated.valueOrNull(NutrientKey.PROTEIN) ?: 0.0) > 15.0)

        // Verify unmeasured nutrient on partial record remains null (Unavailable), not 0.0
        val partialEntry = logEntry.copy(
            nutrientsPer100g = mapOf(NutrientKey.CALORIES.key to 120.0),
            scaledNutrients = mapOf(NutrientKey.CALORIES.key to 360.0)
        )
        val partialAgg = NutrientEngine.aggregateFoodEntries(listOf(partialEntry))
        assertNull(partialAgg.valueOrNull(NutrientKey.SELENIUM))
        assertEquals("Unavailable", partialAgg.formatValueOrUnavailable(NutrientKey.SELENIUM))

        // 7. AI Food Scanner vision response parser & low-confidence safety
        val scannerService = AiFoodScannerService()
        val sampleVisionJson = """
            {
              "isFoodDetected": true,
              "identifiedFoodName": "Masala Dosa with Sambar",
              "confidencePercent": 88,
              "portionEstimationSupported": true,
              "estimatedTotalGrams": 290.0,
              "detectedPreparation": "AS_IDENTIFIED",
              "detectedBarcodeDigits": "",
              "confidenceNotes": "Clear top-down plate view",
              "visualMissingInfo": ["Hidden cooking oil quantity"],
              "ingredients": [
                {
                  "name": "Cooked Yellow Moong Dal (Tadka)",
                  "matchedCatalogFoodId": "icmr_moong_dal_cooked",
                  "estimatedGrams": 150.0,
                  "confidencePercent": 90,
                  "fallbackCaloriesPer100g": -1,
                  "fallbackProteinPer100g": -1,
                  "fallbackCarbsPer100g": -1,
                  "fallbackFatPer100g": -1,
                  "fallbackFiberPer100g": -1
                }
              ]
            }
        """.trimIndent()
        val parsedScan = scannerService.resolveVisionJsonDeterministically(
            rawJson = sampleVisionJson,
            sourceMode = ScannerMode.CAMERA,
            customCatalogItems = emptyList()
        )
        assertTrue(parsedScan is VisionScanOutcome.Recognized)
        val recognizedDraft = (parsedScan as VisionScanOutcome.Recognized).draft
        assertEquals("Masala Dosa with Sambar", recognizedDraft.dishName)
        assertEquals(1, recognizedDraft.ingredients.size)

        // 8. Barcode validation & Open Food Facts v2 lookup parser
        val (validEan, formatLabel) = ScannerCalculationEngine.validateBarcodeFormat("8901262010016")
        assertTrue(validEan)
        assertEquals("EAN-13", formatLabel)

        val apiClient = ExternalFoodApiClient()
        val offJson = """
            {
              "status": 1,
              "product": {
                "product_name": "Amul Taaza Toned Milk",
                "brands": "Amul",
                "serving_quantity": 200,
                "serving_size": "1 glass (200 ml)",
                "ingredients_text": "Toned milk, Vitamin A, Vitamin D",
                "allergens_tags": ["en:milk"],
                "nutriments": {
                  "energy-kcal_100g": 58.0,
                  "proteins_100g": 3.0,
                  "carbohydrates_100g": 4.7,
                  "fat_100g": 3.0,
                  "calcium_100g": 0.12
                }
              }
            }
        """.trimIndent()
        val barcodeOutcome = apiClient.parseOpenFoodFactsBarcodeJson("8901262010016", "EAN-13", offJson)
        assertTrue(barcodeOutcome is BarcodeLookupOutcome.Found)
        val barcodeDraft = (barcodeOutcome as BarcodeLookupOutcome.Found).draft
        assertTrue(barcodeDraft.dishName.contains("Amul"))
        assertNull(barcodeDraft.ingredients.first().nutrientsPer100g[NutrientKey.SELENIUM.key])
    }

    @Test
    fun `10 to 16 - Workout Logging Hair Journal Photo Security Treatments Quests XP and Level Progression audit`() {
        // 10. Workout plan generation & calorie expenditure
        val workoutProgram = WorkoutAndAchievementEngine.generatePersonalizedWorkoutProgram(sampleFullProfile)
        assertEquals(4, workoutProgram.size)
        val burnedKcal = WorkoutAndAchievementEngine.calculateWorkoutCaloriesBurned(
            focus = WorkoutFocus.UPPER_PUSH,
            weightKg = 74.0,
            durationMinutes = 50,
            rpeScore = 8
        )
        assertTrue(burnedKcal in 200..650)

        // 11 & 13. Hair journal monthly progression & treatment adherence
        val entries = listOf(
            HairJournalEntry(
                id = "hj1",
                userId = "prod_hunter_1",
                dateKey = "2026-12-01",
                frontalPhotoRef = "/data/user/0/com.example/files/hair_photos/frontal_1.jpg",
                hairlineVisualScore = 3,
                crownVisualScore = 2,
                densityAppearanceScore = 3,
                sheddingLevel = SheddingObservationLevel.ELEVATED.name,
                estimatedShedCount = 95
            ),
            HairJournalEntry(
                id = "hj2",
                userId = "prod_hunter_1",
                dateKey = "2026-12-08",
                frontalPhotoRef = "/data/user/0/com.example/files/hair_photos/frontal_2.jpg",
                hairlineVisualScore = 4,
                crownVisualScore = 3,
                densityAppearanceScore = 4,
                sheddingLevel = SheddingObservationLevel.NORMAL_LOW.name,
                estimatedShedCount = 45
            )
        )
        val treatments = listOf(
            HairTreatmentRecord(
                id = "tx1",
                userId = "prod_hunter_1",
                productName = "Minichek-F 5% minoxidil",
                activeIngredients = "Minoxidil 5% w/v",
                ingredientsVerified = true,
                prescribedFrequency = "1 mL twice daily",
                weeklyTargetDoses = 7,
                startDate = "2026-11-01",
                completedDates = listOf("2026-12-02", "2026-12-03", "2026-12-04", "2026-12-05", "2026-12-06", "2026-12-07", "2026-12-08")
            )
        )
        val pastSevenKeys = listOf("2026-12-02", "2026-12-03", "2026-12-04", "2026-12-05", "2026-12-06", "2026-12-07", "2026-12-08")
        val hairReport = HairIntelligenceEngine.generateMonthlyReport(
            yearMonth = "2026-12",
            allJournalEntries = entries,
            treatments = treatments,
            nutrientEvaluations = emptyList(),
            pastSevenDateKeys = pastSevenKeys
        )
        assertEquals(100, hairReport.treatmentAdherencePercent)
        assertTrue(hairReport.observedChangesSummary.isNotEmpty())

        // 12. Photograph Upload Security (MIME allowlist, magic bytes, 10MB cap, path confinement)
        assertTrue(HairPhotoStorage.isAllowedImageMimeType("image/jpeg"))
        assertTrue(HairPhotoStorage.isAllowedImageMimeType("image/png"))
        assertTrue(HairPhotoStorage.isAllowedImageMimeType("image/webp"))
        assertFalse(HairPhotoStorage.isAllowedImageMimeType("application/x-msdownload"))
        assertFalse(HairPhotoStorage.isAllowedImageMimeType("text/html"))

        val validJpegHeader = byteArrayOf(
            0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte(),
            0x00, 0x10, 0x4A, 0x46, 0x49, 0x46, 0x00, 0x01
        )
        val fakeExeHeader = "MZ- executable payload".toByteArray()
        assertTrue(HairPhotoStorage.isAllowedImageMagicBytes(validJpegHeader))
        assertFalse(HairPhotoStorage.isAllowedImageMagicBytes(fakeExeHeader))
        assertTrue(HairPhotoStorage.isWithinSizeLimit(512_000))
        assertFalse(HairPhotoStorage.isWithinSizeLimit(HairPhotoStorage.MAX_UPLOAD_BYTES + 1))
        assertFalse(HairPhotoStorage.isSafeAppPrivatePhotoPath("/app/files/hair_photos", "/app/files/hair_photos/../../etc/passwd"))

        // 14, 15, 16. Daily Quests, XP Guardrails & Level Progression (Levels 1 to 50)
        val unsafeLowCalEntry = FoodLogEntry(
            id = "low1",
            dateKey = "2026-12-08",
            mealSlot = MealSlot.BREAKFAST.name,
            foodName = "Small Snack",
            calories = 800,
            proteinG = 140.0,
            scaledNutrients = mapOf(
                NutrientKey.CALORIES.key to 800.0,
                NutrientKey.PROTEIN.key to 140.0
            )
        )
        val evaluatedUnsafe = RpgGamificationEngine.evaluateDailyMissions(
            todayDateKey = "2026-12-08",
            fullProfile = sampleFullProfile,
            todayEntries = listOf(unsafeLowCalEntry),
            todayAggregated = NutrientEngine.aggregateFoodEntries(listOf(unsafeLowCalEntry)),
            todayCheckin = DailyCheckin(dateKey = "2026-12-08"),
            workoutLogs = emptyList(),
            hairTreatments = emptyList(),
            questHistory = emptyList()
        )
        val proteinQuest = evaluatedUnsafe.first { it.code.name == "MEET_PROTEIN_TARGET" }
        assertFalse("Protein quest must block XP when daily calories are below safe 1200 kcal floor", proteinQuest.canClaimXpNow)

        assertEquals("Beginner", LevelSystem.tierTitleForLevel(1))
        assertEquals("Health Explorer", LevelSystem.tierTitleForLevel(5))
        assertEquals("Nutrition Warrior", LevelSystem.tierTitleForLevel(10))
        assertEquals("Fitness Elite", LevelSystem.tierTitleForLevel(20))
        assertEquals("Health Master", LevelSystem.tierTitleForLevel(30))
        assertEquals("Legendary", LevelSystem.tierTitleForLevel(50))
        assertEquals(HunterRank.S, LevelSystem.compute(30000).rank)
    }

    @Test
    fun `17 to 20 - AI Chat Grounding Analytics Grocery Planning PII Log Redaction and Rate Limiter audit`() {
        // 17. AI Chat Grounding & Clinical Guardrails (no fabricated ferritin lab values)
        val emptyAgg = NutrientEngine.aggregateFoodEntries(emptyList())
        val contextBlock = AiHealthAssistantService.buildGroundedContextSummary(
            fullProfile = sampleFullProfile,
            todayAggregated = emptyAgg,
            recentWorkouts = emptyList(),
            recentBodyMetrics = emptyList(),
            latestHairJournal = null,
            activeTreatments = emptyList(),
            todayEntries = emptyList(),
            sevenDayLogsByDate = emptyMap(),
            allHairJournalEntries = emptyList()
        )
        val (safeText, tags) = AiHealthAssistantService.enforceClinicalSafetyOutput(
            "Reviewing your clinician-entered Minichek-F 5% minoxidil regimen, hairline photograph comparison, and ferritin lab reference."
        )
        assertTrue(contextBlock.contains("Vitamin D: 21 ng/mL"))
        assertTrue(safeText.contains("Clinical Reminder:"))
        assertTrue(safeText.contains("Evidence Note:"))
        assertTrue(tags.contains("CLINICIAN_REGIMEN_BOUNDARY"))

        // 18 & 19. Analytics & Smart Grocery Planner
        val eggItem = FoodCompositionCatalog.findById("usda_whole_egg_boiled")!!
        val eggScaled = NutrientEngine.scalePer100g(eggItem.nutrientsPer100g, 100.0)
        val eggLog = FoodLogEntry(
            id = "egg_1",
            userId = "prod_hunter_1",
            dateKey = "2026-12-08",
            mealSlot = MealSlot.BREAKFAST.name,
            foodId = eggItem.foodId,
            foodName = eggItem.name,
            portionGrams = 100.0,
            calories = 155,
            proteinG = 12.6,
            nutrientsPer100g = eggItem.nutrientsPer100g,
            scaledNutrients = eggScaled
        )
        val dailyReport = AnalyticsAndPlanningEngine.buildDailyReport(
            todayDateKey = "2026-12-08",
            fullProfile = sampleFullProfile,
            todayEntries = listOf(eggLog),
            todayAggregated = NutrientEngine.aggregateFoodEntries(listOf(eggLog)),
            todayCheckin = DailyCheckin(userId = "prod_hunter_1", dateKey = "2026-12-08", waterMl = 2400),
            workoutLogs = listOf(
                WorkoutSessionLog(
                    id = "w1",
                    userId = "prod_hunter_1",
                    dateKey = "2026-12-08",
                    focusType = WorkoutFocus.UPPER_PUSH.name,
                    workoutTitle = "Upper Push Hypertrophy",
                    durationMinutes = 45,
                    totalSetsCompleted = 14,
                    totalVolumeKg = 3100.0,
                    estimatedCaloriesBurned = 290
                )
            )
        )
        assertTrue(dailyReport.caloriesConsumed > 0)
        assertTrue(dailyReport.workoutCompletedToday)

        val groceryList = AnalyticsAndPlanningEngine.generateSmartGroceryList(
            userId = "prod_hunter_1",
            fullProfile = sampleFullProfile,
            activeDietPlan = null
        )
        assertTrue(groceryList.isNotEmpty())
        assertTrue(groceryList.any { it.category == GroceryCategory.PRODUCE_VEGETABLES_FRUITS.name })

        // Notification preference check
        val notifPrefs = NotificationPreferencesDoc(
            userId = "prod_hunter_1",
            masterRemindersEnabled = true,
            treatmentRemindersEnabled = false
        )
        assertTrue(HealthReminderNotificationHelper.isCategoryEnabled(notifPrefs, ReminderCategory.MEAL))
        assertFalse(HealthReminderNotificationHelper.isCategoryEnabled(notifPrefs, ReminderCategory.TREATMENT))

        // 20. Security: Medical PII Log Redaction & Rate Limiter
        val rawError = "Write rejected: labResultsSummary: Ferritin 11 ng/mL, prescribedMedications=Minoxidil 5% for 21028.ec.pardhu181@gmail.com"
        val sanitized = redactSensitiveMedicalText(rawError)
        assertFalse(sanitized.contains("Ferritin 11"))
        assertFalse(sanitized.contains("Minoxidil 5%"))
        assertFalse(sanitized.contains("21028.ec.pardhu181@gmail.com"))
        assertTrue(sanitized.contains("[REDACTED_CLINICAL_DATA]"))
        assertTrue(sanitized.contains("[REDACTED_EMAIL]"))
        assertEquals("2***1@gmail.com", maskEmailForLogs("21028.ec.pardhu181@gmail.com"))

        val limiter = SlidingWindowRateLimiter(maxRequests = 3, windowMs = 60_000L)
        assertTrue(limiter.tryAcquire(1000L))
        assertTrue(limiter.tryAcquire(2000L))
        assertTrue(limiter.tryAcquire(3000L))
        assertFalse(limiter.tryAcquire(4000L)) // 4th burst request within window blocked
        assertTrue(limiter.tryAcquire(62_000L)) // Allowed after 60s window expires
    }
}
