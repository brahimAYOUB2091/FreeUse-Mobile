package com.freeuse.mobile.notifications

import com.freeuse.mobile.data.ReminderEntity

data class RescheduleSummary(
    val attemptedCount: Int,
    val failedReminderIds: List<String>
)

class ReminderRescheduler(
    private val loadFutureScheduled: suspend (Long) -> List<ReminderEntity>,
    private val schedule: (ReminderEntity) -> Result<Unit>
) {
    suspend fun rescheduleFuture(nowEpochMillis: Long = System.currentTimeMillis()): RescheduleSummary {
        val reminders = loadFutureScheduled(nowEpochMillis)
        val failed = mutableListOf<String>()
        reminders.forEach { reminder ->
            if (schedule(reminder).isFailure) failed += reminder.id
        }
        return RescheduleSummary(
            attemptedCount = reminders.size,
            failedReminderIds = failed
        )
    }
}
