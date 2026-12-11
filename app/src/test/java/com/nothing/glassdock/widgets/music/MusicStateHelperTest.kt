package com.nothing.glassdock.widgets.music

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MusicStateHelperTest {

    @Test
    fun resolveDisplayLines_handlesIdleActiveAndPlayerShortcut() {
        val empty = TrackSnapshot()
        val (titleIdle, subIdle, activeIdle) = MusicStateHelper.resolveDisplayLines(
            snapshot = empty,
            audioManagerActive = false,
            playerLabel = ""
        )
        assertEquals("NOTHING AUDIO", titleIdle)
        assertEquals("TAP PLAY TO RESUME", subIdle)
        assertEquals(false, activeIdle)

        val (titleShortcut, subShortcut, _) = MusicStateHelper.resolveDisplayLines(
            snapshot = empty,
            audioManagerActive = false,
            playerLabel = "Spotify"
        )
        assertEquals("NOTHING AUDIO", titleShortcut)
        assertEquals("TAP TO OPEN SPOTIFY", subShortcut)

        val (titlePlaying, subPlaying, activePlaying) = MusicStateHelper.resolveDisplayLines(
            snapshot = empty,
            audioManagerActive = true,
            playerLabel = "Spotify"
        )
        assertEquals("AUDIO PLAYING", titlePlaying)
        assertEquals("PLAYING ON SPOTIFY", subPlaying)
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
