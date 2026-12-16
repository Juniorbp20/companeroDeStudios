package com.example.studybuddy

import com.example.studybuddy.focus.FocusConfig
import com.example.studybuddy.focus.FocusMachine
import com.example.studybuddy.notification.FocusAlarmReceiver.Companion.MODE_FOCUS
import com.example.studybuddy.notification.FocusAlarmReceiver.Companion.MODE_LONG_BREAK
import com.example.studybuddy.notification.FocusAlarmReceiver.Companion.MODE_SHORT_BREAK
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FocusMachineTest {
    private val cfg = FocusConfig.CLASSIC

    @Test
    fun focusGoesToShortBreakAndRecords() {
        val t = FocusMachine.next(MODE_FOCUS, 0, cfg, userSkipped = false)
        assertEquals(MODE_SHORT_BREAK, t.nextMode)
        assertEquals(1, t.completedCycles)
        assertTrue(t.recordSession)
        assertFalse(t.longBreak)
    }

    @Test
    fun fourthFocusGoesToLongBreakAndResetsCycles() {
        val t = FocusMachine.next(MODE_FOCUS, 3, cfg, userSkipped = false)
        assertEquals(MODE_LONG_BREAK, t.nextMode)
        assertEquals(0, t.completedCycles)
        assertTrue(t.longBreak)
    }

    @Test
    fun skippingFocusDoesNotRecord() {
        assertFalse(FocusMachine.next(MODE_FOCUS, 0, cfg, userSkipped = true).recordSession)
    }

    @Test
    fun breakReturnsToFocus() {
        val t = FocusMachine.next(MODE_LONG_BREAK, 0, cfg, userSkipped = false)
        assertEquals(MODE_FOCUS, t.nextMode)
        assertFalse(t.recordSession)
    }

    @Test
    fun durationsAndFormat() {
        assertEquals(25 * 60_000L, cfg.durationMillis(MODE_FOCUS))
        assertEquals(15 * 60_000L, cfg.durationMillis(MODE_LONG_BREAK))
        assertEquals("25:00", FocusMachine.format(25 * 60_000L))
        assertEquals("00:01", FocusMachine.format(200))
        assertEquals(2, FocusMachine.sessionNumber(5, cfg))
    }
}
