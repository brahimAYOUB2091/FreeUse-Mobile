package com.freeuse.mobile.data

import androidx.room.TypeConverter
import com.freeuse.mobile.domain.ReminderStatus
import com.freeuse.mobile.domain.TaskStatus
import com.freeuse.mobile.domain.ZoneSelectionSource

class TaskConverters {
    @TypeConverter fun fromStatus(value: TaskStatus): String = value.name
    @TypeConverter fun toStatus(value: String): TaskStatus = TaskStatus.valueOf(value)

    @TypeConverter fun fromReminderStatus(value: ReminderStatus): String = value.name
    @TypeConverter fun toReminderStatus(value: String): ReminderStatus = ReminderStatus.valueOf(value)

    @TypeConverter fun fromZoneSelectionSource(value: ZoneSelectionSource): String = value.name
    @TypeConverter fun toZoneSelectionSource(value: String): ZoneSelectionSource =
        ZoneSelectionSource.valueOf(value)
}
