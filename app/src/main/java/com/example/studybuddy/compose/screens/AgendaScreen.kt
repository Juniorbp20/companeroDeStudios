package com.example.studybuddy.compose.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.studybuddy.R
import com.example.studybuddy.agenda.AgendaGrouper
import com.example.studybuddy.agenda.AgendaRow
import com.example.studybuddy.compose.components.EmptyState
import com.example.studybuddy.compose.components.SwipeableRow
import com.example.studybuddy.compose.components.TaskCard
import com.example.studybuddy.model.CategoryEntity
import com.example.studybuddy.model.Task
import com.example.studybuddy.ui.TaskViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AgendaRoute(
    vm: TaskViewModel,
    onOpenTask: (Int) -> Unit,
    onOpenCalendar: () -> Unit,
    onPostponed: (Task) -> Unit,
    contentPadding: PaddingValues
) {
    val tasks by vm.allTasks.observeAsState(emptyList())
    val categories by vm.categories.observeAsState(emptyList())
    var range by rememberSaveable { mutableIntStateOf(1) }
    AgendaScreen(
        tasks = tasks,
        categories = categories,
        range = range,
        onRange = { range = it },
        now = System.currentTimeMillis(),
        onOpenTask = onOpenTask,
        onComplete = { vm.setCompleted(it, true) },
        onPostpone = { t -> vm.postpone(t) { onPostponed(it) } },
        onOpenCalendar = onOpenCalendar,
        contentPadding = contentPadding
    )
}

/** [range]: 0 = hoy, 1 = semana, 2 = todo. */
@Composable
fun AgendaScreen(
    tasks: List<Task>,
    categories: List<CategoryEntity>,
    range: Int,
    onRange: (Int) -> Unit,
    now: Long,
    onOpenTask: (Int) -> Unit,
    onComplete: (Task) -> Unit,
    onPostpone: (Task) -> Unit,
    onOpenCalendar: () -> Unit,
    contentPadding: PaddingValues
) {
    val rows = AgendaGrouper.group(
        tasks, now,
        days = when (range) { 0 -> 1; 1 -> 7; else -> 30 },
        includeLater = range == 2
    )
    val byId = categories.associateBy { it.id }
    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars)) {
        Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.agenda_title), style = MaterialTheme.typography.headlineLarge, modifier = Modifier.weight(1f))
            IconButton(
                onClick = onOpenCalendar,
                colors = IconButtonDefaults.iconButtonColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
            ) { Icon(Icons.Rounded.CalendarMonth, stringResource(R.string.agenda_month_view)) }
        }
        val labels = listOf(R.string.agenda_range_today, R.string.agenda_range_week, R.string.agenda_range_all)
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
            labels.forEachIndexed { i, label ->
                SegmentedButton(
                    selected = range == i,
                    onClick = { onRange(i) },
                    shape = SegmentedButtonDefaults.itemShape(i, labels.size)
                ) { Text(stringResource(label)) }
            }
        }
        Text(
            stringResource(R.string.agenda_swipe_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 20.dp)
        )
        if (rows.isEmpty()) {
            EmptyState(stringResource(R.string.agenda_empty_emoji), stringResource(R.string.agenda_empty), Modifier.padding(top = 48.dp))
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = contentPadding.calculateBottomPadding() + 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(rows, key = { r ->
                    when (r) {
                        is AgendaRow.Header -> "h-${r.kind}-${r.dayStart}"
                        is AgendaRow.Item -> "t-${r.task.id}"
                    }
                }) { row ->
                    when (row) {
                        is AgendaRow.Header -> AgendaHeader(row, Modifier.animateItem())
                        is AgendaRow.Item -> SwipeableRow(
                            onStartToEnd = { onPostpone(row.task) },
                            onEndToStart = { onComplete(row.task) },
                            startIconIsSnooze = true,
                            endIsComplete = true,
                            modifier = Modifier.animateItem()
                        ) {
                            TaskCard(row.task, byId[row.task.categoryId], { onOpenTask(row.task.id) }, { onComplete(row.task) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AgendaHeader(h: AgendaRow.Header, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().padding(top = 14.dp, bottom = 2.dp, start = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            when (h.kind) {
                AgendaRow.Kind.OVERDUE -> stringResource(R.string.agenda_overdue)
                AgendaRow.Kind.TODAY -> stringResource(R.string.agenda_today)
                AgendaRow.Kind.TOMORROW -> stringResource(R.string.agenda_tomorrow)
                AgendaRow.Kind.LATER -> stringResource(R.string.agenda_later)
                AgendaRow.Kind.NO_DATE -> stringResource(R.string.agenda_no_date)
                AgendaRow.Kind.DAY -> "📅 " + SimpleDateFormat("EEEE d", Locale.getDefault())
                    .format(Date(h.dayStart ?: 0L)).replaceFirstChar { it.titlecase(Locale.getDefault()) }
            },
            style = MaterialTheme.typography.titleMedium,
            color = if (h.kind == AgendaRow.Kind.OVERDUE) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        Text(
            h.count.toString(),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.clip(RoundedCornerShape(50)).background(MaterialTheme.colorScheme.primaryContainer)
                .padding(horizontal = 10.dp, vertical = 2.dp)
        )
    }
}
