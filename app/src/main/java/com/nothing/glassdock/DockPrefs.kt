package com.nothing.glassdock

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.MediaStore
import java.io.File

enum class GlassStyle(val label: String) {
    LIGHT_FROST("iOS Light Glass"),
    DARK_FROST("iOS Dark Glass"),
    ULTRA_CLEAR("Ultra Clear"),
    NOTHING_FROST("Nothing Frost")
}

data class DockConfig(
    val slots: List<String?>,
    val style: GlassStyle,
    val opacityPercent: Int,
    val cornerRadiusDp: Int,
    val blurRadius: Int,
    val wpBottomPercent: Float = 3.2f,
    val wpHeightPercent: Float = 7.2f,
    val wpMarginPercent: Float = 4.5f
)

object DockPrefs {
    private const val PREFS_NAME = "nothing_glass_dock_prefs"
    const val SLOT_COUNT = 4

    fun load(context: Context, appWidgetId: Int): DockConfig {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val prefix = "w_${appWidgetId}_"
        val hasSaved = prefs.contains("${prefix}style")

        val slots = if (hasSaved) {
            (0 until SLOT_COUNT).map { idx ->
                prefs.getString("${prefix}slot_$idx", null)
            }
        } else {
            resolveDefaultApps(context)
        }

        val styleName = prefs.getString("${prefix}style", GlassStyle.LIGHT_FROST.name)
            ?: GlassStyle.LIGHT_FROST.name
        val style = runCatching { GlassStyle.valueOf(styleName) }.getOrDefault(GlassStyle.LIGHT_FROST)

        return DockConfig(
            slots = slots,
            style = style,
            opacityPercent = prefs.getInt("${prefix}opacity", 38),
            cornerRadiusDp = prefs.getInt("${prefix}radius", 28),
            blurRadius = prefs.getInt("${prefix}blur", 20),
            wpBottomPercent = prefs.getFloat("wp_bottom", 3.2f),
            wpHeightPercent = prefs.getFloat("wp_height", 7.2f),
            wpMarginPercent = prefs.getFloat("wp_margin", 4.5f)
        )
    }

    fun save(context: Context, appWidgetId: Int, config: DockConfig) {
        val editor = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
        val prefix = "w_${appWidgetId}_"
        config.slots.take(SLOT_COUNT).forEachIndexed { idx, pkg ->
            if (pkg.isNullOrBlank()) {
                editor.remove("${prefix}slot_$idx")
            } else {
                editor.putString("${prefix}slot_$idx", pkg)
            }
        }
        editor.putString("${prefix}style", config.style.name)
        editor.putInt("${prefix}opacity", config.opacityPercent.coerceIn(5, 90))
        editor.putInt("${prefix}radius", config.cornerRadiusDp.coerceIn(6, 40))
        editor.putInt("${prefix}blur", config.blurRadius.coerceIn(1, 25))
        editor.putFloat("wp_bottom", config.wpBottomPercent.coerceIn(1.0f, 12.0f))
        editor.putFloat("wp_height", config.wpHeightPercent.coerceIn(4.5f, 12.0f))
        editor.putFloat("wp_margin", config.wpMarginPercent.coerceIn(2.0f, 12.0f))
        editor.apply()
    }

    fun delete(context: Context, appWidgetId: Int) {
        val editor = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
        val prefix = "w_${appWidgetId}_"
        (0 until SLOT_COUNT).forEach { editor.remove("${prefix}slot_$it") }
        editor.remove("${prefix}style")
        editor.remove("${prefix}opacity")
        editor.remove("${prefix}radius")
        editor.remove("${prefix}blur")
        editor.apply()
        wallpaperFile(context, appWidgetId).delete()
    }

    fun wallpaperFile(context: Context, appWidgetId: Int): File {
        return File(context.filesDir, "dock_bg_$appWidgetId.png")
    }

    /** Clean un-baked wallpaper backup so re-editing never stacks two glass docks. */
    fun originalStockWallpaperFile(context: Context): File {
        return File(context.filesDir, "original_stock_wallpaper.png")
    }

    /**
     * Resolves Phone, Messages, Browser, and Camera on the user's device as initial defaults.
     */
    fun resolveDefaultApps(context: Context): List<String?> {
        val pm = context.packageManager
        val intents = listOf(
            Intent(Intent.ACTION_DIAL),
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_MESSAGING),
            Intent(Intent.ACTION_VIEW, Uri.parse("https://example.com")),
            Intent(MediaStore.ACTION_IMAGE_CAPTURE)
        )
        return intents.map { intent ->
            val resolved = pm.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
            val pkg = resolved?.activityInfo?.packageName
            if (pkg != null && pm.getLaunchIntentForPackage(pkg) != null) pkg else null
        }
    }
}
