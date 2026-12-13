package com.example.core

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Restores all scheduled exact-time daily meal, workout, and hair-care alarms
 * after device reboot, app update, system time/timezone change, or exact-alarm permission change.
 */
class ReminderBootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val allowed = action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_MY_PACKAGE_REPLACED ||
            action == Intent.ACTION_TIME_CHANGED ||
            action == Intent.ACTION_TIMEZONE_CHANGED ||
            action == AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED
        if (!allowed) return

        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val schedule = PreferencesManager(appContext).exactReminderScheduleFlow.first()
                val count = DailyReminderScheduler.rescheduleFromLocalStore(appContext, schedule)
                Log.d("ReminderBootReceiver", "Restored $count exact daily reminders after $action")
            } catch (e: Exception) {
                Log.w("ReminderBootReceiver", "Failed to restore reminders after $action: ${e.message}")
            } finally {
                pendingResult.finish()
            }
        }
    }
}
