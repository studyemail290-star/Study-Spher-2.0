package com.example.features.tasks

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.theme.CosmicBackdrop
import com.example.core.theme.EmptyStateCard
import com.example.core.theme.GlassCard
import com.example.core.theme.StatusBadge
import com.example.core.theme.StudySphereTheme
import com.example.core.theme.StudySphereTopBar
import com.example.core.utils.DateTimeUtils
import com.example.core.utils.LocalAppStrings
import com.example.data.local.entity.TaskEntity
import com.example.data.local.entity.TaskPriority

@Composable
fun TasksScreen(
    viewModel: TasksViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val ext = StudySphereTheme.extended

    var showDialog by remember { mutableStateOf(false) }
    var editingTask by remember { mutableStateOf<TaskEntity?>(null) }

    CosmicBackdrop {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                StudySphereTopBar(
                    title = strings.taskManager,
                    subtitle = "Sort: ${if (state.sort == TaskSort.DUE_DATE) "Due Date" else "Priority"}",
                    onBack = onBack,
                    actions = {
                        IconButton(onClick = viewModel::toggleSort) {
                            Icon(Icons.Filled.SwapVert, contentDescription = "Toggle sort")
                        }
                    }
                )
            },
            floatingActionButton = {
                FloatingActionButton(
                    onClick = {
                        editingTask = null
                        showDialog = true
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = Color.White,
                    modifier = Modifier.testTag("add_task_fab")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = strings.addTask)
                }
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 16.dp)
            ) {
                OutlinedTextField(
                    value = state.searchQuery,
                    onValueChange = viewModel::updateSearch,
                    placeholder = { Text("Search tasks...") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TaskFilter.entries.forEach { f ->
                        FilterChip(
                            selected = state.filter == f,
                            onClick = { viewModel.setFilter(f) },
                            label = { Text(f.name.lowercase().replaceFirstChar { it.uppercase() }) }
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))

                if (state.tasks.isEmpty()) {
                    EmptyStateCard(
                        icon = Icons.Filled.TaskAlt,
                        title = "No tasks here",
                        message = "Add study assignments, problem sets, or revision goals.",
                        actionLabel = strings.addTask,
                        onAction = {
                            editingTask = null
                            showDialog = true
                        }
                    )
                } else {
                    val now = System.currentTimeMillis()
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 90.dp)
                    ) {
                        items(state.tasks, key = { it.id }) { task ->
                            val isOverdue = !task.isCompleted && task.dueAtMillis < now
                            val priorityColor = when (task.priority) {
                                TaskPriority.HIGH.name -> MaterialTheme.colorScheme.error
                                TaskPriority.MEDIUM.name -> ext.warning
                                else -> ext.cyan
                            }
                            GlassCard(
                                modifier = Modifier.fillMaxWidth(),
                                borderColor = if (isOverdue) MaterialTheme.colorScheme.error.copy(alpha = 0.45f) else ext.subtleBorder
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IconButton(
                                        onClick = { viewModel.toggleComplete(task) },
                                        modifier = Modifier.testTag("task_toggle_${task.id}")
                                    ) {
                                        Icon(
                                            imageVector = if (task.isCompleted) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                                            contentDescription = "Toggle task",
                                            tint = if (task.isCompleted) ext.success else ext.mutedText
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = task.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                                        )
                                        if (task.description.isNotBlank()) {
                                            Text(
                                                text = task.description,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = ext.mutedText
                                            )
                                        }
                                        Spacer(Modifier.height(6.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            StatusBadge(text = task.priority, color = priorityColor)
                                            StatusBadge(
                                                text = if (isOverdue) "Overdue" else DateTimeUtils.formatShortDate(task.dueAtMillis),
                                                color = if (isOverdue) MaterialTheme.colorScheme.error else ext.mutedText
                                            )
                                        }
                                    }
                                    IconButton(onClick = {
                                        editingTask = task
                                        showDialog = true
                                    }) {
                                        Icon(Icons.Filled.Edit, contentDescription = "Edit task", modifier = Modifier.size(19.dp))
                                    }
                                    IconButton(onClick = { viewModel.deleteTask(task) }) {
                                        Icon(
                                            Icons.Filled.Delete,
                                            contentDescription = "Delete task",
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDialog) {
        TaskEditorDialog(
            initial = editingTask,
            onDismiss = { showDialog = false },
            onConfirm = { title, desc, prio, dueDays ->
                viewModel.saveTask(editingTask, title, desc, prio, dueDays, null)
                showDialog = false
            }
        )
    }
}

@Composable
private fun TaskEditorDialog(
    initial: TaskEntity?,
    onDismiss: () -> Unit,
    onConfirm: (String, String, TaskPriority, Int) -> Unit
) {
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var description by remember { mutableStateOf(initial?.description ?: "") }
    var priority by remember {
        mutableStateOf(
            runCatching { TaskPriority.valueOf(initial?.priority ?: TaskPriority.MEDIUM.name) }
                .getOrDefault(TaskPriority.MEDIUM)
        )
    }
    var dueInDays by remember { mutableIntStateOf(1) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "New Study Task" else "Edit Task") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Task Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("task_title_input")
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Details") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Priority", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TaskPriority.entries.forEach { p ->
                        FilterChip(
                            selected = priority == p,
                            onClick = { priority = p },
                            label = { Text(p.name) }
                        )
                    }
                }
                Text("Deadline", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(0 to "Today", 1 to "Tomorrow", 3 to "3 Days", 7 to "1 Week").forEach { (days, lbl) ->
                        FilterChip(
                            selected = dueInDays == days,
                            onClick = { dueInDays = days },
                            label = { Text(lbl) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(title, description, priority, dueInDays) },
                enabled = title.isNotBlank(),
                modifier = Modifier.testTag("task_save_button")
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
