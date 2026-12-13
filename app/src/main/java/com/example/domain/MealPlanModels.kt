package com.example.domain

import androidx.annotation.Keep
import com.example.core.MiniJsonArray
import com.example.core.MiniJsonObject
import com.example.data.FoodCompositionCatalog
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties

enum class MealPlanMode(val label: String, val dayCount: Int) {
    DAILY("1-Day Meal Plan", 1),
    SEVEN_DAY("7-Day Meal Plan", 7);

    companion object {
        fun fromRaw(raw: String): MealPlanMode =
            entries.firstOrNull { it.name == raw } ?: DAILY
    }
}

enum class DietPlanPreset(
    val label: String,
    val description: String
) {
    BUDGET_INDIAN(
        "Budget Indian Diet",
        "Economical Andhra & Indian staples (soya chunks, eggs, dal, Sona Masoori rice, poha & peanuts) targeting ~1,950 kcal & 140g protein"
    ),
    HIGH_PROTEIN_NON_VEG(
        "High-Protein Non-Vegetarian Diet",
        "Chicken breast, boiled eggs, egg whites, Andhra fish curry, dal, rice & rotis targeting ~1,950 kcal & 140g protein"
    ),
    VEGETARIAN_HIGH_PROTEIN(
        "Vegetarian High-Protein Diet",
        "Soya chunks, paneer, firm tofu, curd, toned milk, dal, chickpeas & peanuts targeting ~1,950 kcal & 140g protein"
    ),
    LEAN_BODY("Lean Body Transformation", "Balanced macro density for lean recomposition & fat loss"),
    HAIR_HEALTH("Hair-Health Focused", "Rich in iron, zinc, folate, biotin, vitamin C, and omega-3s"),
    HIGH_PROTEIN("High-Protein Protocol", "Elevated complete protein across all 4 meal slots"),
    AFFORDABLE("Affordable Alternatives", "Budget-friendly regional staples & high-value legumes/eggs"),
    VEGETARIAN("Vegetarian Plan", "100% plant & dairy/egg compliant per profile preference"),
    NON_VEGETARIAN("Non-Vegetarian Plan", "Includes lean poultry, fish, and eggs alongside whole grains");

    companion object {
        val primaryThreeIndianOptions: List<DietPlanPreset> = listOf(
            BUDGET_INDIAN,
            HIGH_PROTEIN_NON_VEG,
            VEGETARIAN_HIGH_PROTEIN
        )

        fun fromRaw(raw: String): DietPlanPreset =
            entries.firstOrNull { it.name == raw } ?: BUDGET_INDIAN
    }
}

/**
 * Single ingredient item in a planned meal.
 * The AI or deterministic synthesizer selects [foodId] from the verified catalog and specifies
 * [portionGrams], while ALL nutrient values ([scaledNutrients]) and cost calculations are
 * deterministically computed from the verified food composition database — never invented by the AI!
 */
data class PlannedMealIngredient(
    val foodId: String,
    val foodName: String,
    val sourceLabel: String,
    val portionGrams: Double,
    val householdNote: String,
    val scaledNutrients: Map<String, Double>,
    val dataConfidenceNote: String,
    val preparationState: String = FoodCompositionCatalog.findById(foodId)?.preparationState ?: "Cooked",
    val weightBasisNote: String = FoodCompositionCatalog.findById(foodId)?.weightBasisNote ?: "Cooked edible weight",
    val defaultPricePerKgInr: Double = FoodCompositionCatalog.findById(foodId)?.defaultPricePerKgInr ?: 120.0,
    val priceUnitLabel: String = FoodCompositionCatalog.findById(foodId)?.priceUnitLabel ?: "kg"
) {
    val calories: Int
        get() = (scaledNutrients[NutrientKey.CALORIES.key] ?: 0.0).toInt()
    val proteinG: Double
        get() = scaledNutrients[NutrientKey.PROTEIN.key] ?: 0.0
    val carbsG: Double
        get() = scaledNutrients[NutrientKey.CARBS.key] ?: 0.0
    val fatG: Double
        get() = scaledNutrients[NutrientKey.TOTAL_FAT.key] ?: 0.0

    fun pricePerKgInr(customOverrides: Map<String, Double> = emptyMap()): Double =
        (customOverrides[foodId] ?: defaultPricePerKgInr).coerceAtLeast(1.0)

    fun pricePer100gInr(customOverrides: Map<String, Double> = emptyMap()): Double =
        NutrientEngine.round2(pricePerKgInr(customOverrides) / 10.0)

    fun estimatedCostInr(customOverrides: Map<String, Double> = emptyMap()): Double =
        NutrientEngine.round2((portionGrams.coerceAtLeast(0.0) / 1000.0) * pricePerKgInr(customOverrides))
}

