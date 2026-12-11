package com.nothing.glassdock.presets

/**
 * Pure Kotlin preset codec for exporting and importing DotSuite glass themes.
 * Zero Android dependencies so JVM unit tests verify round-trip serialization directly.
 */
data class DotSuitePreset(
    val styleName: String = "NOTHING_FROST",
    val opacityPercent: Int = 54,
    val cornerRadiusDp: Int = 28,
    val blurRadius: Int = 18,
    val accentName: String = "NOTHING_RED",
    val textModeName: String = "AUTO"
)

object PresetCodec {

    val builtInPresets: List<Pair<String, DotSuitePreset>> = listOf(
        "Nothing Frost Red" to DotSuitePreset("NOTHING_FROST", 54, 28, 18, "NOTHING_RED", "AUTO"),
        "Monochrome Dark" to DotSuitePreset("DARK_FROST", 66, 26, 20, "PURE_WHITE", "LIGHT"),
        "Editorial Light" to DotSuitePreset("LIGHT_FROST", 64, 28, 18, "AMBER", "DARK"),
        "Ultra Clear Ice" to DotSuitePreset("ULTRA_CLEAR", 26, 28, 16, "ICE_BLUE", "LIGHT")
    )

    fun encode(preset: DotSuitePreset): String {
        val op = preset.opacityPercent.coerceIn(5, 90)
        val rad = preset.cornerRadiusDp.coerceIn(6, 40)
        val bl = preset.blurRadius.coerceIn(1, 25)
        return """{"v":1,"style":"${preset.styleName}","opacity":$op,"radius":$rad,"blur":$bl,"accent":"${preset.accentName}","text":"${preset.textModeName}"}"""
    }

    fun decode(raw: String): DotSuitePreset? {
        val trimmed = raw.trim()
        if (!trimmed.startsWith("{") || !trimmed.endsWith("}")) return null

        fun strField(key: String): String? {
            val regex = Regex("\"$key\"\\s*:\\s*\"([A-Za-z0-9_]+)\"")
            return regex.find(trimmed)?.groupValues?.getOrNull(1)
        }

        fun intField(key: String): Int? {
            val regex = Regex("\"$key\"\\s*:\\s*(-?\\d+)")
            return regex.find(trimmed)?.groupValues?.getOrNull(1)?.toIntOrNull()
        }

        val style = strField("style") ?: return null
        val opacity = intField("opacity") ?: return null
        val radius = intField("radius") ?: return null
        val blur = intField("blur") ?: return null
        val accent = strField("accent") ?: "NOTHING_RED"
        val text = strField("text") ?: "AUTO"

        return DotSuitePreset(
            styleName = style,
            opacityPercent = opacity.coerceIn(5, 90),
            cornerRadiusDp = radius.coerceIn(6, 40),
            blurRadius = blur.coerceIn(1, 25),
            accentName = accent,
            textModeName = text
        )
    }
}
