package com.example.domain

import androidx.annotation.Keep
import com.example.data.FoodCompositionCatalog
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import kotlin.math.abs
import kotlin.math.roundToInt

enum class AnalyticsTimeframe(val label: String) {
    DAILY("Daily Report"),
    WEEKLY("Weekly Report"),
    MONTHLY("Monthly Report")
}

enum class GroceryCategory(val label: String) {
    PRODUCE_VEGETABLES_FRUITS("Vegetables & Fruits"),
    PROTEIN_DAIRY_EGGS_MEAT("Protein, Dairy, Eggs & Poultry/Fish"),
    GRAINS_PULSES_LEGUMES("Whole Grains, Dal & Legumes"),
    NUTS_SEEDS_HEALTHY_FATS("Nuts, Seeds & Healthy Oils"),
    SPICES_CONDIMENTS_OTHER("Pantry, Spices & Custom Items");

    companion object {
        fun fromRaw(raw: String): GroceryCategory =
            entries.firstOrNull { it.name == raw } ?: PRODUCE_VEGETABLES_FRUITS
    }
}

/**
 * Firestore document stored at `/users/{userId}/grocery_items/{itemId}`.
 */
@Keep
@IgnoreExtraProperties
data class SmartGroceryItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val foodId: String = "",
    val foodName: String = "",
    val category: String = GroceryCategory.PRODUCE_VEGETABLES_FRUITS.name,
    val dailyQuantityGrams: Double = 100.0,
    val weeklyQuantityGrams: Double = 700.0,
    val quantityDisplayLabel: String = "100 g/day • 700 g/week",
    val estimatedWeeklyCost: Double = 0.0,
    val costSupported: Boolean = false,
    val currencySymbol: String = "₹",
    val purchased: Boolean = false,
    val sourcePlanLabel: String = "Smart Meal Plan",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun categoryEnum(): GroceryCategory = GroceryCategory.fromRaw(category)

    fun formattedDailyQuantity(): String =
        if (dailyQuantityGrams >= 1000.0) {
            "${NutrientEngine.round2(dailyQuantityGrams / 1000.0)} kg/day"
        } else {
            "${dailyQuantityGrams.roundToInt()} g/day"
        }

    fun formattedWeeklyQuantity(): String =
        if (weeklyQuantityGrams >= 1000.0) {
            "${NutrientEngine.round2(weeklyQuantityGrams / 1000.0)} kg/week"
        } else {
            "${weeklyQuantityGrams.roundToInt()} g/week"
        }

    fun formattedCost(): String =
        if (costSupported && estimatedWeeklyCost > 0.0) {
            "$currencySymbol${estimatedWeeklyCost.roundToInt()} est./wk"
        } else {
            "Cost estimate unavailable"
        }

    fun toCreateMap(uid: String): Map<String, Any> = toUpdateMap().toMutableMap().apply {
        put("userId", uid)
        put("createdAt", FieldValue.serverTimestamp())
    }

    fun toUpdateMap(): Map<String, Any> {
        val safeDaily = dailyQuantityGrams.coerceIn(1.0, 10000.0)
        val safeWeekly = weeklyQuantityGrams.coerceIn(1.0, 70000.0)
        return mapOf(
            "foodId" to foodId.trim().take(80).ifEmpty { "custom_grocery" },
            "foodName" to foodName.trim().take(100).ifEmpty { "Grocery Item" },
            "category" to categoryEnum().name,
            "dailyQuantityGrams" to safeDaily,
            "weeklyQuantityGrams" to safeWeekly,
            "quantityDisplayLabel" to quantityDisplayLabel.trim().take(80).ifEmpty {
                "${safeDaily.roundToInt()} g/day • ${safeWeekly.roundToInt()} g/week"
            },
            "estimatedWeeklyCost" to estimatedWeeklyCost.coerceIn(0.0, 100000.0),
            "costSupported" to costSupported,
            "currencySymbol" to currencySymbol.trim().take(6).ifEmpty { "₹" },
            "purchased" to purchased,
            "sourcePlanLabel" to sourcePlanLabel.trim().take(80).ifEmpty { "Smart Meal Plan" },
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }
}

/**
 * Firestore document stored at `/users/{userId}/health_profile/notifications`.
 * Respects user notification preferences and allows disabling all or individual reminders.
 */
