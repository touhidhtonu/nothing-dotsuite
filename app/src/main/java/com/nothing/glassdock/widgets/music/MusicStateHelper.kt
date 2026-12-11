package com.nothing.glassdock.widgets.music

import java.util.Locale

data class TrackSnapshot(
    val title: String = "",
    val artist: String = "",
    val isPlaying: Boolean = false,
    val packageName: String = "",
    val updatedEpochMs: Long = 0L
)

/**
 * Pure formatting and equalizer helpers for the Music Bar widget.
 * Free of Android stubs so JVM unit tests validate text normalization and waveforms directly.
 */
object MusicStateHelper {

    fun truncateLabel(raw: String, maxChars: Int): String {
        val clean = raw.trim().replace(Regex("\\s+"), " ")
        if (clean.length <= maxChars) return clean
        if (maxChars <= 3) return clean.take(maxChars.coerceAtLeast(0))
        return clean.take(maxChars - 1) + "…"
    }

    fun resolveDisplayLines(
        snapshot: TrackSnapshot,
        audioManagerActive: Boolean,
        playerLabel: String = ""
    ): Triple<String, String, Boolean> {
        val active = snapshot.isPlaying || audioManagerActive
        val title = when {
            snapshot.title.isNotBlank() -> truncateLabel(snapshot.title, 26)
            active -> "AUDIO PLAYING"
            else -> "NOTHING AUDIO"
        }
        val cleanPlayer = playerLabel.trim().uppercase(Locale.ENGLISH)
        val artist = when {
            snapshot.artist.isNotBlank() -> truncateLabel(snapshot.artist, 28)
            active && cleanPlayer.isNotEmpty() -> "PLAYING ON ${truncateLabel(cleanPlayer, 18)}"
            active -> "MEDIA SESSION ACTIVE"
            cleanPlayer.isNotEmpty() -> "TAP TO OPEN ${truncateLabel(cleanPlayer, 16)}"
            else -> "TAP PLAY TO RESUME"
        }
        return Triple(title, artist, active)
    }

    fun buildEqualizerLevels(isPlaying: Boolean, barCount: Int = 10, seed: Int = 1): List<Float> {
        val count = barCount.coerceIn(4, 18)
        if (!isPlaying) {
            return List(count) { 0.18f }
        }
        val pattern = floatArrayOf(0.42f, 0.85f, 0.62f, 0.96f, 0.54f, 0.78f, 0.90f, 0.48f, 0.72f, 0.36f)
        val shift = ((seed % pattern.size) + pattern.size) % pattern.size
        return List(count) { idx ->
            pattern[(idx + shift) % pattern.size]
        }
    }
}
