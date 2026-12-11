package com.nothing.glassdock.core

import com.nothing.glassdock.widgets.clock.ClockTextMode
import org.junit.Assert.assertEquals
import org.junit.Test

class GlassContrastResolverTest {

    @Test
    fun resolveContrast_adaptsToLightAndDarkFrostInAutoMode() {
        assertEquals(
            GlassContrastResolver.DARK_PRIMARY,
            GlassContrastResolver.resolvePrimary(ClockTextMode.AUTO, GlassStyle.LIGHT_FROST)
        )
        assertEquals(
            GlassContrastResolver.LIGHT_PRIMARY,
            GlassContrastResolver.resolvePrimary(ClockTextMode.AUTO, GlassStyle.NOTHING_FROST)
        )
    }

    @Test
    fun resolveContrast_honorsExplicitOverrides() {
        assertEquals(
            GlassContrastResolver.LIGHT_SECONDARY,
            GlassContrastResolver.resolveSecondary(ClockTextMode.LIGHT, GlassStyle.LIGHT_FROST)
        )
        assertEquals(
            GlassContrastResolver.DARK_SECONDARY,
            GlassContrastResolver.resolveSecondary(ClockTextMode.DARK, GlassStyle.DARK_FROST)
        )
    }
}
