package com.example.studybuddy.compose

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.studybuddy.R
import com.example.studybuddy.compose.components.FloatingNavBar
import com.example.studybuddy.compose.components.NavItem
import com.example.studybuddy.compose.nav.Routes
import com.example.studybuddy.compose.screens.FocusRoute
import com.example.studybuddy.compose.screens.AgendaRoute
import com.example.studybuddy.compose.screens.CalendarRoute
import com.example.studybuddy.compose.screens.StatsRoute
import com.example.studybuddy.compose.screens.SubjectsRoute
import com.example.studybuddy.compose.screens.OnboardingRoute
import com.example.studybuddy.compose.components.CelebrationHost
import com.example.studybuddy.compose.screens.SubjectDetailRoute
import com.example.studybuddy.compose.screens.AchievementsRoute
import com.example.studybuddy.compose.screens.HomeRoute
import com.example.studybuddy.compose.screens.SettingsActions
import com.example.studybuddy.compose.screens.SettingsScreen
import com.example.studybuddy.compose.screens.TaskDetailRoute
import com.example.studybuddy.compose.screens.TaskEditorScreen
import androidx.navigation.NavType
import androidx.navigation.navArgument
import com.example.studybuddy.compose.screens.TasksRoute
import com.example.studybuddy.model.Task
import com.example.studybuddy.ui.TaskViewModel
import kotlinx.coroutines.launch


private val springSpec = spring<androidx.compose.ui.unit.IntOffset>(
    dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow
)

