package com.nothing.glassdock.core

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import java.io.File
import java.io.FileOutputStream

/**
 * Shared helper for saving/loading/clearing per-widget blurred background images.
 */
object GlassBackgroundHelper {

    fun bgFile(context: Context, keyPrefix: String, appWidgetId: Int): File {
        return File(context.filesDir, "${keyPrefix}_bg_$appWidgetId.png")
    }

    fun saveCroppedBackground(
        context: Context,
        uri: Uri,
        targetFile: File,
        aspectHeightRatio: Float = 0.25f
    ): Boolean {
        return runCatching {
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
            var sample = 1
            while (opts.outWidth / sample > 1080 || opts.outHeight / sample > 2400) {
                sample *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
            val full = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, decodeOpts)
            } ?: return false

            val cropH = (full.height * aspectHeightRatio).toInt().coerceIn(80, full.height)
            val cropY = ((full.height - cropH) / 2).coerceAtLeast(0)
            val cropped = Bitmap.createBitmap(full, 0, cropY, full.width, cropH)
            val scaled = Bitmap.createScaledBitmap(cropped, 480, (480 * aspectHeightRatio).toInt().coerceAtLeast(110), true)

            FileOutputStream(targetFile).use { out ->
                scaled.compress(Bitmap.CompressFormat.PNG, 90, out)
            }
            if (scaled !== cropped) scaled.recycle()
            if (cropped !== full) cropped.recycle()
            full.recycle()
            true
        }.getOrDefault(false)
    }
}
