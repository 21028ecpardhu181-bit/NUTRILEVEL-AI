package com.example.core

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "nutrilevel_prefs")

data class ExactReminderSchedule(
    val breakfastTime: String = "08:00",
    val lunchTime: String = "13:00",
    val snackTime: String = "17:00",
    val dinnerTime: String = "20:30",
    val workoutTime: String = "18:00",
    val hairRoutineTime: String = "21:30",
    val hairMorningTime: String = "08:30",
    val breakfastEnabled: Boolean = true,
    val lunchEnabled: Boolean = true,
    val snackEnabled: Boolean = true,
    val dinnerEnabled: Boolean = true,
    val workoutEnabled: Boolean = true,
    val hairMorningEnabled: Boolean = true,
    val hairEveningEnabled: Boolean = true,
    val hydrationEnabled: Boolean = true,
    val masterEnabledCached: Boolean = true,
    val mealCategoryEnabledCached: Boolean = true,
    val workoutCategoryEnabledCached: Boolean = true,
    val treatmentCategoryEnabledCached: Boolean = true,
    val activeHairTreatmentsSummary: String = ""
)

data class ExerciseTargetOverride(
    val exerciseId: String,
    val customWeight: String,
    val customReps: String
)

class PreferencesManager(private val context: Context) {
    private val reducedMotionKey = booleanPreferencesKey("reduced_motion")
    private val dailyBudgetInrKey = intPreferencesKey("daily_food_budget_inr")
    private val customFoodPricesKey = stringPreferencesKey("custom_food_prices_inr_per_kg")
    private val mealStatusMapKey = stringPreferencesKey("planned_meal_status_by_key")
    private val exerciseOverridesKey = stringPreferencesKey("exercise_target_overrides")

    // Exact-time daily reminder schedule & cached toggles (for offline & reboot persistence)
    private val breakfastReminderTimeKey = stringPreferencesKey("reminder_breakfast_time")
    private val lunchReminderTimeKey = stringPreferencesKey("reminder_lunch_time")
    private val snackReminderTimeKey = stringPreferencesKey("reminder_snack_time")
    private val dinnerReminderTimeKey = stringPreferencesKey("reminder_dinner_time")
    private val workoutReminderTimeKey = stringPreferencesKey("reminder_workout_time")
    private val hairMorningReminderTimeKey = stringPreferencesKey("reminder_hair_morning_time")
    private val hairReminderTimeKey = stringPreferencesKey("reminder_hair_time")

    private val breakfastEnabledKey = booleanPreferencesKey("reminder_breakfast_enabled")
    private val lunchEnabledKey = booleanPreferencesKey("reminder_lunch_enabled")
    private val snackEnabledKey = booleanPreferencesKey("reminder_snack_enabled")
    private val dinnerEnabledKey = booleanPreferencesKey("reminder_dinner_enabled")
    private val workoutSlotEnabledKey = booleanPreferencesKey("reminder_workout_slot_enabled")
    private val hairMorningEnabledKey = booleanPreferencesKey("reminder_hair_morning_enabled")
    private val hairEveningEnabledKey = booleanPreferencesKey("reminder_hair_evening_enabled")
    private val hydrationEnabledKey = booleanPreferencesKey("reminder_hydration_cached")

    private val masterEnabledCachedKey = booleanPreferencesKey("reminder_master_cached")
    private val mealCategoryCachedKey = booleanPreferencesKey("reminder_meal_category_cached")
    private val workoutCategoryCachedKey = booleanPreferencesKey("reminder_workout_category_cached")
    private val treatmentCategoryCachedKey = booleanPreferencesKey("reminder_treatment_category_cached")
    private val activeHairTreatmentsSummaryKey = stringPreferencesKey("reminder_active_hair_treatments")

