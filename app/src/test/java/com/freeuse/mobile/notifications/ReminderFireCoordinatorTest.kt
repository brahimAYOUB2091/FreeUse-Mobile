package com.freeuse.mobile.notifications

import com.freeuse.mobile.data.ReminderEntity
import com.freeuse.mobile.domain.ReminderStatus
import com.freeuse.mobile.domain.ZoneSelectionSource
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class ReminderFireCoordinatorTest {
    private fun reminder(status: ReminderStatus = ReminderStatus.SCHEDULED) = ReminderEntity(
        id = "reminder-1",
        title = "Test reminder",
        localDateTime = "2026-12-25T10:00",
        reminderZoneId = "Africa/Algiers",
        zoneSelectionSource = ZoneSelectionSource.DEVICE_DEFAULT,
        leadTimeMillis = 0L,
        triggerInstantEpochMillis = 5_000L,
        status = status,
        createdAtEpochMillis = 1L,
        updatedAtEpochMillis = 1L
    )

    @Test
    fun duplicateBroadcastCanNotifyOnlyOnce() = runBlocking {
        var status = ReminderStatus.SCHEDULED
        var notificationCount = 0
        val coordinator = ReminderFireCoordinator(
            findReminder = { reminder(status) },
            markFired = { _, expected, _ ->
                if (status == ReminderStatus.SCHEDULED && expected == 5_000L) {
                    status = ReminderStatus.FIRED
                    true
                } else false
            },
            notificationsAllowed = { true },
            notify = { notificationCount++ }
        )

        val first = coordinator.fire("reminder-1", 5_000L, 5_100L)
        val duplicate = coordinator.fire("reminder-1", 5_000L, 5_200L)

        assertEquals(ReminderFireOutcome.FIRED, first)
        assertEquals(ReminderFireOutcome.ALREADY_HANDLED, duplicate)
        assertEquals(1, notificationCount)
        assertEquals(ReminderStatus.FIRED, status)
    }

    @Test
    fun blockedNotificationsDoNotMarkReminderAsFired() = runBlocking {
        var status = ReminderStatus.SCHEDULED
        val coordinator = ReminderFireCoordinator(
            findReminder = { reminder(status) },
            markFired = { _, _, _ -> status = ReminderStatus.FIRED; true },
            notificationsAllowed = { false },
            notify = {}
        )

        val result = coordinator.fire("reminder-1", 5_000L, 5_100L)

        assertEquals(ReminderFireOutcome.NOTIFICATION_BLOCKED, result)
        assertEquals(ReminderStatus.SCHEDULED, status)
    }

    @Test
    fun staleTriggerCannotFireUpdatedReminder() = runBlocking {
        var notifications = 0
        val coordinator = ReminderFireCoordinator(
            findReminder = { reminder() },
            markFired = { _, _, _ -> true },
            notificationsAllowed = { true },
            notify = { notifications++ }
        )

        val result = coordinator.fire("reminder-1", 4_999L, 5_100L)

        assertEquals(ReminderFireOutcome.STALE_TRIGGER, result)
        assertEquals(0, notifications)
    }
}
