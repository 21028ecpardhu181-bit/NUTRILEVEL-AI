package com.example.core

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import com.example.ROUTE_AI_NUTRITION
import com.example.ROUTE_DASHBOARD
import com.example.ROUTE_HAIR_RECOVERY
import com.example.ROUTE_QUESTS_LOG
import com.example.domain.NotificationPreferencesDoc
import com.example.domain.PersonalWorkoutRoutine
import java.time.LocalDate
import java.util.Calendar
import java.util.concurrent.TimeUnit

enum class DailyReminderSlot(
    val requestCode: Int,
    val label: String,
    val title: String,
    val defaultBody: String,
    val notificationId: Int,
    val targetRoute: String
) {
    BREAKFAST(
        requestCode = 4101,
        label = "Breakfast",
        title = "Breakfast Time • NutriLevel",
        defaultBody = "Time for your high-protein breakfast. Open your 7-day meal plan and log it once eaten.",
        notificationId = 5101,
        targetRoute = ROUTE_AI_NUTRITION
    ),
    LUNCH(
        requestCode = 4102,
        label = "Lunch",
        title = "Lunch Time • NutriLevel",
        defaultBody = "Fuel up with your planned lunch to stay on target for 140g protein & ~1,950 kcal.",
        notificationId = 5102,
        targetRoute = ROUTE_AI_NUTRITION
    ),
    SNACK(
        requestCode = 4103,
        label = "Snack",
        title = "Pre-Workout / Afternoon Snack",
        defaultBody = "Time for your planned snack to support steady energy and training recovery.",
        notificationId = 5103,
        targetRoute = ROUTE_AI_NUTRITION
    ),
    DINNER(
        requestCode = 4104,
        label = "Dinner",
        title = "Dinner Time • NutriLevel",
        defaultBody = "Enjoy your planned lean dinner and review your remaining daily calories & protein.",
        notificationId = 5104,
        targetRoute = ROUTE_AI_NUTRITION
    ),
    WORKOUT(
        requestCode = 4105,
        label = "Workout",
        title = "Workout Time • NutriLevel",
        defaultBody = "Time to train! Open your Workout Tracker to check off today's sets and rest timer.",
        notificationId = 5105,
        targetRoute = ROUTE_QUESTS_LOG
    ),
    HAIR_MORNING(
        requestCode = 4107,
        label = "Morning Hair Care",
        title = "Morning Hair Care & Treatment",
        defaultBody = "Time for your morning hair-care routine. Follow your dermatologist-prescribed schedule.",
        notificationId = 5107,
        targetRoute = ROUTE_HAIR_RECOVERY
    ),
    HAIR_ROUTINE(
        requestCode = 4106,
        label = "Evening Hair Care",
        title = "Evening Hair Care & Treatment",
        defaultBody = "Time for your evening scalp routine & clinician-prescribed hair treatment check-in.",
        notificationId = 5106,
        targetRoute = ROUTE_HAIR_RECOVERY
    ),
    HYDRATION_MIDDAY(
        requestCode = 4108,
        label = "Hydration Check-in",
        title = "Hydration Reminder • NutriLevel",
        defaultBody = "Drink a glass of water (+250–500 ml) to stay on track with your daily hydration goal.",
        notificationId = 5108,
        targetRoute = ROUTE_DASHBOARD
    ),
    HYDRATION_AFTERNOON(
        requestCode = 4109,
        label = "Afternoon Hydration",
        title = "Hydration Reminder • NutriLevel",
        defaultBody = "Afternoon water check-in! Staying hydrated supports lean recovery and scalp health.",
        notificationId = 5109,
        targetRoute = ROUTE_DASHBOARD
    )
}

/**
 * Schedules exact-time daily push notifications for Meals (Breakfast, Lunch, Snack, Dinner),
 * Workouts, Morning & Evening Hair Care Treatments, and Hydration check-ins via Android AlarmManager.
 *
 * Google Play Policy compliant:
 * - Uses `SCHEDULE_EXACT_ALARM` with runtime `AlarmManager.canScheduleExactAlarms()` verification.
 * - Falls back safely to `setAndAllowWhileIdle` if exact-alarm permission is not yet granted.
 */
object DailyReminderScheduler {

    const val ACTION_DAILY_ALARM = "com.example.action.DAILY_REMINDER_ALARM"
    const val ACTION_SNOOZE_REMINDER = "com.example.action.SNOOZE_REMINDER"
    const val ACTION_DISMISS_REMINDER = "com.example.action.DISMISS_REMINDER"

    const val EXTRA_SLOT_NAME = "extra_reminder_slot_name"
    const val EXTRA_TIME_HHMM = "extra_reminder_time_hhmm"
    const val EXTRA_IS_SNOOZE = "extra_reminder_is_snooze"
    const val EXTRA_TREATMENTS_SUMMARY = "extra_reminder_treatments_summary"
    const val EXTRA_NOTIFICATION_ID = "extra_reminder_notification_id"
    const val EXTRA_NAV_ROUTE = "extra_nav_route"

