package com.example.studybuddy.compose.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.studybuddy.R
import com.example.studybuddy.compose.components.appChipColors
import com.example.studybuddy.compose.components.ColorDot
import com.example.studybuddy.compose.components.EmptyState
import com.example.studybuddy.compose.components.SwipeableRow
import com.example.studybuddy.compose.components.TaskCard
import com.example.studybuddy.compose.components.priorityColor
import com.example.studybuddy.compose.components.rememberHaptics
import com.example.studybuddy.model.CategoryEntity
import com.example.studybuddy.model.Priority
import com.example.studybuddy.model.Task
import com.example.studybuddy.model.displayName
import com.example.studybuddy.ui.TaskViewModel

data class TaskFilterUi(
    val query: String = "",
    val category: Int? = null,
    val priority: Int? = null,
    val tag: String? = null
)

@Composable
fun TasksRoute(
    vm: TaskViewModel,
    onOpenTask: (Int) -> Unit,
    onToggleTask: (Task) -> Unit,
    onDeleteTask: (Task) -> Unit,
    contentPadding: PaddingValues
) {
    val tasks by vm.filteredTasks.observeAsState(emptyList())
    val categories by vm.categories.observeAsState(emptyList())
    val tags by vm.availableTags.observeAsState(emptyList())
    var filter by rememberSaveable(stateSaver = TaskFilterSaver) { mutableStateOf(TaskFilterUi()) }
    fun update(f: TaskFilterUi) {
        filter = f
        vm.setSearchQuery(f.query.ifBlank { null })
        vm.setCategoryFilter(f.category)
        vm.setPriorityFilter(f.priority)
        vm.setTagFilter(f.tag)
    }
    TasksScreen(
        tasks = tasks,
        categories = categories,
        tags = tags,
        filter = filter,
        onFilter = ::update,
        onOpenTask = onOpenTask,
        onToggleTask = onToggleTask,
        onDeleteTask = onDeleteTask,
        contentPadding = contentPadding
    )
}

private val TaskFilterSaver = androidx.compose.runtime.saveable.listSaver<TaskFilterUi, Any?>(
    save = { listOf(it.query, it.category, it.priority, it.tag) },
    restore = { TaskFilterUi(it[0] as String, it[1] as Int?, it[2] as Int?, it[3] as String?) }
)

@Composable
fun TasksScreen(
    tasks: List<Task>,
    categories: List<CategoryEntity>,
    tags: List<String>,
    filter: TaskFilterUi,
    onFilter: (TaskFilterUi) -> Unit,
    onOpenTask: (Int) -> Unit,
    onToggleTask: (Task) -> Unit,
    onDeleteTask: (Task) -> Unit,
    contentPadding: PaddingValues
) {
    val context = LocalContext.current
    val haptics = rememberHaptics()
    val byId = categories.associateBy { it.id }
    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars)) {
        Text(
            stringResource(R.string.nav_tasks),
            style = MaterialTheme.typography.headlineLarge,
            modifier = Modifier.padding(start = 20.dp, top = 12.dp, end = 20.dp)
        )
        OutlinedTextField(
            value = filter.query,
            onValueChange = { onFilter(filter.copy(query = it)) },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            placeholder = { Text(stringResource(R.string.search_hint)) },
            leadingIcon = { Icon(Icons.Rounded.Search, null) },
            trailingIcon = {
                if (filter.query.isNotEmpty()) {
                    IconButton(onClick = { onFilter(filter.copy(query = "")) }) { Icon(Icons.Rounded.Close, null) }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(50),
            colors = OutlinedTextFieldDefaults.colors(
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                unfocusedBorderColor = Color.Transparent
            )
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(categories, key = { "c${it.id}" }) { cat ->
                val selected = filter.category == cat.id
                FilterChip(
                    selected = selected,
                    onClick = {
                        haptics.tick()
                        onFilter(filter.copy(category = if (selected) null else cat.id))
                    },
                    label = { Text(cat.displayName(context)) },
                    leadingIcon = { ColorDot(Color(cat.color)) },
                    shape = RoundedCornerShape(50),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Color(cat.color).copy(alpha = 0.2f)
                    )
                )
            }
            items(listOf(Priority.HIGH, Priority.MEDIUM, Priority.LOW), key = { "p$it" }) { p ->
                val selected = filter.priority == p
                FilterChip(
                    selected = selected,
                    onClick = {
                        haptics.tick()
                        onFilter(filter.copy(priority = if (selected) null else p))
                    },
                    label = {
                        Text(
                            stringResource(
                                when (p) {
                                    Priority.HIGH -> R.string.add_priority_high
                                    Priority.LOW -> R.string.add_priority_low
                                    else -> R.string.add_priority_medium
                                }
                            )
                        )
                    },
                    shape = RoundedCornerShape(50),
                    colors = appChipColors()
                )
            }
            items(tags, key = { "t$it" }) { tag ->
                val selected = filter.tag == tag
                FilterChip(
                    selected = selected,
                    onClick = {
                        haptics.tick()
                        onFilter(filter.copy(tag = if (selected) null else tag))
                    },
                    label = { Text("#$tag") },
                    shape = RoundedCornerShape(50),
                    colors = appChipColors()
                )
            }
        }
        if (tasks.isEmpty()) {
            val filtered = filter.query.isNotBlank() || filter.category != null || filter.priority != null || filter.tag != null
            EmptyState(
                if (filtered) "🔍" else "📝",
                stringResource(if (filtered) R.string.no_results else R.string.empty_title),
                Modifier.padding(top = 48.dp)
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(
                    start = 16.dp, end = 16.dp, top = 12.dp,
                    bottom = contentPadding.calculateBottomPadding() + 16.dp
                ),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(tasks, key = { it.id }) { task ->
                    SwipeableRow(
                        onStartToEnd = { onToggleTask(task) },
                        onEndToStart = { onDeleteTask(task) },
                        modifier = Modifier.animateItem()
                    ) {
                        TaskCard(task, byId[task.categoryId], { onOpenTask(task.id) }, { onToggleTask(task) })
                    }
                }
            }
        }
    }
}
