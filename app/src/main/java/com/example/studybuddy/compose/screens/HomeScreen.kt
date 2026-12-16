package com.example.studybuddy.compose.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.PendingActions
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.example.studybuddy.R
import com.example.studybuddy.compose.components.BarPoint
import com.example.studybuddy.compose.components.EmptyState
import com.example.studybuddy.compose.components.HeroCard
import com.example.studybuddy.compose.components.MiniRing
import com.example.studybuddy.compose.components.SectionHeader
import com.example.studybuddy.compose.components.StatTile
import com.example.studybuddy.compose.components.TaskCard
import com.example.studybuddy.compose.components.WeekBarChart
import com.example.studybuddy.compose.theme.AppTheme
import com.example.studybuddy.game.GameStats
import com.example.studybuddy.game.GamificationStore
import com.example.studybuddy.model.CategoryEntity
import com.example.studybuddy.model.Task
import com.example.studybuddy.ui.TaskViewModel
import com.example.studybuddy.util.DateUtils
import com.example.studybuddy.util.FocusSessionStore
import com.example.studybuddy.util.StudyGoalManager
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** Datos de la meta diaria (calculados al volver a la pantalla). */
data class GoalUi(val targetMinutes: Int, val completedMinutes: Int, val met: Boolean)

/** Estado de Inicio, separado de la UI para poder hacer capturas sin base de datos. */
data class HomeUi(
    val stats: GameStats,
    val goal: GoalUi,
    val focusMinutesToday: Int,
    val sessionsToday: Int,
    val completedToday: Int,
    val pending: Int,
    val week: List<BarPoint>,
    val upcoming: List<Task>,
    val categories: Map<Int, CategoryEntity>
)

@Composable
fun HomeRoute(
    vm: TaskViewModel,
    onOpenTask: (Int) -> Unit,
    onToggleTask: (Task) -> Unit,
    onSeeAllTasks: () -> Unit,
    onStartFocus: () -> Unit,
    onOpenAchievements: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenSettings: () -> Unit,
    onEditGoal: () -> Unit,
    contentPadding: PaddingValues
) {
    val context = LocalContext.current
    var tick by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        GamificationStore.refresh(context)
        tick++
    }
    val stats by GamificationStore.stats.collectAsState()
    val completedToday by vm.completedToday.observeAsState(0)
    val pending by vm.pendingCount.observeAsState(0)
    val perDay by vm.completedPerDay.observeAsState(emptyList())
    val upcoming by vm.upcomingTasks.observeAsState(emptyList())
    val categories by vm.categories.observeAsState(emptyList())

    // Valores de preferencias: se recalculan en cada reanudación (tick) o al cambiar las tareas.
    val goal = remember(tick, completedToday) {
        GoalUi(
            StudyGoalManager.getTargetMinutes(context),
            StudyGoalManager.getCompletedMinutesToday(context),
            StudyGoalManager.isGoalMetToday(context)
        )
    }
    val focusToday = remember(tick) { FocusSessionStore.focusMinutesToday(context) }
    val sessionsToday = remember(tick) { FocusSessionStore.sessionsToday(context) }
    val week = remember(perDay) {
        val byDay = perDay.associate { it.day to it.count }
        DateUtils.lastNDayStarts(7).map { start ->
            BarPoint(
                SimpleDateFormat("EEEEE", Locale.getDefault()).format(Date(start)).uppercase(Locale.getDefault()),
                byDay[start] ?: 0
            )
        }
    }
    HomeScreen(
        ui = HomeUi(
            stats = stats ?: GamificationStore.getStats(context),
            goal = goal,
            focusMinutesToday = focusToday,
            sessionsToday = sessionsToday,
            completedToday = completedToday,
            pending = pending,
            week = week,
            upcoming = upcoming,
            categories = categories.associateBy { it.id }
        ),
        onOpenTask = onOpenTask,
        onToggleTask = onToggleTask,
        onSeeAllTasks = onSeeAllTasks,
        onStartFocus = onStartFocus,
        onOpenAchievements = onOpenAchievements,
        onOpenStats = onOpenStats,
        onOpenSettings = onOpenSettings,
        onEditGoal = onEditGoal,
        contentPadding = contentPadding
    )
}