@Keep
@IgnoreExtraProperties
data class NotificationPreferencesDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val masterRemindersEnabled: Boolean = true,
    val mealRemindersEnabled: Boolean = true,
    val mealReminderTime: String = "08:30",
    val hydrationRemindersEnabled: Boolean = true,
    val hydrationIntervalHours: Int = 2,
    val workoutRemindersEnabled: Boolean = true,
    val workoutReminderTime: String = "18:00",
    val treatmentRemindersEnabled: Boolean = true,
    val treatmentReminderTime: String = "21:00",
    val weeklyReportRemindersEnabled: Boolean = true,
    val weeklyReportDay: String = "SUNDAY",
    val questRemindersEnabled: Boolean = true,
    val questReminderTime: String = "20:00",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = toUpdateMap().toMutableMap().apply {
        put("userId", uid)
        put("createdAt", FieldValue.serverTimestamp())
    }

    fun toUpdateMap(): Map<String, Any> = mapOf(
        "masterRemindersEnabled" to masterRemindersEnabled,
        "mealRemindersEnabled" to mealRemindersEnabled,
        "mealReminderTime" to mealReminderTime.trim().take(5).ifEmpty { "08:30" },
        "hydrationRemindersEnabled" to hydrationRemindersEnabled,
        "hydrationIntervalHours" to hydrationIntervalHours.coerceIn(1, 12),
        "workoutRemindersEnabled" to workoutRemindersEnabled,
        "workoutReminderTime" to workoutReminderTime.trim().take(5).ifEmpty { "18:00" },
        "treatmentRemindersEnabled" to treatmentRemindersEnabled,
        "treatmentReminderTime" to treatmentReminderTime.trim().take(5).ifEmpty { "21:00" },
        "weeklyReportRemindersEnabled" to weeklyReportRemindersEnabled,
        "weeklyReportDay" to weeklyReportDay.trim().take(15).ifEmpty { "SUNDAY" },
        "questRemindersEnabled" to questRemindersEnabled,
        "questReminderTime" to questReminderTime.trim().take(5).ifEmpty { "20:00" },
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

enum class ReminderCategory(
    val title: String,
    val channelSummary: String,
    val notificationId: Int
) {
    MEAL("Meal Nutrition Reminder", "Log your whole-food breakfast, lunch, or dinner to stay on track with your macro & hair nutrient targets.", 9101),
    HYDRATION("Cellular Hydration Reminder", "Drink 250–500 ml of water to maintain your daily hydration goal and endurance attribute.", 9102),
    WORKOUT("Workout Split Reminder", "Your personalized resistance & lean body workout session is ready.", 9103),
    TREATMENT("Clinician Treatment Reminder", "Follow your doctor-prescribed hair treatment schedule and log your dose check-in.", 9104),
    WEEKLY_REPORT("Weekly Health & Analytics Report", "Your 7-day nutrition, workout, weight trend, and hair adherence analytics summary is ready to review.", 9105),
    QUEST("Daily RPG Quest Reminder", "Review your active daily missions before midnight to claim verified XP.", 9106)
}

// ============================================================================
// PHASE 9 ANALYTICS REPORT DATA CLASSES
// ============================================================================

data class DailyAnalyticsReport(
    val dateKey: String,
    val caloriesConsumed: Int,
    val caloriesTarget: Int,
    val proteinConsumedG: Double,
    val proteinTargetG: Int,
    val carbsConsumedG: Double,
    val carbsTargetG: Int,
    val fatConsumedG: Double,
    val fatTargetG: Int,
    val fiberConsumedG: Double,
    val fiberTargetG: Int,
    val waterConsumedMl: Int,
    val waterTargetMl: Int,
    val completedMealSlots: List<MealSlot>,
    val totalMealEntriesCount: Int,
    val loggedMealsPreview: List<String>,
    val workoutCompletedToday: Boolean,
    val todayWorkoutSessionsCount: Int,
    val todayWorkoutMinutes: Int,
    val todayWorkoutCaloriesBurned: Int,
    val todayWorkoutTitles: List<String>
) {
    val caloriesProgress: Float
        get() = (caloriesConsumed.toFloat() / caloriesTarget.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
    val proteinProgress: Float
        get() = (proteinConsumedG.toFloat() / proteinTargetG.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
    val carbsProgress: Float
        get() = (carbsConsumedG.toFloat() / carbsTargetG.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
    val fatProgress: Float
        get() = (fatConsumedG.toFloat() / fatTargetG.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
    val hydrationProgress: Float
        get() = (waterConsumedMl.toFloat() / waterTargetMl.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
}

data class WeeklyMicronutrientStat(
    val key: NutrientKey,
    val dailyAverageValue: Double?,
    val dailyTargetValue: Double,
    val documentedDaysCount: Int
) {
    val adequacyPercent: Int
        get() = if (dailyAverageValue == null || dailyTargetValue <= 0.0) {
            0
        } else {
            ((dailyAverageValue / dailyTargetValue) * 100.0).roundToInt().coerceIn(0, 200)
        }

    fun formattedAverage(): String =
        if (dailyAverageValue == null) "Unavailable (0 documented logs)"
        else "${NutrientEngine.formatNumber(dailyAverageValue)} ${key.unit}/day"

    fun formattedTarget(): String =
        "${NutrientEngine.formatNumber(dailyTargetValue)} ${key.unit}/day"
}

data class WeeklyAnalyticsReport(
    val activeNutritionDaysCount: Int,
    val averageCaloriesPerActiveDay: Int,
    val targetCalories: Int,
    val averageProteinPerActiveDayG: Double,
    val targetProteinG: Int,
    val dailyCalorieSeries: List<Pair<String, Int>>,
    val dailyProteinSeries: List<Pair<String, Double>>,
    val micronutrientStats: List<WeeklyMicronutrientStat>,
    val workoutsCompletedThisWeek: Int,
    val targetWeeklyWorkouts: Int,
    val totalWeeklyWorkoutMinutes: Int,
    val totalWeeklyWorkoutVolumeKg: Double,
    val workoutConsistencyPercent: Int,
    val latestWeightKg: Double,
    val startingWeekWeightKg: Double,
    val weightDeltaKg: Double,
    val weightTrendPoints: List<Pair<String, Double>>,
    val weightTrendSummary: String,
    val questsCompletedCount: Int,
    val questsMissedCount: Int,
    val totalQuestXpEarned: Int,
    val questCompletionPercent: Int
)

data class HairTimelinePoint(
    val dateKey: String,
    val hairlineScore: Int,
    val crownScore: Int,
    val densityAppearanceScore: Int,
    val sheddingLabel: String,
    val dandruffLabel: String,
    val uploadedPhotoCount: Int,
    val notesPreview: String
)

data class TreatmentAdherenceStat(
    val productName: String,
    val prescribedFrequency: String,
    val completedDosesCount: Int,
    val expectedMonthlyDoses: Int,
    val adherencePercent: Int
)

data class MonthlyAnalyticsReport(
    val bodyCheckinsCount: Int,
    val startWeightKg: Double,
    val currentWeightKg: Double,
    val weightChangeKg: Double,
    val startWaistCm: Double?,
    val currentWaistCm: Double?,
    val waistChangeCm: Double?,
    val startBodyFatPct: Double?,
    val currentBodyFatPct: Double?,
    val bodyFatChangePct: Double?,
    val startLeanMassKg: Double?,
    val currentLeanMassKg: Double?,
    val leanMassChangeKg: Double?,
    val totalMonthlyWorkouts: Int,
    val totalMonthlyMinutes: Int,
    val totalMonthlyVolumeKg: Double,
    val workoutProgressionSummary: String,
    val hairJournalTimeline: List<HairTimelinePoint>,
    val hairTimelineProgressionNote: String,
    val treatmentAdherenceStats: List<TreatmentAdherenceStat>,
    val overallTreatmentAdherencePercent: Int,
    val distinctLoggedNutritionDays: Int,
    val totalFoodEntriesLogged: Int,
    val nutritionConsistencyPercent: Int,
    val longTermTrends: List<String>
)

data class AffordableBudgetMealSuggestion(
    val title: String,
    val ingredientsSummary: String,
    val calories: Int,
    val proteinG: Int,
    val estimatedCostInr: Int,
    val dietTag: String
)

data class FoodBudgetEvaluation(
    val dailyBudgetInr: Int,
    val weeklyBudgetInr: Int,
    val monthlyBudgetInr: Int,
    val estimatedDailyExpenseInr: Double,
    val estimatedWeeklyExpenseInr: Double,
    val estimatedMonthlyExpenseInr: Double,
    val targetCalories: Int,
    val targetProteinG: Int,
    val isWithinBudget: Boolean,
    val isBudgetRealisticForTargets: Boolean,
    val honestLimitationExplanation: String?,
    val affordableMealSuggestions: List<AffordableBudgetMealSuggestion>
)

/**
 * Pure deterministic analytics and smart grocery planning engine.
 * Every metric is computed directly from the user's real saved Firestore records.
 */
object AnalyticsAndPlanningEngine {

    /**
     * Legacy fallback retail food cost index (in INR ₹ per 100g) for older custom IDs.
     * Primary pricing is resolved dynamically via [FoodCompositionCatalog.findById] and custom user overrides.
     */
    private val REFERENCE_COST_INR_PER_100G: Map<String, Double> = mapOf(
        "icmr_moong_dal_cooked" to 5.5,
        "icmr_masoor_dal_tadka" to 15.0,
        "icmr_rajma_masala" to 6.5,
        "icmr_chana_masala" to 15.0,
        "icmr_paneer_bhurji" to 42.0,
        "icmr_palak_paneer" to 36.0,
        "icmr_roti_whole_wheat" to 6.5,
        "icmr_brown_rice_steamed" to 9.0,
        "icmr_idli_sambar" to 12.0,
        "icmr_egg_curry_two" to 18.0,
        "icmr_chicken_tikka_breast" to 38.0,
        "icmr_rohu_fish_curry" to 35.0,
        "icmr_curd_dahi_bowl" to 10.0,
        "icmr_spinach_palak_raw" to 8.0,
        "icmr_amla_indian_gooseberry" to 12.0,
        "icmr_guava_pink" to 9.0,
        "icmr_roasted_chana_sattu" to 14.0,
        "usda_whole_egg_boiled" to 16.0,
        "usda_chicken_breast_grilled" to 36.0,
        "usda_salmon_atlantic_cooked" to 110.0,
        "usda_oats_rolled_raw" to 22.0,
        "usda_almonds_raw" to 75.0,
        "usda_walnuts_raw" to 95.0,
        "usda_pumpkin_seeds_raw" to 65.0,
        "usda_flaxseeds_ground" to 32.0,
        "usda_greek_yogurt_plain" to 25.0,
        "usda_tofu_firm" to 24.0,
        "usda_broccoli_steamed" to 18.0,
        "usda_sweet_potato_baked" to 8.0,
        "usda_banana_ripe" to 6.0
    )

    fun resolvePricePer100gInr(
        foodId: String,
        customPriceOverrides: Map<String, Double> = emptyMap()
    ): Double? {
        val catalogItem = FoodCompositionCatalog.findById(foodId)
        if (catalogItem != null) {
            return catalogItem.pricePer100gInr(customPriceOverrides)
        }
        val customPerKg = customPriceOverrides[foodId]
        if (customPerKg != null && customPerKg > 0.0) {
            return NutrientEngine.round2(customPerKg / 10.0)
        }
        return REFERENCE_COST_INR_PER_100G[foodId]
    }

    /**
     * Evaluates the user's daily food budget (`₹100`, `₹150`, `₹200`, or custom) against
     * their active diet plan, today's logged food entries, and their calorie/protein targets
     * (~1,950 kcal & 140 g protein). Provides an honest limitation explanation whenever the
     * selected budget cannot realistically satisfy the targets.
     */
    fun evaluateFoodBudget(
        dailyBudgetInr: Int,
        targetCalories: Int,
        targetProteinG: Int,
        dietType: DietType,
        todayEntries: List<FoodLogEntry>,
        activeDietPlan: ComputedDietPlan?,
        customPriceOverrides: Map<String, Double> = emptyMap()
    ): FoodBudgetEvaluation {
        val safeBudget = dailyBudgetInr.coerceIn(30, 5000)
        val loggedTodayCost = todayEntries.sumOf { entry ->
            val per100g = resolvePricePer100gInr(entry.foodId, customPriceOverrides) ?: 10.0
            (entry.portionGrams / 100.0) * per100g
        }
        val activePlanDailyCost = activeDietPlan?.averageDailyCostInr(customPriceOverrides) ?: 0.0

        val estimatedDaily = when {
            activePlanDailyCost > 0.0 -> activePlanDailyCost
            loggedTodayCost > 0.0 -> NutrientEngine.round2(loggedTodayCost)
            else -> {
                // Estimate realistic baseline daily cost for targetProteinG & targetCalories
                val minCostPerGramProtein = if (dietType == DietType.VEGETARIAN) 0.72 else 0.68
                NutrientEngine.round2((targetProteinG * minCostPerGramProtein) + 32.0)
            }
        }
        val estimatedWeekly = NutrientEngine.round2(estimatedDaily * 7.0)
        val estimatedMonthly = NutrientEngine.round2(estimatedDaily * 30.0)

        // Minimum realistic daily cost in India (Andhra Pradesh retail prices) to hit ~140g protein & ~1,950 kcal:
        // Even using the most affordable protein staples (soya chunks ₹130/kg = ₹0.25/g protein,
        // roasted chana/dal ₹110-140/kg, rice ₹55/kg, eggs ₹140/kg, cooking oil & vegetables),
        // achieving 140g protein + 1,950 balanced calories + micronutrients realistically costs at least ~₹95-₹105/day.
        // With daily chicken breast, paneer, or fish, it realistically requires ~₹145-₹210/day.
        val minimumRealisticBudgetInr = ((targetProteinG * 0.52) + (targetCalories * 0.012)).roundToInt().coerceAtLeast(90)
        val comfortableNonVegOrPaneerBudgetInr = ((targetProteinG * 0.95) + 35).roundToInt()

        val isRealistic = safeBudget >= minimumRealisticBudgetInr
        val isWithin = estimatedDaily <= safeBudget + 5.0

        val honestLimitation = when {
            safeBudget < minimumRealisticBudgetInr -> {
                "Honest Budget Limitation: A daily budget of ₹$safeBudget/day cannot realistically provide ${targetProteinG}g protein and $targetCalories kcal from whole foods at typical Indian retail prices (minimum realistic floor is ~₹$minimumRealisticBudgetInr–₹110/day even when relying heavily on soya chunks, dal, rice, and peanuts). Either increase your daily budget to ₹100–₹150/day or rely primarily on soya chunks (meal maker), Andhra toor/moong dal, and roasted chana."
            }
            safeBudget <= 115 && targetProteinG >= 130 -> {
                "Tight Budget Notice (₹$safeBudget/day for ${targetProteinG}g protein): Daily chicken breast (~₹260/kg), paneer (~₹380/kg), or fish will exceed ₹$safeBudget/day. To hit ${targetProteinG}g protein and $targetCalories kcal within ₹$safeBudget/day, your plan must get 60–70% of its protein from Soya Chunks (Meal Maker at ~₹13/100g for 52g protein), Boiled Egg Whites/Whole Eggs, Roasted Chana (Putnalu), and Andhra Dal (Kandipappu)."
            }
            !isWithin && activePlanDailyCost > 0.0 -> {
                "Current meal plan averages ₹${estimatedDaily.roundToInt()}/day, which is ₹${(estimatedDaily - safeBudget).roundToInt()} above your ₹$safeBudget/day target. Use the 1-tap Ingredient Swap in the Diet Planner to replace higher-cost items (e.g., Chicken/Paneer/Almonds) with Soya Chunks, Eggs, Tofu, or Peanuts."
            }
            safeBudget < comfortableNonVegOrPaneerBudgetInr && (activeDietPlan?.focusPreset == DietPlanPreset.HIGH_PROTEIN_NON_VEG || dietType == DietType.VEGETARIAN) -> {
                "Budget Tip: At ₹$safeBudget/day, combine 1 daily serving of Chicken/Eggs or Paneer/Tofu with Soya Chunks (Meal Maker) and Andhra Dal to sustain ${targetProteinG}g protein without overspending."
            }
            else -> null
        }

        val suggestions = buildAffordableMealSuggestions(
            dailyBudgetInr = safeBudget,
            dietType = dietType
        )

        return FoodBudgetEvaluation(
            dailyBudgetInr = safeBudget,
            weeklyBudgetInr = safeBudget * 7,
            monthlyBudgetInr = safeBudget * 30,
            estimatedDailyExpenseInr = estimatedDaily,
            estimatedWeeklyExpenseInr = estimatedWeekly,
            estimatedMonthlyExpenseInr = estimatedMonthly,
            targetCalories = targetCalories,
            targetProteinG = targetProteinG,
            isWithinBudget = isWithin,
            isBudgetRealisticForTargets = isRealistic,
            honestLimitationExplanation = honestLimitation,
            affordableMealSuggestions = suggestions
        )
    }

    private fun buildAffordableMealSuggestions(
        dailyBudgetInr: Int,
        dietType: DietType
    ): List<AffordableBudgetMealSuggestion> {
        val isVeg = dietType == DietType.VEGETARIAN || dietType == DietType.VEGAN
        return buildList {
            // Tier 1: Ultra-budget staples (fits ₹100/day)
            add(
                AffordableBudgetMealSuggestion(
                    title = "Andhra Meal Maker (Soya Chunks) Curry + Sona Masoori Rice + Kandipappu",
                    ingredientsSummary = "60g raw soya chunks + 150g cooked Andhra toor dal + 180g cooked Sona Masoori rice + 5g oil",
                    calories = 625,
                    proteinG = 45,
                    estimatedCostInr = 28,
                    dietTag = "Vegetarian • High Protein/Rupee"
                )
            )
            if (!isVeg) {
                add(
                    AffordableBudgetMealSuggestion(
                        title = "Andhra Atukulu Upma (Vegetable Poha) + 2 Whole Boiled Eggs & 3 Egg Whites",
                        ingredientsSummary = "170g cooked poha with peanuts & curry leaves + 2 whole eggs + 3 egg whites",
                        calories = 490,
                        proteinG = 31,
                        estimatedCostInr = 34,
                        dietTag = "Eggetarian / Non-Veg • Budget"
                    )
                )
            } else {
                add(
                    AffordableBudgetMealSuggestion(
                        title = "Rolled Oats Porridge with Toned Milk, Soya Granules & Verusenaga Palli",
                        ingredientsSummary = "55g raw oats + 250ml toned milk + 35g raw soya granules + 15g roasted peanuts",
                        calories = 560,
                        proteinG = 37,
                        estimatedCostInr = 33,
                        dietTag = "Vegetarian • Breakfast"
                    )
                )
            }
            add(
                AffordableBudgetMealSuggestion(
                    title = "Spiced Senagalu Sundal (Boiled Chickpeas) + Putnalu (Roasted Chana) + Banana",
                    ingredientsSummary = "100g boiled chickpeas + 40g roasted chana + 1 medium banana (Aratipandu)",
                    calories = 395,
                    proteinG = 18,
                    estimatedCostInr = 18,
                    dietTag = "Vegetarian • Evening Snack"
                )
            )
            if (dailyBudgetInr >= 140) {
                if (!isVeg) {
                    add(
                        AffordableBudgetMealSuggestion(
                            title = "Grilled Chicken Breast / Andhra Chepala Pulusu + 2 Whole Wheat Rotis + Perugu",
                            ingredientsSummary = "160g raw chicken breast (or 180g Rohu fish curry) + 2 phulka rotis + 100g curd",
                            calories = 495,
                            proteinG = 46,
                            estimatedCostInr = 58,
                            dietTag = "Non-Vegetarian • Lean Six-Pack"
                        )
                    )
                } else {
                    add(
                        AffordableBudgetMealSuggestion(
                            title = "Firm Soy Tofu / Low-Fat Paneer Tikka Bhurji + 2 Whole Wheat Rotis + Vepudu",
                            ingredientsSummary = "140g firm tofu (or 110g low-fat paneer) + 2 rotis + 120g Andhra veg vepudu",
                            calories = 510,
                            proteinG = 32,
                            estimatedCostInr = 48,
                            dietTag = "Vegetarian • High-Protein Dinner"
                        )
                    )
                }
            }
        }
    }

    fun buildDailyReport(
        todayDateKey: String,
        fullProfile: FullHealthProfile,
        todayEntries: List<FoodLogEntry>,
        todayAggregated: NutrientEngine.AggregatedNutrientDay,
        todayCheckin: DailyCheckin,
        workoutLogs: List<WorkoutSessionLog>
    ): DailyAnalyticsReport {
        val core = fullProfile.core
        val cal = (todayAggregated.valueOrNull(NutrientKey.CALORIES) ?: 0.0).roundToInt()
        val prot = todayAggregated.valueOrNull(NutrientKey.PROTEIN) ?: 0.0
        val carbs = todayAggregated.valueOrNull(NutrientKey.CARBS) ?: 0.0
        val fat = todayAggregated.valueOrNull(NutrientKey.TOTAL_FAT) ?: 0.0
        val fiber = todayAggregated.valueOrNull(NutrientKey.DIETARY_FIBER) ?: 0.0

        val completedSlots = todayEntries
            .map { it.slotEnum() }
            .distinct()
            .sortedBy { it.ordinal }

        val todayWorkouts = workoutLogs.filter { it.dateKey == todayDateKey }
        val todayWorkoutMinutes = todayWorkouts.sumOf { it.durationMinutes }
        val todayWorkoutKcal = todayWorkouts.sumOf { it.estimatedCaloriesBurned }

        return DailyAnalyticsReport(
            dateKey = todayDateKey,
            caloriesConsumed = cal,
            caloriesTarget = core.targetCalories,
            proteinConsumedG = NutrientEngine.round2(prot),
            proteinTargetG = core.targetProteinG,
            carbsConsumedG = NutrientEngine.round2(carbs),
            carbsTargetG = core.targetCarbsG,
            fatConsumedG = NutrientEngine.round2(fat),
            fatTargetG = core.targetFatG,
            fiberConsumedG = NutrientEngine.round2(fiber),
            fiberTargetG = core.targetFiberG,
            waterConsumedMl = todayCheckin.waterMl,
            waterTargetMl = core.targetWaterMl,
            completedMealSlots = completedSlots,
            totalMealEntriesCount = todayEntries.size,
            loggedMealsPreview = todayEntries.map { "${it.slotEnum().label}: ${it.foodName} (${it.calories} kcal)" },
            workoutCompletedToday = todayWorkouts.isNotEmpty(),
            todayWorkoutSessionsCount = todayWorkouts.size,
            todayWorkoutMinutes = todayWorkoutMinutes,
            todayWorkoutCaloriesBurned = todayWorkoutKcal,
            todayWorkoutTitles = todayWorkouts.map { "${it.workoutTitle} (${it.durationMinutes} min)" }
        )
    }

    fun buildWeeklyReport(
        fullProfile: FullHealthProfile,
        todayEntries: List<FoodLogEntry>,
        sevenDayLogsByDate: Map<String, List<FoodLogEntry>>,
        workoutLogs: List<WorkoutSessionLog>,
        bodyMetrics: List<BodyMetricLog>,
        questHistory: List<QuestHistoryRecord>
    ): WeeklyAnalyticsReport {
        val core = fullProfile.core
        val life = fullProfile.lifestyle

        val effectiveSevenDays = if (sevenDayLogsByDate.isNotEmpty()) {
            sevenDayLogsByDate.toSortedMap()
        } else if (todayEntries.isNotEmpty()) {
            sortedMapOf((todayEntries.first().dateKey.ifBlank { "Today" }) to todayEntries)
        } else {
            sortedMapOf()
        }

        val dailyCalSeries = effectiveSevenDays.map { (dateKey, entries) ->
            val agg = NutrientEngine.aggregateFoodEntries(entries)
            val kcal = (agg.valueOrNull(NutrientKey.CALORIES) ?: 0.0).roundToInt()
            dateKey.takeLast(5) to kcal
        }

        val dailyProtSeries = effectiveSevenDays.map { (dateKey, entries) ->
            val agg = NutrientEngine.aggregateFoodEntries(entries)
            val prot = NutrientEngine.round2(agg.valueOrNull(NutrientKey.PROTEIN) ?: 0.0)
            dateKey.takeLast(5) to prot
        }

        val activeDayEntries = effectiveSevenDays.values.filter { it.isNotEmpty() }
        val activeDaysCount = activeDayEntries.size

        val avgCalories = if (activeDaysCount == 0) {
            0
        } else {
            activeDayEntries.map { dayList ->
                (NutrientEngine.aggregateFoodEntries(dayList).valueOrNull(NutrientKey.CALORIES) ?: 0.0)
            }.average().roundToInt()
        }

        val avgProtein = if (activeDaysCount == 0) {
            0.0
        } else {
            NutrientEngine.round2(
                activeDayEntries.map { dayList ->
                    (NutrientEngine.aggregateFoodEntries(dayList).valueOrNull(NutrientKey.PROTEIN) ?: 0.0)
                }.average()
            )
        }

        // Key Weekly Micronutrients (derived strictly from documented food logs)
        val trackedMicroTargets: List<Pair<NutrientKey, Double>> = listOf(
            NutrientKey.IRON to core.targetIronMg,
            NutrientKey.ZINC to core.targetZincMg,
            NutrientKey.VITAMIN_D to core.targetVitaminDIu.toDouble().coerceAtLeast(600.0),
            NutrientKey.VITAMIN_B7 to core.targetBiotinMcg.toDouble(),
            NutrientKey.VITAMIN_C to 80.0,
            NutrientKey.VITAMIN_B9 to 400.0,
            NutrientKey.VITAMIN_B12 to 2.4,
            NutrientKey.CALCIUM to 1000.0,
            NutrientKey.MAGNESIUM to 380.0,
            NutrientKey.OMEGA_3 to 1.4
        )

        val microStats = trackedMicroTargets.map { (key, target) ->
            val dayValues = activeDayEntries.mapNotNull { dayList ->
                NutrientEngine.aggregateFoodEntries(dayList).valueOrNull(key)
            }
            val avgVal = if (dayValues.isEmpty()) null else NutrientEngine.round2(dayValues.average())
            WeeklyMicronutrientStat(
                key = key,
                dailyAverageValue = avgVal,
                dailyTargetValue = target,
                documentedDaysCount = dayValues.size
            )
        }

        // Weekly workout performance (last 7 sessions or sessions within active 7-day window)
        val sevenDayKeySet = effectiveSevenDays.keys
        val recentWeekWorkouts = if (sevenDayKeySet.isNotEmpty()) {
            workoutLogs.filter { it.dateKey in sevenDayKeySet }.ifEmpty { workoutLogs.take(7) }
        } else {
            workoutLogs.take(7)
        }
        val targetWorkouts = life.weeklyWorkoutDays.coerceAtLeast(1)
        val workoutsCount = recentWeekWorkouts.size
        val workoutMinutes = recentWeekWorkouts.sumOf { it.durationMinutes }
        val workoutVolume = NutrientEngine.round2(recentWeekWorkouts.sumOf { it.totalVolumeKg })
        val workoutConsistencyPct = ((workoutsCount.toDouble() / targetWorkouts.toDouble()) * 100.0)
            .roundToInt()
            .coerceIn(0, 100)

        // Weekly weight trend from BodyMetricLog + PlayerProfile
        val recentMetricsChronological = bodyMetrics.take(7).reversed()
        val weightPoints = if (recentMetricsChronological.isNotEmpty()) {
            recentMetricsChronological.map { it.dateKey.takeLast(5) to it.weightKg }
        } else {
            listOf("Profile" to core.weightKg)
        }
        val startWeight = weightPoints.first().second
        val latestWeight = weightPoints.last().second
        val weightDelta = NutrientEngine.round2(latestWeight - startWeight)
        val weightTrendSummary = when {
            bodyMetrics.isEmpty() -> "Baseline profile weight: ${core.weightKg} kg (Log a Lean Body Check-In to track weekly weight changes)."
            abs(weightDelta) < 0.1 -> "Stable at $latestWeight kg across ${weightPoints.size} check-in(s)."
            weightDelta < 0 -> "Down ${abs(weightDelta)} kg ($startWeight kg → $latestWeight kg)."
            else -> "Up +$weightDelta kg ($startWeight kg → $latestWeight kg)."
        }

        // Quest completion stats
        val recentQuests = questHistory.take(20)
        val completedQuests = recentQuests.count { it.statusEnum() == QuestStatus.COMPLETED }
        val missedQuests = recentQuests.count { it.statusEnum() == QuestStatus.MISSED }
        val totalQuestXp = recentQuests
            .filter { it.statusEnum() == QuestStatus.COMPLETED }
            .sumOf { it.xpAwarded }
        val totalEvaluated = (completedQuests + missedQuests).coerceAtLeast(8)
        val questCompletionPct = ((completedQuests.toDouble() / totalEvaluated.toDouble()) * 100.0)
            .roundToInt()
            .coerceIn(0, 100)

        return WeeklyAnalyticsReport(
            activeNutritionDaysCount = activeDaysCount,
            averageCaloriesPerActiveDay = avgCalories,
            targetCalories = core.targetCalories,
            averageProteinPerActiveDayG = avgProtein,
            targetProteinG = core.targetProteinG,
            dailyCalorieSeries = dailyCalSeries,
            dailyProteinSeries = dailyProtSeries,
            micronutrientStats = microStats,
            workoutsCompletedThisWeek = workoutsCount,
            targetWeeklyWorkouts = targetWorkouts,
            totalWeeklyWorkoutMinutes = workoutMinutes,
            totalWeeklyWorkoutVolumeKg = workoutVolume,
            workoutConsistencyPercent = workoutConsistencyPct,
            latestWeightKg = latestWeight,
            startingWeekWeightKg = startWeight,
            weightDeltaKg = weightDelta,
            weightTrendPoints = weightPoints,
            weightTrendSummary = weightTrendSummary,
            questsCompletedCount = completedQuests,
            questsMissedCount = missedQuests,
            totalQuestXpEarned = totalQuestXp,
            questCompletionPercent = questCompletionPct
        )
    }

    fun buildMonthlyReport(
        fullProfile: FullHealthProfile,
        todayEntries: List<FoodLogEntry>,
        sevenDayLogsByDate: Map<String, List<FoodLogEntry>>,
        workoutLogs: List<WorkoutSessionLog>,
        bodyMetrics: List<BodyMetricLog>,
        hairJournalEntries: List<HairJournalEntry>,
        hairTreatments: List<HairTreatmentRecord>,
        xpEvents: List<XpEvent>,
        questHistory: List<QuestHistoryRecord>
    ): MonthlyAnalyticsReport {
        val core = fullProfile.core

        // 1. Body Measurement Changes (chronological earliest -> latest in 30-day window)
        val monthlyMetrics = bodyMetrics.take(30).reversed()
        val startMetric = monthlyMetrics.firstOrNull()
        val currentMetric = monthlyMetrics.lastOrNull()

        val startWeight = startMetric?.weightKg ?: core.weightKg
        val currentWeight = currentMetric?.weightKg ?: core.weightKg
        val weightChange = NutrientEngine.round2(currentWeight - startWeight)

        val startWaist = startMetric?.waistCm
        val currentWaist = currentMetric?.waistCm
        val waistChange = if (startWaist != null && currentWaist != null) {
            NutrientEngine.round2(currentWaist - startWaist)
        } else null

        val startBf = startMetric?.bodyFatPercent
        val currentBf = currentMetric?.bodyFatPercent
        val bfChange = if (startBf != null && currentBf != null) {
            NutrientEngine.round2(currentBf - startBf)
        } else null

        val startLean = startMetric?.leanMassKg
        val currentLean = currentMetric?.leanMassKg
        val leanChange = if (startLean != null && currentLean != null) {
            NutrientEngine.round2(currentLean - startLean)
        } else null

        // 2. Workout Progression
        val monthlyWorkouts = workoutLogs.take(30)
        val totalWorkouts = monthlyWorkouts.size
        val totalMinutes = monthlyWorkouts.sumOf { it.durationMinutes }
        val totalVolume = NutrientEngine.round2(monthlyWorkouts.sumOf { it.totalVolumeKg })

        val workoutProgressionSummary = if (monthlyWorkouts.isEmpty()) {
            "No workout sessions logged yet. Log your prescribed or custom sessions to track monthly volume progression."
        } else if (monthlyWorkouts.size >= 2) {
            val oldestSession = monthlyWorkouts.last()
            val newestSession = monthlyWorkouts.first()
            val volDiff = NutrientEngine.round2(newestSession.totalVolumeKg - oldestSession.totalVolumeKg)
            val sign = if (volDiff >= 0) "+$volDiff kg" else "$volDiff kg"
            "$totalWorkouts sessions completed ($totalMinutes min total, ${totalVolume.roundToInt()} kg cumulative volume). Session volume delta (${oldestSession.dateKey} → ${newestSession.dateKey}): $sign."
        } else {
            "1 session logged (${monthlyWorkouts.first().workoutTitle}, ${monthlyWorkouts.first().durationMinutes} min, ${totalVolume.roundToInt()} kg volume)."
        }

        // 3. Hair Journal Timeline (chronological)
        val timelinePoints = hairJournalEntries.sortedBy { it.dateKey }.map { entry ->
            HairTimelinePoint(
                dateKey = entry.dateKey,
                hairlineScore = entry.hairlineVisualScore,
                crownScore = entry.crownVisualScore,
                densityAppearanceScore = entry.densityAppearanceScore,
                sheddingLabel = entry.sheddingEnum().label,
                dandruffLabel = entry.dandruffEnum().label,
                uploadedPhotoCount = entry.uploadedPhotoCount,
                notesPreview = entry.generalNotes.ifBlank { entry.scalpNotes }.ifBlank { "Visual check-in logged" }
            )
        }

        val hairProgressionNote = if (timelinePoints.isEmpty()) {
            "No Hair Journal entries logged yet. Upload frontal/crown/top photos in the Hair Recovery module to build your chronological timeline."
        } else if (timelinePoints.size >= 2) {
            val first = timelinePoints.first()
            val last = timelinePoints.last()
            val hairlineDelta = last.hairlineScore - first.hairlineScore
            val crownDelta = last.crownScore - first.crownScore
            "Tracked across ${timelinePoints.size} journal entries (${first.dateKey} → ${last.dateKey}): Hairline appearance ${first.hairlineScore}/5 → ${last.hairlineScore}/5 (${if (hairlineDelta >= 0) "+$hairlineDelta" else "$hairlineDelta"}), Crown ${first.crownScore}/5 → ${last.crownScore}/5 (${if (crownDelta >= 0) "+$crownDelta" else "$crownDelta"}), Shedding: ${last.sheddingLabel}."
        } else {
            val single = timelinePoints.first()
            "Baseline Hair Journal entry recorded on ${single.dateKey} (Hairline ${single.hairlineScore}/5, Crown ${single.crownScore}/5, Shedding: ${single.sheddingLabel})."
        }

        // 4. Treatment Adherence
        val treatmentStats = hairTreatments.map { tr ->
            val expectedMonthly = (tr.weeklyTargetDoses * 4).coerceAtLeast(1)
            val completedInLast30 = tr.completedDates.distinct().takeLast(30).size
            val pct = ((completedInLast30.toDouble() / expectedMonthly.toDouble()) * 100.0)
                .roundToInt()
                .coerceIn(0, 100)
            TreatmentAdherenceStat(
                productName = tr.productName,
                prescribedFrequency = tr.prescribedFrequency,
                completedDosesCount = completedInLast30,
                expectedMonthlyDoses = expectedMonthly,
                adherencePercent = pct
            )
        }
        val overallAdherencePct = if (treatmentStats.isEmpty()) {
            0
        } else {
            treatmentStats.map { it.adherencePercent }.average().roundToInt()
        }

        // 5. Nutrition Consistency
        val allLoggedDates = (
            sevenDayLogsByDate.filterValues { it.isNotEmpty() }.keys +
                xpEvents.filter { it.sourceEnum() == XpSource.FOOD_LOG }.mapNotNull { it.dateKey.takeIf { d -> d.isNotBlank() } } +
                todayEntries.mapNotNull { it.dateKey.takeIf { d -> d.isNotBlank() } }
            ).distinct()
        val totalFoodLogsCount = maxOf(
            sevenDayLogsByDate.values.sumOf { it.size },
            xpEvents.count { it.sourceEnum() == XpSource.FOOD_LOG }
        )
        val nutritionConsistencyPct = ((allLoggedDates.size.toDouble() / 30.0) * 100.0)
            .roundToInt()
            .coerceIn(0, 100)

        // 6. Long-Term Trends Summary
        val longTermTrends = buildList {
            if (bodyMetrics.size >= 2 && waistChange != null && leanChange != null) {
                add("Body Recomposition: Weight Δ ${if (weightChange >= 0) "+$weightChange" else "$weightChange"} kg • Waist Δ ${if (waistChange >= 0) "+$waistChange" else "$waistChange"} cm • Est. Lean Mass Δ ${if (leanChange >= 0) "+$leanChange" else "$leanChange"} kg.")
            } else {
                add("Body Recomposition: Current weight $currentWeight kg (Log periodic Lean Body Check-Ins to unlock multi-week waist & lean mass deltas).")
            }
            add("Training Volume & Conditioning: $totalWorkouts logged sessions totaling $totalMinutes minutes and ${totalVolume.roundToInt()} kg lifted.")
            add("Nutrition Discipline: ${allLoggedDates.size} active logging day(s) recorded ($totalFoodLogsCount whole-food meal entries).")
            if (treatmentStats.isNotEmpty()) {
                add("Clinician Regimen Adherence: $overallAdherencePct% average monthly adherence across ${treatmentStats.size} prescribed treatment(s).")
            }
            val completedQuests = questHistory.count { it.statusEnum() == QuestStatus.COMPLETED }
            if (completedQuests > 0) {
                add("RPG System Progression: $completedQuests verified daily/weekly quests cleared (${core.totalXp} cumulative XP).")
            }
        }

        return MonthlyAnalyticsReport(
            bodyCheckinsCount = monthlyMetrics.size,
            startWeightKg = startWeight,
            currentWeightKg = currentWeight,
            weightChangeKg = weightChange,
            startWaistCm = startWaist,
            currentWaistCm = currentWaist,
            waistChangeCm = waistChange,
            startBodyFatPct = startBf,
            currentBodyFatPct = currentBf,
            bodyFatChangePct = bfChange,
            startLeanMassKg = startLean,
            currentLeanMassKg = currentLean,
            leanMassChangeKg = leanChange,
            totalMonthlyWorkouts = totalWorkouts,
            totalMonthlyMinutes = totalMinutes,
            totalMonthlyVolumeKg = totalVolume,
            workoutProgressionSummary = workoutProgressionSummary,
            hairJournalTimeline = timelinePoints,
            hairTimelineProgressionNote = hairProgressionNote,
            treatmentAdherenceStats = treatmentStats,
            overallTreatmentAdherencePercent = overallAdherencePct,
            distinctLoggedNutritionDays = allLoggedDates.size,
            totalFoodEntriesLogged = totalFoodLogsCount,
            nutritionConsistencyPercent = nutritionConsistencyPct,
            longTermTrends = longTermTrends
        )
    }

    /**
     * Generates a 7-day consolidated Smart Grocery List directly from the user's selected/active
     * `ComputedDietPlan`, combining duplicate ingredients across all days and meals and calculating
     * total 7-day ingredient quantities, estimated prices, and weekly food expenditure.
     * Falls back to profile-aligned Andhra Pradesh & Indian staples when no meal plan is active.
     */
    fun generateSmartGroceryList(
        userId: String,
        fullProfile: FullHealthProfile,
        activeDietPlan: ComputedDietPlan?,
        customPriceOverrides: Map<String, Double> = emptyMap()
    ): List<SmartGroceryItem> {
        val currencySymbol = if (fullProfile.core.country.contains("India", ignoreCase = true)) "₹" else "$"
        val currencyDivisor = if (currencySymbol == "₹") 1.0 else 35.0

        if (activeDietPlan != null && activeDietPlan.days.isNotEmpty()) {
            val dayCount = activeDietPlan.days.size.coerceAtLeast(1)
            val aggregatedGramsByFoodId = LinkedHashMap<String, Double>()
            val foodNameById = LinkedHashMap<String, String>()
            val prepStateById = LinkedHashMap<String, String>()

            for (day in activeDietPlan.days) {
                for (meal in day.meals) {
                    for (ing in meal.ingredients) {
                        val key = ing.foodId.ifBlank { ing.foodName.lowercase().replace(" ", "_") }
                        aggregatedGramsByFoodId[key] = (aggregatedGramsByFoodId[key] ?: 0.0) + ing.portionGrams
                        foodNameById[key] = ing.foodName
                        val catalogItem = FoodCompositionCatalog.findById(key)
                        if (catalogItem != null) {
                            prepStateById[key] = catalogItem.preparationState
                        }
                    }
                }
            }

            return aggregatedGramsByFoodId.entries.map { (foodId, totalPlanGrams) ->
                val dailyGrams = NutrientEngine.round2(totalPlanGrams / dayCount.toDouble())
                val weeklyGrams = NutrientEngine.round2(dailyGrams * 7.0)
                val name = foodNameById[foodId] ?: foodId
                val category = classifyGroceryCategory(foodId, name)
                val refCostInrPer100g = resolvePricePer100gInr(foodId, customPriceOverrides)
                val costSupported = refCostInrPer100g != null && refCostInrPer100g > 0.0
                val weeklyCost = if (refCostInrPer100g != null) {
                    NutrientEngine.round2(((weeklyGrams / 100.0) * refCostInrPer100g) / currencyDivisor)
                } else {
                    0.0
                }
                val prep = prepStateById[foodId]
                val prepSuffix = if (!prep.isNullOrBlank()) " ($prep)" else ""
                val label = "${formatGramsShort(dailyGrams)}/day • ${formatGramsShort(weeklyGrams)}/7-day$prepSuffix"

                SmartGroceryItem(
                    id = "groc_${foodId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(60)}",
                    userId = userId,
                    foodId = foodId,
                    foodName = name,
                    category = category.name,
                    dailyQuantityGrams = dailyGrams,
                    weeklyQuantityGrams = weeklyGrams,
                    quantityDisplayLabel = label.take(80),
                    estimatedWeeklyCost = weeklyCost,
                    costSupported = costSupported,
                    currencySymbol = currencySymbol,
                    purchased = false,
                    sourcePlanLabel = "${activeDietPlan.planMode.label} (${activeDietPlan.focusPreset.label})".take(80)
                )
            }
        }

        // Fallback when user generates from Profile Targets & Catalog before running AI Meal Planner:
        // Selects diet-compliant high-protein Andhra Pradesh & Indian staples from the verified catalog.
        val dietType = fullProfile.lifestyle.dietEnum()
        val allergies = fullProfile.lifestyle.allergies.map { it.lowercase() }
        val disliked = fullProfile.lifestyle.dislikedIngredients.map { it.lowercase() }

        val candidateFoods = FoodCompositionCatalog.verifiedFoods.filter { item ->
            val dietOk = when (dietType) {
                DietType.VEGETARIAN, DietType.VEGAN -> item.isVegetarian && !item.isEgg &&
                    (dietType != DietType.VEGAN || item.isVegan)
                DietType.EGGETARIAN -> item.isVegetarian || item.isEgg
                else -> true
            }
            val allergyOk = allergies.none { a -> a.isNotBlank() && item.name.lowercase().contains(a) }
            val dislikedOk = disliked.none { d -> d.isNotBlank() && item.name.lowercase().contains(d) }
            dietOk && allergyOk && dislikedOk
        }.sortedByDescending { if (it.isAndhraStaple) 1 else 0 }.take(12)

        return candidateFoods.map { item ->
            val dailyG = item.defaultMeasure.gramsPerUnit.coerceIn(15.0, 250.0)
            val weeklyG = NutrientEngine.round2(dailyG * 7.0)
            val refCostInr = resolvePricePer100gInr(item.foodId, customPriceOverrides)
            val costSupported = refCostInr != null && refCostInr > 0.0
            val weeklyCost = if (refCostInr != null) {
                NutrientEngine.round2(((weeklyG / 100.0) * refCostInr) / currencyDivisor)
            } else {
                0.0
            }
            SmartGroceryItem(
                id = "groc_${item.foodId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(60)}",
                userId = userId,
                foodId = item.foodId,
                foodName = item.name,
                category = classifyGroceryCategory(item.foodId, item.name).name,
                dailyQuantityGrams = dailyG,
                weeklyQuantityGrams = weeklyG,
                quantityDisplayLabel = "${formatGramsShort(dailyG)}/day • ${formatGramsShort(weeklyG)}/7-day (${item.preparationState})".take(80),
                estimatedWeeklyCost = weeklyCost,
                costSupported = costSupported,
                currencySymbol = currencySymbol,
                purchased = false,
                sourcePlanLabel = "Profile Diet (${dietType.label} • ${fullProfile.lifestyle.dailyFoodBudget})".take(80)
            )
        }
    }

    fun calculateWeeklyGroceryExpenditure(items: List<SmartGroceryItem>): Double =
        NutrientEngine.round2(items.filter { it.costSupported }.sumOf { it.estimatedWeeklyCost })

    fun classifyGroceryCategory(foodId: String, foodName: String): GroceryCategory {
        val text = "$foodId $foodName".lowercase()
        return when {
            listOf("spinach", "palak", "broccoli", "amla", "guava", "banana", "aratipandu", "sweet potato", "vegetable", "vepudu", "poriyal", "fruit", "salad", "tomato", "carrot").any { text.contains(it) } ->
                GroceryCategory.PRODUCE_VEGETABLES_FRUITS
            listOf("paneer", "chicken", "egg", "fish", "rohu", "chepala", "salmon", "curd", "perugu", "dahi", "yogurt", "tofu", "milk", "soya", "meal maker", "whey").any { text.contains(it) } ->
                GroceryCategory.PROTEIN_DAIRY_EGGS_MEAT
            listOf("almond", "walnut", "pumpkin seed", "flax", "seed", "nut", "ghee", "oil", "peanut", "palli").any { text.contains(it) } ->
                GroceryCategory.NUTS_SEEDS_HEALTHY_FATS
            listOf("dal", "pappu", "moong", "masoor", "rajma", "chana", "senagalu", "sattu", "roti", "wheat", "rice", "sona masoori", "oats", "poha", "atukulu", "idli", "millet", "quinoa").any { text.contains(it) } ->
                GroceryCategory.GRAINS_PULSES_LEGUMES
            else -> GroceryCategory.SPICES_CONDIMENTS_OTHER
        }
    }

    private fun formatGramsShort(grams: Double): String =
        if (grams >= 1000.0) "${NutrientEngine.round2(grams / 1000.0)} kg"
        else "${grams.roundToInt()} g"
}
