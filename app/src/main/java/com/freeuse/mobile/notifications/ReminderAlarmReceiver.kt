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
import kotlinx.coroutines.withTimeout

class ReminderAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != ACTION_REMINDER_ALARM) return
        val reminderId = intent.getStringExtra(EXTRA_REMINDER_ID) ?: return
        val expectedTrigger = intent.getLongExtra(EXTRA_TRIGGER_EPOCH_MILLIS, -1L)
        if (expectedTrigger < 0L) return

        val pendingResult = goAsync()
        val appContext = context.applicationContext
        val app = appContext as FreeUseApplication
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                withTimeout(RECEIVER_TIMEOUT_MILLIS) {
                    val coordinator = ReminderFireCoordinator(
                        findReminder = app.reminderRepository::findById,
                        markFired = app.reminderRepository::markFired,
                        markOverdue = app.reminderRepository::markOverdueIfScheduled,
                        markOverdueAfterNotifyFailure = app.reminderRepository::markOverdueIfFired,
                        notificationsAllowed = { ReminderNotifications.canPost(appContext) },
                        notify = { reminder, late ->
                            ReminderNotifications.show(appContext, reminder, late)
                        }
                    )
                    val outcome = coordinator.fire(
                        reminderId = reminderId,
                        expectedTriggerEpochMillis = expectedTrigger,
                        nowEpochMillis = System.currentTimeMillis()
                    )
                    when (outcome) {
                        ReminderFireOutcome.FIRED,
                        ReminderFireOutcome.OVERDUE_NOTIFIED,
                        ReminderFireOutcome.NOTIFICATION_FAILED -> app.reminderAlarmScheduler.cancel(reminderId)
                        ReminderFireOutcome.NOTIFICATION_BLOCKED -> Log.i(TAG, "Reminder notification blocked")
                        else -> Unit
                    }
                }
            } catch (_: SecurityException) {
                Log.w(TAG, "Reminder notification permission changed during delivery")
            } catch (_: kotlinx.coroutines.TimeoutCancellationException) {
                Log.w(TAG, "Reminder alarm processing timed out")
            } catch (exception: Exception) {
                Log.e(TAG, "Unable to process reminder alarm: ${exception.javaClass.simpleName}")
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
        private const val RECEIVER_TIMEOUT_MILLIS = 8_000L
    }
}
