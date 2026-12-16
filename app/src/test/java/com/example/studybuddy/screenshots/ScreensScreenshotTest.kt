package com.example.studybuddy.screenshots

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.example.studybuddy.compose.components.BarPoint
import com.example.studybuddy.compose.screens.GoalUi
import com.example.studybuddy.compose.screens.HomeScreen
import com.example.studybuddy.compose.screens.HomeUi
import com.example.studybuddy.compose.screens.SettingsActions
import com.example.studybuddy.compose.screens.SettingsScreen
import com.example.studybuddy.compose.screens.TaskFilterUi
import com.example.studybuddy.compose.screens.TasksScreen
import com.example.studybuddy.compose.screens.AgendaScreen
import androidx.compose.foundation.layout.padding
import com.example.studybuddy.compose.screens.OnboardingScreen
import com.example.studybuddy.compose.screens.SubjectsScreen
import com.example.studybuddy.compose.screens.SubjectDetailScreen
import com.example.studybuddy.compose.screens.CalendarScreen
import com.example.studybuddy.compose.screens.StatsScreen
import com.example.studybuddy.compose.screens.StatsUi
import com.example.studybuddy.compose.screens.AchievementsScreen
import com.example.studybuddy.compose.screens.monthStart
import com.example.studybuddy.compose.screens.FocusScreen
import com.example.studybuddy.focus.FocusUiState
import com.example.studybuddy.util.AmbientSoundPlayer
import com.example.studybuddy.compose.screens.TaskDetailScreen
import com.example.studybuddy.model.SubTask
import com.example.studybuddy.game.GameStats
import com.example.studybuddy.model.CategoryEntity
import com.example.studybuddy.model.Priority
import com.example.studybuddy.model.Task
import org.junit.Rule
import org.junit.Test

/** Datos de ejemplo compartidos por las capturas. */
object Samples {
    const val NOW = 1_765_900_000_000L
    val categories = CategoryEntity.defaultCategories()
    val tasks = listOf(
        Task(id = 1, title = "Repasar tema 4 de Biología", dueDate = NOW + 3_600_000, priority = Priority.HIGH, categoryId = 2, tags = "examen"),
        Task(id = 2, title = "Entregar informe de prácticas", dueDate = NOW + 86_400_000, priority = Priority.MEDIUM, categoryId = 3),
        Task(id = 3, title = "Ir al gimnasio", dueDate = NOW - 7_200_000, priority = Priority.LOW, categoryId = 4),
        Task(id = 4, title = "Leer capítulo 3 de Historia", dueDate = NOW + 2 * 86_400_000, priority = Priority.MEDIUM, categoryId = 2, isCompleted = true)
    )
    val home = HomeUi(
        stats = GameStats(xp = 260, tasksCompleted = 24, focusSessions = 12, focusMinutes = 330, currentStreak = 5, bestStreak = 7),
        goal = GoalUi(targetMinutes = 120, completedMinutes = 75, met = false),
        focusMinutesToday = 75, sessionsToday = 3, completedToday = 2, pending = 6,
        week = listOf(BarPoint("L", 2), BarPoint("M", 4), BarPoint("X", 1), BarPoint("J", 0), BarPoint("V", 5), BarPoint("S", 3), BarPoint("D", 2)),
        upcoming = tasks.take(3),
        categories = categories.associateBy { it.id }
    )
}

class ScreensScreenshotTest {
    @get:Rule
    val paparazzi = Paparazzi(deviceConfig = DeviceConfig.PIXEL_6.copy(screenHeight = 3400), maxPercentDifference = 0.1)

    private val bar = PaddingValues(bottom = 96.dp)

    @Composable
    private fun Home() = HomeScreen(Samples.home, {}, {}, {}, {}, {}, {}, {}, {}, bar, now = Samples.NOW)

    @Composable
    private fun Tasks() = TasksScreen(Samples.tasks, Samples.categories, listOf("examen"), TaskFilterUi(category = null), {}, {}, {}, {}, bar)

    @Test fun homeLight() = paparazzi.snapshot { Screen(false) { Home() } }
    @Test fun homeDark() = paparazzi.snapshot { Screen(true) { Home() } }
    @Test fun tasksLight() = paparazzi.snapshot { Screen(false) { Tasks() } }
    @Test fun tasksDark() = paparazzi.snapshot { Screen(true) { Tasks() } }
    @Test fun detailLight() = paparazzi.snapshot {
        Screen(false) {
            TaskDetailScreen(
                Samples.tasks[0].copy(description = "Mitosis, meiosis y ciclo celular", reminderEnabled = true),
                Samples.categories[1],
                listOf(SubTask(1, 1, "Resumen del tema", true), SubTask(2, 1, "Hacer esquema", false)),
                50, {}, {}, {}, {}, {}, { _, _ -> }, {}
            )
        }
    }

