package com.freeuse.mobile.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.freeuse.mobile.agent.AgentOrchestrator
import com.freeuse.mobile.agent.DefaultAgentPlanner
import com.freeuse.mobile.agent.DefaultApprovalStore
import com.freeuse.mobile.agent.NoopAgentEventSink
import com.freeuse.mobile.agent.RuleBasedIntentParser
import com.freeuse.mobile.agent.PlanningResult
import com.freeuse.mobile.data.TaskEntity
import com.freeuse.mobile.data.TaskRepository
import com.freeuse.mobile.domain.TaskStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class TaskViewModel(private val repository: TaskRepository) : ViewModel() {
    val tasks: StateFlow<List<TaskEntity>> = repository.observeTasks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val orchestrator = AgentOrchestrator(
        parser = RuleBasedIntentParser(),
        planner = DefaultAgentPlanner(),
        executors = emptyMap(),
        approvals = DefaultApprovalStore(),
        events = NoopAgentEventSink()
    )
    private val _latestPlanningResult = MutableStateFlow<PlanningResult?>(null)
    val latestPlanningResult: StateFlow<PlanningResult?> = _latestPlanningResult.asStateFlow()

    fun createTask(title: String) {
        viewModelScope.launch {
            val taskId = repository.createTask(title)
            _latestPlanningResult.value = orchestrator.prepare(taskId, title)
        }
    }

    fun markCompleted(taskId: String) {
        viewModelScope.launch { repository.updateStatus(taskId, TaskStatus.COMPLETED) }
    }

    fun deleteTask(taskId: String) {
        viewModelScope.launch { repository.deleteTask(taskId) }
    }
}
