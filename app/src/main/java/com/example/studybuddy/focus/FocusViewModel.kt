package com.example.studybuddy.focus

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.studybuddy.R
import com.example.studybuddy.notification.FocusAlarmHelper
import com.example.studybuddy.notification.FocusAlarmReceiver
import com.example.studybuddy.notification.NotificationHelper
import com.example.studybuddy.util.AmbientSoundPlayer
import com.example.studybuddy.util.FocusSessionStore
import com.example.studybuddy.util.PomodoroSoundPlayer
import com.example.studybuddy.util.StudyGoalManager
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class FocusUiState(
    val mode: Int = FocusAlarmReceiver.MODE_FOCUS,
    val config: FocusConfig = FocusConfig(),
    val remainingMillis: Long = config.durationMillis(mode),
    val isRunning: Boolean = false,
    val completedCycles: Int = 0,
    val sessionsToday: Int = 0,
    val totalSessions: Int = 0,
    val linkedTaskId: Int = 0,
    val linkedTaskTitle: String? = null,
    val linkedTaskMinutes: Int = 0,
    val ambient: AmbientSoundPlayer.Type = AmbientSoundPlayer.Type.NONE,
    val soundEnabled: Boolean = true
) {
    val totalMillis: Long get() = config.durationMillis(mode)
    val progress: Float get() = if (totalMillis > 0) 1f - remainingMillis / totalMillis.toFloat() else 0f
    val isFocus: Boolean get() = mode == FocusAlarmReceiver.MODE_FOCUS
    val canResume: Boolean get() = !isRunning && remainingMillis in 1 until totalMillis
}

sealed interface FocusEvent {
    data class FocusDone(val breakMinutes: Int, val longBreak: Boolean) : FocusEvent
    data object BreakDone : FocusEvent
    data object PauseToChange : FocusEvent
}

/**
 * Temporizador Pomodoro. Usa las mismas claves de "focus_prefs" que [FocusAlarmReceiver]
 * para que una sesión que termina en segundo plano se refleje al volver.
 */
class FocusViewModel(app: Application) : AndroidViewModel(app) {

    private val ctx: Context get() = getApplication()
    private val prefs = app.getSharedPreferences(FocusAlarmReceiver.PREFS_NAME, Context.MODE_PRIVATE)
    private val alarms = FocusAlarmHelper(app)
    private val notifications = NotificationHelper(app)

    private val _state = MutableStateFlow(FocusUiState())
    val state: StateFlow<FocusUiState> = _state.asStateFlow()

    private val _events = MutableSharedFlow<FocusEvent>(extraBufferCapacity = 4)
    val events: SharedFlow<FocusEvent> = _events.asSharedFlow()

    private var targetEnd = 0L
    private var ticker: Job? = null

    init {
        load()
    }

    /** Relee el estado guardado (p. ej. si la sesión terminó en segundo plano). */
    fun onResume() {
        notifications.cancelFocusOngoingNotification()
        notifications.cancelFocusCompletedNotification()
        load()
    }

    /** Al salir de la pantalla con el temporizador corriendo, muestra la notificación en curso. */
    fun onStop(summary: String) {
        val s = _state.value
        if (s.isRunning && s.remainingMillis > 0) {
            notifications.showFocusOngoingNotification(FocusMachine.format(s.remainingMillis), s.isFocus, summary)
        }
    }

    private fun load() {
        val config = FocusConfig(
            prefs.getInt(KEY_WORK, 25), prefs.getInt(KEY_SHORT, 5),
            prefs.getInt(KEY_LONG, 15), prefs.getInt(KEY_CYCLES, 4)
        )
        val mode = prefs.getInt(FocusAlarmReceiver.KEY_CURRENT_MODE, FocusAlarmReceiver.MODE_FOCUS)
        val cycles = prefs.getInt(FocusAlarmReceiver.KEY_COMPLETED_CYCLES, 0)
        val running = prefs.getBoolean(FocusAlarmReceiver.KEY_IS_RUNNING, false)
        targetEnd = prefs.getLong(FocusAlarmReceiver.KEY_TARGET_END_MILLIS, 0L)
        var remaining = prefs.getLong(FocusAlarmReceiver.KEY_REMAINING_MILLIS, config.durationMillis(mode))
        if (remaining <= 0) remaining = config.durationMillis(mode)
        _state.value = FocusUiState(
            mode = mode, config = config, remainingMillis = remaining, isRunning = false,
            completedCycles = cycles, ambient = AmbientSoundPlayer.getType(ctx),
            soundEnabled = PomodoroSoundPlayer.isSoundEnabled(ctx)
        ).withStats()
        if (running && targetEnd > 0) {
            val diff = targetEnd - System.currentTimeMillis()
            if (diff <= 0) finish(fromBackground = true)
            else {
                _state.update { it.copy(isRunning = true, remainingMillis = diff) }
                startTicker()
            }
        }
    }

    private fun FocusUiState.withStats(): FocusUiState {
        val linked = FocusSessionStore.getLinkedTaskId(ctx)
        return copy(
            sessionsToday = FocusSessionStore.sessionsToday(ctx),
            totalSessions = FocusSessionStore.totalSessions(ctx),
            linkedTaskId = linked,
            linkedTaskTitle = FocusSessionStore.getLinkedTaskTitle(ctx),
            linkedTaskMinutes = if (linked > 0) FocusSessionStore.taskMinutes(ctx, linked) else 0
        )
    }

    fun toggle() = if (_state.value.isRunning) pause() else start()

