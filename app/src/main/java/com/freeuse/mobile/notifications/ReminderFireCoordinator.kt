package com.freeuse.mobile.notifications

import com.freeuse.mobile.data.ReminderEntity
import com.freeuse.mobile.domain.ReminderStatus

enum class ReminderFireOutcome {
    FIRED,
    NOT_FOUND,
    NOT_SCHEDULED,
    STALE_TRIGGER,
    NOT_DUE,
    NOTIFICATION_BLOCKED,
    ALREADY_HANDLED
}

/**
 * The store's markFired callback must be a conditional atomic update from SCHEDULED to FIRED
 * matching both reminder ID and expected trigger. This makes duplicate broadcasts harmless.
 */
class ReminderFireCoordinator(
    private val findReminder: suspend (String) -> ReminderEntity?,
    private val markFired: suspend (String, Long, Long) -> Boolean,
    private val notificationsAllowed: () -> Boolean,
    private val notify: (ReminderEntity) -> Unit
) {
    suspend fun fire(
        reminderId: String,
        expectedTriggerEpochMillis: Long,
        nowEpochMillis: Long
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
        if (!markFired(reminderId, expectedTriggerEpochMillis, nowEpochMillis)) {
            return ReminderFireOutcome.ALREADY_HANDLED
        }
        notify(reminder)
        return ReminderFireOutcome.FIRED
    }
}
