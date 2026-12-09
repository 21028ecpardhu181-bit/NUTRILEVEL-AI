package com.example.core

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.R
import com.example.domain.NotificationPreferencesDoc
import com.example.domain.ReminderCategory

/**
 * Phase 9: Android Notification Channel & Reminder Dispatch Helper.
 * Strictly respects:
 * 1. Device runtime permission (`POST_NOTIFICATIONS` on Android 13+) and system notification settings.
 * 2. User-configured `NotificationPreferencesDoc` (master toggle + per-category toggles).
 */
object HealthReminderNotificationHelper {

    const val CHANNEL_ID = "nutrilevel_health_reminders"
    private const val CHANNEL_NAME = "NutriLevel AI Health & Regimen Reminders"
    private const val CHANNEL_DESC =
        "Meal, hydration, workout, clinician treatment, weekly report, and daily RPG quest reminders."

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
            val existing = manager.getNotificationChannel(CHANNEL_ID)
            if (existing == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    CHANNEL_NAME,
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = CHANNEL_DESC
                }
                manager.createNotificationChannel(channel)
            }
        }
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

    /**
     * Dispatches a real system notification for the requested [category] ONLY if:
     * - User preferences have `masterRemindersEnabled == true` and the category toggle enabled.
     * - The device has granted `POST_NOTIFICATIONS` permission.
     */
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

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("NUTRILEVEL AI • ${category.title}")
            .setContentText(bodyText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bodyText))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(context).notify(category.notificationId, notification)
        return Result.success("Dispatched ${category.title} to your Android notification shade.")
    }

    fun cancelAllReminders(context: Context) {
        NotificationManagerCompat.from(context).cancelAll()
    }
}
