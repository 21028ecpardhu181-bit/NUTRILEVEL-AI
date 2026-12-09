package com.example.domain

import androidx.annotation.Keep
import com.example.data.FoodCompositionCatalog
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import kotlin.math.roundToInt

enum class HairPhotoAngle(val label: String, val shortLabel: String) {
    FRONTAL("Frontal Hairline", "Frontal"),
    CROWN("Crown / Vertex", "Crown"),
    TOP_OF_HEAD("Top-of-Head / Mid-Scalp", "Top-of-Head");

    companion object {
        fun fromRaw(raw: String): HairPhotoAngle =
            entries.firstOrNull { it.name == raw } ?: FRONTAL
    }
}

enum class SheddingObservationLevel(
    val label: String,
    val description: String,
    val triggersMedicalFollowUp: Boolean
) {
    NORMAL_LOW(
        "Low / Typical (~30–80 strands)",
        "Typical baseline daily telogen hair shedding noticed during brushing or washing.",
        triggersMedicalFollowUp = false
    ),
    MODERATE(
        "Moderate (~80–120 strands)",
        "Noticeable shedding on pillow or shower drain; monitor across weekly journal logs.",
        triggersMedicalFollowUp = false
    ),
    ELEVATED(
        "Elevated (~120–180 strands)",
        "Increased daily shedding above personal baseline. Do not assume this is harmless initial shedding.",
        triggersMedicalFollowUp = true
    ),
    SEVERE_PERSISTENT(
        "Severe or Persistent (>180 strands / clumps)",
        "Heavy or persistent shedding requiring prompt dermatologist / physician evaluation.",
        triggersMedicalFollowUp = true
    );

    companion object {
        fun fromRaw(raw: String): SheddingObservationLevel =
            entries.firstOrNull { it.name == raw } ?: NORMAL_LOW
    }
}

enum class ScalpSeverityLevel(val label: String) {
    NONE("None"),
    MILD("Mild"),
    MODERATE("Moderate"),
    SEVERE("Severe");

    companion object {
        fun fromRaw(raw: String): ScalpSeverityLevel =
            entries.firstOrNull { it.name == raw } ?: NONE
    }
}

enum class HairEvidenceType(val badgeLabel: String, val summary: String) {
    DEFICIENCY_LINKED(
        "Deficiency-Linked Clinical Evidence",
        "Clinical evidence primarily links confirmed biochemical deficiency (via blood tests) to telogen effluvium or impaired follicle cycling. Excess supplementation without a confirmed deficiency is not proven to accelerate growth."
    ),
    NORMAL_BIOLOGY_STRUCTURAL(
        "Normal Hair Biology & Keratin Matrix",
        "Essential structural substrate or enzymatic cofactor required daily for normal hair shaft keratin synthesis, follicle matrix proliferation, or scalp antioxidant defense."
    ),
    BOTH_DEFICIENCY_AND_BIOLOGY(
        "Structural Biology + Deficiency Sensitivity",
        "Required continuously for normal hair shaft/follicle metabolism AND clinically associated with hair shedding when dietary intake or serum stores are deficient."
    )
}

/**
 * Firestore document stored at `/users/{userId}/hair_journal/{entryId}`.
 * Records frontal, crown, and top-of-head photographs, self-observed visual appearance ratings,
 * daily shedding observations, scalp condition (dandruff & itching), and notes.
 *
 * SCIENTIFIC BOUNDARY: Visual appearance scores (1..5) and photographs document subjective
 * visual appearance over time and NEVER measure actual follicle density or diagnose baldness.
 */
