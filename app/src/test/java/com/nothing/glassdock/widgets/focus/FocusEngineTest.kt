package com.nothing.glassdock.widgets.focus

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FocusEngineTest {

    @Test
    fun toggle_startsAndPausesPreservingRemainingTime() {
        val initial = FocusTimerState()
        val started = FocusEngine.toggle(initial, nowElapsedMs = 1_000L)
        assertTrue(started.isRunning)
        assertEquals(1_000L + 25 * 60_000L, started.endElapsedMs)

        val paused = FocusEngine.toggle(started, nowElapsedMs = 61_000L)
        assertFalse(paused.isRunning)
        assertEquals(24 * 60_000L, paused.remainingPausedMs)
        assertEquals("24:00", FocusEngine.formatMmSs(paused.remainingPausedMs))
    }

    @Test
    fun syncIfExpired_completesFocusAndTransitionsToBreak() {
        val started = FocusEngine.toggle(FocusTimerState(), nowElapsedMs = 0L)
        val completed = FocusEngine.syncIfExpired(started, nowElapsedMs = 25 * 60_000L)
        assertFalse(completed.isRunning)
        assertEquals(FocusPhase.BREAK, completed.phase)
        assertEquals(1, completed.completedSessions)
        assertEquals(5 * 60_000L, completed.remainingPausedMs)
        assertEquals("05:00", FocusEngine.formatMmSs(completed.remainingPausedMs))
    }

    @Test
    fun cyclePreset_cyclesAndResetsToFocus() {
        val s1 = FocusEngine.cyclePreset(FocusTimerState())
        assertEquals(FocusPreset.DEEP_45, s1.preset)
        assertEquals("45:00", FocusEngine.formatMmSs(s1.remainingPausedMs))

        val s2 = FocusEngine.cyclePreset(s1)
        assertEquals(FocusPreset.SPRINT_15, s2.preset)
        assertEquals("15:00", FocusEngine.formatMmSs(s2.remainingPausedMs))
    }
}
