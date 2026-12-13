package com.example.data

import android.graphics.Bitmap
import com.example.domain.AssistantChatMessage
import com.example.domain.BodyMetricLog
import com.example.domain.ComputedDietPlan
import com.example.domain.DailyCheckin
import com.example.domain.FoodLogEntry
import com.example.domain.FullHealthProfile
import com.example.domain.HairIntelligenceEngine
import com.example.domain.HairJournalEntry
import com.example.domain.HairTreatmentRecord
import com.example.domain.NutrientCategory
import com.example.domain.NutrientEngine
import com.example.domain.NutrientKey
import com.example.domain.PersonalSevenDayDietEngine
import com.example.domain.WorkoutSessionLog
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.withTimeout
import kotlin.math.roundToInt

/**
 * Conversational AI Personal Health Assistant grounded in the authenticated user's
 * real Firestore records across all NutriLevel AI modules.
 * Supports Nutrition ("Nutri AI – Your Personal Food Assistant"), Hair ("Hair Health Assistant"
 * with real multimodal photo comparison), and general health guidance.
 */
object AiHealthAssistantService {

    /**
     * The 9 canonical example questions required by Phase 8, plus a 10th capability prompt
     * for generating a comprehensive weekly health report.
     */
    val canonicalExampleQuestions: List<String> = listOf(
        "What should I eat today?",
        "How much protein have I consumed?",
        "Suggest an affordable high-protein dinner.",
        "Which nutrients am I not getting enough of?",
        "Suggest a vegetarian alternative to eggs.",
        "Summarize my last seven days of workouts.",
        "Compare my latest hair photographs with the previous month.",
        "Prepare a weekly grocery list.",
        "Help me understand my ferritin result."
    )

    const val WEEKLY_HEALTH_REPORT_PROMPT: String =
        "Generate my comprehensive Weekly Health Report covering my 7-day nutrition consistency, macro & micronutrient gaps, workout performance, hair journal observations, and prescribed treatment adherence."

    private const val SYSTEM_INSTRUCTION_TEXT = """
You are the NutriLevel AI Personal Health, Nutrition, Lean Body & Hair Recovery Assistant.

CAPABILITIES YOU SUPPORT:
1. Explain nutritional values (macros, vitamins A–K, minerals, omega-3/6, amino acids, fibre, sodium, added sugars).
2. Suggest meals tailored to the user's diet preference (Vegetarian, Eggetarian, Non-vegetarian, Vegan), regional cuisine, budget, and calorie/macro targets.
3. Suggest food alternatives (including vegetarian/vegan swaps and budget-friendly regional staples).
4. Explain nutrient functions in human metabolism, lean muscle recovery, and hair follicle biology.
5. Suggest workouts adapted to the user's fitness level, home/gym setting, equipment, and physical limitations.
6. Summarize workout performance over the past 7 days and overall training history.
7. Explain hair-health nutrition (Protein, Iron, Zinc, Vitamin D, Vitamin B12, Biotin, Vitamin C, Vitamin E, Folate, Omega-3) and distinguish deficiency evidence vs. normal hair biology.
8. Summarize hair journal observations and chronological photo/scalp comparisons across dates.
9. Explain user-entered laboratory results (such as ferritin, vitamin D, B12, CBC, thyroid) in general educational terms.
10. Generate comprehensive weekly health reports and weekly grocery lists grounded in the user's meal plan and logs.

MANDATORY EVIDENCE & CLINICAL SAFETY RULES:
- Use the authenticated user's actual data provided in the GROUNDED USER CONTEXT block. Quote their real numbers (consumed vs. target calories, remaining calories & protein, micronutrients, logged meals, active 7-day diet plan, workouts, hair journal entries, treatment adherence, and lab notes).
- STRICT CALORIE GUARDRAIL: Respect the user's configured target calories (default 1,950 kcal; preferred 1,900–2,000 kcal; occasional upper limit 2,200 kcal). NEVER recommend or generate a 2,500 kcal meal plan, and never exceed the target without clearly explaining why.
- Never fabricate food prices or nutrition numbers; cite the provided editable INR retail estimates and ICMR-NIN / USDA FoodData Central / Open Food Facts sources.
- Never overwrite the user's meal plan silently — present clear swap options with exact grams, macros, and estimated INR cost, and invite the user to apply the swap in their meal plan if they confirm.
- Explicitly identify estimates (such as MET-based workout calorie expenditure, waist-to-height body fat estimates, retail price estimates, or visual self-assessment scores) and distinguish unmeasured nutrients ("Unavailable in source label") from zero intake.
- NEVER fabricate laboratory values. If the user asks about a lab test (e.g., ferritin) that is not recorded in their User-Entered Laboratory Results, explicitly state that no numeric value is currently entered in their profile and explain the lab marker in general educational terms.
- NEVER diagnose hair loss, alopecia types, promise guaranteed regrowth, or claim to measure actual follicle density from photographs. Always note lighting/angle/hair-length uncertainty when discussing visual appearance across photos.
- NEVER prescribe medications or clinical supplements.
- NEVER independently modify, stop, or alter the dosage/schedule of any doctor-prescribed treatment (such as minoxidil, finasteride, medicated shampoos, or clinical supplements).
- Clearly identify when a professional medical or dermatological assessment is appropriate.
"""