@Keep
@IgnoreExtraProperties
data class HairJournalEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = "",
    val frontalPhotoRef: String = "",
    val crownPhotoRef: String = "",
    val topPhotoRef: String = "",
    val hairlineVisualScore: Int = 3,
    val crownVisualScore: Int = 3,
    val densityAppearanceScore: Int = 3,
    val sheddingLevel: String = SheddingObservationLevel.NORMAL_LOW.name,
    val estimatedShedCount: Int = 50,
    val dandruffLevel: String = ScalpSeverityLevel.NONE.name,
    val itchingLevel: String = ScalpSeverityLevel.NONE.name,
    val scalpNotes: String = "",
    val generalNotes: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun sheddingEnum(): SheddingObservationLevel = SheddingObservationLevel.fromRaw(sheddingLevel)
    fun dandruffEnum(): ScalpSeverityLevel = ScalpSeverityLevel.fromRaw(dandruffLevel)
    fun itchingEnum(): ScalpSeverityLevel = ScalpSeverityLevel.fromRaw(itchingLevel)

    fun photoForAngle(angle: HairPhotoAngle): String = when (angle) {
        HairPhotoAngle.FRONTAL -> frontalPhotoRef
        HairPhotoAngle.CROWN -> crownPhotoRef
        HairPhotoAngle.TOP_OF_HEAD -> topPhotoRef
    }

    val uploadedPhotoCount: Int
        get() = listOf(frontalPhotoRef, crownPhotoRef, topPhotoRef).count { it.isNotBlank() }

    fun toCreateMap(uid: String): Map<String, Any> = toUpdateMap().toMutableMap().apply {
        put("userId", uid)
        put("createdAt", FieldValue.serverTimestamp())
    }

    fun toUpdateMap(): Map<String, Any> = mapOf(
        "dateKey" to dateKey.trim().take(10).ifEmpty { "2026-12-08" },
        "frontalPhotoRef" to frontalPhotoRef.trim().take(250),
        "crownPhotoRef" to crownPhotoRef.trim().take(250),
        "topPhotoRef" to topPhotoRef.trim().take(250),
        "hairlineVisualScore" to hairlineVisualScore.coerceIn(1, 5),
        "crownVisualScore" to crownVisualScore.coerceIn(1, 5),
        "densityAppearanceScore" to densityAppearanceScore.coerceIn(1, 5),
        "sheddingLevel" to sheddingEnum().name,
        "estimatedShedCount" to estimatedShedCount.coerceIn(0, 1000),
        "dandruffLevel" to dandruffEnum().name,
        "itchingLevel" to itchingEnum().name,
        "scalpNotes" to scalpNotes.trim().take(400),
        "generalNotes" to generalNotes.trim().take(800),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

/**
 * Clinician-prescribed treatment record stored at `/users/{userId}/hair_treatments/{treatmentId}`.
 *
 * STRICT SAFETY RULES:
 * - Only stores user-entered, clinician-prescribed treatments.
 * - Never automatically prescribes finasteride, minoxidil, or supplements.
 * - Never recommends changing prescribed dosages.
 */
@Keep
@IgnoreExtraProperties
data class HairTreatmentRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val productName: String = "",
    val activeIngredients: String = "",
    val ingredientsVerified: Boolean = false,
    val prescribedFrequency: String = "Once daily",
    val weeklyTargetDoses: Int = 7,
    val startDate: String = "",
    val reminderTime: String = "09:00",
    val reminderEnabled: Boolean = true,
    val completedDates: List<String> = emptyList(),
    val reportedSideEffects: List<String> = emptyList(),
    val sideEffectNotes: String = "",
    val nextFollowUpDate: String = "",
    val prescribingClinician: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun isCompletedOn(dateKey: String): Boolean = completedDates.contains(dateKey)

    fun toCreateMap(uid: String): Map<String, Any> = toUpdateMap().toMutableMap().apply {
        put("userId", uid)
        put("createdAt", FieldValue.serverTimestamp())
    }

    fun toUpdateMap(): Map<String, Any> = mapOf(
        "productName" to productName.trim().take(100).ifEmpty { "Clinician-Prescribed Treatment" },
        "activeIngredients" to activeIngredients.trim().take(200),
        "ingredientsVerified" to ingredientsVerified,
        "prescribedFrequency" to prescribedFrequency.trim().take(80).ifEmpty { "As prescribed" },
        "weeklyTargetDoses" to weeklyTargetDoses.coerceIn(1, 21),
        "startDate" to startDate.trim().take(10).ifEmpty { "2026-12-08" },
        "reminderTime" to reminderTime.trim().take(5).ifEmpty { "09:00" },
        "reminderEnabled" to reminderEnabled,
        "completedDates" to sanitizeStringList(completedDates, 366, 10),
        "reportedSideEffects" to sanitizeStringList(reportedSideEffects, 15, 60),
        "sideEffectNotes" to sideEffectNotes.trim().take(500),
        "nextFollowUpDate" to nextFollowUpDate.trim().take(20),
        "prescribingClinician" to prescribingClinician.trim().take(100),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

/**
 * Optional quick-fill templates for common clinician-prescribed treatments mentioned by the user.
 * These are strictly form templates when the user chooses to log a treatment their doctor already prescribed.
 */
data class ClinicianTreatmentTemplate(
    val productName: String,
    val verifiedActiveIngredients: String,
    val ingredientsVerified: Boolean,
    val examplePrescribedFrequency: String,
    val defaultWeeklyDoses: Int,
    val defaultReminderTime: String
)

/**
 * Evaluation of one of the 10 core hair-supporting nutrients from the main food database.
 */
data class HairNutrientEvaluation(
    val nutrient: NutrientKey,
    val consumedToday: Double?,
    val sevenDayAvgIntake: Double?,
    val referenceIntakeTarget: Double,
    val nutritionalGap: Double,
    val completionPercent: Int,
    val isConfirmedDeficiencyInProfile: Boolean,
    val evidenceType: HairEvidenceType,
    val biologicalExplanation: String,
    val topCatalogFoodSources: List<FoodCatalogItem>,
    val suggestedFoodsForUserDiet: List<FoodCatalogItem>
) {
    val isAdequateToday: Boolean
        get() = (consumedToday ?: 0.0) >= referenceIntakeTarget * 0.85

    fun formattedConsumedToday(): String =
        consumedToday?.let { "${NutrientEngine.formatNumber(it)} ${nutrient.unit}" } ?: "Unavailable"

    fun formattedReferenceTarget(): String =
        "${NutrientEngine.formatNumber(referenceIntakeTarget)} ${nutrient.unit}"

    fun formattedGap(): String =
        if (nutritionalGap <= 0.0) "Target Met (0 ${nutrient.unit} gap)"
        else "-${NutrientEngine.formatNumber(nutritionalGap)} ${nutrient.unit} remaining"
}

enum class ClinicalAdvisorySeverity {
    INFO,
    WARNING,
    URGENT_MEDICAL_FOLLOWUP
}

data class ClinicalSafetyAdvisory(
    val title: String,
    val message: String,
    val recommendedAction: String,
    val severity: ClinicalAdvisorySeverity
)

/**
 * Monthly Hair Progress Report clearly separating Observed Changes from Clinical Conclusions.
 */
data class HairMonthlyReport(
    val yearMonth: String,
    val journalEntriesCount: Int,
    val frontalPhotosCount: Int,
    val crownPhotosCount: Int,
    val topPhotosCount: Int,
    val earliestDateInMonth: String?,
    val latestDateInMonth: String?,
    val hairlineScoreStartToEnd: Pair<Int, Int>?,
    val crownScoreStartToEnd: Pair<Int, Int>?,
    val densityAppearanceStartToEnd: Pair<Int, Int>?,
    val elevatedOrSevereSheddingDays: Int,
    val dandruffOrItchingDays: Int,
    val averageDailyShedEstimate: Int?,
    val nutritionAdequacyPercent: Int,
    val treatmentAdherencePercent: Int,
    val observedChangesSummary: List<String>,
    val clinicalBoundariesAndConclusions: List<String>,
    val activeMedicalAdvisories: List<ClinicalSafetyAdvisory>
)

/**
 * Deterministic Hair Nutrition Intelligence, Treatment Adherence, Clinical Safety, and
 * Monthly Report Engine.
 */
object HairIntelligenceEngine {

    val CLINICIAN_TREATMENT_TEMPLATES: List<ClinicianTreatmentTemplate> = listOf(
        ClinicianTreatmentTemplate(
            productName = "Follihair",
            verifiedActiveIngredients = "Amino Acids, Vitamins (Biotin, Folic Acid, Niacinamide), Minerals (Iron, Zinc, Selenium, Copper) — Verify against your package leaflet",
            ingredientsVerified = true,
            examplePrescribedFrequency = "1 tablet once daily (as prescribed by dermatologist)",
            defaultWeeklyDoses = 7,
            defaultReminderTime = "09:00"
        ),
        ClinicianTreatmentTemplate(
            productName = "Minichek-F 5% minoxidil",
            verifiedActiveIngredients = "Minoxidil 5% w/v + Finasteride 0.1% w/v topical solution",
            ingredientsVerified = true,
            examplePrescribedFrequency = "Topical application as prescribed by dermatologist",
            defaultWeeklyDoses = 7,
            defaultReminderTime = "21:30"
        ),
        ClinicianTreatmentTemplate(
            productName = "8X-KT shampoo",
            verifiedActiveIngredients = "Ketoconazole 2% w/w + Zinc Pyrithione (ZPTO) 1% w/w medicated scalp wash",
            ingredientsVerified = true,
            examplePrescribedFrequency = "2 to 3 washes per week (as prescribed by dermatologist)",
            defaultWeeklyDoses = 3,
            defaultReminderTime = "08:00"
        )
    )

    val COMMON_SIDE_EFFECT_OPTIONS: List<String> = listOf(
        "Scalp redness or irritation",
        "Increased scalp dryness / flaking",
        "Contact itching or burning",
        "Dizziness or lightheadedness",
        "Unwanted facial / body hypertrichosis",
        "Headache",
        "Sudden increased hair shedding",
        "Other clinician-notable symptom"
    )

    /**
     * The 10 required hair-health nutrients monitored by Phase 5.
     */
    val MONITORED_HAIR_NUTRIENTS: List<NutrientKey> = listOf(
        NutrientKey.PROTEIN,
        NutrientKey.IRON,
        NutrientKey.ZINC,
        NutrientKey.VITAMIN_D,
        NutrientKey.VITAMIN_B12,
        NutrientKey.VITAMIN_B7, // Biotin
        NutrientKey.VITAMIN_C,
        NutrientKey.VITAMIN_E,
        NutrientKey.VITAMIN_B9, // Folate
        NutrientKey.OMEGA_3
    )

    private data class HairNutrientKnowledge(
        val evidenceType: HairEvidenceType,
        val explanation: String
    )

    private val nutrientKnowledgeMap: Map<NutrientKey, HairNutrientKnowledge> = mapOf(
        NutrientKey.PROTEIN to HairNutrientKnowledge(
            evidenceType = HairEvidenceType.BOTH_DEFICIENCY_AND_BIOLOGY,
            explanation = "Normal Hair Biology & Deficiency: Hair shafts are ~85–90% keratin protein (rich in cysteine and methionine). Severe protein or energy restriction can shift anagen follicles prematurely into telogen shedding."
        ),
        NutrientKey.IRON to HairNutrientKnowledge(
            evidenceType = HairEvidenceType.DEFICIENCY_LINKED,
            explanation = "Deficiency-Linked Evidence: Iron is a cofactor for ribonucleotide reductase in rapidly dividing hair matrix cells. Low serum ferritin/iron deficiency is one of the most clinically documented reversible causes of telogen effluvium. Never take high-dose iron pills without lab confirmation."
        ),
        NutrientKey.ZINC to HairNutrientKnowledge(
            evidenceType = HairEvidenceType.BOTH_DEFICIENCY_AND_BIOLOGY,
            explanation = "Deficiency & Follicle Biology: Zinc is required for DNA/RNA polymerases and hair follicle morphogenesis. Confirmed zinc deficiency causes telogen effluvium and brittle hair, while excessive zinc intake can interfere with copper absorption."
        ),
        NutrientKey.VITAMIN_D to HairNutrientKnowledge(
            evidenceType = HairEvidenceType.DEFICIENCY_LINKED,
            explanation = "Deficiency-Linked & Receptor Biology: Vitamin D receptors (VDR) regulate anagen initiation in dermal papilla cells. Clinical studies associate low serum 25(OH)D levels with telogen effluvium and pattern thinning; whole-food and clinician-guided repletion is recommended when deficient."
        ),
        NutrientKey.VITAMIN_B12 to HairNutrientKnowledge(
            evidenceType = HairEvidenceType.DEFICIENCY_LINKED,
            explanation = "Deficiency-Linked Evidence: Cobalamin (B12) supports rapid DNA synthesis and red blood cell oxygenation of the follicle bulb. Primarily relevant when dietary intake is low (e.g., strict vegan/vegetarian diets) or serum B12 deficiency is lab-confirmed."
        ),
        NutrientKey.VITAMIN_B7 to HairNutrientKnowledge(
            evidenceType = HairEvidenceType.BOTH_DEFICIENCY_AND_BIOLOGY,
            explanation = "Normal Keratin Biology vs. Deficiency Myth: Biotin (B7) is an essential carboxylase cofactor in fatty acid and amino acid metabolism. While true biotin deficiency causes alopecia, clinical trials show mega-dose biotin supplements do not boost hair growth in non-deficient individuals and can skew thyroid/troponin lab assays."
        ),
        NutrientKey.VITAMIN_C to HairNutrientKnowledge(
            evidenceType = HairEvidenceType.NORMAL_BIOLOGY_STRUCTURAL,
            explanation = "Normal Hair Biology & Iron Absorption: Vitamin C is required for collagen synthesis around hair follicles and markedly increases intestinal absorption of non-heme plant iron (crucial for vegetarian and Indian lentil/spinach diets)."
        ),
        NutrientKey.VITAMIN_E to HairNutrientKnowledge(
            evidenceType = HairEvidenceType.NORMAL_BIOLOGY_STRUCTURAL,
            explanation = "Normal Scalp & Lipid Antioxidant Biology: Tocopherols (Vitamin E) protect scalp sebum and cell membranes from lipid peroxidation and oxidative stress through normal dietary intake from seeds, nuts, and whole grains."
        ),
        NutrientKey.VITAMIN_B9 to HairNutrientKnowledge(
            evidenceType = HairEvidenceType.BOTH_DEFICIENCY_AND_BIOLOGY,
            explanation = "Follicle Cell Division & Deficiency: Folate (B9) drives one-carbon metabolism and nucleic acid synthesis in rapidly dividing hair matrix keratinocytes. Dietary folate adequacy from legumes and leafy greens supports normal anagen turnover."
        ),
        NutrientKey.OMEGA_3 to HairNutrientKnowledge(
            evidenceType = HairEvidenceType.NORMAL_BIOLOGY_STRUCTURAL,
            explanation = "Normal Scalp Barrier & Anti-Inflammatory Biology: Essential omega-3 fatty acids (ALA, EPA, DHA) support scalp stratum corneum barrier hydration and modulate perifollicular inflammatory signaling."
        )
    )

    fun referenceTargetForNutrient(profile: PlayerProfile, nutrient: NutrientKey): Double {
        return when (nutrient) {
            NutrientKey.PROTEIN -> profile.targetProteinG.toDouble().coerceAtLeast(45.0)
            NutrientKey.IRON -> profile.targetIronMg.coerceAtLeast(8.0)
            NutrientKey.ZINC -> profile.targetZincMg.coerceAtLeast(8.0)
            NutrientKey.VITAMIN_D -> profile.targetVitaminDIu.toDouble().coerceAtLeast(600.0)
            NutrientKey.VITAMIN_B7 -> profile.targetBiotinMcg.toDouble().coerceAtLeast(30.0)
            NutrientKey.VITAMIN_B12 -> 2.4
            NutrientKey.VITAMIN_C -> if (profile.sexEnum() == BiologicalSex.MALE) 90.0 else 75.0
            NutrientKey.VITAMIN_E -> 15.0
            NutrientKey.VITAMIN_B9 -> 400.0
            NutrientKey.OMEGA_3 -> if (profile.sexEnum() == BiologicalSex.MALE) 1.6 else 1.1
            else -> nutrient.defaultDailyDri
        }
    }

    /**
     * Connects the Hair Health module to the main food database ([FoodCompositionCatalog] + custom foods)
     * and the user's real logged meals to evaluate all 10 hair-supporting nutrients.
     */
    fun evaluateHairNutrients(
        fullProfile: FullHealthProfile,
        todayAggregated: NutrientEngine.AggregatedNutrientDay,
        sevenDayLogsByDate: Map<String, List<FoodLogEntry>>,
        customCatalogItems: List<FoodCatalogItem>
    ): List<HairNutrientEvaluation> {
        val core = fullProfile.core
        val lifestyle = fullProfile.lifestyle
        val clinical = fullProfile.clinical
        val allCatalog = FoodCompositionCatalog.verifiedFoods + customCatalogItems

        val forbiddenTerms = (
            lifestyle.allergies +
                lifestyle.intolerances +
                lifestyle.dislikedIngredients +
                clinical.dietaryRestrictions
            ).map { it.trim().lowercase() }.filter { it.isNotEmpty() }

        val userSafeCatalog = allCatalog.filter { item ->
            val dietOk = when (lifestyle.dietEnum()) {
                DietType.VEGAN -> item.isVegan
                DietType.VEGETARIAN -> item.isVegetarian && !item.isEgg
                DietType.EGGETARIAN -> item.isVegetarian || item.isEgg
                DietType.NON_VEGETARIAN -> true
            }
            val text = "${item.name} ${item.subtitle}".lowercase()
            val allergyOk = forbiddenTerms.none { term -> text.contains(term) }
            dietOk && allergyOk
        }.ifEmpty { allCatalog }

        val activeDays = sevenDayLogsByDate.values.filter { it.isNotEmpty() }

        return MONITORED_HAIR_NUTRIENTS.map { nutrient ->
            val target = referenceTargetForNutrient(core, nutrient)
            val consumedToday = todayAggregated.valueOrNull(nutrient)
            val sevenDayAvg = if (activeDays.isEmpty()) {
                consumedToday
            } else {
                val dayTotals = activeDays.mapNotNull { entries ->
                    NutrientEngine.aggregateFoodEntries(entries).valueOrNull(nutrient)
                }
                if (dayTotals.isEmpty()) null
                else NutrientEngine.round2(dayTotals.average())
            }

            val effectiveConsumed = consumedToday ?: 0.0
            val gap = NutrientEngine.round2((target - effectiveConsumed).coerceAtLeast(0.0))
            val completionPct = if (target > 0.0) {
                ((effectiveConsumed / target) * 100.0).roundToInt().coerceIn(0, 150)
            } else 0

            val confirmedDeficiency = clinical.confirmedDeficiencies.any { def ->
                val lower = def.lowercase()
                lower.contains(nutrient.label.lowercase().substringBefore(" ")) ||
                    (nutrient == NutrientKey.IRON && (lower.contains("iron") || lower.contains("ferritin"))) ||
                    (nutrient == NutrientKey.VITAMIN_B7 && lower.contains("biotin")) ||
                    (nutrient == NutrientKey.VITAMIN_B9 && (lower.contains("folate") || lower.contains("folic"))) ||
                    (nutrient == NutrientKey.VITAMIN_B12 && lower.contains("b12")) ||
                    (nutrient == NutrientKey.VITAMIN_D && lower.contains("vitamin d"))
            }

            // Rank food sources deterministically by nutrient amount per default serving
            val topAllSources = allCatalog
                .filter { (it.nutrientsPer100g[nutrient.key] ?: 0.0) > 0.0 }
                .sortedByDescending { item ->
                    val per100 = item.nutrientsPer100g[nutrient.key] ?: 0.0
                    per100 * (item.defaultMeasure.gramsPerUnit / 100.0)
                }
                .take(4)

            val suggestedForUser = userSafeCatalog
                .filter { (it.nutrientsPer100g[nutrient.key] ?: 0.0) > 0.0 }
                .sortedByDescending { item ->
                    val per100 = item.nutrientsPer100g[nutrient.key] ?: 0.0
                    per100 * (item.defaultMeasure.gramsPerUnit / 100.0)
                }
                .take(3)

            val knowledge = nutrientKnowledgeMap[nutrient] ?: HairNutrientKnowledge(
                evidenceType = HairEvidenceType.NORMAL_BIOLOGY_STRUCTURAL,
                explanation = "Supports normal hair follicle cellular metabolism."
            )

            HairNutrientEvaluation(
                nutrient = nutrient,
                consumedToday = consumedToday,
                sevenDayAvgIntake = sevenDayAvg,
                referenceIntakeTarget = target,
                nutritionalGap = gap,
                completionPercent = completionPct,
                isConfirmedDeficiencyInProfile = confirmedDeficiency,
                evidenceType = knowledge.evidenceType,
                biologicalExplanation = knowledge.explanation,
                topCatalogFoodSources = topAllSources,
                suggestedFoodsForUserDiet = suggestedForUser
            )
        }
    }

    /**
     * Computes 7-day treatment adherence percentage across all user-entered clinician treatments.
     */
    fun calculateWeeklyTreatmentAdherencePercent(
        treatments: List<HairTreatmentRecord>,
        pastSevenDateKeys: List<String>
    ): Int {
        if (treatments.isEmpty()) return 0
        val dateSet = pastSevenDateKeys.toSet()
        var totalCompletedThisWeek = 0
        var totalExpectedThisWeek = 0

        for (t in treatments) {
            val expected = t.weeklyTargetDoses.coerceIn(1, 21)
            val completedInWindow = t.completedDates.count { it in dateSet }.coerceAtMost(expected)
            totalCompletedThisWeek += completedInWindow
            totalExpectedThisWeek += expected
        }
        if (totalExpectedThisWeek <= 0) return 0
        return ((totalCompletedThisWeek.toDouble() / totalExpectedThisWeek.toDouble()) * 100.0)
            .roundToInt()
            .coerceIn(0, 100)
    }

    /**
     * Evaluates strict clinical safety rules:
     * - Never automatically classifies increased shedding as harmless initial shedding.
     * - Displays medical follow-up warnings for severe or persistent shedding.
     * - Displays medical follow-up warnings for any reported treatment side effects / adverse effects.
     * - Never recommends changing prescribed dosages.
     */
    fun evaluateClinicalSafetyAdvisories(
        journalEntries: List<HairJournalEntry>,
        treatments: List<HairTreatmentRecord>
    ): List<ClinicalSafetyAdvisory> {
        val advisories = mutableListOf<ClinicalSafetyAdvisory>()

        val recentEntries = journalEntries.sortedByDescending { it.dateKey }.take(7)
        val severeShedEntries = recentEntries.filter {
            it.sheddingEnum() == SheddingObservationLevel.SEVERE_PERSISTENT
        }
        val elevatedShedEntries = recentEntries.filter {
            it.sheddingEnum() == SheddingObservationLevel.ELEVATED
        }

        if (severeShedEntries.isNotEmpty()) {
            advisories.add(
                ClinicalSafetyAdvisory(
                    title = "Medical Follow-Up Required: Severe or Persistent Shedding",
                    message = "You recorded severe or persistent shedding (${severeShedEntries.first().estimatedShedCount}+ strands) on ${severeShedEntries.size} recent journal entry(s). Increased shedding must NOT be automatically assumed to be harmless initial treatment shedding.",
                    recommendedAction = "Schedule a follow-up with your dermatologist or physician to evaluate underlying triggers. Do not alter prescribed medication dosages on your own.",
                    severity = ClinicalAdvisorySeverity.URGENT_MEDICAL_FOLLOWUP
                )
            )
        } else if (elevatedShedEntries.isNotEmpty()) {
            advisories.add(
                ClinicalSafetyAdvisory(
                    title = "Clinical Caution: Elevated Hair Shedding Logged",
                    message = "Elevated shedding was recorded on ${elevatedShedEntries.first().dateKey}. The system does not classify increased shedding as routine or harmless without clinician review.",
                    recommendedAction = "Continue documenting daily observations and consult your prescribing clinician if elevated shedding persists or is accompanied by scalp symptoms.",
                    severity = ClinicalAdvisorySeverity.WARNING
                )
            )
        }

        val treatmentsWithSideEffects = treatments.filter {
            it.reportedSideEffects.isNotEmpty() || it.sideEffectNotes.isNotBlank()
        }
        for (treatment in treatmentsWithSideEffects) {
            val effectsSummary = (treatment.reportedSideEffects + listOfNotNull(treatment.sideEffectNotes.ifBlank { null }))
                .joinToString(", ")
            advisories.add(
                ClinicalSafetyAdvisory(
                    title = "Adverse Effect Follow-Up: ${treatment.productName}",
                    message = "Reported symptoms while using '${treatment.productName}': $effectsSummary.",
                    recommendedAction = "Contact your prescribing dermatologist/doctor promptly to review these symptoms. This application never recommends changing prescribed dosages or substituting medications.",
                    severity = ClinicalAdvisorySeverity.URGENT_MEDICAL_FOLLOWUP
                )
            )
        }

        val severeScalpEntries = recentEntries.filter {
            it.dandruffEnum() == ScalpSeverityLevel.SEVERE || it.itchingEnum() == ScalpSeverityLevel.SEVERE
        }
        if (severeScalpEntries.isNotEmpty()) {
            advisories.add(
                ClinicalSafetyAdvisory(
                    title = "Scalp Inflammation / Severe Irritation Notice",
                    message = "Severe dandruff or scalp itching was logged on ${severeScalpEntries.first().dateKey}.",
                    recommendedAction = "Seek dermatologist guidance to rule out seborrheic dermatitis, psoriasis, or contact dermatitis before applying topical products.",
                    severity = ClinicalAdvisorySeverity.WARNING
                )
            )
        }

        return advisories
    }

    /**
     * Generates a Monthly Hair Progress Report for [yearMonth] (e.g. `"2026-12"`),
     * clearly distinguishing Observed Changes from Clinical Conclusions.
     */
    fun generateMonthlyReport(
        yearMonth: String,
        allJournalEntries: List<HairJournalEntry>,
        nutrientEvaluations: List<HairNutrientEvaluation>,
        treatments: List<HairTreatmentRecord>,
        pastSevenDateKeys: List<String>
    ): HairMonthlyReport {
        val monthEntries = allJournalEntries
            .filter { it.dateKey.startsWith(yearMonth) }
            .sortedBy { it.dateKey }

        val frontalCount = monthEntries.count { it.frontalPhotoRef.isNotBlank() }
        val crownCount = monthEntries.count { it.crownPhotoRef.isNotBlank() }
        val topCount = monthEntries.count { it.topPhotoRef.isNotBlank() }

        val earliest = monthEntries.firstOrNull()
        val latest = monthEntries.lastOrNull()

        val hairlinePair = if (earliest != null && latest != null) {
            earliest.hairlineVisualScore to latest.hairlineVisualScore
        } else null
        val crownPair = if (earliest != null && latest != null) {
            earliest.crownVisualScore to latest.crownVisualScore
        } else null
        val densityPair = if (earliest != null && latest != null) {
            earliest.densityAppearanceScore to latest.densityAppearanceScore
        } else null

        val elevatedShedDays = monthEntries.count {
            it.sheddingEnum() == SheddingObservationLevel.ELEVATED ||
                it.sheddingEnum() == SheddingObservationLevel.SEVERE_PERSISTENT
        }
        val scalpSymptomDays = monthEntries.count {
            it.dandruffEnum() != ScalpSeverityLevel.NONE || it.itchingEnum() != ScalpSeverityLevel.NONE
        }
        val avgShed = if (monthEntries.isNotEmpty()) {
            monthEntries.map { it.estimatedShedCount }.average().roundToInt()
        } else null

        val nutritionAdequacyPct = if (nutrientEvaluations.isEmpty()) 0 else {
            nutrientEvaluations.map { it.completionPercent.coerceAtMost(100) }.average().roundToInt()
        }

        val adherencePct = calculateWeeklyTreatmentAdherencePercent(treatments, pastSevenDateKeys)
        val advisories = evaluateClinicalSafetyAdvisories(allJournalEntries, treatments)

        val observedChanges = buildList {
            if (monthEntries.isEmpty()) {
                add("No hair journal entries recorded yet for $yearMonth.")
            } else {
                add("Logged ${monthEntries.size} journal entry(s) between ${earliest?.dateKey} and ${latest?.dateKey} with ${frontalCount + crownCount + topCount} progress photograph(s) ($frontalCount frontal, $crownCount crown, $topCount top-of-head).")
                if (hairlinePair != null && crownPair != null && densityPair != null) {
                    add("Self-observed visual appearance ratings shifted from ${hairlinePair.first}/5 to ${hairlinePair.second}/5 (Hairline), ${crownPair.first}/5 to ${crownPair.second}/5 (Crown), and ${densityPair.first}/5 to ${densityPair.second}/5 (Overall Visual Appearance).")
                }
                add("Recorded average daily shed estimate of ${avgShed ?: 0} strands/day, with $elevatedShedDays day(s) of elevated/severe shedding and $scalpSymptomDays day(s) noting dandruff or itching.")
            }
            add("Hair-supporting 10-nutrient dietary adequacy averaged $nutritionAdequacyPct% against reference intakes.")
            if (treatments.isNotEmpty()) {
                add("Clinician-prescribed treatment adherence across ${treatments.size} logged regimen(s) is $adherencePct%.")
            } else {
                add("No clinician-prescribed treatments are currently logged in the Treatment Tracker.")
            }
        }

        val clinicalBoundaries = listOf(
            "Observed Changes vs. Clinical Conclusions: Visual photographs and self-ratings document external hair appearance only and do NOT measure microscopic follicle density (hairs/cm²) or diagnose androgenetic alopecia, telogen effluvium, or scarring alopecias.",
            "Nutritional Adequacy Boundary: Dietary intake gaps identify whole-food optimization opportunities; biochemical deficiencies (such as low serum ferritin, 25-OH vitamin D, or vitamin B12) can only be confirmed through laboratory blood testing interpreted by a physician.",
            "Treatment & Shedding Safety: Increased shedding or scalp irritation during any topical or oral regimen must be evaluated by your prescribing dermatologist rather than assumed to be temporary initial shedding, and prescribed dosages must never be modified without physician instruction."
        )

        return HairMonthlyReport(
            yearMonth = yearMonth,
            journalEntriesCount = monthEntries.size,
            frontalPhotosCount = frontalCount,
            crownPhotosCount = crownCount,
            topPhotosCount = topCount,
            earliestDateInMonth = earliest?.dateKey,
            latestDateInMonth = latest?.dateKey,
            hairlineScoreStartToEnd = hairlinePair,
            crownScoreStartToEnd = crownPair,
            densityAppearanceStartToEnd = densityPair,
            elevatedOrSevereSheddingDays = elevatedShedDays,
            dandruffOrItchingDays = scalpSymptomDays,
            averageDailyShedEstimate = avgShed,
            nutritionAdequacyPercent = nutritionAdequacyPct,
            treatmentAdherencePercent = adherencePct,
            observedChangesSummary = observedChanges,
            clinicalBoundariesAndConclusions = clinicalBoundaries,
            activeMedicalAdvisories = advisories
        )
    }
}
