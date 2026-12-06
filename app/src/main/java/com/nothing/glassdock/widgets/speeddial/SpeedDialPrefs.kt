package com.nothing.glassdock.widgets.speeddial

import android.content.Context
import com.nothing.glassdock.core.GlassBackgroundHelper
import com.nothing.glassdock.core.GlassStyle
import java.io.File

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
    val style: GlassStyle = GlassStyle.NOTHING_FROST,
    val opacityPercent: Int = 54,
    val cornerRadiusDp: Int = 28,
    val blurRadius: Int = 18
)

object SpeedDialPrefs {
    private const val PREFS_NAME = "dotsuite_speed_dial_prefs"
    const val CONTACT_COUNT = 3

    fun load(context: Context, appWidgetId: Int): SpeedDialConfig {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val effectiveId = if (appWidgetId != 0 && !prefs.contains("sd_${appWidgetId}_blood") && prefs.contains("sd_0_blood")) {
            0
        } else {
            appWidgetId
        }
        val prefix = "sd_${effectiveId}_"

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
            style = style,
            opacityPercent = prefs.getInt("${prefix}opacity", 54),
            cornerRadiusDp = prefs.getInt("${prefix}radius", 28),
            blurRadius = prefs.getInt("${prefix}blur", 18)
        )
    }

    fun save(context: Context, appWidgetId: Int, config: SpeedDialConfig) {
        val editor = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
        val prefix = "sd_${appWidgetId}_"
        editor.putString("${prefix}blood", config.bloodGroup.ifBlank { "O+" })
        editor.putString("${prefix}ice", config.emergencyNumber.ifBlank { "999" })
        editor.putString("${prefix}style", config.style.name)
        editor.putInt("${prefix}opacity", config.opacityPercent.coerceIn(5, 90))
        editor.putInt("${prefix}radius", config.cornerRadiusDp.coerceIn(6, 40))
        editor.putInt("${prefix}blur", config.blurRadius.coerceIn(1, 25))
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
        editor.remove("${prefix}opacity")
        editor.remove("${prefix}radius")
        editor.remove("${prefix}blur")
        (0 until CONTACT_COUNT).forEach { i ->
            editor.remove("${prefix}name_$i")
            editor.remove("${prefix}phone_$i")
        }
        editor.apply()
        backgroundFile(context, appWidgetId).delete()
    }

    fun backgroundFile(context: Context, appWidgetId: Int): File {
        return GlassBackgroundHelper.bgFile(context, "sd", appWidgetId)
    }
}
