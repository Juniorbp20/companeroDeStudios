package com.example.studybuddy

import android.Manifest
import android.app.ProgressDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.example.studybuddy.compose.CompaneroApp
import com.example.studybuddy.compose.LegacyLauncher
import com.example.studybuddy.compose.nav.Routes
import com.example.studybuddy.compose.screens.SettingsActions
import com.example.studybuddy.compose.theme.CompaneroTheme
import com.example.studybuddy.game.GameUi
import com.example.studybuddy.notification.AlarmManagerHelper
import com.example.studybuddy.notification.DailyOverdueWorker
import com.example.studybuddy.notification.NotificationHelper
import com.example.studybuddy.ui.TaskViewModel
import com.example.studybuddy.util.BackupHelper
import com.example.studybuddy.util.ExportImportHelper
import com.example.studybuddy.util.StudyGoalManager
import com.example.studybuddy.util.UpdateChecker
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

/** Actividad única de la app: aloja la interfaz Compose. */
class MainActivity : AppCompatActivity() {

    companion object {
        /** Ruta Compose a abrir (desde notificaciones o el widget). Ver [Routes.fromExternal]. */
        const val EXTRA_ROUTE = "extra_route"
    }

    private lateinit var taskViewModel: TaskViewModel
    private lateinit var alarmHelper: AlarmManagerHelper
    private var pendingRoute by mutableStateOf<String?>(null)
    private var exactAlarmPrompt by mutableStateOf(false)

    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) checkDailyGoalReminder()
            else Toast.makeText(this, R.string.notification_permission_denied, Toast.LENGTH_SHORT).show()
        }

    private val exportLauncher =
        registerForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
            if (uri != null) {
                val tasks = taskViewModel.allTasks.value ?: emptyList()
                val categories = taskViewModel.categories.value ?: emptyList()
                val ok = ExportImportHelper.writeToUri(this, uri, ExportImportHelper.exportToJson(tasks, categories))
                showExportResult(ok, tasks.size)
            }
        }

    private val exportCsvLauncher =
        registerForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
            if (uri != null) {
                val tasks = taskViewModel.allTasks.value ?: emptyList()
                val ok = ExportImportHelper.writeToUri(this, uri, ExportImportHelper.exportToCsv(tasks))
                showExportResult(ok, tasks.size)
            }
        }

    private val importLauncher =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) importFrom(uri)
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        alarmHelper = AlarmManagerHelper(this)
        taskViewModel = ViewModelProvider(this)[TaskViewModel::class.java]
        pendingRoute = Routes.fromExternal(intent?.getStringExtra(EXTRA_ROUTE))

        BackupHelper.maybeBackup(this)
        scheduleOverdueWorker()
        cancelLegacySyncWork()

        setContent {
            CompaneroTheme {
                CompaneroApp(
                    vm = taskViewModel,
                    settingsActions = SettingsActions(
                        onExportJson = { exportLauncher.launch(ExportImportHelper.defaultExportFileName()) },
                        onExportCsv = {
                            exportCsvLauncher.launch(ExportImportHelper.defaultExportFileName().replace(".json", ".csv"))
                        },
                        onImport = { importLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                        onCheckUpdates = ::checkForUpdates,
                        onOpenStats = {}, onOpenCalendar = {}, onOpenAchievements = {}
                    ),
                    legacy = LegacyLauncher(::openLegacy),
                    externalRoute = pendingRoute,
                    onExternalRouteHandled = { pendingRoute = null },
                    exactAlarmPrompt = exactAlarmPrompt,
                    onOpenExactAlarmSettings = {
                        startActivity(Intent(android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM))
                    }
                )
            }
        }

        requestPermissions()
        checkDailyGoalReminder()
        GameUi.observeEvents(this)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        Routes.fromExternal(intent.getStringExtra(EXTRA_ROUTE))?.let { pendingRoute = it }
    }

    override fun onResume() {
        super.onResume()
        if (StudyGoalManager.isGoalMetToday(this)) {
            NotificationHelper(this).cancelDailyGoalReminderNotification()
        }
    }

    /** Pantallas aún no migradas a Compose: se abren como actividades. */
    private fun openLegacy(route: String): Boolean {
        val intent = when {
            route == Routes.FOCUS -> Intent(this, FocusActivity::class.java)
            route == Routes.AGENDA -> Intent(this, AgendaActivity::class.java)
            route == Routes.SUBJECTS -> Intent(this, SubjectsActivity::class.java)
            route == Routes.STATS -> Intent(this, StatisticsActivity::class.java)
            route == Routes.CALENDAR -> Intent(this, CalendarActivity::class.java)
            route == Routes.ACHIEVEMENTS -> Intent(this, AchievementsActivity::class.java)
            route == Routes.TASK_NEW -> Intent(this, AddTaskActivity::class.java)
            route.matches(Regex("task/\\d+/edit")) -> Intent(this, AddTaskActivity::class.java)
                .putExtra(AddTaskActivity.EXTRA_TASK_ID, route.split("/")[1].toInt())
            route.matches(Regex("task/\\d+")) -> Intent(this, TaskDetailActivity::class.java)
                .putExtra(TaskDetailActivity.EXTRA_TASK_ID, route.split("/")[1].toInt())
            else -> null
        } ?: return false
        startActivity(intent)
        return true
    }

    /** La antigua "sincronización" era simulada; se cancela el trabajo periódico heredado. */
    private fun cancelLegacySyncWork() {
        val wm = WorkManager.getInstance(this)
        wm.cancelUniqueWork("studybuddy_sync_work_periodic")
        wm.cancelUniqueWork("studybuddy_sync_work_one_time")
        getSharedPreferences("studybuddy_sync_queue", MODE_PRIVATE).edit().clear().apply()
    }

    private fun scheduleOverdueWorker() {
        val request = PeriodicWorkRequestBuilder<DailyOverdueWorker>(24, TimeUnit.HOURS).build()
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "daily_overdue_check", ExistingPeriodicWorkPolicy.KEEP, request
        )
    }

    private fun checkDailyGoalReminder() {
        if (!StudyGoalManager.isGoalMetToday(this)) {
            if (StudyGoalManager.shouldRemindOnAppOpen(this)) {
                NotificationHelper(this).showDailyGoalReminderNotification(
                    completedMinutes = StudyGoalManager.getCompletedMinutesToday(this),
                    targetMinutes = StudyGoalManager.getTargetMinutes(this),
                    remainingMinutes = StudyGoalManager.getRemainingMinutesToday(this)
                )
                StudyGoalManager.recordReminderSent(this)
            }
        } else {
            NotificationHelper(this).cancelDailyGoalReminderNotification()
        }
    }

    private fun requestPermissions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmHelper.canScheduleExactAlarms()) {
            exactAlarmPrompt = true
        }
    }

    private fun importFrom(uri: android.net.Uri) {
        val json = ExportImportHelper.readFromUri(this, uri)
        val result = json?.let {
            try {
                ExportImportHelper.importFromJson(it)
            } catch (e: org.json.JSONException) {
                null
            }
        }
        if (result == null) {
            Toast.makeText(this, R.string.import_error, Toast.LENGTH_SHORT).show()
            return
        }
        lifecycleScope.launch {
            val idMap = mutableMapOf<Int, Int>()
            result.categories.forEach { category -> idMap[category.id] = taskViewModel.upsertCategoryNow(category) }
            result.tasks.forEach { task ->
                val mapped = idMap[task.categoryId]?.let { task.copy(categoryId = it) } ?: task
                val id = taskViewModel.insertNow(mapped)
                if (mapped.reminderEnabled && !mapped.isCompleted && mapped.dueDate > System.currentTimeMillis()) {
                    alarmHelper.setAlarm(id.toInt(), mapped.title, mapped.description, mapped.dueDate, mapped.repeatInterval)
                }
            }
            Toast.makeText(this@MainActivity, getString(R.string.import_success, result.tasks.size), Toast.LENGTH_SHORT).show()
        }
    }

    private fun showExportResult(success: Boolean, count: Int) {
        Toast.makeText(
            this,
            if (success) getString(R.string.export_success, count) else getString(R.string.export_error),
            Toast.LENGTH_SHORT
        ).show()
    }

    private fun checkForUpdates() {
        val dialog = MaterialAlertDialogBuilder(this)
            .setTitle(R.string.update_checking_title)
            .setMessage(R.string.update_checking)
            .setCancelable(false)
            .show()
        lifecycleScope.launch {
            val info = UpdateChecker.checkLatest(this@MainActivity)
            dialog.dismiss()
            if (info == null || info.apkUrl.isBlank()) {
                Toast.makeText(this@MainActivity, R.string.update_check_error, Toast.LENGTH_SHORT).show()
                return@launch
            }
            if (!UpdateChecker.isUpdateAvailable(BuildConfig.VERSION_CODE, info)) {
                Toast.makeText(this@MainActivity, R.string.update_latest, Toast.LENGTH_SHORT).show()
                return@launch
            }
            MaterialAlertDialogBuilder(this@MainActivity)
                .setTitle(R.string.update_available_title)
                .setMessage(getString(R.string.update_available_message, info.versionName, BuildConfig.VERSION_NAME))
                .setPositiveButton(R.string.update_download) { _, _ -> downloadAndInstall(info.apkUrl) }
                .setNegativeButton(R.string.cancel, null)
                .show()
        }
    }

    @Suppress("DEPRECATION")
    private fun downloadAndInstall(url: String) {
        val progressDialog = ProgressDialog(this).apply {
            setTitle(R.string.update_downloading)
            setProgressStyle(ProgressDialog.STYLE_HORIZONTAL)
            setCancelable(false)
        }
        progressDialog.show()
        lifecycleScope.launch {
            val file = UpdateChecker.downloadApk(this@MainActivity, url) { downloaded, total ->
                if (total > 0) {
                    progressDialog.max = total
                    progressDialog.progress = downloaded
                } else {
                    progressDialog.isIndeterminate = true
                }
            }
            progressDialog.dismiss()
            if (file == null) {
                Toast.makeText(this@MainActivity, R.string.update_download_error, Toast.LENGTH_SHORT).show()
                return@launch
            }
            if (!UpdateChecker.canInstall(this@MainActivity)) {
                MaterialAlertDialogBuilder(this@MainActivity)
                    .setTitle(R.string.update_install_permission_title)
                    .setMessage(R.string.update_install_permission_message)
                    .setPositiveButton(R.string.update_install_permission_action) { _, _ ->
                        UpdateChecker.openInstallPermissionSettings(this@MainActivity)
                    }
                    .setNegativeButton(R.string.cancel, null)
                    .show()
                return@launch
            }
            UpdateChecker.installApk(this@MainActivity, file)
        }
    }
}
