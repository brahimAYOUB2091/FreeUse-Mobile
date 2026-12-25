package com.freeuse.mobile.notifications

import com.freeuse.mobile.data.ReminderEntity
import com.freeuse.mobile.domain.ReminderStatus
import com.freeuse.mobile.domain.ZoneSelectionSource
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReminderReschedulerTest {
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
    fun openingAppRepeatedlyKeepsOneAlarmPerStableReminderIdentity() = runBlocking {
        val saved = reminder("reminder-1", 10_000L)
        val pendingAlarms = mutableMapOf<String, Long>()
        var scheduleCalls = 0
        val rescheduler = ReminderRescheduler(
            loadFutureScheduled = { now -> listOf(saved).filter { it.triggerInstantEpochMillis > now } },
            schedule = { item ->
                scheduleCalls++
                // Mirrors AlarmManager's replacement behavior for the same unique PendingIntent URI.
                pendingAlarms[item.id] = item.triggerInstantEpochMillis
                Result.success(Unit)
            }
        )

        val first = rescheduler.rescheduleFuture(nowEpochMillis = 1_000L)
        val second = rescheduler.rescheduleFuture(nowEpochMillis = 1_000L)

        assertEquals(1, first.attemptedCount)
        assertEquals(1, second.attemptedCount)
        assertEquals(2, scheduleCalls)
        assertEquals(1, pendingAlarms.size)
        assertEquals(10_000L, pendingAlarms["reminder-1"])
    }

    @Test
    fun oneSchedulingFailureDoesNotStopOtherReminders() = runBlocking {
        val reminders = listOf(reminder("bad", 10_000L), reminder("good", 20_000L))
        val attempted = mutableListOf<String>()
        val rescheduler = ReminderRescheduler(
            loadFutureScheduled = { reminders },
            schedule = { item ->
                attempted += item.id
                if (item.id == "bad") Result.failure(IllegalStateException("test failure"))
                else Result.success(Unit)
            }
        )

        val result = rescheduler.rescheduleFuture(nowEpochMillis = 1_000L)

        assertEquals(listOf("bad", "good"), attempted)
        assertEquals(listOf("bad"), result.failedReminderIds)
        assertTrue(result.attemptedCount == 2)
    }
}
