package com.freeuse.mobile.data
import androidx.room.TypeConverter
import com.freeuse.mobile.domain.TaskStatus
class TaskConverters {
    @TypeConverter fun fromStatus(value: TaskStatus): String = value.name
    @TypeConverter fun toStatus(value: String): TaskStatus = TaskStatus.valueOf(value)
}
