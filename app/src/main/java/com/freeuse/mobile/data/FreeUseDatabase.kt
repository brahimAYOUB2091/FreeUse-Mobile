package com.freeuse.mobile.data
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
@Database(entities = [TaskEntity::class], version = 1, exportSchema = true)
@TypeConverters(TaskConverters::class)
abstract class FreeUseDatabase : RoomDatabase() {
    abstract fun taskDao(): TaskDao
}
