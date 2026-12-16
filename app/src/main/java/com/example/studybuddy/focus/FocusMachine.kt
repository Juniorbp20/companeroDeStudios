package com.example.studybuddy.focus

import com.example.studybuddy.notification.FocusAlarmReceiver

/** Duraciones y ciclos configurados del Pomodoro. */
data class FocusConfig(
    val workMinutes: Int = 25,
    val shortBreakMinutes: Int = 5,
    val longBreakMinutes: Int = 15,
    val cyclesBeforeLong: Int = 4
) {
    fun durationMillis(mode: Int): Long = 60_000L * when (mode) {
        FocusAlarmReceiver.MODE_SHORT_BREAK -> shortBreakMinutes
        FocusAlarmReceiver.MODE_LONG_BREAK -> longBreakMinutes
        else -> workMinutes
    }

    companion object {
        val CLASSIC = FocusConfig(25, 5, 15, 4)
        val DEEP = FocusConfig(50, 10, 20, 4)
        val SPRINT = FocusConfig(15, 3, 10, 4)
    }
}

/** Resultado de pasar al siguiente intervalo. */
data class Transition(
    val nextMode: Int,
    val completedCycles: Int,
    /** True si se terminó (no se saltó) un bloque de enfoque y hay que registrar la sesión. */
    val recordSession: Boolean,
    /** Si el siguiente intervalo es un descanso largo. */
    val longBreak: Boolean
)

/** Lógica pura de transición entre enfoque y descansos (misma que tenía FocusActivity). */
object FocusMachine {
    fun next(mode: Int, completedCycles: Int, config: FocusConfig, userSkipped: Boolean): Transition {
        if (mode != FocusAlarmReceiver.MODE_FOCUS) {
            return Transition(FocusAlarmReceiver.MODE_FOCUS, completedCycles, recordSession = false, longBreak = false)
        }
        val cycles = completedCycles + 1
        val isLong = cycles >= config.cyclesBeforeLong
        return Transition(
            nextMode = if (isLong) FocusAlarmReceiver.MODE_LONG_BREAK else FocusAlarmReceiver.MODE_SHORT_BREAK,
            completedCycles = if (isLong) 0 else cycles,
            recordSession = !userSkipped,
            longBreak = isLong
        )
    }

    /** Número de sesión dentro del ciclo actual (1..cyclesBeforeLong). */
    fun sessionNumber(completedCycles: Int, config: FocusConfig): Int =
        (completedCycles % config.cyclesBeforeLong) + 1

    fun format(millis: Long): String {
        val total = (millis.coerceAtLeast(0) + 999) / 1000
        return "%02d:%02d".format(total / 60, total % 60)
    }
}
