package com.example.studybuddy.compose.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Snooze
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.studybuddy.R
import com.example.studybuddy.compose.theme.AppTheme
import com.example.studybuddy.model.CategoryEntity
import com.example.studybuddy.model.Priority
import com.example.studybuddy.model.Task
import com.example.studybuddy.model.displayName
import com.example.studybuddy.util.DateUtils

@Composable
fun priorityColor(priority: Int): Color = when (priority) {
    Priority.HIGH -> AppTheme.colors.priorityHigh
    Priority.LOW -> AppTheme.colors.priorityLow
    else -> AppTheme.colors.priorityMedium
}

/** Tarjeta de tarea: barra de color de la categoría, casilla redonda, título y metadatos. */
@Composable
fun TaskCard(
    task: Task,
    category: CategoryEntity?,
    onClick: () -> Unit,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val catColor = Color(category?.color ?: CategoryEntity.DEFAULT_COLOR)
    val overdue = !task.isCompleted && DateUtils.isOverdue(task.dueDate)
    val haptics = rememberHaptics()
    Card(
        modifier = modifier.fillMaxWidth(),
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Row(Modifier.height(IntrinsicSize.Min).heightIn(min = 72.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.width(6.dp).fillMaxHeight().background(catColor))
            IconButton(onClick = {
                haptics.confirm()
                onToggle()
            }) {
                Icon(
                    if (task.isCompleted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                    contentDescription = stringResource(R.string.agenda_complete),
                    tint = if (task.isCompleted) AppTheme.colors.success else MaterialTheme.colorScheme.outline,
                    modifier = Modifier.size(28.dp)
                )
            }
            Column(Modifier.weight(1f).padding(vertical = 12.dp).alpha(if (task.isCompleted) 0.55f else 1f)) {
                Text(
                    task.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textDecoration = if (task.isCompleted) TextDecoration.LineThrough else null
                )
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        category?.displayName(context) ?: stringResource(R.string.category_general),
                        style = MaterialTheme.typography.labelMedium,
                        color = catColor,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(catColor.copy(alpha = 0.14f))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                    if (task.dueDate > 0) {
                        Icon(Icons.Rounded.Schedule, null, Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            DateUtils.formatDate(task.dueDate).substringAfter(", ") + " · " + DateUtils.formatTime(task.dueDate),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (overdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
            }
            ColorDot(priorityColor(task.priority), Modifier.padding(end = 16.dp), size = 12)
        }
    }
}

/**
 * Envuelve una tarjeta con gestos: deslizar → (inicio a fin) para [onStartToEnd]
 * y ← (fin a inicio) para [onEndToStart]. Tras el gesto la fila vuelve a su sitio;
 * la lista se actualiza sola cuando cambian los datos.
 */
@Composable
fun SwipeableRow(
    onStartToEnd: (() -> Unit)?,
    onEndToStart: (() -> Unit)?,
    startIconIsSnooze: Boolean = false,
    endIsComplete: Boolean = false,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val haptics = rememberHaptics()
    val state = rememberSwipeToDismissBoxState()
    val scope = rememberCoroutineScope()
    SwipeToDismissBox(
        state = state,
        modifier = modifier,
        enableDismissFromStartToEnd = onStartToEnd != null,
        enableDismissFromEndToStart = onEndToStart != null,
        onDismiss = { value ->
            when (value) {
                SwipeToDismissBoxValue.StartToEnd -> { haptics.confirm(); onStartToEnd?.invoke() }
                SwipeToDismissBoxValue.EndToStart -> {
                    if (endIsComplete) haptics.confirm() else haptics.reject()
                    onEndToStart?.invoke()
                }
                else -> Unit
            }
            scope.launch { state.reset() }
        },
        backgroundContent = {
            val dir = state.dismissDirection
            val color by animateColorAsState(
                when (dir) {
                    SwipeToDismissBoxValue.StartToEnd ->
                        if (startIconIsSnooze) MaterialTheme.colorScheme.tertiaryContainer else AppTheme.colors.successContainer
                    SwipeToDismissBoxValue.EndToStart ->
                        if (endIsComplete) AppTheme.colors.successContainer else MaterialTheme.colorScheme.errorContainer
                    else -> Color.Transparent
                },
                label = "swipeBg"
            )
            Box(
                Modifier.fillMaxSize().clip(MaterialTheme.shapes.large).background(color).padding(horizontal = 24.dp),
                contentAlignment = if (dir == SwipeToDismissBoxValue.EndToStart) Alignment.CenterEnd else Alignment.CenterStart
            ) {
                when (dir) {
                    SwipeToDismissBoxValue.StartToEnd -> Icon(
                        if (startIconIsSnooze) Icons.Rounded.Snooze else Icons.Rounded.Check, null,
                        tint = if (startIconIsSnooze) MaterialTheme.colorScheme.onTertiaryContainer else AppTheme.colors.success
                    )
                    SwipeToDismissBoxValue.EndToStart ->
                        if (endIsComplete) Icon(Icons.Rounded.Check, null, tint = AppTheme.colors.success)
                        else Icon(Icons.Rounded.Delete, null, tint = MaterialTheme.colorScheme.onErrorContainer)
                    else -> Unit
                }
            }
        }
    ) { content() }
}
