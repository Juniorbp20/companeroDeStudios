package com.example.studybuddy.compose.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Sell
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.studybuddy.R
import com.example.studybuddy.compose.components.IconBadge
import com.example.studybuddy.compose.components.priorityColor
import com.example.studybuddy.compose.components.rememberHaptics
import com.example.studybuddy.compose.theme.AppTheme
import com.example.studybuddy.model.CategoryEntity
import com.example.studybuddy.model.Priority
import com.example.studybuddy.model.SubTask
import com.example.studybuddy.model.Task
import com.example.studybuddy.model.displayName
import com.example.studybuddy.ui.TaskViewModel
import com.example.studybuddy.util.DateUtils
import com.example.studybuddy.util.FocusSessionStore

@Composable
fun TaskDetailRoute(vm: TaskViewModel, taskId: Int, onBack: () -> Unit, onEdit: () -> Unit, onDelete: (Task) -> Unit) {
    val context = LocalContext.current
    val tasks by vm.allTasks.observeAsState(null)
    val categories by vm.categories.observeAsState(emptyList())
    val subtasks by remember(taskId) { vm.subtasksForTask(taskId) }.observeAsState(emptyList())
    val task = tasks?.firstOrNull { it.id == taskId }
    if (tasks != null && task == null) {
        // La tarea ya no existe (borrada o reprogramada): volver.
        androidx.compose.runtime.LaunchedEffect(Unit) { onBack() }
        return
    }
    task ?: return
    TaskDetailScreen(
        task = task,
        category = categories.firstOrNull { it.id == task.categoryId },
        subtasks = subtasks,
        focusMinutes = remember(task.id) { FocusSessionStore.taskMinutes(context, task.id) },
        onBack = onBack,
        onEdit = onEdit,
        onDelete = { onDelete(task) },
        onToggleComplete = { vm.setCompleted(task, it) },
        onAddSubtask = { vm.insertSubTask(SubTask(taskId = task.id, title = it)) },
        onToggleSubtask = { s, done -> vm.updateSubTask(s.copy(isCompleted = done)) },
        onDeleteSubtask = { vm.deleteSubTask(it) }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskDetailScreen(
    task: Task,
    category: CategoryEntity?,
    subtasks: List<SubTask>,
    focusMinutes: Int,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onToggleComplete: (Boolean) -> Unit,
    onAddSubtask: (String) -> Unit,
    onToggleSubtask: (SubTask, Boolean) -> Unit,
    onDeleteSubtask: (SubTask) -> Unit
) {
    val context = LocalContext.current
    val haptics = rememberHaptics()
    val catColor = Color(category?.color ?: CategoryEntity.DEFAULT_COLOR)
    var newSubtask by remember { mutableStateOf("") }
    var confirmDelete by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.detail_title)) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.back)) } }
            )
        }
    ) { padding ->
        Column(
            Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Card(shape = MaterialTheme.shapes.extraLarge, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                Row(Modifier.height(IntrinsicSize.Min)) {
                    Box(Modifier.width(10.dp).fillMaxHeight().background(catColor))
                    Column(Modifier.padding(20.dp)) {
                        Text(
                            task.title,
                            style = MaterialTheme.typography.headlineMedium,
                            textDecoration = if (task.isCompleted) TextDecoration.LineThrough else null
                        )
                        if (task.description.isNotBlank()) {
                            Spacer(Modifier.height(6.dp))
                            Text(task.description, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (focusMinutes > 0) {
                            Spacer(Modifier.height(10.dp))
                            Text(
                                stringResource(R.string.focus_task_minutes, focusMinutes),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.clip(RoundedCornerShape(50)).background(MaterialTheme.colorScheme.primaryContainer)
                                    .padding(horizontal = 12.dp, vertical = 4.dp)
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(stringResource(R.string.mark_completed), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                            Switch(checked = task.isCompleted, onCheckedChange = { haptics.confirm(); onToggleComplete(it) })
                        }
                    }
                }
            }

            Card(shape = MaterialTheme.shapes.large, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    InfoRow(Icons.Rounded.CalendarMonth, MaterialTheme.colorScheme.primary, DateUtils.formatFull(task.dueDate))
                    InfoRow(Icons.Rounded.Sell, catColor, category?.displayName(context) ?: stringResource(R.string.category_general))
                    InfoRow(
                        Icons.Rounded.Flag, priorityColor(task.priority),
                        stringResource(
                            when (task.priority) {
                                Priority.HIGH -> R.string.add_priority_high
                                Priority.LOW -> R.string.add_priority_low
                                else -> R.string.add_priority_medium
                            }
                        )
                    )
                    InfoRow(
                        Icons.Rounded.NotificationsActive, MaterialTheme.colorScheme.secondary,
                        stringResource(if (task.reminderEnabled) R.string.detail_reminder_on else R.string.detail_reminder_off)
                    )
                    if (task.tags.isNotBlank()) {
                        InfoRow(Icons.Rounded.Sell, AppTheme.colors.success, task.tags.split(",").joinToString("  ") { "#" + it.trim() })
                    }
                }
            }

            Card(shape = MaterialTheme.shapes.large, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                Column(Modifier.padding(16.dp)) {
                    Text(stringResource(R.string.subtasks_label), style = MaterialTheme.typography.titleMedium)
                    if (subtasks.isEmpty()) {
                        Text(
                            stringResource(R.string.empty_subtasks),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    }
                    subtasks.forEach { s ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = s.isCompleted, onCheckedChange = { haptics.tick(); onToggleSubtask(s, it) })
                            Text(
                                s.title, Modifier.weight(1f),
                                textDecoration = if (s.isCompleted) TextDecoration.LineThrough else null
                            )
                            IconButton(onClick = { onDeleteSubtask(s) }) { Icon(Icons.Rounded.Close, stringResource(R.string.delete)) }
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = newSubtask, onValueChange = { newSubtask = it },
                            placeholder = { Text(stringResource(R.string.subtask_hint)) },
                            singleLine = true, shape = RoundedCornerShape(50), modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        FilledTonalIconButton(onClick = {
                            if (newSubtask.isNotBlank()) {
                                onAddSubtask(newSubtask.trim()); newSubtask = ""; haptics.confirm()
                            }
                        }) { Icon(Icons.Rounded.Add, stringResource(R.string.subtask_add)) }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(bottom = 16.dp)) {
                FilledTonalButton(onClick = onEdit, modifier = Modifier.weight(1f).height(56.dp)) {
                    Icon(Icons.Rounded.Edit, null); Spacer(Modifier.size(6.dp)); Text(stringResource(R.string.action_edit_task))
                }
                OutlinedButton(
                    onClick = { confirmDelete = true },
                    modifier = Modifier.weight(1f).height(56.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Icon(Icons.Rounded.Delete, null); Spacer(Modifier.size(6.dp)); Text(stringResource(R.string.action_delete_task))
                }
            }
        }
    }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.item_delete_confirm)) },
            confirmButton = { TextButton(onClick = { confirmDelete = false; haptics.reject(); onDelete() }) { Text(stringResource(R.string.delete)) } },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.cancel)) } }
        )
    }
}

@Composable
private fun InfoRow(icon: ImageVector, tint: Color, text: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        IconBadge(icon, tint, size = 36)
        Text(text, Modifier.padding(start = 14.dp), style = MaterialTheme.typography.bodyLarge)
    }
}
