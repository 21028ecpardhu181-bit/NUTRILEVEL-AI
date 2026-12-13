package com.example.core

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.ROUTE_AI_NUTRITION
import com.example.ROUTE_DASHBOARD
import com.example.ROUTE_HAIR_RECOVERY
import com.example.ROUTE_QUESTS_LOG
import com.example.domain.NotificationPreferencesDoc
import com.example.domain.ReminderCategory
import java.util.Locale

/**
 * Android Push Notification Channel & Reminder Dispatch Helper.
 * Provides dedicated high-priority channels for Meals, Workouts, Hair Care Treatments,
 * and General/Hydration alerts, while respecting runtime `POST_NOTIFICATIONS` permission
 * and user preferences.
 */
object HealthReminderNotificationHelper {

    const val CHANNEL_ID = "nutrilevel_health_reminders"
    const val CHANNEL_MEALS = "nutrilevel_meal_reminders"
    const val CHANNEL_WORKOUTS = "nutrilevel_workout_reminders"
    const val CHANNEL_HAIR_CARE = "nutrilevel_hair_care_reminders"

    fun hasNotificationPermission(context: Context): Boolean {
        val systemEnabled = NotificationManagerCompat.from(context).areNotificationsEnabled()
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            systemEnabled && ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            systemEnabled
        }
    }

    fun ensureChannelRegistered(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return

            val channels = listOf(
                NotificationChannel(
                    CHANNEL_MEALS,
                    "Meal Reminders",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Exact-time daily notifications for Breakfast, Lunch, Snack, and Dinner."
                    enableVibration(true)
                    lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
                },
                NotificationChannel(
                    CHANNEL_WORKOUTS,
                    "Workout Reminders",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Daily exact-time reminders for your Push, Pull, Legs, Core, and Cardio schedule."
                    enableVibration(true)
                    lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
                },
                NotificationChannel(
                    CHANNEL_HAIR_CARE,
                    "Hair Care & Treatments",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Morning & evening hair-care routine and clinician-prescribed treatment alerts."
                    enableVibration(true)
                    lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
                },
                NotificationChannel(
                    CHANNEL_ID,
                    "Hydration & Health Summary",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "Hydration check-ins, weekly reports, and general health notifications."
                }
            )
            manager.createNotificationChannels(channels)
        }
    }

    fun channelIdForSlot(slot: DailyReminderSlot): String = when (slot) {
        DailyReminderSlot.BREAKFAST,
        DailyReminderSlot.LUNCH,
        DailyReminderSlot.SNACK,
        DailyReminderSlot.DINNER -> CHANNEL_MEALS
        DailyReminderSlot.WORKOUT -> CHANNEL_WORKOUTS
        DailyReminderSlot.HAIR_MORNING,
        DailyReminderSlot.HAIR_ROUTINE -> CHANNEL_HAIR_CARE
        DailyReminderSlot.HYDRATION_MIDDAY,
        DailyReminderSlot.HYDRATION_AFTERNOON -> CHANNEL_ID
    }

    fun channelIdForCategory(category: ReminderCategory): String = when (category) {
        ReminderCategory.MEAL -> CHANNEL_MEALS
        ReminderCategory.WORKOUT -> CHANNEL_WORKOUTS
        ReminderCategory.TREATMENT -> CHANNEL_HAIR_CARE
        ReminderCategory.HYDRATION,
        ReminderCategory.WEEKLY_REPORT,
        ReminderCategory.QUEST -> CHANNEL_ID
    }

    fun routeForCategory(category: ReminderCategory): String = when (category) {
        ReminderCategory.MEAL -> ROUTE_AI_NUTRITION
        ReminderCategory.WORKOUT -> ROUTE_QUESTS_LOG
        ReminderCategory.TREATMENT -> ROUTE_HAIR_RECOVERY
        ReminderCategory.HYDRATION,
        ReminderCategory.WEEKLY_REPORT,
        ReminderCategory.QUEST -> ROUTE_DASHBOARD
    }

    fun formatDisplayTime12h(timeHHmm: String): String {
        val sanitized = PreferencesManager.sanitizeTime(timeHHmm, "08:00")
        val parts = sanitized.split(":")
        val hour24 = parts.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 23) ?: 8
        val minute = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: 0
        val suffix = if (hour24 >= 12) "PM" else "AM"
        val hour12 = when {
            hour24 == 0 -> 12
            hour24 > 12 -> hour24 - 12
            else -> hour24
        }
        return String.format(Locale.US, "%d:%02d %s", hour12, minute, suffix)
    }

    fun isCategoryEnabled(prefs: NotificationPreferencesDoc, category: ReminderCategory): Boolean {
        if (!prefs.masterRemindersEnabled) return false
        return when (category) {
            ReminderCategory.MEAL -> prefs.mealRemindersEnabled
            ReminderCategory.HYDRATION -> prefs.hydrationRemindersEnabled
            ReminderCategory.WORKOUT -> prefs.workoutRemindersEnabled
            ReminderCategory.TREATMENT -> prefs.treatmentRemindersEnabled
            ReminderCategory.WEEKLY_REPORT -> prefs.weeklyReportRemindersEnabled
            ReminderCategory.QUEST -> prefs.questRemindersEnabled
        }
    }

    @SuppressLint("MissingPermission")
    fun dispatchReminderNow(
        context: Context,
        prefs: NotificationPreferencesDoc,
        category: ReminderCategory,
        customBody: String? = null
    ): Result<String> {
        if (!prefs.masterRemindersEnabled) {
            return Result.failure(
                IllegalStateException("All reminders are currently disabled by your Master Reminder switch.")
            )
        }
        if (!isCategoryEnabled(prefs, category)) {
            return Result.failure(
                IllegalStateException("${category.title} is currently disabled in your Notification Preferences.")
            )
        }
        if (!hasNotificationPermission(context)) {
            return Result.failure(
                IllegalStateException("Device notification permission is not granted. Enable notifications first.")
            )
        }

        ensureChannelRegistered(context)
        val bodyText = customBody?.ifBlank { category.channelSummary } ?: category.channelSummary
        val channelId = channelIdForCategory(category)
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(DailyReminderScheduler.EXTRA_NAV_ROUTE, routeForCategory(category))
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            category.notificationId + 50,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("NutriLevel • ${category.title}")
            .setContentText(bodyText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bodyText))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(contentPendingIntent)
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(context).notify(category.notificationId, notification)
        return Result.success("Sent ${category.title} push notification.")
    }

    fun cancelAllReminders(context: Context) {
        NotificationManagerCompat.from(context).cancelAll()
    }
}