    @Test fun focusLight() = paparazzi.snapshot {
        Screen(false) {
            FocusScreen(
                FocusUiState(remainingMillis = 14 * 60_000L + 32_000, isRunning = true, completedCycles = 1,
                    sessionsToday = 3, totalSessions = 41, linkedTaskId = 1, linkedTaskTitle = "Repasar tema 4 de Biología",
                    linkedTaskMinutes = 50, ambient = AmbientSoundPlayer.Type.RAIN),
                {}, {}, {}, {}, {}, {}, {}, bar
            )
        }
    }
    @Test fun focusBreakDark() = paparazzi.snapshot {
        Screen(true) {
            FocusScreen(
                FocusUiState(mode = 1, remainingMillis = 3 * 60_000L, completedCycles = 2, sessionsToday = 2, totalSessions = 40),
                {}, {}, {}, {}, {}, {}, {}, bar
            )
        }
    }

    @Test fun agendaLight() = paparazzi.snapshot {
        Screen(false) { AgendaScreen(Samples.tasks, Samples.categories, 1, {}, Samples.NOW, {}, {}, {}, {}, bar) }
    }
    @Test fun calendarDark() = paparazzi.snapshot {
        Screen(true) {
            CalendarScreen(Samples.tasks, Samples.categories, monthStart(Samples.NOW),
                com.example.studybuddy.util.DateUtils.startOfDay(Samples.NOW), {}, {}, {}, {}, {},
                today = com.example.studybuddy.util.DateUtils.startOfDay(Samples.NOW))
        }
    }
    @Test fun statsLight() = paparazzi.snapshot {
        Screen(false) {
            StatsScreen(StatsUi(Samples.home.stats, 30, 18, 12, 2, 3, 9, 41, Samples.home.week), {}, {})
        }
    }
    @Test fun achievementsLight() = paparazzi.snapshot {
        Screen(false) { AchievementsScreen(Samples.home.stats, setOf("first_task", "tasks_10", "first_focus", "streak_3"), {}) }
    }

    private val subjClasses = listOf(
        com.example.studybuddy.model.ClassSession(1, 2, com.example.studybuddy.subjects.SubjectTime.weekdayOf(Samples.NOW), 8 * 60 + 30, 10 * 60, "Aula 204"),
        com.example.studybuddy.model.ClassSession(2, 3, com.example.studybuddy.subjects.SubjectTime.weekdayOf(Samples.NOW), 12 * 60, 13 * 60 + 30, "Lab B"),
        com.example.studybuddy.model.ClassSession(3, 2, java.util.Calendar.FRIDAY, 10 * 60, 11 * 60, "")
    )
    private val subjExams = listOf(
        com.example.studybuddy.model.Exam(1, 2, "Parcial temas 1–4", Samples.NOW + 2 * 86_400_000L, "Repasar mitosis"),
        com.example.studybuddy.model.Exam(2, 3, "Entrega final", Samples.NOW + 9 * 86_400_000L),
        com.example.studybuddy.model.Exam(3, 2, "Quiz rápido", Samples.NOW)
    )
    private val subjNotes = listOf(
        com.example.studybuddy.model.Note(1, 2, "La fotosíntesis ocurre en los cloroplastos.", Samples.NOW, pinned = true),
        com.example.studybuddy.model.Note(2, 2, "Preguntar al profe por el tema 5.", Samples.NOW - 86_400_000L)
    )

    @Test fun subjectsLight() = paparazzi.snapshot {
        Screen(false) {
            SubjectsScreen(Samples.categories, subjClasses, subjExams, mapOf(2 to 2), Samples.NOW, {}, {}, bar)
        }
    }
    @Test fun subjectDetailDark() = paparazzi.snapshot {
        Screen(true) {
            SubjectDetailScreen(Samples.categories[1], subjClasses.filter { it.categoryId == 2 }, subjExams.filter { it.categoryId == 2 },
                subjNotes, Samples.NOW, 0, {}, {}, {}, {}, {})
        }
    }
    @Test fun subjectNotesLight() = paparazzi.snapshot {
        Screen(false) {
            SubjectDetailScreen(Samples.categories[1], subjClasses.filter { it.categoryId == 2 }, subjExams.filter { it.categoryId == 2 },
                subjNotes, Samples.NOW, 1, {}, {}, {}, {}, {})
        }
    }

    private fun onboarding(page: Int, dark: Boolean) = paparazzi.snapshot {
        Screen(dark) {
            OnboardingScreen(
                pager = androidx.compose.foundation.pager.rememberPagerState(initialPage = page) { 3 },
                goal = 2f, onGoal = {}, subjectName = if (page == 1) "Biología" else "", onSubjectName = {},
                subjectColor = com.example.studybuddy.model.CategoryEntity.CUSTOM_COLORS[1], onSubjectColor = {},
                notificationsOn = false, onRequestNotifications = {}, onFinish = {}
            )
        }
    }
    @Test fun onboardingGoalLight() = onboarding(0, false)
    @Test fun onboardingSubjectDark() = onboarding(1, true)
    @Test fun onboardingNotifLight() = onboarding(2, false)

    @Test fun celebrationLight() = paparazzi.snapshot {
        Screen(false) {
            androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.padding(24.dp)) {
                com.example.studybuddy.compose.components.CelebrationCard(
                    com.example.studybuddy.game.GameEvent(35, 3, listOf(com.example.studybuddy.game.GamificationEngine.ACHIEVEMENTS[1])), {}
                )
            }
        }
    }

    @Test fun settingsLight() = paparazzi.snapshot {
        Screen(false) { SettingsScreen(SettingsActions({}, {}, {}, {}, {}, {}, {}), onBack = {}) }
    }
}
