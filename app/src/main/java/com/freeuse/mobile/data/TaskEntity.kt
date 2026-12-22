package com.freeuse.mobile.data
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.freeuse.mobile.domain.TaskStatus
@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String = "",
    val status: TaskStatus = TaskStatus.CREATED,
    val createdAtEpochMillis: Long = System.currentTimeMillis(),
    val updatedAtEpochMillis: Long = System.currentTimeMillis()
)