    val reducedMotionFlow: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[reducedMotionKey] ?: false
    }

    val dailyBudgetInrFlow: Flow<Int> = context.dataStore.data.map { prefs ->
        (prefs[dailyBudgetInrKey] ?: 150).coerceIn(50, 5000)
    }

    val customFoodPricesFlow: Flow<Map<String, Double>> = context.dataStore.data.map { prefs ->
        parsePriceMap(prefs[customFoodPricesKey].orEmpty())
    }

    val mealStatusMapFlow: Flow<Map<String, String>> = context.dataStore.data.map { prefs ->
        parseStringMap(prefs[mealStatusMapKey].orEmpty())
    }

    val exerciseOverridesFlow: Flow<Map<String, ExerciseTargetOverride>> = context.dataStore.data.map { prefs ->
        parseExerciseOverrides(prefs[exerciseOverridesKey].orEmpty())
    }

    val exactReminderScheduleFlow: Flow<ExactReminderSchedule> = context.dataStore.data.map { prefs ->
        ExactReminderSchedule(
            breakfastTime = sanitizeTime(prefs[breakfastReminderTimeKey], "08:00"),
            lunchTime = sanitizeTime(prefs[lunchReminderTimeKey], "13:00"),
            snackTime = sanitizeTime(prefs[snackReminderTimeKey], "17:00"),
            dinnerTime = sanitizeTime(prefs[dinnerReminderTimeKey], "20:30"),
            workoutTime = sanitizeTime(prefs[workoutReminderTimeKey], "18:00"),
            hairRoutineTime = sanitizeTime(prefs[hairReminderTimeKey], "21:30"),
            hairMorningTime = sanitizeTime(prefs[hairMorningReminderTimeKey], "08:30"),
            breakfastEnabled = prefs[breakfastEnabledKey] ?: true,
            lunchEnabled = prefs[lunchEnabledKey] ?: true,
            snackEnabled = prefs[snackEnabledKey] ?: true,
            dinnerEnabled = prefs[dinnerEnabledKey] ?: true,
            workoutEnabled = prefs[workoutSlotEnabledKey] ?: true,
            hairMorningEnabled = prefs[hairMorningEnabledKey] ?: true,
            hairEveningEnabled = prefs[hairEveningEnabledKey] ?: true,
            hydrationEnabled = prefs[hydrationEnabledKey] ?: true,
            masterEnabledCached = prefs[masterEnabledCachedKey] ?: true,
            mealCategoryEnabledCached = prefs[mealCategoryCachedKey] ?: true,
            workoutCategoryEnabledCached = prefs[workoutCategoryCachedKey] ?: true,
            treatmentCategoryEnabledCached = prefs[treatmentCategoryCachedKey] ?: true,
            activeHairTreatmentsSummary = prefs[activeHairTreatmentsSummaryKey].orEmpty()
        )
    }

    suspend fun setReducedMotion(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[reducedMotionKey] = enabled
        }
    }

    suspend fun setDailyBudgetInr(budgetInr: Int) {
        val safeBudget = budgetInr.coerceIn(50, 5000)
        context.dataStore.edit { prefs ->
            prefs[dailyBudgetInrKey] = safeBudget
        }
    }

    suspend fun setCustomFoodPricePerKg(foodId: String, pricePerKgInr: Double) {
        val cleanId = foodId.trim()
        if (cleanId.isEmpty()) return
        val safePrice = pricePerKgInr.coerceIn(5.0, 10000.0)
        context.dataStore.edit { prefs ->
            val current = parsePriceMap(prefs[customFoodPricesKey].orEmpty()).toMutableMap()
            current[cleanId] = safePrice
            prefs[customFoodPricesKey] = encodePriceMap(current)
        }
    }

    suspend fun resetCustomFoodPrices() {
        context.dataStore.edit { prefs ->
            prefs.remove(customFoodPricesKey)
        }
    }

    suspend fun setPlannedMealStatus(mealKey: String, status: String) {
        val cleanKey = mealKey.trim().replace(";", "").replace("=", "")
        if (cleanKey.isEmpty()) return
        context.dataStore.edit { prefs ->
            val current = parseStringMap(prefs[mealStatusMapKey].orEmpty()).toMutableMap()
            current[cleanKey] = status.trim().uppercase()
            val trimmed = current.entries.toList().takeLast(60).associate { it.key to it.value }
            prefs[mealStatusMapKey] = encodeStringMap(trimmed)
        }
    }

    suspend fun setExerciseTargetOverride(exerciseId: String, weight: String, reps: String) {
        val cleanId = exerciseId.trim().replace(";", "").replace("=", "").replace("|", "")
        if (cleanId.isEmpty()) return
        context.dataStore.edit { prefs ->
            val current = parseExerciseOverrides(prefs[exerciseOverridesKey].orEmpty()).toMutableMap()
            current[cleanId] = ExerciseTargetOverride(
                exerciseId = cleanId,
                customWeight = weight.trim().replace(";", "").replace("|", "").take(30),
                customReps = reps.trim().replace(";", "").replace("|", "").take(30)
            )
            prefs[exerciseOverridesKey] = encodeExerciseOverrides(current)
        }
    }

    suspend fun saveExactReminderSchedule(schedule: ExactReminderSchedule) {
        context.dataStore.edit { prefs ->
            prefs[breakfastReminderTimeKey] = sanitizeTime(schedule.breakfastTime, "08:00")
            prefs[lunchReminderTimeKey] = sanitizeTime(schedule.lunchTime, "13:00")
            prefs[snackReminderTimeKey] = sanitizeTime(schedule.snackTime, "17:00")
            prefs[dinnerReminderTimeKey] = sanitizeTime(schedule.dinnerTime, "20:30")
            prefs[workoutReminderTimeKey] = sanitizeTime(schedule.workoutTime, "18:00")
            prefs[hairMorningReminderTimeKey] = sanitizeTime(schedule.hairMorningTime, "08:30")
            prefs[hairReminderTimeKey] = sanitizeTime(schedule.hairRoutineTime, "21:30")
            prefs[breakfastEnabledKey] = schedule.breakfastEnabled
            prefs[lunchEnabledKey] = schedule.lunchEnabled
            prefs[snackEnabledKey] = schedule.snackEnabled
            prefs[dinnerEnabledKey] = schedule.dinnerEnabled
            prefs[workoutSlotEnabledKey] = schedule.workoutEnabled
            prefs[hairMorningEnabledKey] = schedule.hairMorningEnabled
            prefs[hairEveningEnabledKey] = schedule.hairEveningEnabled
            prefs[hydrationEnabledKey] = schedule.hydrationEnabled
            prefs[masterEnabledCachedKey] = schedule.masterEnabledCached
            prefs[mealCategoryCachedKey] = schedule.mealCategoryEnabledCached
            prefs[workoutCategoryCachedKey] = schedule.workoutCategoryEnabledCached
            prefs[treatmentCategoryCachedKey] = schedule.treatmentCategoryEnabledCached
            if (schedule.activeHairTreatmentsSummary.isNotBlank()) {
                prefs[activeHairTreatmentsSummaryKey] = schedule.activeHairTreatmentsSummary.take(240)
            }
        }
    }

    suspend fun syncReminderRuntimeCache(
        masterEnabled: Boolean,
        mealEnabled: Boolean,
        workoutEnabled: Boolean,
        treatmentEnabled: Boolean,
        hydrationEnabled: Boolean,
        activeTreatmentsSummary: String
    ) {
        context.dataStore.edit { prefs ->
            prefs[masterEnabledCachedKey] = masterEnabled
            prefs[mealCategoryCachedKey] = mealEnabled
            prefs[workoutCategoryCachedKey] = workoutEnabled
            prefs[treatmentCategoryCachedKey] = treatmentEnabled
            prefs[hydrationEnabledKey] = hydrationEnabled
            prefs[activeHairTreatmentsSummaryKey] = activeTreatmentsSummary.take(240)
        }
    }

    companion object {
        private val TIME_REGEX = Regex("^([01]\\d|2[0-3]):[0-5]\\d$")

        fun sanitizeTime(raw: String?, fallback: String): String {
            val cleaned = raw?.trim().orEmpty()
            return if (TIME_REGEX.matches(cleaned)) cleaned else fallback
        }

        fun parsePriceMap(serialized: String): Map<String, Double> {
            if (serialized.isBlank()) return emptyMap()
            val out = LinkedHashMap<String, Double>()
            serialized.split(";").forEach { entry ->
                val parts = entry.split("=")
                if (parts.size == 2) {
                    val key = parts[0].trim()
                    val price = parts[1].trim().toDoubleOrNull()
                    if (key.isNotEmpty() && price != null && price.isFinite() && price > 0.0) {
                        out[key] = price
                    }
                }
            }
            return out
        }

        fun encodePriceMap(map: Map<String, Double>): String =
            map.entries.joinToString(";") { (k, v) -> "$k=$v" }

        fun parseStringMap(serialized: String): Map<String, String> {
            if (serialized.isBlank()) return emptyMap()
            val out = LinkedHashMap<String, String>()
            serialized.split(";").forEach { entry ->
                val parts = entry.split("=")
                if (parts.size == 2) {
                    val key = parts[0].trim()
                    val value = parts[1].trim()
                    if (key.isNotEmpty() && value.isNotEmpty()) {
                        out[key] = value
                    }
                }
            }
            return out
        }

        fun encodeStringMap(map: Map<String, String>): String =
            map.entries.joinToString(";") { (k, v) -> "$k=$v" }

        fun parseExerciseOverrides(serialized: String): Map<String, ExerciseTargetOverride> {
            if (serialized.isBlank()) return emptyMap()
            val out = LinkedHashMap<String, ExerciseTargetOverride>()
            serialized.split(";").forEach { entry ->
                val parts = entry.split("=")
                if (parts.size == 2) {
                    val id = parts[0].trim()
                    val vals = parts[1].split("|")
                    if (id.isNotEmpty() && vals.size == 2) {
                        out[id] = ExerciseTargetOverride(id, vals[0], vals[1])
                    }
                }
            }
            return out
        }

        fun encodeExerciseOverrides(map: Map<String, ExerciseTargetOverride>): String =
            map.values.joinToString(";") { "${it.exerciseId}=${it.customWeight}|${it.customReps}" }
    }
}
