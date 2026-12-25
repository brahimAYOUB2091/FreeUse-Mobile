package com.freeuse.mobile.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.freeuse.mobile.data.ReminderEntity

interface ReminderAlarmScheduler {
    fun schedule(reminder: ReminderEntity): Result<Unit>
    fun cancel(reminderId: String)
}

/**
 * Uses one stable PendingIntent identity per reminder. Scheduling the same reminder again
 * replaces its existing AlarmManager entry instead of creating a second alarm.
 */
class AndroidReminderAlarmScheduler(context: Context) : ReminderAlarmScheduler {
    private val appContext = context.applicationContext
    private val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    override fun schedule(reminder: ReminderEntity): Result<Unit> = runCatching {
        require(reminder.triggerInstantEpochMillis > System.currentTimeMillis()) {
            "Cannot schedule a reminder in the past"
        }
        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            reminder.triggerInstantEpochMillis,
            pendingIntent(reminder.id, reminder.triggerInstantEpochMillis, create = true)
                ?: error("Unable to create reminder PendingIntent")
        )
    }

    override fun cancel(reminderId: String) {
        val pendingIntent = pendingIntent(reminderId, triggerEpochMillis = null, create = false)
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }

    private fun pendingIntent(
        reminderId: String,
        triggerEpochMillis: Long?,
        create: Boolean
    ): PendingIntent? {
        val intent = Intent(appContext, ReminderAlarmReceiver::class.java)
            .setAction(ReminderAlarmReceiver.ACTION_REMINDER_ALARM)
            .setData(Uri.parse("freeuse://reminder/$reminderId"))
            .putExtra(ReminderAlarmReceiver.EXTRA_REMINDER_ID, reminderId)
        if (triggerEpochMillis != null) {
            intent.putExtra(ReminderAlarmReceiver.EXTRA_TRIGGER_EPOCH_MILLIS, triggerEpochMillis)
        }
        val flags = if (create) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        } else {
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        }
        return PendingIntent.getBroadcast(appContext, 0, intent, flags)
    }
}
