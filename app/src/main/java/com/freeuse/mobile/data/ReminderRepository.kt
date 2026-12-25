package com.freeuse.mobile.data

import com.freeuse.mobile.domain.ReminderStatus
import com.freeuse.mobile.domain.ReminderTimeCalculator
import com.freeuse.mobile.domain.ZoneSelectionSource
import java.time.Duration
import java.time.LocalDateTime
import java.util.UUID
import kotlinx.coroutines.flow.Flow

class ReminderRepository(private val dao: ReminderDao) {
    fun observeReminders(): Flow<List<ReminderEntity>> = dao.observeAll()

    suspend fun createReminder(
        title: String,
        localDateTime: LocalDateTime,
        reminderZoneId: String,
        nowEpochMillis: Long = System.currentTimeMillis()
    ): ReminderEntity {
        require(title.isNotBlank()) { "Reminder title must not be blank" }
        val trigger = ReminderTimeCalculator.resolveTriggerInstant(
            localDateTime = localDateTime,
            reminderZoneId = reminderZoneId,
            leadTime = Duration.ZERO
        )
        require(trigger.toEpochMilli() > nowEpochMillis) { "Reminder time must be in the future" }

        val now = System.currentTimeMillis()
        val reminder = ReminderEntity(
            id = UUID.randomUUID().toString(),
            title = title.trim(),
            localDateTime = localDateTime.toString(),
            reminderZoneId = reminderZoneId,
            zoneSelectionSource = ZoneSelectionSource.DEVICE_DEFAULT,
            leadTimeMillis = 0L,
            triggerInstantEpochMillis = trigger.toEpochMilli(),
            status = ReminderStatus.SCHEDULED,
            createdAtEpochMillis = now,
            updatedAtEpochMillis = now
        )
        dao.upsert(reminder)
        return reminder
    }

    suspend fun findById(id: String): ReminderEntity? = dao.findById(id)

    suspend fun findFutureScheduled(nowEpochMillis: Long): List<ReminderEntity> =
        dao.findFutureScheduled(nowEpochMillis)

    suspend fun findExpiredScheduled(cutoffEpochMillis: Long): List<ReminderEntity> =
        dao.findExpiredScheduled(cutoffEpochMillis)

    suspend fun cancel(id: String): Boolean =
        dao.cancelIfScheduled(id, System.currentTimeMillis()) > 0

    suspend fun markFired(id: String, expectedTriggerEpochMillis: Long, nowEpochMillis: Long): Boolean =
        dao.markFiredIfScheduled(id, expectedTriggerEpochMillis, nowEpochMillis) > 0

    suspend fun markOverdueIfScheduled(
        id: String,
        expectedTriggerEpochMillis: Long,
        cutoffEpochMillis: Long,
        nowEpochMillis: Long
    ): Boolean = dao.markOverdueIfScheduled(
        id, expectedTriggerEpochMillis, cutoffEpochMillis, nowEpochMillis
    ) > 0

    suspend fun markOverdueIfFired(id: String, nowEpochMillis: Long): Boolean =
        dao.markOverdueIfFired(id, nowEpochMillis) > 0
}
