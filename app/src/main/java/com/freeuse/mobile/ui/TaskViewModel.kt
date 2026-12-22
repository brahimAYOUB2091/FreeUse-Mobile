package com.freeuse.mobile.ui
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.freeuse.mobile.data.TaskEntity
import com.freeuse.mobile.data.TaskRepository
import com.freeuse.mobile.domain.TaskStatus
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
class TaskViewModel(private val repository: TaskRepository) : ViewModel() {
    val tasks: StateFlow<List<TaskEntity>> = repository.observeTasks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    fun createTask(title: String) {
        viewModelScope.launch { repository.createTask(title) }
    }
    fun markCompleted(taskId: String) {
        viewModelScope.launch { repository.updateStatus(taskId, TaskStatus.COMPLETED) }
    }
    fun deleteTask(taskId: String) {
        viewModelScope.launch { repository.deleteTask(taskId) }
    }
}
