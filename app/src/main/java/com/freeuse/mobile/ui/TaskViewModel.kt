package com.freeuse.mobile.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.freeuse.mobile.agent.AgentOrchestrator
import com.freeuse.mobile.agent.DefaultAgentPlanner
import com.freeuse.mobile.agent.DefaultApprovalStore
import com.freeuse.mobile.agent.NoopAgentEventSink
import com.freeuse.mobile.agent.PlanningResult
import com.freeuse.mobile.agent.RuleBasedIntentParser
import com.freeuse.mobile.data.ReminderRepository
import com.freeuse.mobile.data.TaskEntity
import com.freeuse.mobile.data.TaskRepository
import com.freeuse.mobile.domain.TaskStatus
import com.freeuse.mobile.notifications.ReminderAlarmScheduler
import com.freeuse.mobile.notifications.ReminderFireCoordinator
import com.freeuse.mobile.notifications.ReminderRescheduler
import java.time.LocalDateTime
import java.time.ZoneId
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class ReminderMessage {
    SAVED,
    SCHEDULE_FAILED,
    INVALID_INPUT,
    SAVE_FAILED,
    RESCHEDULE_FAILED,
    NOTIFICATIONS_DISABLED
}

class TaskViewModel(
    private val repository: TaskRepository,
    private val reminderRepository: ReminderRepository,
    private val reminderAlarmScheduler: ReminderAlarmScheduler
) : ViewModel() {
    val tasks: StateFlow<List<TaskEntity>> = repository.observeTasks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val reminders = reminderRepository.observeReminders()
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

    private val _reminderMessage = MutableStateFlow<ReminderMessage?>(null)
    val reminderMessage: StateFlow<ReminderMessage?> = _reminderMessage.asStateFlow()

    private val _deviceZoneId = MutableStateFlow(ZoneId.systemDefault().id)
    val deviceZoneId: StateFlow<String> = _deviceZoneId.asStateFlow()

    private val rescheduler = ReminderRescheduler(
        loadFutureScheduled = reminderRepository::findFutureScheduled,
        schedule = reminderAlarmScheduler::schedule
    )

    fun markCompleted(taskId: String) {
        viewModelScope.launch { repository.updateStatus(taskId, TaskStatus.COMPLETED) }
    }

    fun deleteTask(taskId: String) {
        viewModelScope.launch { repository.deleteTask(taskId) }
    }

    fun createTask(title: String) {
        viewModelScope.launch {
            val taskId = repository.createTask(title)
            _latestPlanningResult.value = orchestrator.prepare(taskId, title)
        }
    }

    fun createReminder(
        title: String,
        localDateTime: LocalDateTime,
        reminderZoneId: String,
        notificationsAllowed: Boolean,
        onSaved: () -> Unit = {}
    ) {
        viewModelScope.launch {
            try {
                val reminder = reminderRepository.createReminder(
                    title = title,
                    localDateTime = localDateTime,
                    reminderZoneId = reminderZoneId
                )
                onSaved()
                val schedulingSucceeded = reminderAlarmScheduler.schedule(reminder).isSuccess
                _reminderMessage.value = reminderMessageAfterSave(
                    schedulingSucceeded = schedulingSucceeded,
                    notificationsAllowed = notificationsAllowed
                )
            } catch (_: IllegalArgumentException) {
                _reminderMessage.value = ReminderMessage.INVALID_INPUT
            } catch (_: Exception) {
                _reminderMessage.value = ReminderMessage.SAVE_FAILED
            }
        }
    }

    fun cancelReminder(reminderId: String) {
        viewModelScope.launch {
            if (reminderRepository.cancel(reminderId)) {
                reminderAlarmScheduler.cancel(reminderId)
            }
        }
    }

    fun onAppOpened(nowEpochMillis: Long = System.currentTimeMillis()) {
        _deviceZoneId.value = ZoneId.systemDefault().id
        viewModelScope.launch {
            val cutoff = nowEpochMillis - ReminderFireCoordinator.DEFAULT_GRACE_PERIOD_MILLIS
            val expired = reminderRepository.findExpiredScheduled(cutoff)
            expired.forEach { reminder ->
                val changed = reminderRepository.markOverdueIfScheduled(
                    reminder.id,
                    reminder.triggerInstantEpochMillis,
                    cutoff,
                    nowEpochMillis
                )
                if (changed) reminderAlarmScheduler.cancel(reminder.id)
            }
            val summary = rescheduler.rescheduleFuture(nowEpochMillis)
            if (summary.failedReminderIds.isNotEmpty()) {
                _reminderMessage.value = ReminderMessage.RESCHEDULE_FAILED
            }
        }
    }
}

internal fun reminderMessageAfterSave(
    schedulingSucceeded: Boolean,
    notificationsAllowed: Boolean
): ReminderMessage = when {
    !schedulingSucceeded -> ReminderMessage.SCHEDULE_FAILED
    !notificationsAllowed -> ReminderMessage.NOTIFICATIONS_DISABLED
    else -> ReminderMessage.SAVED
}
