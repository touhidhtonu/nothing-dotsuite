package com.nothing.glassdock.widgets.dock

import android.Manifest
import android.app.WallpaperManager
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.net.Uri
import android.os.Build
import android.os.Environment
import androidx.core.content.ContextCompat
import java.io.FileOutputStream

/**
 * Handles reading stock wallpapers, backing up originals before baking the glass dock,
 * URI decoding, and fallback gradient generation.
 */
object DockWallpaperHelper {

    fun hasWallpaperReadPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Environment.isExternalStorageManager()
        } else {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_EXTERNAL_STORAGE
            ) == PackageManager.PERMISSION_GRANTED
        }
    }

    fun readSystemWallpaper(context: Context): Bitmap? = runCatching {
        val wm = WallpaperManager.getInstance(context)
        val pfd = wm.getWallpaperFile(WallpaperManager.FLAG_SYSTEM)
        if (pfd != null) {
            pfd.use { fd -> BitmapFactory.decodeFileDescriptor(fd.fileDescriptor) }
        } else {
            val drawable = wm.wallpaperInfo?.loadThumbnail(context.packageManager) ?: wm.drawable
            if (drawable != null) {
                val w = drawable.intrinsicWidth.coerceIn(720, 1440)
                val h = drawable.intrinsicHeight.coerceIn(1280, 2880)
                val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(bmp)
                drawable.setBounds(0, 0, w, h)
                drawable.draw(canvas)
                bmp
            } else {
                null
            }
        }
    }.getOrNull()

    fun loadBitmapFromUri(context: Context, uri: Uri): Bitmap? = runCatching {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
        var sample = 1
        while (opts.outWidth / sample > 1440 || opts.outHeight / sample > 3000) {
            sample *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, decodeOpts) }
    }.getOrNull()

    fun saveOriginalBackup(context: Context, bmp: Bitmap) {
        runCatching {
            FileOutputStream(DockPrefs.originalStockWallpaperFile(context)).use { out ->
                bmp.compress(Bitmap.CompressFormat.PNG, 95, out)
            }
        }
    }

    fun saveCroppedDockBackground(context: Context, uri: Uri, appWidgetId: Int): Boolean = runCatching {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            val full = BitmapFactory.decodeStream(stream) ?: return@runCatching false
            val cropH = (full.height * 0.16f).toInt().coerceAtLeast(60)
            val cropY = (full.height - cropH - (full.height * 0.03f).toInt()).coerceAtLeast(0)
            val cropped = Bitmap.createBitmap(full, 0, cropY, full.width, cropH)
            val scaled = Bitmap.createScaledBitmap(cropped, 480, 110, true)
            FileOutputStream(DockPrefs.wallpaperFile(context, appWidgetId)).use { out ->
                scaled.compress(Bitmap.CompressFormat.PNG, 90, out)
            }
            if (scaled !== cropped) scaled.recycle()
            if (cropped !== full) cropped.recycle()
            full.recycle()
            true
        } ?: false
    }.getOrDefault(false)

    fun createFallbackGradientBitmap(width: Int, height: Int): Bitmap {
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val paint = Paint().apply {
            shader = LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                intArrayOf(
                    Color.parseColor("#141418"),
                    Color.parseColor("#23232A"),
                    Color.parseColor("#0A0A0D")
                ),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
        return bmp
    }
}
