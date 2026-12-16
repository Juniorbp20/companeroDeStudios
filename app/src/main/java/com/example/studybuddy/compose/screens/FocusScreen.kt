package com.example.studybuddy.compose.screens

import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.studybuddy.R
import com.example.studybuddy.compose.components.appChipColors
import com.example.studybuddy.compose.components.ProgressRing
import com.example.studybuddy.compose.components.pressBounce
import com.example.studybuddy.compose.components.rememberHaptics
import com.example.studybuddy.compose.components.rememberInteraction
import com.example.studybuddy.compose.theme.AppTheme
import com.example.studybuddy.focus.FocusConfig
import com.example.studybuddy.focus.FocusEvent
import com.example.studybuddy.focus.FocusMachine
import com.example.studybuddy.focus.FocusUiState
import com.example.studybuddy.focus.FocusViewModel
import com.example.studybuddy.notification.FocusAlarmReceiver
import com.example.studybuddy.ui.TaskViewModel
import com.example.studybuddy.util.AmbientSoundPlayer

@Composable
fun FocusRoute(
    taskVm: TaskViewModel,
    contentPadding: PaddingValues,
    autoStart: Boolean = false,
    onAutoStartConsumed: () -> Unit = {},
    vm: FocusViewModel = viewModel()
) {
    val context = LocalContext.current
    val haptics = rememberHaptics()
    val state by vm.state.collectAsState()
    val tasks by taskVm.allTasks.observeAsState(emptyList())
    var pickTask by remember { mutableStateOf(false) }
    var config by remember { mutableStateOf(false) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { vm.onResume() }
    LaunchedEffect(autoStart) {
        if (autoStart) {
            if (!vm.state.value.isRunning) vm.start()
            onAutoStartConsumed()
        }
    }
    val summary = cycleText(state)
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { vm.onStop(summary) }
    LaunchedEffect(vm) {
        vm.events.collect { e ->
            when (e) {
                is FocusEvent.FocusDone -> {
                    haptics.celebrate()
                    Toast.makeText(context, R.string.focus_completed_toast, Toast.LENGTH_LONG).show()
                }
                FocusEvent.BreakDone -> {
                    haptics.confirm()
                    Toast.makeText(context, R.string.focus_break_toast, Toast.LENGTH_LONG).show()
                }
                FocusEvent.PauseToChange -> Toast.makeText(context, R.string.focus_pause_to_change, Toast.LENGTH_SHORT).show()
            }
        }
    }

    FocusScreen(
        state = state,
        onToggle = { haptics.confirm(); vm.toggle() },
        onReset = { haptics.reject(); vm.reset() },
        onSkip = { haptics.tick(); vm.skip() },
        onPreset = { haptics.tick(); vm.applyConfig(it) },
        onAmbient = { haptics.tick(); vm.setAmbient(it) },
        onPickTask = { pickTask = true },
        onConfig = { if (state.isRunning) Toast.makeText(context, R.string.focus_pause_to_change, Toast.LENGTH_SHORT).show() else config = true },
        contentPadding = contentPadding
    )

    if (pickTask) {
        val pending = tasks.filter { !it.isCompleted }
        AlertDialog(
            onDismissRequest = { pickTask = false },
            title = { Text(stringResource(R.string.focus_linked_task_pick)) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    TextButton(onClick = { vm.linkTask(0, null); pickTask = false }) {
                        Text(stringResource(R.string.focus_linked_task_clear))
                    }
                    if (pending.isEmpty()) Text(stringResource(R.string.focus_linked_task_empty))
                    pending.forEach { t ->
                        TextButton(onClick = { vm.linkTask(t.id, t.title); pickTask = false }) {
                            Text(t.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { pickTask = false }) { Text(stringResource(R.string.cancel)) } }
        )
    }
    if (config) {
        FocusConfigDialog(
            initial = state.config,
            soundEnabled = state.soundEnabled,
            onDismiss = { config = false },
            onSave = { c, sound ->
                vm.applyConfig(c)
                vm.setSoundEnabled(sound)
                config = false
            }
        )
    }
}

@Composable
private fun cycleText(s: FocusUiState): String = when (s.mode) {
    FocusAlarmReceiver.MODE_SHORT_BREAK -> stringResource(R.string.focus_break_hint_short)
    FocusAlarmReceiver.MODE_LONG_BREAK -> stringResource(R.string.focus_break_hint_long)
    else -> stringResource(R.string.focus_cycle_indicator, FocusMachine.sessionNumber(s.completedCycles, s.config), s.config.cyclesBeforeLong)
}

@Composable
fun FocusScreen(
    state: FocusUiState,
    onToggle: () -> Unit,
    onReset: () -> Unit,
    onSkip: () -> Unit,
    onPreset: (FocusConfig) -> Unit,
    onAmbient: (AmbientSoundPlayer.Type) -> Unit,
    onPickTask: () -> Unit,
    onConfig: () -> Unit,
    contentPadding: PaddingValues
) {
    val modeColor by animateColorAsState(
        when (state.mode) {
            FocusAlarmReceiver.MODE_SHORT_BREAK -> AppTheme.colors.success
            FocusAlarmReceiver.MODE_LONG_BREAK -> MaterialTheme.colorScheme.tertiary
            else -> MaterialTheme.colorScheme.primary
        },
        label = "modeColor"
    )
    Column(
        Modifier.windowInsetsPadding(WindowInsets.statusBars).verticalScroll(rememberScrollState())
            .padding(bottom = contentPadding.calculateBottomPadding() + 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.nav_focus), style = MaterialTheme.typography.headlineLarge, modifier = Modifier.weight(1f))
            IconButton(onClick = onConfig) { Icon(Icons.Rounded.Tune, stringResource(R.string.focus_config_title)) }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(top = 8.dp)
        ) {
            items(
                listOf(
                    FocusConfig.CLASSIC to R.string.focus_preset_classic,
                    FocusConfig.DEEP to R.string.focus_preset_deep,
                    FocusConfig.SPRINT to R.string.focus_preset_sprint
                )
            ) { (cfg, label) ->
                FilterChip(
                    selected = state.config == cfg,
                    onClick = { onPreset(cfg) },
                    label = { Text(stringResource(label)) },
                    shape = RoundedCornerShape(50),
                    colors = appChipColors()
                )
            }
        }

        Spacer(Modifier.height(20.dp))
        AnimatedContent(
            targetState = state.mode,
            transitionSpec = { (fadeIn() + scaleIn(initialScale = 0.9f)) togetherWith (fadeOut() + scaleOut(targetScale = 1.1f)) },
            label = "mode"
        ) { mode ->
            Text(
                stringResource(
                    when (mode) {
                        FocusAlarmReceiver.MODE_SHORT_BREAK -> R.string.break_short_mode
                        FocusAlarmReceiver.MODE_LONG_BREAK -> R.string.break_long_mode
                        else -> R.string.focus_mode
                    }
                ),
                style = MaterialTheme.typography.titleLarge,
                color = modeColor
            )
        }
        Text(cycleText(state), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

        Spacer(Modifier.height(16.dp))
        ProgressRing(
            progress = state.progress,
            modifier = Modifier.size(280.dp),
            color = modeColor,
            trackColor = modeColor.copy(alpha = 0.15f),
            strokeWidth = 18.dp
        ) {
            Text(
                FocusMachine.format(state.remainingMillis),
                fontSize = 68.sp,
                fontWeight = FontWeight.Black,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        Spacer(Modifier.height(24.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            val tonal = IconButtonDefaults.filledTonalIconButtonColors(
                containerColor = modeColor.copy(alpha = 0.16f), contentColor = modeColor
            )
            FilledTonalIconButton(onClick = onReset, modifier = Modifier.size(56.dp), colors = tonal) {
                Icon(Icons.Rounded.Replay, stringResource(R.string.focus_reset))
            }
            val interaction = rememberInteraction()
            FilledIconButton(
                onClick = onToggle,
                interactionSource = interaction,
                modifier = Modifier.size(96.dp).pressBounce(interaction),
                shape = if (state.isRunning) RoundedCornerShape(32.dp) else CircleShape,
                colors = IconButtonDefaults.filledIconButtonColors(containerColor = modeColor, contentColor = Color.White)
            ) {
                AnimatedContent(
                    targetState = state.isRunning,
                    transitionSpec = { scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy)) togetherWith scaleOut() },
                    label = "toggle"
                ) { running ->
                    Icon(
                        if (running) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        stringResource(if (running) R.string.focus_pause else R.string.focus_start),
                        modifier = Modifier.size(48.dp)
                    )
                }
            }
            FilledTonalIconButton(onClick = onSkip, modifier = Modifier.size(56.dp), colors = tonal) {
                Icon(Icons.Rounded.SkipNext, stringResource(R.string.focus_skip))
            }
        }

        Spacer(Modifier.height(24.dp))
        Card(
            onClick = onPickTask,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
        ) {
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.PushPin, null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                    Text(stringResource(R.string.focus_linked_task_label), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    Text(
                        state.linkedTaskTitle ?: stringResource(R.string.focus_linked_task_none),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                    if (state.linkedTaskMinutes > 0) {
                        Text(stringResource(R.string.focus_task_minutes, state.linkedTaskMinutes), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                }
                Text(stringResource(R.string.focus_linked_task_change), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            }
        }

        Text(
            stringResource(R.string.focus_ambient_title),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth().padding(start = 20.dp, top = 16.dp, bottom = 6.dp)
        )
        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(
                listOf(
                    AmbientSoundPlayer.Type.NONE to R.string.focus_ambient_none,
                    AmbientSoundPlayer.Type.RAIN to R.string.focus_ambient_rain,
                    AmbientSoundPlayer.Type.WHITE to R.string.focus_ambient_white,
                    AmbientSoundPlayer.Type.BROWN to R.string.focus_ambient_brown
                )
            ) { (type, label) ->
                FilterChip(
                    selected = state.ambient == type,
                    onClick = { onAmbient(type) },
                    label = { Text(stringResource(label)) },
                    shape = RoundedCornerShape(50),
                    colors = appChipColors()
                )
            }
        }

        Text(
            stringResource(R.string.focus_sessions_label, state.sessionsToday, state.totalSessions),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.padding(top = 20.dp)
                .clip(RoundedCornerShape(50))
                .background(MaterialTheme.colorScheme.primaryContainer)
                .padding(horizontal = 16.dp, vertical = 8.dp)
        )
    }
}

/** Configuración de duraciones, ciclos y sonido de aviso. */
@Composable
fun FocusConfigDialog(initial: FocusConfig, soundEnabled: Boolean, onDismiss: () -> Unit, onSave: (FocusConfig, Boolean) -> Unit) {
    var work by remember { mutableStateOf(initial.workMinutes.toString()) }
    var short by remember { mutableStateOf(initial.shortBreakMinutes.toString()) }
    var long by remember { mutableStateOf(initial.longBreakMinutes.toString()) }
    var cycles by remember { mutableStateOf(initial.cyclesBeforeLong.toString()) }
    var sound by remember { mutableStateOf(soundEnabled) }
    fun num(v: String, d: Int, max: Int) = v.toIntOrNull()?.coerceIn(1, max) ?: d
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.focus_config_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    Triple(work, R.string.focus_work_label) { v: String -> work = v },
                    Triple(short, R.string.focus_short_break_label) { v: String -> short = v },
                    Triple(long, R.string.focus_long_break_label) { v: String -> long = v },
                    Triple(cycles, R.string.focus_cycles_label) { v: String -> cycles = v }
                ).forEach { (value, label, set) ->
                    OutlinedTextField(
                        value = value, onValueChange = { set(it.filter(Char::isDigit).take(3)) },
                        label = { Text(stringResource(label)) }, singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.focus_sound_alert), Modifier.weight(1f))
                    Switch(checked = sound, onCheckedChange = { sound = it })
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onSave(
                    FocusConfig(
                        num(work, initial.workMinutes, 180), num(short, initial.shortBreakMinutes, 180),
                        num(long, initial.longBreakMinutes, 180), num(cycles, initial.cyclesBeforeLong, 12)
                    ),
                    sound
                )
            }) { Text(stringResource(R.string.save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } }
    )
}
