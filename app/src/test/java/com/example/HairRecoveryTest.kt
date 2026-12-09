package com.example

import com.example.data.FoodCompositionCatalog
import com.example.domain.BiologicalSex
import com.example.domain.ClinicalAdvisorySeverity
import com.example.domain.ClinicalProfile
import com.example.domain.DietType
import com.example.domain.FoodLogEntry
import com.example.domain.FullHealthProfile
import com.example.domain.HairEvidenceType
import com.example.domain.HairIntelligenceEngine
import com.example.domain.HairJournalEntry
import com.example.domain.HairPhotoAngle
import com.example.domain.HairTreatmentRecord
import com.example.domain.LifestyleProfile
import com.example.domain.MealSlot
import com.example.domain.NutrientEngine
import com.example.domain.NutrientKey
import com.example.domain.PlayerProfile
import com.example.domain.ScalpSeverityLevel
import com.example.domain.SheddingObservationLevel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HairRecoveryTest {

    @Test
    fun `hair journal entry stores frontal, crown, and top photographs, shedding, and scalp condition`() {
        val entry = HairJournalEntry(
            id = "hj_test_1",
            userId = "u_123",
            dateKey = "2026-12-08",
            frontalPhotoRef = "/data/user/0/com.example/files/hair_photos/frontal_20261208.jpg",
            crownPhotoRef = "/data/user/0/com.example/files/hair_photos/crown_20261208.jpg",
            topPhotoRef = "/data/user/0/com.example/files/hair_photos/top_20261208.jpg",
            hairlineVisualScore = 3,
            crownVisualScore = 4,
            densityAppearanceScore = 3,
            sheddingLevel = SheddingObservationLevel.MODERATE.name,
            estimatedShedCount = 95,
            dandruffLevel = ScalpSeverityLevel.MILD.name,
            itchingLevel = ScalpSeverityLevel.NONE.name,
            scalpNotes = "Mild flaking on crown",
            generalNotes = "Uploaded all 3 angles under consistent overhead lighting"
        )

        assertEquals(3, entry.uploadedPhotoCount)
        assertTrue(entry.photoForAngle(HairPhotoAngle.FRONTAL).endsWith("frontal_20261208.jpg"))
        assertTrue(entry.photoForAngle(HairPhotoAngle.CROWN).endsWith("crown_20261208.jpg"))
        assertTrue(entry.photoForAngle(HairPhotoAngle.TOP_OF_HEAD).endsWith("top_20261208.jpg"))

        val updateMap = entry.toUpdateMap()
        assertEquals("2026-12-08", updateMap["dateKey"])
        assertEquals(3, updateMap["hairlineVisualScore"])
        assertEquals(4, updateMap["crownVisualScore"])
        assertEquals(95, updateMap["estimatedShedCount"])
        assertEquals("MILD", updateMap["dandruffLevel"])
    }

    @Test
    fun `hair nutrition intelligence monitors all 10 required nutrients and connects to main food database`() {
        val moongDal = FoodCompositionCatalog.findById("icmr_moong_dal_cooked")!!
        val amla = FoodCompositionCatalog.findById("icmr_amla_raw")!!

        val dalLog = FoodLogEntry(
            id = "f1",
            dateKey = "2026-12-08",
            mealSlot = MealSlot.LUNCH.name,
            foodId = moongDal.foodId,
            foodName = moongDal.name,
            portionGrams = 150.0,
            nutrientsPer100g = moongDal.nutrientsPer100g,
            scaledNutrients = NutrientEngine.scalePer100g(moongDal.nutrientsPer100g, 150.0)
        )
        val amlaLog = FoodLogEntry(
            id = "f2",
            dateKey = "2026-12-08",
            mealSlot = MealSlot.SNACKS.name,
            foodId = amla.foodId,
            foodName = amla.name,
            portionGrams = 50.0,
            nutrientsPer100g = amla.nutrientsPer100g,
            scaledNutrients = NutrientEngine.scalePer100g(amla.nutrientsPer100g, 50.0)
        )

        val todayAgg = NutrientEngine.aggregateFoodEntries(listOf(dalLog, amlaLog))
        val fullProfile = FullHealthProfile(
            core = PlayerProfile(
                userId = "u_123",
                biologicalSex = BiologicalSex.MALE.name,
                targetProteinG = 120,
                targetIronMg = 10.0,
                targetZincMg = 11.0,
                targetVitaminDIu = 600,
                targetBiotinMcg = 30
            ),
            lifestyle = LifestyleProfile(
                dietType = DietType.VEGETARIAN.name,
                allergies = listOf("Peanut")
            ),
            clinical = ClinicalProfile(
                confirmedDeficiencies = listOf("Iron / Ferritin")
            )
        )

        val evaluations = HairIntelligenceEngine.evaluateHairNutrients(
            fullProfile = fullProfile,
            todayAggregated = todayAgg,
            sevenDayLogsByDate = mapOf("2026-12-08" to listOf(dalLog, amlaLog)),
            customCatalogItems = emptyList()
        )

        // All 10 required nutrients must be monitored
        assertEquals(10, evaluations.size)
        val keys = evaluations.map { it.nutrient }
        assertTrue(keys.containsAll(
            listOf(
                NutrientKey.PROTEIN,
                NutrientKey.IRON,
                NutrientKey.ZINC,
                NutrientKey.VITAMIN_D,
                NutrientKey.VITAMIN_B12,
                NutrientKey.VITAMIN_B7,
                NutrientKey.VITAMIN_C,
                NutrientKey.VITAMIN_E,
                NutrientKey.VITAMIN_B9,
                NutrientKey.OMEGA_3
            )
        ))

        // Verify Iron evaluation: 150g Moong Dal (2.4mg Fe) + 50g Amla (0.6mg Fe) = 3.0mg consumed vs 10.0mg target -> 7.0mg gap
        val ironEval = evaluations.first { it.nutrient == NutrientKey.IRON }
        assertEquals(3.0, ironEval.consumedToday!!, 0.05)
        assertEquals(10.0, ironEval.referenceIntakeTarget, 0.05)
        assertEquals(7.0, ironEval.nutritionalGap, 0.05)
        assertTrue(ironEval.isConfirmedDeficiencyInProfile)
        assertEquals(HairEvidenceType.DEFICIENCY_LINKED, ironEval.evidenceType)

        // Verify Vitamin C evaluation: 50g Amla provides > 120mg Vitamin C -> exceeds 90mg DRI target -> 0 gap
        val vitCEval = evaluations.first { it.nutrient == NutrientKey.VITAMIN_C }
        assertEquals(0.0, vitCEval.nutritionalGap, 0.01)
        assertTrue(vitCEval.isAdequateToday)
        assertEquals(HairEvidenceType.NORMAL_BIOLOGY_STRUCTURAL, vitCEval.evidenceType)

        // Verify suggested foods respect Vegetarian diet and exclude Peanut allergy
        evaluations.forEach { eval ->
            assertTrue(
                "Suggested foods for Vegetarian profile must be vegetarian and exclude eggs/peanuts",
                eval.suggestedFoodsForUserDiet.all { it.isVegetarian && !it.isEgg && !it.name.contains("Peanut", ignoreCase = true) }
            )
        }
    }

    @Test
    fun `treatment tracker supports Follihair, Minichek-F 5% minoxidil, and 8X-KT shampoo and calculates adherence`() {
        val templateNames = HairIntelligenceEngine.CLINICIAN_TREATMENT_TEMPLATES.map { it.productName }
        assertTrue(templateNames.contains("Follihair"))
        assertTrue(templateNames.contains("Minichek-F 5% minoxidil"))
        assertTrue(templateNames.contains("8X-KT shampoo"))

        val weekDates = listOf(
            "2026-12-02", "2026-12-03", "2026-12-04", "2026-12-05",
            "2026-12-06", "2026-12-07", "2026-12-08"
        )

        val minichek = HairTreatmentRecord(
            id = "t1",
            userId = "u_123",
            productName = "Minichek-F 5% minoxidil",
            activeIngredients = "Minoxidil 5% w/v + Finasteride 0.1% w/v",
            ingredientsVerified = true,
            prescribedFrequency = "Once daily",
            weeklyTargetDoses = 7,
            startDate = "2026-12-01",
            reminderTime = "21:30",
            reminderEnabled = true,
            completedDates = listOf("2026-12-02", "2026-12-03", "2026-12-04", "2026-12-05", "2026-12-06", "2026-12-07"), // 6 of 7
            nextFollowUpDate = "2027-01-15"
        )
        val shampoo = HairTreatmentRecord(
            id = "t2",
            userId = "u_123",
            productName = "8X-KT shampoo",
            activeIngredients = "Ketoconazole 2% + ZPTO 1%",
            ingredientsVerified = true,
            prescribedFrequency = "3x per week",
            weeklyTargetDoses = 3,
            startDate = "2026-12-01",
            reminderTime = "08:00",
            reminderEnabled = true,
            completedDates = listOf("2026-12-03", "2026-12-06", "2026-12-08") // 3 of 3
        )

        // Total completed = 6 + 3 = 9 out of 7 + 3 = 10 expected doses -> 90% adherence
        val adherence = HairIntelligenceEngine.calculateWeeklyTreatmentAdherencePercent(
            treatments = listOf(minichek, shampoo),
            pastSevenDateKeys = weekDates
        )
        assertEquals(90, adherence)
    }

    @Test
    fun `clinical safety engine warns on severe shedding and side effects without classifying shedding as harmless or advising dosage changes`() {
        val severeShedEntry = HairJournalEntry(
            id = "hj_severe",
            dateKey = "2026-12-08",
            sheddingLevel = SheddingObservationLevel.SEVERE_PERSISTENT.name,
            estimatedShedCount = 240
        )
        val treatmentWithSideEffect = HairTreatmentRecord(
            id = "t_se",
            productName = "Minichek-F 5% minoxidil",
            reportedSideEffects = listOf("Scalp redness or irritation", "Dizziness or lightheadedness")
        )

        val advisories = HairIntelligenceEngine.evaluateClinicalSafetyAdvisories(
            journalEntries = listOf(severeShedEntry),
            treatments = listOf(treatmentWithSideEffect)
        )

        assertEquals(2, advisories.size)
        val shedAdvisory = advisories.first { it.title.contains("Shedding") }
        assertEquals(ClinicalAdvisorySeverity.URGENT_MEDICAL_FOLLOWUP, shedAdvisory.severity)
        assertTrue(
            "Must explicitly state increased shedding is NOT automatically assumed to be harmless initial shedding",
            shedAdvisory.message.contains("NOT be automatically assumed to be harmless initial", ignoreCase = true)
        )
        assertTrue(
            "Must never recommend altering prescribed dosages",
            shedAdvisory.recommendedAction.contains("Do not alter prescribed medication dosages", ignoreCase = true)
        )

        val adverseAdvisory = advisories.first { it.title.contains("Adverse Effect") }
        assertEquals(ClinicalAdvisorySeverity.URGENT_MEDICAL_FOLLOWUP, adverseAdvisory.severity)
        assertTrue(
            adverseAdvisory.recommendedAction.contains("never recommends changing prescribed dosages", ignoreCase = true)
        )
    }

    @Test
    fun `monthly progress report clearly distinguishes observed changes from clinical conclusions`() {
        val baseline = HairJournalEntry(
            id = "hj_1",
            dateKey = "2026-12-01",
            frontalPhotoRef = "/files/f1.jpg",
            crownPhotoRef = "/files/c1.jpg",
            hairlineVisualScore = 2,
            crownVisualScore = 3,
            densityAppearanceScore = 2,
            sheddingLevel = SheddingObservationLevel.MODERATE.name,
            estimatedShedCount = 110
        )
        val followUp = HairJournalEntry(
            id = "hj_2",
            dateKey = "2026-12-08",
            frontalPhotoRef = "/files/f2.jpg",
            crownPhotoRef = "/files/c2.jpg",
            topPhotoRef = "/files/t2.jpg",
            hairlineVisualScore = 3,
            crownVisualScore = 4,
            densityAppearanceScore = 3,
            sheddingLevel = SheddingObservationLevel.NORMAL_LOW.name,
            estimatedShedCount = 60
        )

        val report = HairIntelligenceEngine.generateMonthlyReport(
            yearMonth = "2026-12",
            allJournalEntries = listOf(baseline, followUp),
            nutrientEvaluations = emptyList(),
            treatments = emptyList(),
            pastSevenDateKeys = listOf("2026-12-08")
        )

        assertEquals("2026-12", report.yearMonth)
        assertEquals(2, report.journalEntriesCount)
        assertEquals(2, report.frontalPhotosCount)
        assertEquals(2, report.crownPhotosCount)
        assertEquals(1, report.topPhotosCount)
        assertNotNull(report.hairlineScoreStartToEnd)
        assertEquals(2 to 3, report.hairlineScoreStartToEnd)

        assertTrue(report.observedChangesSummary.isNotEmpty())
        assertTrue(report.clinicalBoundariesAndConclusions.isNotEmpty())
        assertTrue(
            "Report must explicitly state photographs do NOT measure actual follicle density or diagnose alopecia",
            report.clinicalBoundariesAndConclusions.any {
                it.contains("do NOT measure microscopic follicle density", ignoreCase = true)
            }
        )
    }
}