@Composable
fun CompaneroApp(
    vm: TaskViewModel,
    settingsActions: SettingsActions,
    externalRoute: String?,
    onExternalRouteHandled: () -> Unit,
    exactAlarmPrompt: Boolean = false,
    onOpenExactAlarmSettings: () -> Unit = {},
    showOnboarding: Boolean = false,
    navController: NavHostController = rememberNavController()
) {
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val entry by navController.currentBackStackEntryAsState()
    val current = entry?.destination?.route

    var autoStartFocus by remember { mutableStateOf(false) }

    fun go(target: String) {
        val route = if (target == Routes.FOCUS_START) {
            autoStartFocus = true
            Routes.FOCUS
        } else target
        if (route in Routes.TABS) {
            navController.navigate(route) {
                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        } else {
            navController.navigate(route)
        }
    }

    val exactMsg = stringResource(R.string.exact_alarm_snackbar)
    val exactAction = stringResource(R.string.exact_alarm_action)
    LaunchedEffect(exactAlarmPrompt) {
        if (exactAlarmPrompt) {
            val r = snackbar.showSnackbar(exactMsg, exactAction, withDismissAction = true, duration = SnackbarDuration.Long)
            if (r == SnackbarResult.ActionPerformed) onOpenExactAlarmSettings()
        }
    }

    LaunchedEffect(externalRoute) {
        externalRoute?.let {
            go(it)
            onExternalRouteHandled()
        }
    }

    val taskDeleted = stringResource(R.string.task_deleted)
    val undo = stringResource(R.string.undo)
    val toggle: (Task) -> Unit = { vm.setCompleted(it, !it.isCompleted) }
    val delete: (Task) -> Unit = { task ->
        vm.deleteWithUndo(task) { subtasks ->
            scope.launch {
                val r = snackbar.showSnackbar(taskDeleted, undo, withDismissAction = true, duration = SnackbarDuration.Long)
                if (r == SnackbarResult.ActionPerformed) vm.restore(task, subtasks)
            }
        }
    }

    val navItems = listOf(
        NavItem(Routes.HOME, stringResource(R.string.nav_dashboard), Icons.Outlined.Home, Icons.Rounded.Home),
        NavItem(Routes.TASKS, stringResource(R.string.nav_tasks), Icons.Outlined.TaskAlt, Icons.Rounded.TaskAlt),
        NavItem(Routes.FOCUS, stringResource(R.string.nav_focus), Icons.Outlined.Timer, Icons.Rounded.Timer),
        NavItem(Routes.AGENDA, stringResource(R.string.nav_agenda), Icons.Outlined.CalendarMonth, Icons.Rounded.CalendarMonth),
        NavItem(Routes.SUBJECTS, stringResource(R.string.nav_subjects), Icons.Outlined.MenuBook, Icons.Rounded.MenuBook)
    )
    val showBar = current in Routes.TABS
    // Espacio que la barra flotante ocupa sobre el contenido.
    val barPadding = PaddingValues(bottom = if (showBar) 96.dp else 0.dp)

    Box(Modifier.fillMaxSize()) {
        NavHost(
            navController = navController,
            startDestination = if (showOnboarding) Routes.ONBOARDING else Routes.HOME,
            enterTransition = { slideInHorizontally(springSpec) { it / 4 } + fadeIn() },
            exitTransition = { fadeOut() },
            popEnterTransition = { fadeIn() },
            popExitTransition = { slideOutHorizontally(springSpec) { it / 4 } + fadeOut() }
        ) {
            composable(Routes.HOME, enterTransition = { fadeIn() + scaleIn(initialScale = 0.96f) }, exitTransition = { fadeOut() }) {
                HomeRoute(
                    vm = vm,
                    onOpenTask = { go(Routes.taskDetail(it)) },
                    onToggleTask = toggle,
                    onSeeAllTasks = { go(Routes.TASKS) },
                    onStartFocus = { go(Routes.FOCUS_START) },
                    onOpenAchievements = { go(Routes.ACHIEVEMENTS) },
                    onOpenStats = { go(Routes.STATS) },
                    onOpenSettings = { go(Routes.SETTINGS) },
                    onEditGoal = { go(Routes.SETTINGS) },
                    contentPadding = barPadding
                )
            }
            composable(Routes.TASKS, enterTransition = { fadeIn() + scaleIn(initialScale = 0.96f) }, exitTransition = { fadeOut() }) {
                TasksRoute(
                    vm = vm,
                    onOpenTask = { go(Routes.taskDetail(it)) },
                    onToggleTask = toggle,
                    onDeleteTask = delete,
                    contentPadding = barPadding
                )
            }
            composable(Routes.FOCUS, enterTransition = { fadeIn() + scaleIn(initialScale = 0.96f) }, exitTransition = { fadeOut() }) {
                FocusRoute(
                    taskVm = vm,
                    contentPadding = barPadding,
                    autoStart = autoStartFocus,
                    onAutoStartConsumed = { autoStartFocus = false }
                )
            }
            composable(Routes.AGENDA, enterTransition = { fadeIn() + scaleIn(initialScale = 0.96f) }, exitTransition = { fadeOut() }) {
                val postponedTo = stringResource(R.string.agenda_postponed, "%s")
                AgendaRoute(
                    vm = vm,
                    onOpenTask = { go(Routes.taskDetail(it)) },
                    onOpenCalendar = { go(Routes.CALENDAR) },
                    onPostponed = { t ->
                        scope.launch { snackbar.showSnackbar(postponedTo.format(com.example.studybuddy.util.DateUtils.formatFull(t.dueDate))) }
                    },
                    contentPadding = barPadding
                )
            }
            composable(Routes.ONBOARDING, exitTransition = { fadeOut() + scaleOut(targetScale = 1.05f) }) {
                OnboardingRoute(onFinish = {
                    navController.navigate(Routes.HOME) { popUpTo(Routes.ONBOARDING) { inclusive = true } }
                })
            }
            composable(Routes.SUBJECTS, enterTransition = { fadeIn() + scaleIn(initialScale = 0.96f) }, exitTransition = { fadeOut() }) {
                SubjectsRoute(onOpenSubject = { go(Routes.subjectDetail(it)) }, contentPadding = barPadding)
            }
            composable(Routes.SUBJECT_DETAIL, arguments = listOf(navArgument("id") { type = NavType.IntType })) { e ->
                val id = e.arguments?.getInt("id") ?: return@composable
                SubjectDetailRoute(id = id, onBack = { navController.popBackStack() })
            }
            composable(Routes.CALENDAR) {
                CalendarRoute(vm, onBack = { navController.popBackStack() }, onOpenTask = { go(Routes.taskDetail(it)) }, onToggle = toggle)
            }
            composable(Routes.STATS) {
                StatsRoute(vm, onBack = { navController.popBackStack() }, onOpenAchievements = { go(Routes.ACHIEVEMENTS) })
            }
            composable(Routes.ACHIEVEMENTS) {
                AchievementsRoute(onBack = { navController.popBackStack() })
            }
            composable(Routes.TASK_NEW) {
                TaskEditorScreen(vm = vm, taskId = null, onDone = { navController.popBackStack() })
            }
            composable(Routes.TASK_EDIT, arguments = listOf(navArgument("id") { type = NavType.IntType })) { e ->
                TaskEditorScreen(vm = vm, taskId = e.arguments?.getInt("id"), onDone = { navController.popBackStack() })
            }
            composable(Routes.TASK_DETAIL, arguments = listOf(navArgument("id") { type = NavType.IntType })) { e ->
                val id = e.arguments?.getInt("id") ?: return@composable
                TaskDetailRoute(
                    vm = vm,
                    taskId = id,
                    onBack = { navController.popBackStack() },
                    onEdit = { go(Routes.taskEdit(id)) },
                    onDelete = { task ->
                        navController.popBackStack()
                        delete(task)
                    }
                )
            }
            composable(Routes.SETTINGS) {
                SettingsScreen(
                    actions = settingsActions.copy(
                        onOpenStats = { go(Routes.STATS) },
                        onOpenCalendar = { go(Routes.CALENDAR) },
                        onOpenAchievements = { go(Routes.ACHIEVEMENTS) }
                    ),
                    onBack = { navController.popBackStack() }
                )
            }
        }

        AnimatedVisibility(
            visible = showBar,
            modifier = Modifier.align(Alignment.BottomCenter).windowInsetsPadding(WindowInsets.navigationBars),
            enter = slideInVertically(spring(dampingRatio = Spring.DampingRatioMediumBouncy)) { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut() + scaleOut(targetScale = 0.9f)
        ) {
            FloatingNavBar(
                items = navItems,
                selectedRoute = current,
                onSelect = { go(it.route) },
                fabIcon = Icons.Rounded.Add,
                fabLabel = stringResource(R.string.add_task_title),
                onFab = { go(Routes.TASK_NEW) }
            )
        }

        CelebrationHost(snackbar)

        SnackbarHost(
            snackbar,
            Modifier.align(Alignment.BottomCenter).windowInsetsPadding(WindowInsets.navigationBars)
                .padding(bottom = if (showBar) 96.dp else 16.dp, start = 16.dp, end = 16.dp)
        )
    }
}

