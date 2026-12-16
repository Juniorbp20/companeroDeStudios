package com.example.studybuddy.compose.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.HourglassBottom
import androidx.compose.material.icons.rounded.PendingActions
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp
import com.example.studybuddy.R
import com.example.studybuddy.compose.components.BarPoint
import com.example.studybuddy.compose.components.HeroCard
import com.example.studybuddy.compose.components.SectionHeader
import com.example.studybuddy.compose.components.StatTile
import com.example.studybuddy.compose.components.WeekBarChart
import com.example.studybuddy.compose.theme.AppTheme
import com.example.studybuddy.compose.theme.NumberStyle
import com.example.studybuddy.game.GameStats
import com.example.studybuddy.game.GamificationStore
import com.example.studybuddy.ui.TaskViewModel
import com.example.studybuddy.util.DateUtils
import com.example.studybuddy.util.FocusSessionStore
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class StatsUi(
    val stats: GameStats, val total: Int, val completed: Int, val pending: Int, val overdue: Int,
    val today: Int, val week: Int, val sessions: Int, val chart: List<BarPoint>
)

@Composable
fun StatsRoute(vm: TaskViewModel, onBack: () -> Unit, onOpenAchievements: () -> Unit) {
    val context = LocalContext.current
    val game by GamificationStore.stats.collectAsState()
    val total by vm.totalCount.observeAsState(0)
    val completed by vm.completedCount.observeAsState(0)
    val pending by vm.pendingCount.observeAsState(0)
    val overdue by vm.overdueCount.observeAsState(0)
    val today by vm.completedToday.observeAsState(0)
    val week by vm.completedThisWeek.observeAsState(0)
    val perDay by vm.completedPerDay.observeAsState(emptyList())
    val byDay = perDay.associate { it.day to it.count }
    val chart = DateUtils.lastNDayStarts(7).map {
        BarPoint(SimpleDateFormat("EEE", Locale.getDefault()).format(Date(it)).take(3), byDay[it] ?: 0)
    }
    StatsScreen(
        StatsUi(game ?: GamificationStore.getStats(context), total, completed, pending, overdue, today, week,
            FocusSessionStore.totalSessions(context), chart),
        onBack, onOpenAchievements
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatsScreen(ui: StatsUi, onBack: () -> Unit, onOpenAchievements: () -> Unit) {
    val scroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
    val percent = if (ui.total > 0) ui.completed * 100 / ui.total else 0
    Scaffold(
        modifier = Modifier.nestedScroll(scroll.nestedScrollConnection),
        topBar = {
            LargeTopAppBar(
                title = { Text(stringResource(R.string.statistics_title)) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.back)) } },
                scrollBehavior = scroll
            )
        }
    ) { padding ->
        Column(
            Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            HeroCard(ui.stats, onClick = onOpenAchievements)
            Card(shape = MaterialTheme.shapes.large, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                Column(Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.progress_label), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        Text("$percent%", style = NumberStyle, color = MaterialTheme.colorScheme.primary)
                    }
                    Spacer(Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = { percent / 100f },
                        modifier = Modifier.fillMaxWidth().height(14.dp).clip(RoundedCornerShape(50)),
                        strokeCap = StrokeCap.Round, gapSize = 0.dp, drawStopIndicator = {}
                    )
                }
            }
            SectionHeader(stringResource(R.string.summary_label))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatTile(Icons.Rounded.TaskAlt, ui.total.toString(), stringResource(R.string.stat_total), MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                StatTile(Icons.Rounded.CheckCircle, ui.completed.toString(), stringResource(R.string.stat_completed), AppTheme.colors.success, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatTile(Icons.Rounded.PendingActions, ui.pending.toString(), stringResource(R.string.stat_pending), MaterialTheme.colorScheme.tertiary, Modifier.weight(1f))
                StatTile(Icons.Rounded.HourglassBottom, ui.overdue.toString(), stringResource(R.string.stat_overdue), MaterialTheme.colorScheme.error, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatTile(Icons.Rounded.CalendarToday, ui.today.toString(), stringResource(R.string.stat_today), AppTheme.colors.info, Modifier.weight(1f))
                StatTile(Icons.Rounded.DateRange, ui.week.toString(), stringResource(R.string.stat_week), MaterialTheme.colorScheme.secondary, Modifier.weight(1f))
            }
            Row(
                Modifier.fillMaxWidth().clip(MaterialTheme.shapes.extraLarge)
                    .background(Brush.linearGradient(listOf(AppTheme.colors.focusStart, AppTheme.colors.focusEnd)))
                    .padding(20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.stat_sessions), color = Color.White, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                Text(ui.sessions.toString(), color = Color.White, style = NumberStyle)
            }
            SectionHeader(stringResource(R.string.chart_title))
            Card(shape = MaterialTheme.shapes.large, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                Column(Modifier.padding(16.dp)) {
                    Text(stringResource(R.string.chart_subtitle), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(12.dp))
                    WeekBarChart(ui.chart, height = 200.dp)
                }
            }
        }
    }
}
