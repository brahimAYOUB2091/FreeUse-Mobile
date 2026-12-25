package com.freeuse.mobile.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.unit.dp
import com.freeuse.mobile.agent.PlanningResult
import com.freeuse.mobile.data.TaskEntity

@Composable
fun TaskScreen(viewModel: TaskViewModel) {
    val tasks by viewModel.tasks.collectAsState()
    val latestPlanningResult by viewModel.latestPlanningResult.collectAsState()
    var title by remember { mutableStateOf("") }
    MaterialTheme {
        Surface(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier.fillMaxSize().padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("FreeUse", style = MaterialTheme.typography.headlineLarge)
                Text("Local task inbox", style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(
                    value = title, onValueChange = { title = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("What should FreeUse do?") }, singleLine = true
                )
                Button(
                    onClick = { viewModel.createTask(title); title = "" },
                    enabled = title.isNotBlank(), modifier = Modifier.fillMaxWidth()
                ) { Text("Add task") }

                when (val result = latestPlanningResult) {
                    is PlanningResult.Ready -> {
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text("Agent plan prepared", style = MaterialTheme.typography.titleMedium)
                                Text(result.plan.summary, style = MaterialTheme.typography.bodyMedium)
                                result.plan.steps.forEach { step ->
                                    Text("Agent: " + step.agentId + " · Capability: " + step.capabilityId)
                                    Text("Risk: " + step.riskTier.name + " · Approval: " +
                                        if (step.approvalRequired) "Required" else "Not required")
                                }
                                Text(
                                    "Execution is disabled until a real capability executor is connected.",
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
                                Text("Clarification needed", style = MaterialTheme.typography.titleMedium)
                                Text(result.question, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                    null -> Unit
                }

                Text("Tasks (" + tasks.size + ")", style = MaterialTheme.typography.titleMedium)
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(tasks, key = { it.id }) { task ->
                        TaskRow(task, { viewModel.markCompleted(task.id) }, { viewModel.deleteTask(task.id) })
                    }
                }
            }
        }
    }
}

@Composable
private fun TaskRow(task: TaskEntity, onComplete: () -> Unit, onDelete: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(task.title, style = MaterialTheme.typography.titleMedium)
            Text(task.status.name, style = MaterialTheme.typography.labelMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onComplete, enabled = task.status.name != "COMPLETED") { Text("Complete") }
                Button(onClick = onDelete) { Text("Delete") }
            }
        }
    }
}
