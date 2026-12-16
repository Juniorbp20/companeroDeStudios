package com.example.studybuddy.compose

import com.example.studybuddy.compose.nav.Routes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RoutesTest {

    @Test fun tabsAndFocusStartAreAccepted() {
        Routes.TABS.forEach { assertEquals(it, Routes.fromExternal(it)) }
        assertEquals(Routes.FOCUS_START, Routes.fromExternal(Routes.FOCUS_START))
    }

    @Test fun taskRoutesAreAccepted() {
        assertEquals("task/7", Routes.fromExternal(Routes.taskDetail(7)))
    }

    @Test fun secondaryScreensAreAccepted() {
        listOf(Routes.STATS, Routes.CALENDAR, Routes.ACHIEVEMENTS, Routes.SETTINGS)
            .forEach { assertEquals(it, Routes.fromExternal(it)) }
    }

    @Test fun unknownOrNullIsRejected() {
        assertNull(Routes.fromExternal(null))
        assertNull(Routes.fromExternal("https://evil.example"))
        assertNull(Routes.fromExternal(Routes.ONBOARDING))
    }

    @Test fun builders() {
        assertEquals("task/3/edit", Routes.taskEdit(3))
        assertEquals("subject/5", Routes.subjectDetail(5))
    }
}
