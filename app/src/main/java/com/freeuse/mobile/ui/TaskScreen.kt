package com.freeuse.mobile.ui

import android.Manifest
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.pm.PackageManager
import android.os.Build
import android.text.format.DateFormat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.freeuse.mobile.R
import com.freeuse.mobile.agent.PlanningResult
import com.freeuse.mobile.data.ReminderEntity
import com.freeuse.mobile.data.TaskEntity
import com.freeuse.mobile.domain.ReminderStatus
import com.freeuse.mobile.notifications.ReminderNotifications
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun TaskScreen(viewModel: TaskViewModel) {
    val context = LocalContext.current
    val tasks by viewModel.tasks.collectAsState()
    val reminders by viewModel.reminders.collectAsState()
    val latestPlanningResult by viewModel.latestPlanningResult.collectAsState()
    val reminderMessage by viewModel.reminderMessage.collectAsState()
    val deviceZoneId by viewModel.deviceZoneId.collectAsState()

    var taskTitle by remember { mutableStateOf("") }
    var reminderTitle by remember { mutableStateOf("") }
    val initialDateTime = remember {
        LocalDateTime.now().plusMinutes(5).withSecond(0).withNano(0)
    }
    var selectedDate by remember { mutableStateOf(initialDateTime.toLocalDate()) }
    var selectedTime by remember { mutableStateOf(initialDateTime.toLocalTime()) }
    var hasRequestedNotificationPermission by remember { mutableStateOf(false) }

    var pendingReminderTitle by remember { mutableStateOf<String?>(null) }
    var pendingReminderDateTime by remember { mutableStateOf<LocalDateTime?>(null) }
    var pendingReminderZoneId by remember { mutableStateOf<String?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val title = pendingReminderTitle
        val dateTime = pendingReminderDateTime
        val zoneId = pendingReminderZoneId
        if (title != null && dateTime != null && zoneId != null) {
            viewModel.createReminder(
                title = title,
                localDateTime = dateTime,
                reminderZoneId = zoneId,
                notificationsAllowed = granted && ReminderNotifications.canPost(context)
            )
            pendingReminderTitle = null
            pendingReminderDateTime = null
            pendingReminderZoneId = null
        }
    }

    val zoneLabel = remember(deviceZoneId) {
        runCatching {
            ZoneId.of(deviceZoneId).getDisplayName(TextStyle.FULL, Locale.getDefault())
        }.getOrDefault(deviceZoneId)
    }

    MaterialTheme {
        Surface(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineLarge)
                Text(stringResource(R.string.task_inbox), style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(
                    value = taskTitle,
                    onValueChange = { taskTitle = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.task_input_label)) },
                    singleLine = true
                )
                Button(
                    onClick = { viewModel.createTask(taskTitle); taskTitle = "" },
                    enabled = taskTitle.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                ) { Text(stringResource(R.string.add_task)) }

                when (val result = latestPlanningResult) {
                    is PlanningResult.Ready -> {
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(stringResource(R.string.agent_plan_prepared), style = MaterialTheme.typography.titleMedium)
                                Text(result.plan.summary, style = MaterialTheme.typography.bodyMedium)
                                result.plan.steps.forEach { step ->
                                    Text("Agent: " + step.agentId + " · Capability: " + step.capabilityId)
                                    Text("Risk: " + step.riskTier.name + " · Approval: " +
                                        if (step.approvalRequired) "Required" else "Not required")
                                }
                                Text(
                                    stringResource(R.string.execution_disabled),
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                    is PlanningResult.NeedsClarification -> {
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(stringResource(R.string.clarification_needed), style = MaterialTheme.typography.titleMedium)
                                Text(result.question, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                    null -> Unit
                }

                Text(stringResource(R.string.reminder_section), style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(
                    value = reminderTitle,
                    onValueChange = { reminderTitle = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.reminder_title)) },
                    singleLine = true
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            DatePickerDialog(
                                context,
                                { _, year, month, day ->
                                    selectedDate = LocalDate.of(year, month + 1, day)
                                },
                                selectedDate.year,
                                selectedDate.monthValue - 1,
                                selectedDate.dayOfMonth
                            ).apply {
                                datePicker.minDate = System.currentTimeMillis()
                            }.show()
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text(stringResource(R.string.reminder_date)) }

                    Button(
                        onClick = {
                            TimePickerDialog(
                                context,
                                { _, hour, minute -> selectedTime = LocalTime.of(hour, minute) },
                                selectedTime.hour,
                                selectedTime.minute,
                                DateFormat.is24HourFormat(context)
                            ).show()
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text(stringResource(R.string.reminder_time)) }
                }
                Text(
                    selectedDate.toString() + " · " + selectedTime.toString(),
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    stringResource(R.string.reminder_zone, zoneLabel),
                    style = MaterialTheme.typography.bodySmall
                )
                Button(
                    onClick = {
                        val requestedDateTime = LocalDateTime.of(selectedDate, selectedTime)
                        val permissionMissing =
                            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.POST_NOTIFICATIONS
                            ) != PackageManager.PERMISSION_GRANTED

                        if (permissionMissing && !hasRequestedNotificationPermission) {
                            pendingReminderTitle = reminderTitle
                            pendingReminderDateTime = requestedDateTime
                            pendingReminderZoneId = deviceZoneId
                            hasRequestedNotificationPermission = true
                            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            viewModel.createReminder(
                                title = reminderTitle,
                                localDateTime = requestedDateTime,
                                reminderZoneId = deviceZoneId,
                                notificationsAllowed = ReminderNotifications.canPost(context)
                            )
                        }
                        reminderTitle = ""
                    },
                    enabled = reminderTitle.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                ) { Text(stringResource(R.string.create_reminder)) }

                reminderMessage?.let { message ->
                    val messageText = when (message) {
                        ReminderMessage.SAVED -> stringResource(R.string.reminder_message_saved)
                        ReminderMessage.SCHEDULE_FAILED -> stringResource(R.string.reminder_message_schedule_failed)
                        ReminderMessage.INVALID_INPUT -> stringResource(R.string.reminder_message_invalid)
                        ReminderMessage.SAVE_FAILED -> stringResource(R.string.reminder_message_save_failed)
                        ReminderMessage.RESCHEDULE_FAILED -> stringResource(R.string.reminder_message_reschedule_failed)
                        ReminderMessage.NOTIFICATIONS_DISABLED -> stringResource(R.string.reminder_message_notifications_disabled)
                    }
                    Text(messageText, color = MaterialTheme.colorScheme.error)
                }

                Text(
                    stringResource(R.string.reminders_count, reminders.size),
                    style = MaterialTheme.typography.titleMedium
                )
                reminders.forEach { reminder ->
                    ReminderRow(reminder) { viewModel.cancelReminder(reminder.id) }
                }

                Text(
                    stringResource(R.string.tasks_count, tasks.size),
                    style = MaterialTheme.typography.titleMedium
                )
                tasks.forEach { task ->
                    TaskRow(
                        task,
                        onComplete = { viewModel.markCompleted(task.id) },
                        onDelete = { viewModel.deleteTask(task.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ReminderRow(reminder: ReminderEntity, onCancel: () -> Unit) {
    val statusText = when (reminder.status) {
        ReminderStatus.SCHEDULED -> stringResource(R.string.reminder_status_scheduled)
        ReminderStatus.FIRED -> stringResource(R.string.reminder_status_fired)
        ReminderStatus.OVERDUE -> stringResource(R.string.reminder_status_overdue)
        ReminderStatus.COMPLETED -> stringResource(R.string.reminder_status_completed)
        ReminderStatus.CANCELLED -> stringResource(R.string.reminder_status_cancelled)
    }
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(reminder.title, style = MaterialTheme.typography.titleMedium)
            Text(reminder.localDateTime + " · " + reminder.reminderZoneId)
            Text(statusText, style = MaterialTheme.typography.labelMedium)
            if (reminder.status == ReminderStatus.SCHEDULED) {
                Button(onClick = onCancel) { Text(stringResource(R.string.cancel_reminder)) }
            }
        }
    }
}

@Composable
private fun TaskRow(task: TaskEntity, onComplete: () -> Unit, onDelete: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(task.title, style = MaterialTheme.typography.titleMedium)
            Text(task.status.name, style = MaterialTheme.typography.labelMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onComplete, enabled = task.status.name != "COMPLETED") {
                    Text(stringResource(R.string.complete))
                }
                Button(onClick = onDelete) { Text(stringResource(R.string.delete)) }
            }
        }
    }
}
