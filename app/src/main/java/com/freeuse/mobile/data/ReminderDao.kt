package com.freeuse.mobile.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.freeuse.mobile.domain.ReminderStatus
import kotlinx.coroutines.flow.Flow

@Dao
interface ReminderDao {
    @Query("SELECT * FROM reminders ORDER BY triggerInstantEpochMillis ASC")
    fun observeAll(): Flow<List<ReminderEntity>>

    @Query("SELECT * FROM reminders WHERE id = :id LIMIT 1")
    suspend fun findById(id: String): ReminderEntity?

    @Query(
        "SELECT * FROM reminders WHERE status = 'SCHEDULED' " +
            "AND triggerInstantEpochMillis > :nowEpochMillis " +
            "ORDER BY triggerInstantEpochMillis ASC"
    )
    suspend fun findFutureScheduled(nowEpochMillis: Long): List<ReminderEntity>

    @Query(
        "SELECT * FROM reminders WHERE status = 'SCHEDULED' " +
            "AND triggerInstantEpochMillis < :cutoffEpochMillis " +
            "ORDER BY triggerInstantEpochMillis ASC"
    )
    suspend fun findExpiredScheduled(cutoffEpochMillis: Long): List<ReminderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(reminder: ReminderEntity)

    @Query("UPDATE reminders SET status = :status, updatedAtEpochMillis = :updatedAt WHERE id = :id")
    suspend fun updateStatus(id: String, status: ReminderStatus, updatedAt: Long)

    @Query(
        "UPDATE reminders SET status = 'CANCELLED', updatedAtEpochMillis = :updatedAtEpochMillis " +
            "WHERE id = :id AND status = 'SCHEDULED'"
    )
    suspend fun cancelIfScheduled(id: String, updatedAtEpochMillis: Long): Int

    @Query(
        "UPDATE reminders SET status = 'FIRED', updatedAtEpochMillis = :nowEpochMillis " +
            "WHERE id = :id AND status = 'SCHEDULED' " +
            "AND triggerInstantEpochMillis = :expectedTriggerEpochMillis"
    )
    suspend fun markFiredIfScheduled(
        id: String,
        expectedTriggerEpochMillis: Long,
        nowEpochMillis: Long
    ): Int

    @Query(
        "UPDATE reminders SET status = 'OVERDUE', updatedAtEpochMillis = :nowEpochMillis " +
            "WHERE id = :id AND status = 'SCHEDULED' " +
            "AND triggerInstantEpochMillis = :expectedTriggerEpochMillis " +
            "AND triggerInstantEpochMillis < :cutoffEpochMillis"
    )
    suspend fun markOverdueIfScheduled(
        id: String,
        expectedTriggerEpochMillis: Long,
        cutoffEpochMillis: Long,
        nowEpochMillis: Long
    ): Int

    @Query(
        "UPDATE reminders SET status = 'OVERDUE', updatedAtEpochMillis = :nowEpochMillis " +
            "WHERE id = :id AND status = 'FIRED'"
    )
    suspend fun markOverdueIfFired(id: String, nowEpochMillis: Long): Int

    @Query("DELETE FROM reminders WHERE id = :id")
    suspend fun deleteById(id: String)
}
