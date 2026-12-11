package com.nothing.glassdock.presets

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class PresetCodecTest {

    @Test
    fun encodeAndDecode_roundTripsCleanly() {
        val input = DotSuitePreset(
            styleName = "LIGHT_FROST",
            opacityPercent = 65,
            cornerRadiusDp = 32,
            blurRadius = 20,
            accentName = "AMBER",
            textModeName = "DARK"
        )
        val encoded = PresetCodec.encode(input)
        val decoded = PresetCodec.decode(encoded)
        assertNotNull(decoded)
        assertEquals(input, decoded)
    }

    @Test
    fun decode_clampsOutOfBoundsAndRejectsInvalidJson() {
        assertNull(PresetCodec.decode("not json"))
        assertNull(PresetCodec.decode("""{"style":"NOTHING_FROST"}"""))

        val clamped = PresetCodec.decode(
            """{"v":1,"style":"ULTRA_CLEAR","opacity":200,"radius":1,"blur":99,"accent":"ICE_BLUE","text":"LIGHT"}"""
        )
        assertNotNull(clamped)
        assertEquals(90, clamped!!.opacityPercent)
        assertEquals(6, clamped.cornerRadiusDp)
        assertEquals(25, clamped.blurRadius)
    }
}