    private const val SNOOZE_REQUEST_OFFSET = 2000
    private const val TAG = "DailyReminderScheduler"

    fun canScheduleExact(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return false
        return alarmManager.canScheduleExactAlarms()
    }

    /**
     * Pure deterministic helper computing the next future epoch millis for a daily "HH:mm" time.
     * If today's time has already passed (or equals [nowMillis]), schedules for tomorrow at the exact HH:mm.
     */
    fun computeNextTriggerMillis(
        timeHHmm: String,
        nowMillis: Long = System.currentTimeMillis()
    ): Long {
        val sanitized = PreferencesManager.sanitizeTime(timeHHmm, "08:00")
        val parts = sanitized.split(":")
        val hour = parts.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 23) ?: 8
        val minute = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: 0

        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= nowMillis) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        return cal.timeInMillis
    }

    fun bodyForSlot(
        slot: DailyReminderSlot,
        treatmentsSummary: String = ""
    ): String {
        return when (slot) {
            DailyReminderSlot.WORKOUT -> try {
                val today = PersonalWorkoutRoutine.dayFor(LocalDate.now().dayOfWeek.value)
                if (today.isRecoveryDay) {
                    "Sunday Recovery Day: Enjoy rest, optional light walking, and gentle stretching."
                } else {
                    "Today's session: ${today.dayName} – ${today.splitTitle} (${today.muscleFocus}). Open Workout Tracker when ready!"
                }
            } catch (_: Exception) {
                slot.defaultBody
            }

            DailyReminderSlot.HAIR_MORNING -> {
                val clean = treatmentsSummary.trim()
                if (clean.isNotEmpty()) {
                    "Morning Hair Care ($clean). Follow your dermatologist-prescribed schedule and log completion."
                } else {
                    slot.defaultBody
                }
            }

            DailyReminderSlot.HAIR_ROUTINE -> {
                val clean = treatmentsSummary.trim()
                if (clean.isNotEmpty()) {
                    "Evening Hair Care ($clean). Follow your dermatologist-prescribed regimen and mark today's check-in."
                } else {
                    slot.defaultBody
                }
            }

            else -> slot.defaultBody
        }
    }

    /**
     * Pure helper returning a human-readable summary of the soonest upcoming scheduled reminder,
     * e.g., "Lunch at 1:00 PM (in 3h 20m)", or null if all reminders are paused.
     */
    fun nextUpcomingReminderSummary(
        prefs: NotificationPreferencesDoc,
        schedule: ExactReminderSchedule,
        nowMillis: Long = System.currentTimeMillis()
    ): String? {
        if (!prefs.masterRemindersEnabled) return null
        val activeSlots = buildActiveSlotList(prefs, schedule)
        if (activeSlots.isEmpty()) return null

        val soonest = activeSlots
            .map { (slot, time) -> Triple(slot, time, computeNextTriggerMillis(time, nowMillis)) }
            .minByOrNull { it.third } ?: return null

        val diffMillis = (soonest.third - nowMillis).coerceAtLeast(60_000L)
        val totalMinutes = TimeUnit.MILLISECONDS.toMinutes(diffMillis)
        val hours = totalMinutes / 60
        val mins = totalMinutes % 60
        val countdown = when {
            hours > 0 && mins > 0 -> "in ${hours}h ${mins}m"
            hours > 0 -> "in ${hours}h"
            else -> "in ${mins}m"
        }
        val formattedTime = HealthReminderNotificationHelper.formatDisplayTime12h(soonest.second)
        return "${soonest.first.label} at $formattedTime ($countdown)"
    }

    private fun buildActiveSlotList(
        prefs: NotificationPreferencesDoc,
        schedule: ExactReminderSchedule
    ): List<Pair<DailyReminderSlot, String>> {
        if (!prefs.masterRemindersEnabled) return emptyList()
        val out = mutableListOf<Pair<DailyReminderSlot, String>>()
        if (prefs.mealRemindersEnabled) {
            if (schedule.breakfastEnabled) out += DailyReminderSlot.BREAKFAST to schedule.breakfastTime
            if (schedule.lunchEnabled) out += DailyReminderSlot.LUNCH to schedule.lunchTime
            if (schedule.snackEnabled) out += DailyReminderSlot.SNACK to schedule.snackTime
            if (schedule.dinnerEnabled) out += DailyReminderSlot.DINNER to schedule.dinnerTime
        }
        if (prefs.workoutRemindersEnabled && schedule.workoutEnabled) {
            out += DailyReminderSlot.WORKOUT to schedule.workoutTime
        }
        if (prefs.treatmentRemindersEnabled) {
            if (schedule.hairMorningEnabled) out += DailyReminderSlot.HAIR_MORNING to schedule.hairMorningTime
            if (schedule.hairEveningEnabled) out += DailyReminderSlot.HAIR_ROUTINE to schedule.hairRoutineTime
        }
        if (prefs.hydrationRemindersEnabled && schedule.hydrationEnabled) {
            out += DailyReminderSlot.HYDRATION_MIDDAY to "11:00"
            out += DailyReminderSlot.HYDRATION_AFTERNOON to "15:30"
        }
        return out
    }

    fun scheduleAll(
        context: Context,
        prefs: NotificationPreferencesDoc,
        schedule: ExactReminderSchedule
    ): Int {
        HealthReminderNotificationHelper.ensureChannelRegistered(context)
        if (!prefs.masterRemindersEnabled) {
            cancelAll(context)
            return 0
        }

        val activeMap = buildActiveSlotList(prefs, schedule).toMap()
        var scheduledCount = 0
        DailyReminderSlot.entries.forEach { slot ->
            val timeHHmm = activeMap[slot]
            if (timeHHmm != null) {
                scheduleSingleSlot(
                    context = context,
                    slot = slot,
                    timeHHmm = timeHHmm,
                    treatmentsSummary = schedule.activeHairTreatmentsSummary
                )
                scheduledCount++
            } else {
                cancelSlot(context, slot)
            }
        }
        return scheduledCount
    }

    /**
     * Re-schedules all active reminders purely from local DataStore [ExactReminderSchedule]
     * (used by [ReminderBootReceiver] after device reboot, timezone change, or app update).
     */
    fun rescheduleFromLocalStore(
        context: Context,
        schedule: ExactReminderSchedule
    ): Int {
        val reconstructedPrefs = NotificationPreferencesDoc(
            masterRemindersEnabled = schedule.masterEnabledCached,
            mealRemindersEnabled = schedule.mealCategoryEnabledCached,
            workoutRemindersEnabled = schedule.workoutCategoryEnabledCached,
            treatmentRemindersEnabled = schedule.treatmentCategoryEnabledCached,
            hydrationRemindersEnabled = schedule.hydrationEnabled
        )
        return scheduleAll(context, reconstructedPrefs, schedule)
    }

    fun scheduleSingleSlot(
        context: Context,
        slot: DailyReminderSlot,
        timeHHmm: String,
        treatmentsSummary: String = ""
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val triggerAt = computeNextTriggerMillis(timeHHmm)
        val pendingIntent = buildPendingIntent(
            context = context,
            slot = slot,
            timeHHmm = timeHHmm,
            isSnooze = false,
            treatmentsSummary = treatmentsSummary
        )
        setExactOrFallback(context, alarmManager, triggerAt, pendingIntent)
    }

    fun scheduleSnooze(
        context: Context,
        slot: DailyReminderSlot,
        delayMinutes: Int = 15,
        treatmentsSummary: String = ""
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val triggerAt = System.currentTimeMillis() + TimeUnit.MINUTES.toMillis(delayMinutes.coerceIn(5, 60).toLong())
        val pendingIntent = buildPendingIntent(
            context = context,
            slot = slot,
            timeHHmm = "08:00",
            isSnooze = true,
            treatmentsSummary = treatmentsSummary
        )
        setExactOrFallback(context, alarmManager, triggerAt, pendingIntent)
    }

    private fun setExactOrFallback(
        context: Context,
        alarmManager: AlarmManager,
        triggerAtMillis: Long,
        pendingIntent: PendingIntent
    ) {
        try {
            if (canScheduleExact(context)) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            }
        } catch (se: SecurityException) {
            Log.w(TAG, "Exact alarm permission unavailable, falling back to inexact alarm", se)
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent
            )
        }
    }

    fun cancelSlot(context: Context, slot: DailyReminderSlot) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        alarmManager.cancel(buildPendingIntent(context, slot, "08:00", isSnooze = false))
        alarmManager.cancel(buildPendingIntent(context, slot, "08:00", isSnooze = true))
    }

    fun cancelAll(context: Context) {
        DailyReminderSlot.entries.forEach { cancelSlot(context, it) }
    }

    private fun buildPendingIntent(
        context: Context,
        slot: DailyReminderSlot,
        timeHHmm: String,
        isSnooze: Boolean,
        treatmentsSummary: String = ""
    ): PendingIntent {
        val intent = Intent(context, DailyReminderReceiver::class.java).apply {
            action = ACTION_DAILY_ALARM
            putExtra(EXTRA_SLOT_NAME, slot.name)
            putExtra(EXTRA_TIME_HHMM, timeHHmm)
            putExtra(EXTRA_IS_SNOOZE, isSnooze)
            putExtra(EXTRA_TREATMENTS_SUMMARY, treatmentsSummary)
        }
        val requestCode = if (isSnooze) slot.requestCode + SNOOZE_REQUEST_OFFSET else slot.requestCode
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        return PendingIntent.getBroadcast(context, requestCode, intent, flags)
    }
}
