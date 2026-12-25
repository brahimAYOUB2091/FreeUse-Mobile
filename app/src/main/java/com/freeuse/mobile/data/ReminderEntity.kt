package com.freeuse.mobile.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.freeuse.mobile.domain.ReminderStatus
import com.freeuse.mobile.domain.ZoneSelectionSource

/**
 * A reminder's wall-clock time and IANA zone are persisted independently of the device zone.
 * triggerInstantEpochMillis is derived from those values and leadTimeMillis.
 */
@Entity(
    tableName = "reminders",
    indices = [Index(value = ["status", "triggerInstantEpochMillis"])]
)
data class ReminderEntity(
    @PrimaryKey val id: String,
    val title: String,
    /** ISO-8601 local date-time, e.g. 2026-12-25T08:00. */
    val localDateTime: String,
    /** IANA zone ID selected when this reminder was created. */
    val reminderZoneId: String,
    val zoneSelectionSource: ZoneSelectionSource,
    val leadTimeMillis: Long,
    val triggerInstantEpochMillis: Long,
    val status: ReminderStatus = ReminderStatus.SCHEDULED,
    val createdAtEpochMillis: Long,
    val updatedAtEpochMillis: Long
)
