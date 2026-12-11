package com.nothing.glassdock.widgets.music

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MusicStateHelperTest {

    @Test
    fun resolveDisplayLines_fallsBackGracefullyWithoutMetadata() {
        val empty = TrackSnapshot()
        val (titleIdle, subIdle, activeIdle) = MusicStateHelper.resolveDisplayLines(
            snapshot = empty,
            audioManagerActive = false,
            hasListenerAccess = false
        )
        assertEquals("NOTHING AUDIO", titleIdle)
        assertEquals("GRANT ACCESS FOR TRACK INFO", subIdle)
        assertEquals(false, activeIdle)

        val (titlePlaying, subPlaying, activePlaying) = MusicStateHelper.resolveDisplayLines(
            snapshot = empty,
            audioManagerActive = true,
            hasListenerAccess = true
        )
        assertEquals("AUDIO PLAYING", titlePlaying)
        assertEquals("MEDIA SESSION ACTIVE", subPlaying)
        assertEquals(true, activePlaying)
    }

    @Test
    fun truncateLabel_respectsMaxLength() {
        val longTitle = "A Very Long Track Name That Keeps Going Forever"
        val out = MusicStateHelper.truncateLabel(longTitle, 20)
        assertEquals(20, out.length)
        assertTrue(out.endsWith("…"))
    }

    @Test
    fun buildEqualizerLevels_idleVsPlaying() {
        val idle = MusicStateHelper.buildEqualizerLevels(isPlaying = false, barCount = 8)
        assertEquals(8, idle.size)
        assertTrue(idle.all { it < 0.25f })

        val active = MusicStateHelper.buildEqualizerLevels(isPlaying = true, barCount = 8, seed = 2)
        assertEquals(8, active.size)
        assertTrue(active.any { it > 0.7f })
    }
}
