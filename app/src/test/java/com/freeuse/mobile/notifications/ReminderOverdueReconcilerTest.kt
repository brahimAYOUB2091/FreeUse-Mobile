package com.freeuse.mobile.notifications

import com.freeuse.mobile.data.ReminderEntity
import com.freeuse.mobile.domain.ReminderStatus
import com.freeuse.mobile.domain.ZoneSelectionSource
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class ReminderOverdueReconcilerTest {
    private fun reminder(id: String, trigger: Long) = ReminderEntity(
        id = id,
        title = "Test reminder",
        localDateTime = "2026-12-25T10:00",
        reminderZoneId = "Africa/Algiers",
        zoneSelectionSource = ZoneSelectionSource.DEVICE_DEFAULT,
        leadTimeMillis = 0L,
        triggerInstantEpochMillis = trigger,
        status = ReminderStatus.SCHEDULED,
        createdAtEpochMillis = 1L,
        updatedAtEpochMillis = 1L
    )

    @Test
    fun appOpenSilentlyMarksOnlyRemindersStrictlyOlderThanGraceAndCancelsAlarm() = runBlocking {
        val now = 100_000L
        val cutoff = now - ReminderFireCoordinator.DEFAULT_GRACE_PERIOD_MILLIS
        val expired = listOf(reminder("old", cutoff - 1L))
        val requestedCutoffs = mutableListOf<Long>()
        val cancelled = mutableListOf<String>()
        val reconciler = ReminderOverdueReconciler(
            loadExpiredScheduled = { value ->
                requestedCutoffs += value
                expired
            },
            markOverdue = { id, _, suppliedCutoff, _ ->
                id == "old" && suppliedCutoff == cutoff
            },
            cancelAlarm = { cancelled += it }
        )

        val result = reconciler.reconcile(now)

        assertEquals(listOf(cutoff), requestedCutoffs)
        assertEquals(1, result.examinedCount)
        assertEquals(listOf("old"), result.overdueReminderIds)
        assertEquals(listOf("old"), cancelled)
    }

    @Test
    fun receiverWinningRacePreventsAppOpenFromCancellingOrChangingReminder() = runBlocking {
        val cancelled = mutableListOf<String>()
        val reconciler = ReminderOverdueReconciler(
            loadExpiredScheduled = { listOf(reminder("race", 1L)) },
            markOverdue = { _, _, _, _ -> false },
            cancelAlarm = { cancelled += it }
        )

        val result = reconciler.reconcile(
            nowEpochMillis = 1L + ReminderFireCoordinator.DEFAULT_GRACE_PERIOD_MILLIS + 1L
        )

        assertEquals(emptyList<String>(), result.overdueReminderIds)
        assertEquals(emptyList<String>(), cancelled)
    }
}
