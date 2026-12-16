package com.example.studybuddy.screenshots

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.example.studybuddy.compose.components.BarPoint
import com.example.studybuddy.compose.components.FloatingNavBar
import com.example.studybuddy.compose.components.HeroCard
import com.example.studybuddy.compose.components.NavItem
import com.example.studybuddy.compose.components.SectionHeader
import com.example.studybuddy.compose.components.StatTile
import com.example.studybuddy.compose.components.TaskCard
import com.example.studybuddy.compose.components.WeekBarChart
import com.example.studybuddy.compose.theme.AppTheme
import com.example.studybuddy.compose.theme.CompaneroTheme
import com.example.studybuddy.game.GameStats
import com.example.studybuddy.model.CategoryEntity
import com.example.studybuddy.model.Priority
import com.example.studybuddy.model.Task
import org.junit.Rule
import org.junit.Test

class ComponentsScreenshotTest {
    @get:Rule
    val paparazzi = Paparazzi(deviceConfig = DeviceConfig.PIXEL_6, maxPercentDifference = 0.1)

    private val now = 1_765_900_000_000L

    @Composable
    private fun Sample() {
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
            Column(Modifier.padding(16.dp)) {
                Text("¡Buenas tardes! 🌤️", style = MaterialTheme.typography.headlineLarge)
                HeroCard(GameStats(xp = 260, tasksCompleted = 24, focusSessions = 12, focusMinutes = 330, currentStreak = 5, bestStreak = 7), Modifier.padding(top = 12.dp))
                Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatTile(Icons.Rounded.Timer, "50 min", "Estudio hoy", MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                    StatTile(Icons.Rounded.CheckCircle, "3", "Completadas", AppTheme.colors.success, Modifier.weight(1f))
                }
                SectionHeader("Esta semana")
                WeekBarChart(listOf(BarPoint("L", 2), BarPoint("M", 4), BarPoint("X", 1), BarPoint("J", 0), BarPoint("V", 5), BarPoint("S", 3), BarPoint("D", 2)), height = 140.dp)
                SectionHeader("Próximas", action = "Ver todas")
                TaskCard(
                    Task(id = 1, title = "Repasar tema 4 de Biología", dueDate = now, priority = Priority.HIGH, categoryId = 2),
                    CategoryEntity(id = 2, name = "study", color = CategoryEntity.COLOR_STUDY), {}, {}
                )
            }
            FloatingNavBar(
                items = listOf(
                    NavItem("home", "Inicio", Icons.Outlined.Home, Icons.Rounded.Home),
                    NavItem("tasks", "Tareas", Icons.Outlined.TaskAlt, Icons.Rounded.TaskAlt),
                    NavItem("focus", "Enfoque", Icons.Outlined.Timer, Icons.Rounded.Timer),
                    NavItem("agenda", "Agenda", Icons.Outlined.CalendarMonth, Icons.Rounded.CalendarMonth),
                    NavItem("subjects", "Asignaturas", Icons.Outlined.MenuBook, Icons.Rounded.MenuBook)
                ),
                selectedRoute = "home", onSelect = {}, fabIcon = Icons.Rounded.Add, fabLabel = "Añadir", onFab = {},
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }

    @Test fun componentsLight() = paparazzi.snapshot { Screen(dark = false) { Sample() } }
    @Test fun componentsDark() = paparazzi.snapshot { Screen(dark = true) { Sample() } }
}