    private val primaryModel: GenerativeModel by lazy {
        Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = generationConfig {
                temperature = 0.3f
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.LOW
                }
            },
            systemInstruction = content {
                text(SYSTEM_INSTRUCTION_TEXT)
            }
        )
    }

    private val fallbackModel: GenerativeModel by lazy {
        Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = generationConfig {
                temperature = 0.3f
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.MINIMAL
                }
            },
            systemInstruction = content {
                text(SYSTEM_INSTRUCTION_TEXT)
            }
        )
    }

    /**
     * Pure deterministic builder that compiles all 10 required user data streams from Firestore
     * into a structured grounding context for the AI Personal Health Assistant:
     * 1. Health profile
     * 2. Food logs (today's meals + 7-day history)
     * 3. Nutrition targets & 35-nutrient adequacy/gaps
     * 4. Active 7-day meal plan & verified reference prices
     * 5. Workout history & weekly split
     * 6. Hair journal (chronological comparison across entries)
     * 7. Treatment schedule & adherence
     * 8. User-entered laboratory results & confirmed deficiencies
     * 9. Food preferences & allergies
     * 10. Daily food budget & regional cuisine
     */
    fun buildGroundedContextSummary(
        fullProfile: FullHealthProfile,
        todayAggregated: NutrientEngine.AggregatedNutrientDay?,
        recentWorkouts: List<WorkoutSessionLog>,
        recentBodyMetrics: List<BodyMetricLog>,
        latestHairJournal: HairJournalEntry?,
        activeTreatments: List<HairTreatmentRecord>,
        todayEntries: List<FoodLogEntry> = emptyList(),
        sevenDayLogsByDate: Map<String, List<FoodLogEntry>> = emptyMap(),
        allHairJournalEntries: List<HairJournalEntry> = emptyList(),
        activeDietPlan: ComputedDietPlan? = null,
        todayCheckin: DailyCheckin? = null
    ): String {
        val core = fullProfile.core
        val life = fullProfile.lifestyle
        val clin = fullProfile.clinical

        val effectiveAggregated = todayAggregated
            ?: if (todayEntries.isNotEmpty()) NutrientEngine.aggregateFoodEntries(todayEntries) else null

        val calConsumed = (effectiveAggregated?.valueOrNull(NutrientKey.CALORIES) ?: 0.0).roundToInt()
        val calRemaining = (core.targetCalories - calConsumed)
        val proteinG = effectiveAggregated?.valueOrNull(NutrientKey.PROTEIN) ?: 0.0
        val proteinRemaining = (core.targetProteinG - proteinG).roundToInt()
        val carbsG = effectiveAggregated?.valueOrNull(NutrientKey.CARBS) ?: 0.0
        val fatG = effectiveAggregated?.valueOrNull(NutrientKey.TOTAL_FAT) ?: 0.0
        val fiberG = effectiveAggregated?.valueOrNull(NutrientKey.DIETARY_FIBER) ?: 0.0

        // Today's logged food items by meal slot
        val todayMealsSummary = if (todayEntries.isEmpty()) {
            "No food items logged today yet (0 kcal consumed; planned meals are NOT auto-counted until logged as eaten)."
        } else {
            todayEntries.joinToString("; ") { entry ->
                "[${entry.slotEnum().label}] ${entry.foodName} (${entry.portionGrams.roundToInt()}g, ${entry.calories} kcal, ${entry.proteinG}g protein, source: ${entry.sourceEnum().label})"
            }
        }

        // 7-day nutrition consistency summary
        val activeSevenDays = sevenDayLogsByDate.filterValues { it.isNotEmpty() }
        val sevenDayNutritionSummary = if (activeSevenDays.isEmpty()) {
            if (todayEntries.isNotEmpty()) {
                "1 active logging day in the last 7 days (today: $calConsumed kcal, ${proteinG.roundToInt()}g protein)."
            } else {
                "0 days logged in the last 7 days."
            }
        } else {
            val avgCal = activeSevenDays.values.map { dayList -> dayList.sumOf { it.calories } }.average().roundToInt()
            val avgProt = activeSevenDays.values.map { dayList -> dayList.sumOf { it.proteinG } }.average().roundToInt()
            "${activeSevenDays.size}/7 days logged • 7-day avg on logged days: $avgCal kcal/day, ${avgProt}g protein/day."
        }

        // Vitamin & Mineral intake and gaps across the 35 nutrients
        val hairEval = if (effectiveAggregated != null) {
            HairIntelligenceEngine.evaluateHairNutrients(
                fullProfile = fullProfile,
                todayAggregated = effectiveAggregated,
                sevenDayLogsByDate = sevenDayLogsByDate,
                customCatalogItems = emptyList()
            )
        } else {
            emptyList()
        }
        val hairGaps = hairEval.filter { it.nutritionalGap > 0.01 }
            .joinToString(", ") {
                "${it.nutrient.label} (consumed ${it.formattedConsumedToday()} vs target ${it.formattedReferenceTarget()}, gap ${it.formattedGap()})"
            }
            .ifEmpty {
                if (effectiveAggregated == null || effectiveAggregated.totalEntriesCount == 0) {
                    "No food logged today — all 10 hair-health nutrients currently at 0% of daily reference intake"
                } else {
                    "All 10 monitored hair nutrients met today"
                }
            }

        val measuredMicroSummary = if (effectiveAggregated == null || effectiveAggregated.totalEntriesCount == 0) {
            "No micronutrients logged today yet."
        } else {
            NutrientKey.entries
                .filter { it.category == NutrientCategory.VITAMIN || it.category == NutrientCategory.MINERAL || it.category == NutrientCategory.ADDITIONAL }
                .joinToString(", ") { key ->
                    val v = effectiveAggregated.valueOrNull(key)
                    if (v == null) "${key.label}: Unavailable" else "${key.label}: ${NutrientEngine.formatNumber(v)} ${key.unit}"
                }
        }

        // Active 7-Day Meal Plan summary
        val mealPlanSummary = if (activeDietPlan == null || activeDietPlan.days.isEmpty()) {
            "No active meal plan in memory; suggest meals from ICMR-NIN & USDA whole foods matching user's ${life.dietType} diet, ${life.regionalCuisine} cuisine, and ${life.dailyFoodBudget} budget, staying within ${PersonalSevenDayDietEngine.PREFERRED_CALORIE_MIN}–${PersonalSevenDayDietEngine.PREFERRED_CALORIE_MAX} kcal/day (upper occasional limit ${PersonalSevenDayDietEngine.UPPER_OCCASIONAL_CALORIE_LIMIT} kcal)."
        } else {
            val daysText = activeDietPlan.days.joinToString(" || ") { day ->
                val slots = day.meals.joinToString("; ") { slot ->
                    "${slot.slot.label}: ${slot.mealTitle} (${slot.totalCalories} kcal, ${slot.totalProteinG.roundToInt()}g P, ~₹${slot.estimatedMealCostInr().roundToInt()})"
                }
                "${day.dayTitle} (${day.dayCalories} kcal, ${day.dayProteinG.roundToInt()}g P, ~₹${day.dayEstimatedCostInr().roundToInt()}): $slots"
            }
            "Active 7-Day Personal Plan (Target ${activeDietPlan.safeDailyCalorieTarget} kcal, preferred 1900–2000 kcal, max 2200 kcal): $daysText"
        }

        // Verified catalog reference retail prices (editable estimates in INR)
        val priceReferenceSummary = listOf(
            "icmr_soya_chunks_raw",
            "usda_whole_egg_boiled",
            "usda_chicken_breast_grilled",
            "icmr_paneer_raw",
            "icmr_tofu_firm_raw",
            "icmr_curd_dahi",
            "usda_greek_yogurt_plain",
            "usda_rolled_oats_raw",
            "icmr_vegetable_poha_cooked",
            "icmr_brown_rice_cooked",
            "icmr_whole_wheat_roti",
            "icmr_banana_robusta_ripe",
            "icmr_roasted_peanuts_palli",
            "icmr_andhra_toor_dal_pappu",
            "icmr_toned_milk_boiled"
        ).mapNotNull { FoodCompositionCatalog.findById(it) }.joinToString("; ") { item ->
            val p100 = item.nutrientsPer100g[NutrientKey.PROTEIN.key]?.roundToInt() ?: 0
            val k100 = item.nutrientsPer100g[NutrientKey.CALORIES.key]?.roundToInt() ?: 0
            "${item.name}: ~₹${item.defaultPricePerKgInr.roundToInt()}/kg (${k100} kcal, ${p100}g P per 100g)"
        }

        // Latest body metrics
        val latestWeight = recentBodyMetrics.firstOrNull()?.weightKg ?: core.weightKg
        val latestWaist = recentBodyMetrics.firstOrNull()?.waistCm
        val latestBf = recentBodyMetrics.firstOrNull()?.bodyFatPercent
        val latestLean = recentBodyMetrics.firstOrNull()?.leanMassKg

        // Weekly workout schedule summary
        val prescribedSplitSummary =
            "Mon: Push (Bench Press 4x10, Incline DB Press 3x12, Seated DB Shoulder Press 3x12, Tricep Dips 3x10, Push-ups 3x15, Plank 3x45s) | " +
                "Tue: Pull (Pull-ups 4x6-8, Lat Pulldown 3x12, Seated Cable Row 3x12, DB Curl 3x12, Hammer Curl 3x10, Hanging Leg Raises 3x12) | " +
                "Wed: Legs (Barbell Squat 4x12, Leg Press 3x12, RDL 3x10, Walking Lunges 3x12, Standing Calf Raises 4x20, Jump Squats 3x10) | " +
                "Thu: Abs & Core + Cardio (Crunches 3x20, Leg Raises 3x15, Russian Twists 3x20, Bicycle Crunches 3x20, Plank 3x60s, Mountain Climbers 3x30s, Treadmill 20-25 min) | " +
                "Fri: Full Body Calisthenics (Burpees 3x10, Push-ups 3x20, Pull-ups 3xMax, Goblet Squats 3x15, Mountain Climbers 3x30s, Plank 3x1 min) | " +
                "Sat: Cardio (Running 25-30 min, HIIT 30s sprint + 30s walk x10, Stretching 15 min) | " +
                "Sun: Recovery (Rest, optional light walk & gentle stretching)."

        val workoutSummary = if (recentWorkouts.isEmpty()) {
            "No workout sessions logged yet."
        } else {
            val last7Workouts = recentWorkouts.take(7)
            val totalMinutes7d = last7Workouts.sumOf { it.durationMinutes }
            val totalKcal7d = last7Workouts.sumOf { it.estimatedCaloriesBurned }
            val totalVolume7d = last7Workouts.sumOf { it.totalVolumeKg }.roundToInt()
            val sessionDetails = last7Workouts.joinToString("; ") {
                "${it.dateKey}: ${it.workoutTitle} (${it.durationMinutes} min, ${it.totalSetsCompleted} sets, ${it.totalVolumeKg.roundToInt()} kg vol, RPE ${it.rpeScore}/10, ~${it.estimatedCaloriesBurned} kcal est.)"
            }
            "${recentWorkouts.size} total sessions logged. Last ${last7Workouts.size} sessions summary: $totalMinutes7d min total, ~$totalKcal7d kcal estimated MET expenditure, $totalVolume7d kg total volume. Sessions: $sessionDetails"
        }

        // Chronological Hair Journal summary (latest + previous/baseline for side-by-side comparison)
        val sortedHairHistory = if (allHairJournalEntries.isNotEmpty()) {
            allHairJournalEntries
        } else {
            listOfNotNull(latestHairJournal)
        }
        val hairSummary = if (sortedHairHistory.isEmpty()) {
            "No hair journal entries or progress photographs logged yet."
        } else {
            val newest = sortedHairHistory.first()
            val oldestOrPrevious = sortedHairHistory.last().takeIf { sortedHairHistory.size > 1 }
            buildString {
                append("Total entries: ${sortedHairHistory.size}. ")
                append("Latest entry (${newest.dateKey}): Hairline visual score ${newest.hairlineVisualScore}/5, Crown ${newest.crownVisualScore}/5, Density appearance ${newest.densityAppearanceScore}/5, Shedding ${newest.sheddingEnum().label}, Dandruff ${newest.dandruffEnum().label}, Itching ${newest.itchingEnum().label}")
                if (newest.generalNotes.isNotBlank()) append(", Notes: '${newest.generalNotes}'")
                append(". ")
                if (oldestOrPrevious != null) {
                    append("Previous/Baseline comparison entry (${oldestOrPrevious.dateKey}): Hairline ${oldestOrPrevious.hairlineVisualScore}/5, Crown ${oldestOrPrevious.crownVisualScore}/5, Density appearance ${oldestOrPrevious.densityAppearanceScore}/5, Shedding ${oldestOrPrevious.sheddingEnum().label}, Dandruff ${oldestOrPrevious.dandruffEnum().label}.")
                } else {
                    append("Only 1 entry recorded so far; log a follow-up entry next month for chronological comparison.")
                }
            }
        }

        // Treatment schedule & adherence
        val treatmentSummary = if (activeTreatments.isEmpty()) {
            "No clinician-prescribed treatments currently entered."
        } else {
            activeTreatments.joinToString("; ") {
                "${it.productName} (Ingredients: ${it.activeIngredients.ifBlank { "Per label" }}, Prescribed Frequency: ${it.prescribedFrequency}, Target: ${it.weeklyTargetDoses} doses/wk, Completed dates count: ${it.completedDates.size}, Clinician: ${it.prescribingClinician.ifBlank { "Prescribing physician" }})"
            }
        }

        return buildString {
            appendLine("=== AUTHENTICATED USER GROUNDED RECORDS (FIRESTORE) ===")
            appendLine("1. HEALTH PROFILE: Name: ${core.displayName} | Age: ${core.age} | Biological Sex: ${core.biologicalSex} | Height: ${core.heightCm} cm | Weight: $latestWeight kg | Country: ${core.country} (${core.unitSystem}) | Activity: ${core.activityLevel} | Primary Goal: ${core.primaryGoal} | Active Goals: ${core.healthGoals.joinToString()}")
            if (latestWaist != null && latestBf != null) {
                appendLine("   Lean Body Check-In (Estimated via waist-to-height ratio): Waist $latestWaist cm | Est. Body Fat: $latestBf% | Est. Lean Mass: ${latestLean ?: "N/A"} kg")
            }
            if (todayCheckin != null) {
                appendLine("   Today's Hydration & Readiness: Water ${todayCheckin.waterMl}/${core.targetWaterMl} ml | Sleep ${todayCheckin.sleepHours}h | Energy ${todayCheckin.energyScore}/10")
            }
            appendLine("2. FOOD PREFERENCES & BUDGET: Diet Type: ${life.dietType} | Regional Cuisine: ${life.regionalCuisine} | Daily Food Budget: ${life.dailyFoodBudget} | Allergies: ${life.allergies.joinToString().ifEmpty { "None" }} | Intolerances: ${life.intolerances.joinToString().ifEmpty { "None" }} | Disliked Ingredients: ${life.dislikedIngredients.joinToString().ifEmpty { "None" }}")
            appendLine("3. NUTRITION TARGETS & TODAY'S CONSUMPTION: Calories: $calConsumed / ${core.targetCalories} kcal (${if (calRemaining >= 0) "$calRemaining kcal remaining" else "${-calRemaining} kcal over target"}) | Protein: ${NutrientEngine.formatNumber(proteinG)} / ${core.targetProteinG} g (${if (proteinRemaining >= 0) "${proteinRemaining}g remaining" else "${-proteinRemaining}g over target"}) | Carbs: ${NutrientEngine.formatNumber(carbsG)} / ${core.targetCarbsG} g | Fat: ${NutrientEngine.formatNumber(fatG)} / ${core.targetFatG} g | Dietary Fibre: ${NutrientEngine.formatNumber(fiberG)} / ${core.targetFiberG} g")
            appendLine("   Calorie Rules: Maintenance 2200–2300 kcal | Deficit 300–400 kcal | Preferred Daily Intake 1900–2000 kcal (default 1950 kcal) | Upper Occasional Limit 2200 kcal | Never auto-generate 2500 kcal.")
            appendLine("   Key Hair Micronutrient Targets: Iron ${core.targetIronMg} mg | Zinc ${core.targetZincMg} mg | Vitamin D ${core.targetVitaminDIu} IU | Biotin ${core.targetBiotinMcg} mcg")
            appendLine("4. TODAY'S FOOD LOGS: $todayMealsSummary")
            appendLine("   7-DAY NUTRITION HISTORY: $sevenDayNutritionSummary")
            appendLine("   TODAY'S 35-NUTRIENT MICRONUTRIENT PROFILE (ICMR-NIN / USDA FDC): $measuredMicroSummary")
            appendLine("   10 HAIR-HEALTH NUTRIENT GAPS TODAY: $hairGaps")
            appendLine("5. SAVED 7-DAY PERSONAL MEAL PLAN: $mealPlanSummary")
            appendLine("   VERIFIED CATALOG REFERENCE PRICES (Editable INR Estimates): $priceReferenceSummary")
            appendLine("6. FITNESS PROFILE & WORKOUT HISTORY: Level: ${life.fitnessLevel} | Setting: ${life.workoutSetting} | Equipment: ${life.availableEquipment.joinToString().ifEmpty { "Bodyweight" }} | Weekly Target: ${life.weeklyWorkoutDays} days | Physical Limitations: ${life.physicalLimitations.ifBlank { "None" }}")
            appendLine("   User's Weekly Workout Routine: $prescribedSplitSummary")
            appendLine("   Logged Workout Performance: $workoutSummary")
            appendLine("7. HAIR HEALTH PROFILE & JOURNAL: Concerns: ${clin.hairConcerns.joinToString().ifEmpty { "None specified" }} | Dermatologist Diagnosis: ${clin.dermatologistDiagnosis.ifBlank { "None recorded" }}")
            appendLine("   Hair Journal Observations & Photo Comparison: $hairSummary")
            appendLine("8. CLINICIAN-PRESCRIBED TREATMENT SCHEDULE: $treatmentSummary")
            appendLine("9. USER-ENTERED LABORATORY RESULTS & MEDICAL RECORDS: Lab Results Summary: ${clin.labResultsSummary.ifBlank { "No laboratory values entered by user" }} | Clinician-Confirmed Deficiencies: ${clin.confirmedDeficiencies.joinToString().ifEmpty { "None recorded" }} | Existing Supplements: ${clin.existingSupplements.joinToString().ifEmpty { "None recorded" }} | Prescribed Medications: ${clin.prescribedMedications.joinToString().ifEmpty { "None recorded" }} | Dietary Restrictions: ${clin.dietaryRestrictions.joinToString().ifEmpty { "None recorded" }}")
        }.trim()
    }

    /**
     * Pure deterministic clinical safety post-processor that ensures every AI response
     * carries non-prescriptive medical disclaimers and source attribution tags when
     * medications, dosages, hair loss comparisons, or lab results are discussed.
     */
    fun enforceClinicalSafetyOutput(rawText: String): Pair<String, List<String>> {
        val cleaned = rawText.trim()
        val lower = cleaned.lowercase()
        val tags = mutableListOf(
            "GROUNDED_IN_FIRESTORE",
            "ICMR_NIN_USDA_SOURCES",
            "NO_PRESCRIPTION_OR_DIAGNOSIS"
        )

        val mentionsRxOrDosage = lower.contains("minoxidil") ||
            lower.contains("finasteride") ||
            lower.contains("dosage") ||
            lower.contains("prescription") ||
            lower.contains("minichek") ||
            lower.contains("follihair") ||
            lower.contains("8x-kt") ||
            lower.contains("treatment") ||
            lower.contains("medication")

        val mentionsDeficiencyOrLab = lower.contains("deficiency") ||
            lower.contains("ferritin") ||
            lower.contains("blood test") ||
            lower.contains("lab") ||
            lower.contains("serum") ||
            lower.contains("biomarker")

        val mentionsHairPhotoOrDiagnosis = lower.contains("hairline") ||
            lower.contains("crown") ||
            lower.contains("photograph") ||
            lower.contains("photo") ||
            lower.contains("shedding") ||
            lower.contains("alopecia") ||
            lower.contains("follicle") ||
            lower.contains("regrowth") ||
            lower.contains("baldness") ||
            lower.contains("thinning")

        val safetyFooter = buildList {
            if (mentionsRxOrDosage) {
                tags.add("CLINICIAN_REGIMEN_BOUNDARY")
                add("Clinical Reminder: Never start, stop, or alter the dosage or schedule of any prescription or over-the-counter treatment without consulting your prescribing dermatologist or physician.")
            }
            if (mentionsDeficiencyOrLab) {
                tags.add("LAB_VERIFICATION_REQUIRED")
                add("Evidence Note: Nutritional deficiencies and laboratory biomarkers (such as serum ferritin, vitamin D, or B12) cannot be inferred from symptoms alone and require interpretation by a qualified clinician.")
            }
            if (mentionsHairPhotoOrDiagnosis) {
                tags.add("NON_DIAGNOSTIC_VISUAL_TRACKING")
                add("Medical Assessment Note: Hair journal photographs track visual appearance over time and do not measure microscopic follicle density or diagnose hair loss conditions. Consult a board-certified dermatologist for clinical evaluation.")
            }
        }.joinToString("\n")

        val finalOutput = if (safetyFooter.isNotBlank() && !cleaned.contains("Clinical Reminder:") && !cleaned.contains("Evidence Note:")) {
            "$cleaned\n\n$safetyFooter"
        } else {
            cleaned
        }
        return finalOutput to tags.distinct()
    }

    suspend fun streamAssistantResponse(
        userQuestion: String,
        groundedContext: String,
        recentHistory: List<AssistantChatMessage>,
        onPartialUpdate: (String) -> Unit,
        domainMode: String = "GENERAL",
        attachedImages: List<Bitmap> = emptyList()
    ): Result<Pair<String, List<String>>> {
        val historyTranscript = recentHistory.takeLast(8).joinToString("\n") { msg ->
            "${msg.role}: ${msg.content.take(500)}"
        }

        val domainGuidance = when (domainMode.uppercase()) {
            "NUTRITION" -> """
                - You are "Nutri AI – Your Personal Food Assistant".
                - Focus specifically on the user's 1,950 kcal / 140 g protein lean-physique targets, 7-day personal diet plan, today's logged food, remaining calories & protein, budget-friendly Indian swaps (using verified catalog prices such as soya chunks, eggs, homemade curd, dal, roti, brown rice, paneer, chicken, oats, banana), and practical meal adjustments.
                - Always give exact quantities in grams, deterministic calories/protein, and estimated INR cost. Never exceed the user's daily calorie target without explaining why, and invite confirmation before changing their saved meal plan.
            """.trimIndent()
            "HAIR" -> """
                - You are the "Hair Health Assistant".
                - Focus specifically on hair-supporting nutrition (protein, iron, zinc, vitamin D, B12, biotin, folate, omega-3), gentle scalp & hair-care routines, hair journal summaries, and general visual photo-comparison observations.
                - If hair progress photographs are attached to this request, describe general visual appearance objectively (e.g., lighting, parting visibility, hair length) across the earlier vs. newer photo.
                - STRICT MEDICAL SAFETY: Never claim photographs reliably determine follicle density or health, never diagnose hair loss or alopecia, and never promise guaranteed regrowth. Clearly state uncertainty caused by lighting, camera angle, and hair styling. Never prescribe medicines, change prescribed treatment dosages, or advise stopping a dermatologist-prescribed regimen.
            """.trimIndent()
            else -> ""
        }

        val fullPrompt = buildString {
            appendLine(groundedContext)
            if (historyTranscript.isNotBlank()) {
                appendLine("\n=== RECENT CONVERSATION HISTORY ===")
                appendLine(historyTranscript)
            }
            if (attachedImages.isNotEmpty()) {
                appendLine("\n=== ATTACHED USER PROGRESS PHOTOGRAPHS ===")
                appendLine("${attachedImages.size} progress photo(s) attached in chronological order (earlier first, newest last) for general non-diagnostic visual observation only.")
            }
            appendLine("\n=== AUTHENTICATED USER QUESTION ===")
            appendLine(userQuestion.trim())
            appendLine(
                """
                
                === RESPONSE INSTRUCTIONS ===
                - Answer directly using the user's actual logged figures from the AUTHENTICATED USER GROUNDED RECORDS above.
                - Clearly label any estimated values (e.g., MET workout calorie estimates, retail INR cost estimates, body fat estimates, or portion estimates) and note when a nutrient is unmeasured rather than zero.
                - Reference ICMR-NIN Indian Food Composition Tables, USDA FoodData Central, or Open Food Facts when discussing food nutrient densities.
                - Never fabricate laboratory results if none are entered in section 9; explain the marker in general terms and advise consulting a physician.
                - Never diagnose hair loss, never prescribe medication, and never modify prescribed treatment schedules.
                $domainGuidance
                """.trimIndent()
            )
        }

        return try {
            val rawResponse = try {
                withTimeout(28_000L) {
                    streamFromModel(primaryModel, fullPrompt, attachedImages, onPartialUpdate)
                }
            } catch (primaryErr: Exception) {
                if (primaryErr is CancellationException) throw primaryErr
                withTimeout(38_000L) {
                    streamFromModel(fallbackModel, fullPrompt, attachedImages, onPartialUpdate)
                }
            }
            if (rawResponse.isBlank()) {
                return Result.failure(IllegalStateException("AI Assistant returned an empty response."))
            }
            Result.success(enforceClinicalSafetyOutput(rawResponse))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun streamFromModel(
        model: GenerativeModel,
        prompt: String,
        attachedImages: List<Bitmap>,
        onPartialUpdate: (String) -> Unit
    ): String {
        val buffer = StringBuilder()
        val flow = if (attachedImages.isEmpty()) {
            model.generateContentStream(prompt)
        } else {
            val multimodalContent = content {
                text(prompt)
                attachedImages.forEach { bmp -> image(bmp) }
            }
            model.generateContentStream(multimodalContent)
        }
        flow.collect { chunk ->
            val piece = chunk.text.orEmpty()
            if (piece.isNotEmpty()) {
                buffer.append(piece)
                onPartialUpdate(buffer.toString())
            }
        }
        return buffer.toString().trim()
    }
}
