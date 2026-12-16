package com.example.studybuddy.compose.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.studybuddy.R
import com.example.studybuddy.compose.components.appChipColors
import com.example.studybuddy.compose.components.rememberHaptics
import com.example.studybuddy.model.CategoryEntity
import com.example.studybuddy.model.Priority
import com.example.studybuddy.model.RepeatInterval
import com.example.studybuddy.model.Task
import com.example.studybuddy.model.categoryIconRes
import com.example.studybuddy.model.displayName
import com.example.studybuddy.notification.AlarmManagerHelper
import com.example.studybuddy.ui.TaskViewModel
import com.example.studybuddy.util.DateUtils
import java.util.Calendar
import java.util.TimeZone

/** Fecha por defecto de una tarea nueva: dentro de una hora, en punto. */
fun defaultDueDate(now: Long = System.currentTimeMillis()): Long = Calendar.getInstance().apply {
    timeInMillis = now
    add(Calendar.HOUR_OF_DAY, 1)
    set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
}.timeInMillis

/** Crea o edita una tarea ([taskId] null = nueva). Programa o cancela su recordatorio al guardar. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TaskEditorScreen(vm: TaskViewModel, taskId: Int?, onDone: () -> Unit) {
    val context = LocalContext.current
    val haptics = rememberHaptics()
    val tasks by vm.allTasks.observeAsState(emptyList())
    val categories by vm.categories.observeAsState(CategoryEntity.defaultCategories())
    val existing = taskId?.let { id -> tasks.firstOrNull { it.id == id } }

    var loaded by rememberSaveable { mutableStateOf(taskId == null) }
    var title by rememberSaveable { mutableStateOf("") }
    var description by rememberSaveable { mutableStateOf("") }
    var tags by rememberSaveable { mutableStateOf("") }
    var dueDate by rememberSaveable { mutableLongStateOf(defaultDueDate()) }
    var category by rememberSaveable { mutableIntStateOf(CategoryEntity.ID_GENERAL) }
    var priority by rememberSaveable { mutableIntStateOf(Priority.MEDIUM) }
    var repeat by rememberSaveable { mutableIntStateOf(RepeatInterval.NONE) }
    var reminder by rememberSaveable { mutableStateOf(false) }
    var titleError by remember { mutableStateOf(false) }
    var showDate by remember { mutableStateOf(false) }
    var showTime by remember { mutableStateOf(false) }
    var showNewCategory by remember { mutableStateOf(false) }
    var confirmPast by remember { mutableStateOf(false) }

    LaunchedEffect(existing) {
        if (!loaded && existing != null) {
            title = existing.title; description = existing.description; tags = existing.tags
            dueDate = existing.dueDate; category = existing.categoryId; priority = existing.priority
            repeat = existing.repeatInterval; reminder = existing.reminderEnabled
            loaded = true
        }
    }

    fun persist() {
        val alarms = AlarmManagerHelper(context)
        if (existing != null) {
            val updated = existing.copy(
                title = title.trim(), description = description.trim(), dueDate = dueDate,
                categoryId = category, priority = priority, reminderEnabled = reminder,
                repeatInterval = repeat, tags = tags.trim()
            )
            vm.update(updated)
            if (reminder) alarms.setAlarm(updated.id, updated.title, updated.description, dueDate, repeat)
            else alarms.cancelAlarm(updated.id)
            Toast.makeText(context, R.string.task_updated, Toast.LENGTH_SHORT).show()
        } else {
            val task = Task(
                title = title.trim(), description = description.trim(), dueDate = dueDate,
                categoryId = category, priority = priority, reminderEnabled = reminder,
                repeatInterval = repeat, tags = tags.trim()
            )
            vm.insert(task) { id ->
                if (reminder) alarms.setAlarm(id.toInt(), task.title, task.description, dueDate, repeat)
            }
            Toast.makeText(context, R.string.task_saved, Toast.LENGTH_SHORT).show()
        }
        haptics.confirm()
        onDone()
    }

    fun save() {
        if (title.isBlank()) {
            titleError = true
            haptics.reject()
            return
        }
        if (reminder && dueDate < System.currentTimeMillis()) confirmPast = true else persist()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(if (taskId == null) R.string.add_task_title else R.string.edit_task_title)) },
                navigationIcon = {
                    IconButton(onClick = onDone) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.back)) }
                }
            )
        },
        bottomBar = {
            Button(
                onClick = ::save,
                modifier = Modifier.fillMaxWidth().navigationBarsPadding().imePadding().padding(16.dp).height(60.dp),
                shape = RoundedCornerShape(50)
            ) {
                Icon(Icons.Rounded.Check, null)
                Spacer(Modifier.size(8.dp))
                Text(
                    stringResource(if (taskId == null) R.string.save_task else R.string.update_task),
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }
    ) { padding ->
        Column(
            Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            FormSection(stringResource(R.string.add_section_what)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; titleError = false },
                    label = { Text(stringResource(R.string.task_title_hint)) },
                    isError = titleError,
                    supportingText = if (titleError) {{ Text(stringResource(R.string.task_title_required)) }} else null,
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text(stringResource(R.string.task_description_hint)) },
                    minLines = 3,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            FormSection(stringResource(R.string.add_section_when)) {
                Text(DateUtils.formatFull(dueDate), style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(onClick = { showDate = true }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.CalendarMonth, null); Spacer(Modifier.size(6.dp)); Text(stringResource(R.string.change_date))
                    }
                    FilledTonalButton(onClick = { showTime = true }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.Schedule, null); Spacer(Modifier.size(6.dp)); Text(stringResource(R.string.change_time))
                    }
                }
                Text(stringResource(R.string.repeat_label), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        RepeatInterval.NONE to R.string.repeat_none,
                        RepeatInterval.DAILY to R.string.repeat_daily,
                        RepeatInterval.WEEKLY to R.string.repeat_weekly
                    ).forEach { (value, label) ->
                        FilterChip(
                            selected = repeat == value,
                            onClick = { haptics.tick(); repeat = value },
                            label = { Text(stringResource(label)) },
                            shape = RoundedCornerShape(50),
                            colors = appChipColors()
                        )
                    }
                }
            }

            FormSection(stringResource(R.string.add_section_organize)) {
                Text(stringResource(R.string.category_label), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    categories.forEach { cat ->
                        val color = Color(cat.color)
                        FilterChip(
                            selected = category == cat.id,
                            onClick = { haptics.tick(); category = cat.id },
                            label = { Text(cat.displayName(context)) },
                            leadingIcon = {
                                Icon(
                                    painterResource(cat.icon.categoryIconRes() ?: R.drawable.ic_cat_star), null,
                                    tint = color, modifier = Modifier.size(18.dp)
                                )
                            },
                            shape = RoundedCornerShape(50),
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = color.copy(alpha = 0.2f))
                        )
                    }
                    AssistChip(
                        onClick = { showNewCategory = true },
                        label = { Text(stringResource(R.string.new_category)) },
                        leadingIcon = { Icon(Icons.Rounded.Add, null) },
                        shape = RoundedCornerShape(50)
                    )
                }
                Text(stringResource(R.string.priority_label), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        Priority.LOW to R.string.add_priority_low,
                        Priority.MEDIUM to R.string.add_priority_medium,
                        Priority.HIGH to R.string.add_priority_high
                    ).forEach { (value, label) ->
                        FilterChip(
                            selected = priority == value,
                            onClick = { haptics.tick(); priority = value },
                            label = { Text(stringResource(label)) },
                            shape = RoundedCornerShape(50),
                            colors = appChipColors()
                        )
                    }
                }
                OutlinedTextField(
                    value = tags,
                    onValueChange = { tags = it },
                    label = { Text(stringResource(R.string.tags_label)) },
                    placeholder = { Text(stringResource(R.string.tags_hint)) },
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
            ) {
                Row(
                    Modifier.fillMaxWidth().clickable { reminder = !reminder }.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.NotificationsActive, null, tint = MaterialTheme.colorScheme.secondary)
                    Text(stringResource(R.string.reminder_switch), Modifier.weight(1f).padding(horizontal = 12.dp), style = MaterialTheme.typography.titleMedium)
                    Switch(checked = reminder, onCheckedChange = { reminder = it })
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }

    if (showDate) {
        val state = rememberDatePickerState(initialSelectedDateMillis = localDateAsUtc(dueDate))
        DatePickerDialog(
            onDismissRequest = { showDate = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { dueDate = withUtcDate(dueDate, it) }
                    showDate = false
                }) { Text(stringResource(R.string.ok)) }
            },
            dismissButton = { TextButton(onClick = { showDate = false }) { Text(stringResource(R.string.cancel)) } }
        ) { DatePicker(state) }
    }
    if (showTime) {
        val cal = Calendar.getInstance().apply { timeInMillis = dueDate }
        val state = rememberTimePickerState(cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE), is24Hour = true)
        AlertDialog(
            onDismissRequest = { showTime = false },
            text = { TimePicker(state) },
            confirmButton = {
                TextButton(onClick = {
                    dueDate = Calendar.getInstance().apply {
                        timeInMillis = dueDate
                        set(Calendar.HOUR_OF_DAY, state.hour); set(Calendar.MINUTE, state.minute)
                        set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
                    }.timeInMillis
                    showTime = false
                }) { Text(stringResource(R.string.ok)) }
            },
            dismissButton = { TextButton(onClick = { showTime = false }) { Text(stringResource(R.string.cancel)) } }
        )
    }
    if (showNewCategory) {
        NewCategoryDialog(
            onDismiss = { showNewCategory = false },
            onCreate = { name, icon, color ->
                vm.upsertCategory(CategoryEntity(name = name, icon = icon, color = color)) { id -> category = id }
                showNewCategory = false
            }
        )
    }
    if (confirmPast) {
        AlertDialog(
            onDismissRequest = { confirmPast = false },
            title = { Text(stringResource(R.string.past_date_warning)) },
            confirmButton = { TextButton(onClick = { confirmPast = false; persist() }) { Text(stringResource(R.string.yes)) } },
            dismissButton = { TextButton(onClick = { confirmPast = false }) { Text(stringResource(R.string.cancel)) } }
        )
    }
}

@Composable
private fun FormSection(title: String, content: @Composable () -> Unit) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            content()
        }
    }
}

/** Diálogo de nueva categoría: nombre, icono y color. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NewCategoryDialog(onDismiss: () -> Unit, onCreate: (String, String, Int) -> Unit) {
    var name by remember { mutableStateOf("") }
    var icon by remember { mutableStateOf(CategoryEntity.ICON_KEYS.first()) }
    var color by remember { mutableIntStateOf(CategoryEntity.CUSTOM_COLORS.first()) }
    var error by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.new_category)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name, onValueChange = { name = it; error = false },
                    label = { Text(stringResource(R.string.category_name_hint)) },
                    isError = error, singleLine = true, modifier = Modifier.fillMaxWidth()
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CategoryEntity.ICON_KEYS.forEach { key ->
                        val res = key.categoryIconRes() ?: return@forEach
                        Box(
                            Modifier.size(42.dp).clip(CircleShape)
                                .background(if (icon == key) Color(color).copy(alpha = 0.25f) else MaterialTheme.colorScheme.surfaceContainerHigh)
                                .clickable { icon = key },
                            contentAlignment = Alignment.Center
                        ) { Icon(painterResource(res), null, tint = Color(color), modifier = Modifier.size(22.dp)) }
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CategoryEntity.CUSTOM_COLORS.forEach { c ->
                        Box(
                            Modifier.size(34.dp).clip(CircleShape).background(Color(c))
                                .border(if (color == c) 3.dp else 0.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                .clickable { color = c }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { if (name.isBlank()) error = true else onCreate(name.trim(), icon, color) }) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } }
    )
}

/** El selector de fecha trabaja en medianoche UTC: convierte desde/hacia la fecha local. */
internal fun localDateAsUtc(local: Long): Long {
    val l = Calendar.getInstance().apply { timeInMillis = local }
    return Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        clear(); set(l.get(Calendar.YEAR), l.get(Calendar.MONTH), l.get(Calendar.DAY_OF_MONTH))
    }.timeInMillis
}

internal fun withUtcDate(local: Long, utcMidnight: Long): Long {
    val u = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = utcMidnight }
    return Calendar.getInstance().apply {
        timeInMillis = local
        set(u.get(Calendar.YEAR), u.get(Calendar.MONTH), u.get(Calendar.DAY_OF_MONTH))
    }.timeInMillis
}

