package com.freeuse.mobile.notifications

import com.freeuse.mobile.data.ReminderEntity
import com.freeuse.mobile.domain.ReminderStatus

enum class ReminderFireOutcome {
    FIRED,
    OVERDUE_NOTIFIED,
    NOT_FOUND,
    NOT_SCHEDULED,
    STALE_TRIGGER,
    NOT_DUE,
    NOTIFICATION_BLOCKED,
    NOTIFICATION_FAILED,
    ALREADY_HANDLED
}

/**
 * Store callbacks must be conditional atomic transitions. This ensures only one of the
 * receiver and app-open reconciliation can claim a reminder and perform its side effect.
 */
class ReminderFireCoordinator(
    private val findReminder: suspend (String) -> ReminderEntity?,
    private val markFired: suspend (String, Long, Long) -> Boolean,
    private val markOverdue: suspend (String, Long, Long, Long) -> Boolean,
    private val markOverdueAfterNotifyFailure: suspend (String, Long) -> Boolean,
    private val notificationsAllowed: () -> Boolean,
    private val notify: (ReminderEntity, Boolean) -> Unit
) {
    suspend fun fire(
        reminderId: String,
        expectedTriggerEpochMillis: Long,
        nowEpochMillis: Long,
        gracePeriodMillis: Long = DEFAULT_GRACE_PERIOD_MILLIS
    ): ReminderFireOutcome {
        val reminder = findReminder(reminderId) ?: return ReminderFireOutcome.NOT_FOUND
        if (reminder.status != ReminderStatus.SCHEDULED) {
            return ReminderFireOutcome.ALREADY_HANDLED
        }
        if (reminder.triggerInstantEpochMillis != expectedTriggerEpochMillis) {
            return ReminderFireOutcome.STALE_TRIGGER
        }
        if (expectedTriggerEpochMillis > nowEpochMillis) {
            return ReminderFireOutcome.NOT_DUE
        }
        if (!notificationsAllowed()) {
            return ReminderFireOutcome.NOTIFICATION_BLOCKED
        }

        val delayMillis = nowEpochMillis - expectedTriggerEpochMillis
        val isLate = delayMillis > gracePeriodMillis
        val claimed = if (isLate) {
            markOverdue(
                reminderId,
                expectedTriggerEpochMillis,
                nowEpochMillis - gracePeriodMillis,
                nowEpochMillis
            )
        } else {
            markFired(reminderId, expectedTriggerEpochMillis, nowEpochMillis)
        }
        if (!claimed) return ReminderFireOutcome.ALREADY_HANDLED

        return try {
            notify(reminder, isLate)
            if (isLate) ReminderFireOutcome.OVERDUE_NOTIFIED else ReminderFireOutcome.FIRED
        } catch (_: SecurityException) {
            if (!isLate) markOverdueAfterNotifyFailure(reminderId, nowEpochMillis)
            ReminderFireOutcome.NOTIFICATION_FAILED
        }
    }

    companion object {
        const val DEFAULT_GRACE_PERIOD_MILLIS = 15 * 60 * 1000L
    }
}
