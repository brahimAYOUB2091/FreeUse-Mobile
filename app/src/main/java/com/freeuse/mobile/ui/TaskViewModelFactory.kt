package com.freeuse.mobile.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.freeuse.mobile.data.ReminderRepository
import com.freeuse.mobile.data.TaskRepository
import com.freeuse.mobile.notifications.ReminderAlarmScheduler

class TaskViewModelFactory(
    private val repository: TaskRepository,
    private val reminderRepository: ReminderRepository,
    private val reminderAlarmScheduler: ReminderAlarmScheduler
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(TaskViewModel::class.java)) {
            return TaskViewModel(repository, reminderRepository, reminderAlarmScheduler) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: " + modelClass.name)
    }
}