    fun start() {
        val s = _state.value
        targetEnd = System.currentTimeMillis() + s.remainingMillis
        _state.update { it.copy(isRunning = true) }
        save()
        val nextLong = (s.completedCycles + 1) >= s.config.cyclesBeforeLong
        alarms.scheduleFocusAlarm(
            targetEnd, s.mode,
            if (nextLong) s.config.longBreakMinutes else s.config.shortBreakMinutes,
            nextLong
        )
        updateAmbient()
        startTicker()
    }

    fun pause() {
        ticker?.cancel()
        targetEnd = 0L
        alarms.cancelFocusAlarm()
        notifications.cancelFocusOngoingNotification()
        _state.update { it.copy(isRunning = false) }
        updateAmbient()
        save()
    }

    fun reset() {
        pause()
        _state.update { it.copy(remainingMillis = it.totalMillis) }
        save()
    }

    fun skip() {
        if (_state.value.isRunning) pause()
        transition(userSkipped = true, notify = false)
    }

    /** Aplica una configuración (presets o diálogo). Solo con el temporizador en pausa. */
    fun applyConfig(config: FocusConfig): Boolean {
        if (_state.value.isRunning) {
            _events.tryEmit(FocusEvent.PauseToChange)
            return false
        }
        _state.update { it.copy(config = config, remainingMillis = config.durationMillis(it.mode)) }
        save()
        return true
    }

    fun setAmbient(type: AmbientSoundPlayer.Type) {
        AmbientSoundPlayer.setType(ctx, type)
        _state.update { it.copy(ambient = type) }
        updateAmbient()
    }

    fun setSoundEnabled(enabled: Boolean) {
        PomodoroSoundPlayer.setSoundEnabled(ctx, enabled)
        _state.update { it.copy(soundEnabled = enabled) }
    }

    fun linkTask(id: Int, title: String?) {
        if (id > 0) FocusSessionStore.setLinkedTask(ctx, id, title) else FocusSessionStore.clearLinkedTask(ctx)
        _state.update { it.withStats() }
    }

    private fun startTicker() {
        ticker?.cancel()
        ticker = viewModelScope.launch {
            while (isActive) {
                val left = targetEnd - System.currentTimeMillis()
                if (left <= 0) {
                    finish(fromBackground = false)
                    break
                }
                _state.update { it.copy(remainingMillis = left) }
                delay(250)
            }
        }
    }

    private fun finish(fromBackground: Boolean) {
        ticker?.cancel()
        alarms.cancelFocusAlarm()
        notifications.cancelFocusOngoingNotification()
        if (!fromBackground) PomodoroSoundPlayer.playSessionAlert(ctx, isFocusEnd = _state.value.isFocus)
        transition(userSkipped = false, notify = !fromBackground)
    }

    private fun transition(userSkipped: Boolean, notify: Boolean) {
        val s = _state.value
        val t = FocusMachine.next(s.mode, s.completedCycles, s.config, userSkipped)
        if (t.recordSession) {
            FocusSessionStore.recordSession(ctx)
            if (StudyGoalManager.isGoalMetToday(ctx)) notifications.cancelDailyGoalReminderNotification()
        }
        if (notify) {
            if (s.isFocus) {
                val breakMinutes = if (t.longBreak) s.config.longBreakMinutes else s.config.shortBreakMinutes
                notifications.showFocusCompletedNotification(breakMinutes, t.longBreak)
                _events.tryEmit(FocusEvent.FocusDone(breakMinutes, t.longBreak))
            } else {
                notifications.showBreakCompletedNotification()
                _events.tryEmit(FocusEvent.BreakDone)
            }
        }
        targetEnd = 0L
        _state.update {
            it.copy(
                mode = t.nextMode, completedCycles = t.completedCycles, isRunning = false,
                remainingMillis = it.config.durationMillis(t.nextMode)
            ).withStats()
        }
        updateAmbient()
        save()
    }

    /** El sonido ambiental solo suena durante un bloque de enfoque en marcha. */
    private fun updateAmbient() {
        val s = _state.value
        if (s.isRunning && s.isFocus && s.ambient != AmbientSoundPlayer.Type.NONE) AmbientSoundPlayer.start(s.ambient)
        else AmbientSoundPlayer.stop()
    }

    private fun save() {
        val s = _state.value
        prefs.edit()
            .putInt(KEY_WORK, s.config.workMinutes)
            .putInt(KEY_SHORT, s.config.shortBreakMinutes)
            .putInt(KEY_LONG, s.config.longBreakMinutes)
            .putInt(KEY_CYCLES, s.config.cyclesBeforeLong)
            .putInt(FocusAlarmReceiver.KEY_CURRENT_MODE, s.mode)
            .putInt(FocusAlarmReceiver.KEY_COMPLETED_CYCLES, s.completedCycles)
            .putBoolean(FocusAlarmReceiver.KEY_IS_RUNNING, s.isRunning)
            .putLong(FocusAlarmReceiver.KEY_TARGET_END_MILLIS, targetEnd)
            .putLong(FocusAlarmReceiver.KEY_REMAINING_MILLIS, s.remainingMillis)
            .apply()
    }

    override fun onCleared() {
        AmbientSoundPlayer.stop()
        ticker?.cancel()
    }

    companion object {
        private const val KEY_WORK = "work_minutes"
        private const val KEY_SHORT = "short_break_minutes"
        private const val KEY_LONG = "long_break_minutes"
        private const val KEY_CYCLES = "cycles_before_long"
    }
}
