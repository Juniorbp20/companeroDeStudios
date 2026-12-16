package com.example.studybuddy.compose.screens

import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.studybuddy.BuildConfig
import com.example.studybuddy.R
import com.example.studybuddy.compose.components.IconBadge
import com.example.studybuddy.compose.components.SectionHeader
import com.example.studybuddy.compose.theme.AppTheme
import com.example.studybuddy.util.StudyGoalManager
import com.example.studybuddy.util.ThemePrefs
import java.util.Locale

/** Acciones que dependen de la actividad (lanzadores de archivos, actualizador). */
data class SettingsActions(
    val onExportJson: () -> Unit,
    val onExportCsv: () -> Unit,
    val onImport: () -> Unit,
    val onCheckUpdates: () -> Unit,
    val onOpenStats: () -> Unit,
    val onOpenCalendar: () -> Unit,
    val onOpenAchievements: () -> Unit
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(actions: SettingsActions, onBack: () -> Unit) {
    val context = LocalContext.current
    val scroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
    var themeMode by remember { mutableIntStateOf(ThemePrefs.get(context)) }
    var reminders by remember { mutableStateOf(StudyGoalManager.isReminderEnabled(context)) }
    var goalHours by remember { mutableFloatStateOf(StudyGoalManager.getTargetHours(context)) }
    var showGoal by remember { mutableStateOf(false) }
    var showAbout by remember { mutableStateOf(false) }

    Scaffold(
        modifier = Modifier.nestedScroll(scroll.nestedScrollConnection),
        topBar = {
            LargeTopAppBar(
                title = { Text(stringResource(R.string.settings_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.back)) }
                },
                scrollBehavior = scroll
            )
        }
    ) { padding ->
        Column(
            Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 32.dp)
        ) {
            SectionHeader(stringResource(R.string.modern_menu_section_productivity))
            SettingsGroup {
                SettingsRow(Icons.Rounded.Insights, MaterialTheme.colorScheme.primary, stringResource(R.string.menu_statistics), stringResource(R.string.modern_menu_stats_desc), actions.onOpenStats)
                SettingsRow(Icons.Rounded.CalendarMonth, AppTheme.colors.info, stringResource(R.string.menu_calendar), stringResource(R.string.modern_menu_calendar_desc), actions.onOpenCalendar)
                SettingsRow(Icons.Rounded.EmojiEvents, AppTheme.colors.xp, stringResource(R.string.game_achievements_title), stringResource(R.string.game_view_achievements), actions.onOpenAchievements)
            }

            SectionHeader(stringResource(R.string.daily_goal_card_title))
            SettingsGroup {
                SettingsRow(
                    Icons.Rounded.Flag, MaterialTheme.colorScheme.tertiary,
                    stringResource(R.string.daily_goal_dialog_title),
                    stringResource(R.string.settings_goal_value, String.format(Locale.getDefault(), "%.1f", goalHours)),
                    onClick = { showGoal = true }
                )
                SettingsRow(
                    Icons.Rounded.NotificationsActive, MaterialTheme.colorScheme.secondary,
                    stringResource(R.string.settings_goal_reminder), stringResource(R.string.settings_goal_reminder_desc),
                    onClick = {
                        reminders = !reminders
                        StudyGoalManager.setReminderEnabled(context, reminders)
                    },
                    trailing = {
                        Switch(checked = reminders, onCheckedChange = {
                            reminders = it
                            StudyGoalManager.setReminderEnabled(context, it)
                        })
                    }
                )
            }

            SectionHeader(stringResource(R.string.modern_menu_section_appearance))
            val modes = listOf(
                Triple(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM, R.string.menu_theme_system, Icons.Rounded.PhoneAndroid),
                Triple(AppCompatDelegate.MODE_NIGHT_NO, R.string.menu_theme_light, Icons.Rounded.LightMode),
                Triple(AppCompatDelegate.MODE_NIGHT_YES, R.string.menu_theme_dark, Icons.Rounded.DarkMode)
            )
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                modes.forEachIndexed { i, (mode, label, icon) ->
                    SegmentedButton(
                        selected = themeMode == mode,
                        onClick = {
                            themeMode = mode
                            ThemePrefs.set(context, mode)
                        },
                        shape = SegmentedButtonDefaults.itemShape(i, modes.size),
                        icon = { Icon(icon, null) }
                    ) { Text(stringResource(label)) }
                }
            }

            SectionHeader(stringResource(R.string.modern_menu_section_backup))
            SettingsGroup {
                SettingsRow(Icons.Rounded.FileDownload, AppTheme.colors.success, stringResource(R.string.menu_export), stringResource(R.string.modern_menu_export_desc), actions.onExportJson)
                SettingsRow(Icons.Rounded.TableChart, AppTheme.colors.success, stringResource(R.string.menu_export_csv), stringResource(R.string.modern_menu_export_csv_desc), actions.onExportCsv)
                SettingsRow(Icons.Rounded.FileUpload, AppTheme.colors.info, stringResource(R.string.menu_import), stringResource(R.string.modern_menu_import_desc), actions.onImport)
            }

            SectionHeader(stringResource(R.string.modern_menu_section_about))
            SettingsGroup {
                SettingsRow(Icons.Rounded.SystemUpdate, MaterialTheme.colorScheme.primary, stringResource(R.string.menu_check_update), stringResource(R.string.modern_menu_update_desc), actions.onCheckUpdates)
                SettingsRow(Icons.Rounded.Info, MaterialTheme.colorScheme.onSurfaceVariant, stringResource(R.string.menu_about), "v${BuildConfig.VERSION_NAME}", onClick = { showAbout = true })
            }
        }
    }

    if (showGoal) {
        GoalDialog(goalHours, onDismiss = { showGoal = false }) { hours ->
            goalHours = hours
            StudyGoalManager.setTargetHours(context, hours)
            showGoal = false
        }
    }
    if (showAbout) {
        AlertDialog(
            onDismissRequest = { showAbout = false },
            confirmButton = { TextButton(onClick = { showAbout = false }) { Text(stringResource(R.string.ok)) } },
            title = { Text(stringResource(R.string.app_name)) },
            text = { Text(stringResource(R.string.about_message, BuildConfig.VERSION_NAME)) }
        )
    }
}

/** Diálogo para elegir la meta diaria de estudio. */
@Composable
fun GoalDialog(current: Float, onDismiss: () -> Unit, onSave: (Float) -> Unit) {
    val values = listOf(0.5f, 1f, 1.5f, 2f, 2.5f, 3f, 4f)
    var selected by remember { mutableFloatStateOf(values.minBy { kotlin.math.abs(it - current) }) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.daily_goal_dialog_title)) },
        text = {
            Column {
                values.forEach { v ->
                    Row(
                        Modifier.fillMaxWidth()
                            .selectable(selected = selected == v, role = Role.RadioButton) { selected = v }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = selected == v, onClick = null)
                        Text(
                            stringResource(R.string.settings_goal_option, String.format(Locale.getDefault(), "%.1f", v), (v * 60).toInt()),
                            modifier = Modifier.padding(start = 12.dp)
                        )
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onSave(selected) }) { Text(stringResource(R.string.save)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } }
    )
}

@Composable
private fun SettingsGroup(content: @Composable () -> Unit) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    ) { Column(Modifier.padding(vertical = 6.dp)) { content() } }
}

@Composable
private fun SettingsRow(
    icon: ImageVector,
    tint: androidx.compose.ui.graphics.Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconBadge(icon, tint)
        Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        trailing?.invoke()
    }
}

