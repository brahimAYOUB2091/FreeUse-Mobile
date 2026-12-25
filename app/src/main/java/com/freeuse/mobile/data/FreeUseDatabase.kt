package com.freeuse.mobile.data

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [TaskEntity::class, ReminderEntity::class],
    version = 2,
    exportSchema = true
)
@TypeConverters(TaskConverters::class)
abstract class FreeUseDatabase : RoomDatabase() {
    abstract fun taskDao(): TaskDao
    abstract fun reminderDao(): ReminderDao
}
