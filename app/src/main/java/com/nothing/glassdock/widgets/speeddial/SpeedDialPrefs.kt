package com.nothing.glassdock.widgets.speeddial

import android.content.Context
import com.nothing.glassdock.core.GlassStyle

data class SpeedDialContact(
    val name: String,
    val phone: String
)

data class SpeedDialConfig(
    val bloodGroup: String = "O+",
    val emergencyNumber: String = "999",
    val contacts: List<SpeedDialContact> = listOf(
        SpeedDialContact("Family 1", ""),
        SpeedDialContact("Family 2", ""),
        SpeedDialContact("Close Friend", "")
    ),
    val style: GlassStyle = GlassStyle.NOTHING_FROST
)

object SpeedDialPrefs {
    private const val PREFS_NAME = "dotsuite_speed_dial_prefs"
    const val CONTACT_COUNT = 3

    fun load(context: Context, appWidgetId: Int): SpeedDialConfig {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val prefix = "sd_${appWidgetId}_"

        val contacts = (0 until CONTACT_COUNT).map { i ->
            val defaultName = when (i) {
                0 -> "Family 1"
                1 -> "Family 2"
                else -> "Close Friend"
            }
            SpeedDialContact(
                name = prefs.getString("${prefix}name_$i", defaultName) ?: defaultName,
                phone = prefs.getString("${prefix}phone_$i", "") ?: ""
            )
        }

        val styleName = prefs.getString("${prefix}style", GlassStyle.NOTHING_FROST.name)
            ?: GlassStyle.NOTHING_FROST.name
        val style = runCatching { GlassStyle.valueOf(styleName) }.getOrDefault(GlassStyle.NOTHING_FROST)

        return SpeedDialConfig(
            bloodGroup = prefs.getString("${prefix}blood", "O+") ?: "O+",
            emergencyNumber = prefs.getString("${prefix}ice", "999") ?: "999",
            contacts = contacts,
            style = style
        )
    }

    fun save(context: Context, appWidgetId: Int, config: SpeedDialConfig) {
        val editor = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
        val prefix = "sd_${appWidgetId}_"
        editor.putString("${prefix}blood", config.bloodGroup.ifBlank { "O+" })
        editor.putString("${prefix}ice", config.emergencyNumber.ifBlank { "999" })
        editor.putString("${prefix}style", config.style.name)
        config.contacts.take(CONTACT_COUNT).forEachIndexed { i, c ->
            editor.putString("${prefix}name_$i", c.name.trim())
            editor.putString("${prefix}phone_$i", c.phone.trim())
        }
        editor.apply()
    }

    fun delete(context: Context, appWidgetId: Int) {
        val editor = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
        val prefix = "sd_${appWidgetId}_"
        editor.remove("${prefix}blood")
        editor.remove("${prefix}ice")
        editor.remove("${prefix}style")
        (0 until CONTACT_COUNT).forEach { i ->
            editor.remove("${prefix}name_$i")
            editor.remove("${prefix}phone_$i")
        }
        editor.apply()
    }
}