@Composable
fun HomeScreen(
    ui: HomeUi,
    onOpenTask: (Int) -> Unit,
    onToggleTask: (Task) -> Unit,
    onSeeAllTasks: () -> Unit,
    onStartFocus: () -> Unit,
    onOpenAchievements: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenSettings: () -> Unit,
    onEditGoal: () -> Unit,
    contentPadding: PaddingValues,
    now: Long = System.currentTimeMillis()
) {
    LazyColumn(
        modifier = Modifier.windowInsetsPadding(WindowInsets.statusBars),
        contentPadding = PaddingValues(
            start = 16.dp, end = 16.dp, top = 8.dp,
            bottom = contentPadding.calculateBottomPadding() + 16.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(greeting(now), style = MaterialTheme.typography.headlineLarge)
                    Text(
                        SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(Date(now))
                            .replaceFirstChar { it.titlecase(Locale.getDefault()) },
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onOpenSettings,
                    colors = IconButtonDefaults.iconButtonColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
                ) {
                    Icon(Icons.Rounded.Settings, contentDescription = stringResource(R.string.settings_title))
                }
            }
        }
        item { HeroCard(ui.stats, onClick = onOpenAchievements) }
        item { GoalCard(ui.goal, onStartFocus, onEditGoal) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatTile(
                    Icons.Rounded.Timer, "${ui.focusMinutesToday} min",
                    stringResource(R.string.dashboard_stat_study_time), MaterialTheme.colorScheme.primary, Modifier.weight(1f)
                )
                StatTile(
                    Icons.Rounded.CheckCircle, ui.completedToday.toString(),
                    stringResource(R.string.dashboard_stat_completed_tasks), AppTheme.colors.success, Modifier.weight(1f)
                )
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatTile(
                    Icons.Rounded.PlayArrow, ui.sessionsToday.toString(),
                    stringResource(R.string.dashboard_stat_pomodoros), MaterialTheme.colorScheme.secondary, Modifier.weight(1f)
                )
                StatTile(
                    Icons.Rounded.PendingActions, ui.pending.toString(),
                    stringResource(R.string.dashboard_stat_pending_tasks), MaterialTheme.colorScheme.tertiary, Modifier.weight(1f)
                )
            }
        }
        item { QuickFocusCard(ui.sessionsToday, onStartFocus) }
        item {
            SectionHeader(
                stringResource(R.string.home_week_title),
                action = stringResource(R.string.home_see_stats),
                onAction = onOpenStats
            )
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
            ) {
                Column(Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Insights, null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            stringResource(R.string.chart_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 8.dp)
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    WeekBarChart(ui.week, height = 150.dp)
                }
            }
        }
        item {
            SectionHeader(
                stringResource(R.string.dashboard_upcoming_tasks),
                action = stringResource(R.string.dashboard_view_all_tasks),
                onAction = onSeeAllTasks
            )
        }
        if (ui.upcoming.isEmpty()) {
            item { EmptyState("🎉", stringResource(R.string.dashboard_no_upcoming_title)) }
        } else {
            items(ui.upcoming, key = { it.id }) { task ->
                TaskCard(
                    task = task,
                    category = ui.categories[task.categoryId],
                    onClick = { onOpenTask(task.id) },
                    onToggle = { onToggleTask(task) },
                    modifier = Modifier.animateItem()
                )
            }
        }
    }
}

@Composable
private fun greeting(now: Long): String {
    val hour = Calendar.getInstance().apply { timeInMillis = now }.get(Calendar.HOUR_OF_DAY)
    return stringResource(
        when (hour) {
            in 5..11 -> R.string.dashboard_greeting_morning
            in 12..18 -> R.string.dashboard_greeting_afternoon
            else -> R.string.dashboard_greeting_evening
        }
    )
}

@Composable
private fun GoalCard(goal: GoalUi, onStart: () -> Unit, onEdit: () -> Unit) {
    val progress = if (goal.targetMinutes > 0) goal.completedMinutes / goal.targetMinutes.toFloat() else 1f
    val color = if (goal.met) AppTheme.colors.success else MaterialTheme.colorScheme.tertiary
    Card(
        onClick = onEdit,
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            MiniRing(progress, color, Modifier.size(64.dp)) {
                Text(
                    "${(progress * 100).toInt().coerceAtMost(100)}%",
                    style = MaterialTheme.typography.labelLarge
                )
            }
            Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                Text(
                    stringResource(if (goal.met) R.string.daily_goal_card_met_title else R.string.daily_goal_card_title),
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    stringResource(
                        R.string.home_goal_progress,
                        StudyGoalManager.formatDuration(goal.completedMinutes),
                        StudyGoalManager.formatDuration(goal.targetMinutes)
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (!goal.met) {
                FilledTonalButton(onClick = onStart) { Text(stringResource(R.string.home_goal_start)) }
            } else {
                TextButton(onClick = onEdit) { Text(stringResource(R.string.home_goal_edit)) }
            }
        }
    }
}

@Composable
private fun QuickFocusCard(sessionsToday: Int, onStart: () -> Unit) {
    val c = AppTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.extraLarge)
            .background(Brush.linearGradient(listOf(c.focusStart, c.focusEnd)))
            .clickable(onClick = onStart)
            .padding(20.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.dashboard_quick_start_title), color = Color.White, style = MaterialTheme.typography.titleLarge)
            Text(
                stringResource(R.string.dashboard_quick_start_sessions_today, sessionsToday),
                color = Color.White.copy(alpha = 0.85f),
                style = MaterialTheme.typography.bodyMedium
            )
        }
        FilledIconButton(
            onClick = onStart,
            modifier = Modifier.size(64.dp),
            shape = CircleShape,
            colors = IconButtonDefaults.filledIconButtonColors(containerColor = Color.White, contentColor = c.focusEnd)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = stringResource(R.string.dashboard_quick_start_btn), modifier = Modifier.size(34.dp))
            }
        }
    }
}
