package com.freeuse.mobile.notifications

import com.freeuse.mobile.data.ReminderEntity

data class OverdueReconciliationSummary(
    val examinedCount: Int,
    val overdueReminderIds: List<String>
)

/**
 * Silently marks reminders older than the grace window as overdue when the app opens.
 * The store transition must be conditional on SCHEDULED and the original trigger instant.
 */
class ReminderOverdueReconciler(
    private val loadExpiredScheduled: suspend (Long) -> List<ReminderEntity>,
    private val markOverdue: suspend (String, Long, Long, Long) -> Boolean,
    private val cancelAlarm: (String) -> Unit
) {
    suspend fun reconcile(
        nowEpochMillis: Long,
        gracePeriodMillis: Long = ReminderFireCoordinator.DEFAULT_GRACE_PERIOD_MILLIS
    ): OverdueReconciliationSummary {
        val cutoff = nowEpochMillis - gracePeriodMillis
        val expired = loadExpiredScheduled(cutoff)
        val changedIds = mutableListOf<String>()
        expired.forEach { reminder ->
            val changed = markOverdue(
                reminder.id,
                reminder.triggerInstantEpochMillis,
                cutoff,
                nowEpochMillis
            )
            if (changed) {
                cancelAlarm(reminder.id)
                changedIds += reminder.id
            }
        }
        return OverdueReconciliationSummary(expired.size, changedIds)
    }
}