data class PlannedMealSlot(
    val slot: MealSlot,
    val mealTitle: String,
    val rationale: String,
    val ingredients: List<PlannedMealIngredient>,
    val affordableSwapSuggestion: String
) {
    val totalNutrients: Map<String, Double>
        get() {
            val sums = LinkedHashMap<String, Double>()
            for (ing in ingredients) {
                for ((k, v) in ing.scaledNutrients) {
                    sums[k] = NutrientEngine.round2((sums[k] ?: 0.0) + v)
                }
            }
            return sums
        }

    val totalCalories: Int
        get() = (totalNutrients[NutrientKey.CALORIES.key] ?: 0.0).toInt()
    val totalProteinG: Double
        get() = totalNutrients[NutrientKey.PROTEIN.key] ?: 0.0
    val totalCarbsG: Double
        get() = totalNutrients[NutrientKey.CARBS.key] ?: 0.0
    val totalFatG: Double
        get() = totalNutrients[NutrientKey.TOTAL_FAT.key] ?: 0.0
    val totalFiberG: Double
        get() = totalNutrients[NutrientKey.DIETARY_FIBER.key] ?: 0.0

    fun estimatedMealCostInr(customOverrides: Map<String, Double> = emptyMap()): Double =
        NutrientEngine.round2(ingredients.sumOf { it.estimatedCostInr(customOverrides) })
}

data class PlannedDayPlan(
    val dayIndex: Int,
    val dayTitle: String,
    val meals: List<PlannedMealSlot>
) {
    val dayTotalNutrients: Map<String, Double>
        get() {
            val sums = LinkedHashMap<String, Double>()
            for (meal in meals) {
                for ((k, v) in meal.totalNutrients) {
                    sums[k] = NutrientEngine.round2((sums[k] ?: 0.0) + v)
                }
            }
            return sums
        }

    val dayCalories: Int
        get() = (dayTotalNutrients[NutrientKey.CALORIES.key] ?: 0.0).toInt()
    val dayProteinG: Double
        get() = dayTotalNutrients[NutrientKey.PROTEIN.key] ?: 0.0
    val dayCarbsG: Double
        get() = dayTotalNutrients[NutrientKey.CARBS.key] ?: 0.0
    val dayFatG: Double
        get() = dayTotalNutrients[NutrientKey.TOTAL_FAT.key] ?: 0.0
    val dayFiberG: Double
        get() = dayTotalNutrients[NutrientKey.DIETARY_FIBER.key] ?: 0.0

    fun dayEstimatedCostInr(customOverrides: Map<String, Double> = emptyMap()): Double =
        NutrientEngine.round2(meals.sumOf { it.estimatedMealCostInr(customOverrides) })
}

data class ComputedDietPlan(
    val planMode: MealPlanMode,
    val focusPreset: DietPlanPreset,
    val safeDailyCalorieTarget: Int,
    val aiCoachSummary: String,
    val safetyNotice: String,
    val days: List<PlannedDayPlan>
) {
    fun averageDailyCostInr(customOverrides: Map<String, Double> = emptyMap()): Double {
        if (days.isEmpty()) return 0.0
        return NutrientEngine.round2(days.sumOf { it.dayEstimatedCostInr(customOverrides) } / days.size.toDouble())
    }

    fun sevenDayEstimatedCostInr(customOverrides: Map<String, Double> = emptyMap()): Double =
        NutrientEngine.round2(averageDailyCostInr(customOverrides) * 7.0)

    fun toPlanJsonString(): String {
        val root = MiniJsonObject()
        root.put("aiCoachSummary", aiCoachSummary)
        val daysArr = MiniJsonArray()
        for (day in days) {
            val dayObj = MiniJsonObject()
            dayObj.put("dayIndex", day.dayIndex)
            dayObj.put("dayTitle", day.dayTitle)
            val mealsArr = MiniJsonArray()
            for (meal in day.meals) {
                val mealObj = MiniJsonObject()
                mealObj.put("slot", meal.slot.name)
                mealObj.put("mealTitle", meal.mealTitle)
                mealObj.put("rationale", meal.rationale)
                mealObj.put("affordableSwapSuggestion", meal.affordableSwapSuggestion)
                val ingArr = MiniJsonArray()
                for (ing in meal.ingredients) {
                    val ingObj = MiniJsonObject()
                    ingObj.put("foodId", ing.foodId)
                    ingObj.put("portionGrams", ing.portionGrams)
                    ingObj.put("householdNote", ing.householdNote)
                    ingArr.put(ingObj)
                }
                mealObj.put("ingredients", ingArr)
                mealsArr.put(mealObj)
            }
            dayObj.put("meals", mealsArr)
            daysArr.put(dayObj)
        }
        root.put("days", daysArr)
        return root.toString()
    }
}

@Keep
@IgnoreExtraProperties
data class MealPlanDocument(
    @DocumentId val id: String = "",
    val userId: String = "",
    val planMode: String = MealPlanMode.DAILY.name,
    val focusPreset: String = DietPlanPreset.BUDGET_INDIAN.name,
    val safeDailyCalorieTarget: Int = 1950,
    val aiCoachSummary: String = "",
    val safetyNotice: String = "",
    val planJson: String = "{}",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = toUpdateMap().toMutableMap().apply {
        put("userId", uid)
        put("createdAt", FieldValue.serverTimestamp())
    }

    fun toUpdateMap(): Map<String, Any> = mapOf(
        "planMode" to MealPlanMode.fromRaw(planMode).name,
        "focusPreset" to DietPlanPreset.fromRaw(focusPreset).name,
        "safeDailyCalorieTarget" to safeDailyCalorieTarget.coerceIn(1200, 6000),
        "aiCoachSummary" to aiCoachSummary.trim().take(1200).ifEmpty { "Personalized meal plan" },
        "safetyNotice" to safetyNotice.trim().take(600).ifEmpty { "Deterministic nutrients from ICMR-NIN & USDA FDC." },
        "planJson" to planJson.take(40000).ifEmpty { "{}" },
        "updatedAt" to FieldValue.serverTimestamp()
    )
}
