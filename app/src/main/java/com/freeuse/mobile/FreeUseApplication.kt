package com.freeuse.mobile

import android.app.Application
import androidx.room.Room
import com.freeuse.mobile.data.FreeUseDatabase
import com.freeuse.mobile.data.MIGRATION_1_2
import com.freeuse.mobile.data.ReminderRepository
import com.freeuse.mobile.data.TaskRepository
import com.freeuse.mobile.notifications.AndroidReminderAlarmScheduler
import com.freeuse.mobile.notifications.ReminderAlarmScheduler
import com.freeuse.mobile.notifications.ReminderNotifications

class FreeUseApplication : Application() {
    private val database by lazy {
        Room.databaseBuilder(applicationContext, FreeUseDatabase::class.java, "freeuse-local.db")
            .addMigrations(MIGRATION_1_2)
            .build()
    }

    val taskRepository by lazy { TaskRepository(database.taskDao()) }
    val reminderRepository by lazy { ReminderRepository(database.reminderDao()) }
    val reminderAlarmScheduler: ReminderAlarmScheduler by lazy {
        AndroidReminderAlarmScheduler(applicationContext)
    }

    override fun onCreate() {
        super.onCreate()
        ReminderNotifications.ensureChannel(this)
    }
}
