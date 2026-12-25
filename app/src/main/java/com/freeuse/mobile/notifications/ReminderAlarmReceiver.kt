package com.freeuse.mobile.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.freeuse.mobile.FreeUseApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class ReminderAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != ACTION_REMINDER_ALARM) return
        val reminderId = intent.getStringExtra(EXTRA_REMINDER_ID) ?: return
        val expectedTrigger = intent.getLongExtra(EXTRA_TRIGGER_EPOCH_MILLIS, -1L)
        if (expectedTrigger < 0L) return

        val pendingResult = goAsync()
        val app = context.applicationContext as FreeUseApplication
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val coordinator = ReminderFireCoordinator(
                    findReminder = app.reminderRepository::findById,
                    markFired = app.reminderRepository::markFired,
                    notificationsAllowed = { ReminderNotifications.canPost(context) },
                    notify = { reminder -> ReminderNotifications.show(context, reminder) }
                )
                val outcome = coordinator.fire(
                    reminderId = reminderId,
                    expectedTriggerEpochMillis = expectedTrigger,
                    nowEpochMillis = System.currentTimeMillis()
                )
                // Do not cancel on a stale broadcast: a newer trigger may already be scheduled.
                if (outcome == ReminderFireOutcome.FIRED) {
                    app.reminderAlarmScheduler.cancel(reminderId)
                }
            } catch (exception: Exception) {
                Log.e(TAG, "Unable to process reminder alarm", exception)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_REMINDER_ALARM = "com.freeuse.mobile.action.REMINDER_ALARM"
        const val EXTRA_REMINDER_ID = "com.freeuse.mobile.extra.REMINDER_ID"
        const val EXTRA_TRIGGER_EPOCH_MILLIS = "com.freeuse.mobile.extra.TRIGGER_EPOCH_MILLIS"
        private const val TAG = "ReminderAlarmReceiver"
    }
}
