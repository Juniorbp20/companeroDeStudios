package com.example.studybuddy.compose.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.studybuddy.R
import com.example.studybuddy.compose.components.EmptyState
import com.example.studybuddy.compose.components.TaskCard
import com.example.studybuddy.model.CategoryEntity
import com.example.studybuddy.model.Task
import com.example.studybuddy.ui.TaskViewModel
import com.example.studybuddy.util.DateUtils
import java.text.DateFormatSymbols
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun CalendarRoute(vm: TaskViewModel, onBack: () -> Unit, onOpenTask: (Int) -> Unit, onToggle: (Task) -> Unit) {
    val tasks by vm.allTasks.observeAsState(emptyList())
    val categories by vm.categories.observeAsState(emptyList())
    var month by rememberSaveable { mutableLongStateOf(monthStart(System.currentTimeMillis())) }
    var selected by rememberSaveable { mutableLongStateOf(DateUtils.startOfToday()) }
    CalendarScreen(tasks, categories, month, selected, { month = it }, { selected = it }, onBack, onOpenTask, onToggle)
}

fun monthStart(epoch: Long): Long = Calendar.getInstance().apply {
    timeInMillis = epoch
    set(Calendar.DAY_OF_MONTH, 1)
}.let { DateUtils.startOfDay(it.timeInMillis) }

private fun addMonths(epoch: Long, n: Int): Long = Calendar.getInstance().apply {
    timeInMillis = epoch; add(Calendar.MONTH, n)
}.timeInMillis

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarScreen(
    tasks: List<Task>,
    categories: List<CategoryEntity>,
    month: Long,
    selectedDay: Long,
    onMonth: (Long) -> Unit,
    onSelect: (Long) -> Unit,
    onBack: () -> Unit,
    onOpenTask: (Int) -> Unit,
    onToggle: (Task) -> Unit,
    today: Long = DateUtils.startOfToday()
) {
    val byId = categories.associateBy { it.id }
    val pendingDays = tasks.filter { !it.isCompleted && it.dueDate > 0 }.map { DateUtils.startOfDay(it.dueDate) }.toSet()
    val dayTasks = tasks.filter { it.dueDate > 0 && DateUtils.startOfDay(it.dueDate) == selectedDay }.sortedBy { it.dueDate }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.calendar_title)) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.back)) } }
            )
        }
    ) { padding ->
        LazyColumn(
            Modifier.padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Card(shape = MaterialTheme.shapes.extraLarge, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                    Column(Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            FilledTonalIconButton(onClick = { onMonth(addMonths(month, -1)) }) { Icon(Icons.Rounded.ChevronLeft, stringResource(R.string.prev_month)) }
                            Text(
                                SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(Date(month)).replaceFirstChar { it.titlecase(Locale.getDefault()) },
                                style = MaterialTheme.typography.titleLarge,
                                modifier = Modifier.weight(1f),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                            FilledTonalIconButton(onClick = { onMonth(addMonths(month, 1)) }) { Icon(Icons.Rounded.ChevronRight, stringResource(R.string.next_month)) }
                        }
                        Spacer(Modifier.height(8.dp))
                        AnimatedContent(
                            targetState = month,
                            transitionSpec = {
                                val dir = if (targetState > initialState) 1 else -1
                                slideInHorizontally { it * dir } togetherWith slideOutHorizontally { -it * dir }
                            },
                            label = "month"
                        ) { m -> MonthGrid(m, selectedDay, today, pendingDays, onSelect) }
                    }
                }
            }
            item {
                Text(
                    SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(Date(selectedDay)).replaceFirstChar { it.titlecase(Locale.getDefault()) },
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
            if (dayTasks.isEmpty()) {
                item { EmptyState("🌤️", stringResource(R.string.calendar_empty_friendly)) }
            } else {
                items(dayTasks, key = { it.id }) { t ->
                    TaskCard(t, byId[t.categoryId], { onOpenTask(t.id) }, { onToggle(t) }, Modifier.animateItem())
                }
            }
        }
    }
}

@Composable
private fun MonthGrid(month: Long, selected: Long, today: Long, marked: Set<Long>, onSelect: (Long) -> Unit) {
    val cal = Calendar.getInstance().apply { timeInMillis = month }
    val firstDow = cal.firstDayOfWeek
    val offset = (cal.get(Calendar.DAY_OF_WEEK) - firstDow + 7) % 7
    val days = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    val names = DateFormatSymbols.getInstance(Locale.getDefault()).shortWeekdays
    Column {
        Row {
            repeat(7) { i ->
                val dow = (firstDow - 1 + i) % 7 + 1
                Text(
                    names[dow].take(2).replaceFirstChar { it.titlecase(Locale.getDefault()) },
                    modifier = Modifier.weight(1f),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
        val cells = offset + days
        val rows = (cells + 6) / 7
        repeat(rows) { r ->
            Row {
                repeat(7) { c ->
                    val day = r * 7 + c - offset + 1
                    Box(Modifier.weight(1f).aspectRatio(1f).padding(3.dp), contentAlignment = Alignment.Center) {
                        if (day in 1..days) {
                            val start = Calendar.getInstance().apply { timeInMillis = month; set(Calendar.DAY_OF_MONTH, day) }
                                .let { DateUtils.startOfDay(it.timeInMillis) }
                            val isToday = start == today
                            val isSel = start == selected
                            val bg = when {
                                isToday -> MaterialTheme.colorScheme.primary
                                isSel -> MaterialTheme.colorScheme.primaryContainer
                                else -> androidx.compose.ui.graphics.Color.Transparent
                            }
                            Box(
                                Modifier.size(40.dp).clip(CircleShape).background(bg).clickable { onSelect(start) },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    day.toString(),
                                    fontWeight = if (isToday || isSel || start in marked) FontWeight.Bold else FontWeight.Normal,
                                    color = when {
                                        isToday -> MaterialTheme.colorScheme.onPrimary
                                        isSel -> MaterialTheme.colorScheme.onPrimaryContainer
                                        start in marked -> MaterialTheme.colorScheme.onSurface
                                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                                if (start in marked) {
                                    Box(
                                        Modifier.align(Alignment.BottomCenter).padding(bottom = 4.dp).size(5.dp).clip(CircleShape)
                                            .background(if (isToday) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.secondary)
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
