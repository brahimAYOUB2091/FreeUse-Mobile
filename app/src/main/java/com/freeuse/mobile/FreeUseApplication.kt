package com.freeuse.mobile

import android.app.Application
import androidx.room.Room
import com.freeuse.mobile.data.FreeUseDatabase
import com.freeuse.mobile.data.MIGRATION_1_2
import com.freeuse.mobile.data.TaskRepository

class FreeUseApplication : Application() {
    private val database by lazy {
        Room.databaseBuilder(applicationContext, FreeUseDatabase::class.java, "freeuse-local.db")
            .addMigrations(MIGRATION_1_2)
            .build()
    }
    val taskRepository by lazy { TaskRepository(database.taskDao()) }
}
