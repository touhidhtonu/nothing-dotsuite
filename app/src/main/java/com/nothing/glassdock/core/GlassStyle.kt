package com.nothing.glassdock.core

import com.nothing.glassdock.widgets.clock.ClockTextMode

enum class GlassStyle {
    LIGHT_FROST,
    DARK_FROST,
    ULTRA_CLEAR,
    NOTHING_FROST
}

/**
 * Single source of truth for widget foreground text contrast across all DotSuite widgets.
 * Pure Kotlin so unit tests can verify light/dark frost contrast resolution cleanly.
 */
object GlassContrastResolver {
    const val LIGHT_PRIMARY: Int = 0xFFFFFFFF.toInt()
    const val DARK_PRIMARY: Int = 0xFF141418.toInt()
    const val LIGHT_SECONDARY: Int = 0xB8FFFFFF.toInt()
    const val DARK_SECONDARY: Int = 0xB0141418.toInt()

    fun isDarkForeground(textMode: ClockTextMode, style: GlassStyle): Boolean = when (textMode) {
        ClockTextMode.LIGHT -> false
        ClockTextMode.DARK -> true
        ClockTextMode.AUTO -> style == GlassStyle.LIGHT_FROST
    }

    fun resolvePrimary(textMode: ClockTextMode, style: GlassStyle): Int =
        if (isDarkForeground(textMode, style)) DARK_PRIMARY else LIGHT_PRIMARY

    fun resolveSecondary(textMode: ClockTextMode, style: GlassStyle): Int =
        if (isDarkForeground(textMode, style)) DARK_SECONDARY else LIGHT_SECONDARY
}
