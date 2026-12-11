package com.nothing.glassdock.widgets.focus

import java.util.Locale

enum class FocusPreset(
    val label: String,
    val focusMinutes: Int,
    val breakMinutes: Int
) {
    CLASSIC_25("25M FOCUS", 25, 5),
    DEEP_45("45M DEEP", 45, 10),
    SPRINT_15("15M SPRINT", 15, 3)
}

enum class FocusPhase(val label: String) {
    FOCUS("FOCUS"),
    BREAK("BREAK")
}

data class FocusTimerState(
    val preset: FocusPreset = FocusPreset.CLASSIC_25,
    val phase: FocusPhase = FocusPhase.FOCUS,
    val isRunning: Boolean = false,
    val endElapsedMs: Long = 0L,
    val remainingPausedMs: Long = FocusPreset.CLASSIC_25.focusMinutes * 60_000L,
    val completedSessions: Int = 0
)

/**
 * Pure state machine for the Dot Focus Pomodoro widget.
 * Keeps timer transitions deterministic and free of Android dependencies for JVM unit testing.
 */
object FocusEngine {

    fun phaseDurationMs(preset: FocusPreset, phase: FocusPhase): Long {
        val mins = if (phase == FocusPhase.FOCUS) preset.focusMinutes else preset.breakMinutes
        return mins * 60_000L
    }

    fun remainingMs(state: FocusTimerState, nowElapsedMs: Long): Long {
        if (!state.isRunning) {
            return state.remainingPausedMs.coerceAtLeast(0L)
        }
        return (state.endElapsedMs - nowElapsedMs).coerceAtLeast(0L)
    }

    fun progressFraction(state: FocusTimerState, nowElapsedMs: Long): Float {
        val total = phaseDurationMs(state.preset, state.phase).coerceAtLeast(1L)
        val remaining = remainingMs(state, nowElapsedMs).coerceIn(0L, total)
        return ((total - remaining).toFloat() / total.toFloat()).coerceIn(0f, 1f)
    }

    fun syncIfExpired(state: FocusTimerState, nowElapsedMs: Long): FocusTimerState {
        if (!state.isRunning || nowElapsedMs < state.endElapsedMs) {
            return state
        }
        val nextPhase = if (state.phase == FocusPhase.FOCUS) FocusPhase.BREAK else FocusPhase.FOCUS
        val addedSessions = if (state.phase == FocusPhase.FOCUS) 1 else 0
        return state.copy(
            phase = nextPhase,
            isRunning = false,
            endElapsedMs = 0L,
            remainingPausedMs = phaseDurationMs(state.preset, nextPhase),
            completedSessions = state.completedSessions + addedSessions
        )
    }

    fun toggle(state: FocusTimerState, nowElapsedMs: Long): FocusTimerState {
        val synced = syncIfExpired(state, nowElapsedMs)
        return if (synced.isRunning) {
            val left = remainingMs(synced, nowElapsedMs)
            synced.copy(
                isRunning = false,
                endElapsedMs = 0L,
                remainingPausedMs = left
            )
        } else {
            val dur = synced.remainingPausedMs.takeIf { it > 0L }
                ?: phaseDurationMs(synced.preset, synced.phase)
            synced.copy(
                isRunning = true,
                endElapsedMs = nowElapsedMs + dur,
                remainingPausedMs = dur
            )
        }
    }

    fun reset(state: FocusTimerState): FocusTimerState {
        return state.copy(
            isRunning = false,
            endElapsedMs = 0L,
            remainingPausedMs = phaseDurationMs(state.preset, state.phase)
        )
    }

    fun switchPhase(state: FocusTimerState, phase: FocusPhase): FocusTimerState {
        return state.copy(
            phase = phase,
            isRunning = false,
            endElapsedMs = 0L,
            remainingPausedMs = phaseDurationMs(state.preset, phase)
        )
    }

    fun cyclePreset(state: FocusTimerState): FocusTimerState {
        val presets = FocusPreset.values()
        val nextPreset = presets[(state.preset.ordinal + 1) % presets.size]
        return state.copy(
            preset = nextPreset,
            phase = FocusPhase.FOCUS,
            isRunning = false,
            endElapsedMs = 0L,
            remainingPausedMs = phaseDurationMs(nextPreset, FocusPhase.FOCUS)
        )
    }

    fun formatMmSs(ms: Long): String {
        val totalSecs = ((ms.coerceAtLeast(0L) + 999L) / 1000L).toInt()
        val mins = totalSecs / 60
        val secs = totalSecs % 60
        return String.format(Locale.ENGLISH, "%02d:%02d", mins, secs)
    }
}
