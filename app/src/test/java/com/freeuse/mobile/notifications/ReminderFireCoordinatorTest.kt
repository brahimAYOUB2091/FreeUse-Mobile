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

    private fun coordinator(
        currentStatus: () -> ReminderStatus,
        setStatus: (ReminderStatus) -> Unit,
        allowed: () -> Boolean = { true },
        notify: (Boolean) -> Unit
    ) = ReminderFireCoordinator(
        findReminder = { reminder(currentStatus()) },
        markFired = { _, expected, _ ->
            if (currentStatus() == ReminderStatus.SCHEDULED && expected == 5_000L) {
                setStatus(ReminderStatus.FIRED)
                true
            } else false
        },
        markOverdue = { _, expected, _, _ ->
            if (currentStatus() == ReminderStatus.SCHEDULED && expected == 5_000L) {
                setStatus(ReminderStatus.OVERDUE)
                true
            } else false
        },
        markOverdueAfterNotifyFailure = { _, _ ->
            if (currentStatus() == ReminderStatus.FIRED) {
                setStatus(ReminderStatus.OVERDUE)
                true
            } else false
        },
        notificationsAllowed = allowed,
        notify = { _, late -> notify(late) }
    )

    @Test
    fun duplicateBroadcastCanNotifyOnlyOnce() = runBlocking {
        var status = ReminderStatus.SCHEDULED
        var notificationCount = 0
        val coordinator = coordinator({ status }, { status = it }) { _ -> notificationCount++ }

        val first = coordinator.fire("reminder-1", 5_000L, 5_100L)
        val duplicate = coordinator.fire("reminder-1", 5_000L, 5_200L)

        assertEquals(ReminderFireOutcome.FIRED, first)
        assertEquals(ReminderFireOutcome.ALREADY_HANDLED, duplicate)
        assertEquals(1, notificationCount)
        assertEquals(ReminderStatus.FIRED, status)
    }

    @Test
    fun exactlyFifteenMinutesLateIsStillNormalNotification() = runBlocking {
        var status = ReminderStatus.SCHEDULED
        val lateFlags = mutableListOf<Boolean>()
        val coordinator = coordinator({ status }, { status = it }) { late -> lateFlags += late }

        val result = coordinator.fire(
            "reminder-1",
            5_000L,
            5_000L + ReminderFireCoordinator.DEFAULT_GRACE_PERIOD_MILLIS
        )

        assertEquals(ReminderFireOutcome.FIRED, result)
        assertEquals(listOf(false), lateFlags)
        assertEquals(ReminderStatus.FIRED, status)
    }

    @Test
    fun moreThanFifteenMinutesLateIsMarkedOverdueAndNotifiedOnce() = runBlocking {
        var status = ReminderStatus.SCHEDULED
        val lateFlags = mutableListOf<Boolean>()
        val coordinator = coordinator({ status }, { status = it }) { late -> lateFlags += late }

        val result = coordinator.fire(
            "reminder-1",
            5_000L,
            5_001L + ReminderFireCoordinator.DEFAULT_GRACE_PERIOD_MILLIS
        )

        assertEquals(ReminderFireOutcome.OVERDUE_NOTIFIED, result)
        assertEquals(listOf(true), lateFlags)
        assertEquals(ReminderStatus.OVERDUE, status)
    }

    @Test
    fun blockedNotificationsDoNotChangeScheduledStatus() = runBlocking {
        var status = ReminderStatus.SCHEDULED
        val coordinator = coordinator({ status }, { status = it }, allowed = { false }) { _ -> Unit }

        val result = coordinator.fire("reminder-1", 5_000L, 5_100L)

        assertEquals(ReminderFireOutcome.NOTIFICATION_BLOCKED, result)
        assertEquals(ReminderStatus.SCHEDULED, status)
    }

    @Test
    fun securityExceptionAfterNormalClaimMovesReminderToOverdue() = runBlocking {
        var status = ReminderStatus.SCHEDULED
        val coordinator = coordinator({ status }, { status = it }) {
            throw SecurityException("permission revoked")
        }

        val result = coordinator.fire("reminder-1", 5_000L, 5_100L)

        assertEquals(ReminderFireOutcome.NOTIFICATION_FAILED, result)
        assertEquals(ReminderStatus.OVERDUE, status)
    }

    @Test
    fun securityExceptionOnLateNotificationLeavesReminderOverdue() = runBlocking {
        var status = ReminderStatus.SCHEDULED
        val coordinator = coordinator({ status }, { status = it }) {
            throw SecurityException("permission revoked")
        }

        val result = coordinator.fire(
            "reminder-1",
            5_000L,
            5_001L + ReminderFireCoordinator.DEFAULT_GRACE_PERIOD_MILLIS
        )

        assertEquals(ReminderFireOutcome.NOTIFICATION_FAILED, result)
        assertEquals(ReminderStatus.OVERDUE, status)
    }

    @Test
    fun appOpenWinningConditionalTransitionPreventsReceiverNotification() = runBlocking {
        var status = ReminderStatus.OVERDUE
        var notificationCount = 0
        val coordinator = coordinator({ status }, { status = it }) { _ -> notificationCount++ }

        val result = coordinator.fire(
            "reminder-1",
            5_000L,
            5_001L + ReminderFireCoordinator.DEFAULT_GRACE_PERIOD_MILLIS
        )

        assertEquals(ReminderFireOutcome.ALREADY_HANDLED, result)
        assertEquals(0, notificationCount)
        assertEquals(ReminderStatus.OVERDUE, status)
    }

    @Test
    fun staleTriggerCannotFireUpdatedReminder() = runBlocking {
        var status = ReminderStatus.SCHEDULED
        var notifications = 0
        val coordinator = coordinator({ status }, { status = it }) { _ -> notifications++ }

        val result = coordinator.fire("reminder-1", 4_999L, 5_100L)

        assertEquals(ReminderFireOutcome.STALE_TRIGGER, result)
        assertEquals(0, notifications)
    }
}
