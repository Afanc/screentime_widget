package com.example.screentimerbar

import org.junit.Assert.assertEquals
import org.junit.Test

class ScreenTimeIntervalsTest {
    @Test
    fun screenOffPlaybackDoesNotCount() {
        val changes = sequenceOf(
            ScreenStateChange(10, true),
            ScreenStateChange(20, false)
        )

        assertEquals(10L, screenOnMillis(0, 100, changes))
    }

    @Test
    fun intervalSpanningMidnightIsClippedToToday() {
        val changes = sequenceOf(
            ScreenStateChange(-10, true),
            ScreenStateChange(15, false)
        )

        assertEquals(15L, screenOnMillis(0, 100, changes))
    }

    @Test
    fun currentScreenOnIntervalEndsAtQueryTime() {
        val changes = sequenceOf(
            ScreenStateChange(30, true),
            ScreenStateChange(40, true)
        )

        assertEquals(70L, screenOnMillis(0, 100, changes))
    }
}
