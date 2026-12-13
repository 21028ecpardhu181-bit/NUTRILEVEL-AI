package com.example.core

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.MainActivity
import com.example.R

/**
 * BroadcastReceiver invoked by AlarmManager at the exact scheduled time for daily
 * Meal, Workout, Hair Care Treatment, and Hydration push notifications.
 * Also handles quick in-notification "Snooze 15 min" and "Done" actions.
 */
class DailyReminderReceiver : BroadcastReceiver() {

    @SuppressLint("MissingPermission")
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: DailyReminderScheduler.ACTION_DAILY_ALARM
        val slotName = intent.getStringExtra(DailyReminderScheduler.EXTRA_SLOT_NAME)
        val slot = slotName?.let { name -> DailyReminderSlot.entries.firstOrNull { it.name == name } }
        val treatmentsSummary = intent.getStringExtra(DailyReminderScheduler.EXTRA_TREATMENTS_SUMMARY).orEmpty()

        when (action) {
            DailyReminderScheduler.ACTION_DISMISS_REMINDER -> {
                val notifId = intent.getIntExtra(
                    DailyReminderScheduler.EXTRA_NOTIFICATION_ID,
                    slot?.notificationId ?: return
                )
                NotificationManagerCompat.from(context).cancel(notifId)
                return
            }

            DailyReminderScheduler.ACTION_SNOOZE_REMINDER -> {
                val targetSlot = slot ?: return
                NotificationManagerCompat.from(context).cancel(targetSlot.notificationId)
                DailyReminderScheduler.scheduleSnooze(
                    context = context,
                    slot = targetSlot,
                    delayMinutes = 15,
                    treatmentsSummary = treatmentsSummary
                )
                return
            }
        }

        val targetSlot = slot ?: return
        val timeHHmm = intent.getStringExtra(DailyReminderScheduler.EXTRA_TIME_HHMM) ?: "08:00"
        val isSnooze = intent.getBooleanExtra(DailyReminderScheduler.EXTRA_IS_SNOOZE, false)

        if (HealthReminderNotificationHelper.hasNotificationPermission(context)) {
            HealthReminderNotificationHelper.ensureChannelRegistered(context)
            val channelId = HealthReminderNotificationHelper.channelIdForSlot(targetSlot)
            val body = DailyReminderScheduler.bodyForSlot(targetSlot, treatmentsSummary)

            val openAppIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(DailyReminderScheduler.EXTRA_NAV_ROUTE, targetSlot.targetRoute)
            }
            val contentPendingIntent = PendingIntent.getActivity(
                context,
                targetSlot.requestCode + 100,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val snoozeIntent = Intent(context, DailyReminderReceiver::class.java).apply {
                this.action = DailyReminderScheduler.ACTION_SNOOZE_REMINDER
                putExtra(DailyReminderScheduler.EXTRA_SLOT_NAME, targetSlot.name)
                putExtra(DailyReminderScheduler.EXTRA_TREATMENTS_SUMMARY, treatmentsSummary)
            }
            val snoozePendingIntent = PendingIntent.getBroadcast(
                context,
                targetSlot.requestCode + 300,
                snoozeIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val dismissIntent = Intent(context, DailyReminderReceiver::class.java).apply {
                this.action = DailyReminderScheduler.ACTION_DISMISS_REMINDER
                putExtra(DailyReminderScheduler.EXTRA_SLOT_NAME, targetSlot.name)
                putExtra(DailyReminderScheduler.EXTRA_NOTIFICATION_ID, targetSlot.notificationId)
            }
            val dismissPendingIntent = PendingIntent.getBroadcast(
                context,
                targetSlot.requestCode + 400,
                dismissIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val notification = NotificationCompat.Builder(context, channelId)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(if (isSnooze) "${targetSlot.title} (Snoozed)" else targetSlot.title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setContentIntent(contentPendingIntent)
                .addAction(0, "Snooze 15m", snoozePendingIntent)
                .addAction(0, "Done", dismissPendingIntent)
                .setAutoCancel(true)
                .build()

            NotificationManagerCompat.from(context).notify(targetSlot.notificationId, notification)
        }

        // Reschedule the next day's exact alarm (skip if this was a one-shot snooze alert)
        if (!isSnooze) {
            DailyReminderScheduler.scheduleSingleSlot(
                context = context,
                slot = targetSlot,
                timeHHmm = timeHHmm,
                treatmentsSummary = treatmentsSummary
            )
        }
    }
}
