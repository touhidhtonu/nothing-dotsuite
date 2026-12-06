package com.nothing.glassdock.core

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import java.io.File
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Renders an iPhone-style frosted glass dock background with optional blurred wallpaper backing,
 * multi-stop glass sheen, and a crisp 1px specular border.
 */
object GlassRenderer {

    fun renderDockBackground(
        context: Context,
        style: GlassStyle,
        opacityPercent: Int,
        cornerRadiusDp: Int,
        blurRadius: Int,
        wallpaperFile: File? = null,
        widthPx: Int = 960,
        heightPx: Int = 220
    ): Bitmap {
        val w = widthPx.coerceIn(320, 1400)
        val h = heightPx.coerceIn(120, 420)
        val output = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)

        val density = context.resources.displayMetrics.density
        val radiusPx = min(h / 2f, cornerRadiusDp * density * (w / 960f).coerceAtLeast(0.85f))
        val rect = RectF(2f, 2f, w - 2f, h - 2f)

        val clipPath = Path().apply {
            addRoundRect(rect, radiusPx, radiusPx, Path.Direction.CW)
        }

        canvas.save()
        canvas.clipPath(clipPath)

        // 1. Optional cropped & blurred wallpaper strip if user selected one
        if (wallpaperFile != null && wallpaperFile.exists()) {
            val raw = BitmapFactory.decodeFile(wallpaperFile.absolutePath)
            if (raw != null) {
                val scaled = Bitmap.createScaledBitmap(raw, w, h, true)
                val blurred = stackBlur(scaled, blurRadius)
                canvas.drawBitmap(blurred, 0f, 0f, null)
                if (scaled !== raw) scaled.recycle()
                if (blurred !== scaled) blurred.recycle()
                raw.recycle()
            }
        }

        // 2. Shared liquid-glass sheen, micro-dots, and specular border
        drawGlassLayersAndBorder(canvas, rect, radiusPx, style, opacityPercent, density)

        return output
    }

    /**
     * Bakes an iPhone-style frosted glass dock pill directly onto the bottom of a full-screen
     * wallpaper bitmap with minimal memory allocations.
     */
    fun renderWallpaperWithGlassDock(
        context: Context,
        baseWallpaper: Bitmap,
        style: GlassStyle,
        opacityPercent: Int,
        cornerRadiusDp: Int,
        blurRadius: Int,
        screenWidth: Int,
        screenHeight: Int,
        bottomOffsetPercent: Float,
        dockHeightPercent: Float,
        sideMarginPercent: Float
    ): Bitmap {
        val w = screenWidth.coerceIn(360, 1440)
        val h = screenHeight.coerceIn(640, 3200)

        val output = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)

        // Direct center-crop draw (zero intermediate full-screen Bitmap allocation)
        val targetAspect = w.toFloat() / h.toFloat()
        val srcAspect = baseWallpaper.width.toFloat() / baseWallpaper.height.toFloat()
        val srcRect = if (srcAspect > targetAspect) {
            val cropW = (baseWallpaper.height * targetAspect).toInt()
            val left = ((baseWallpaper.width - cropW) / 2).coerceAtLeast(0)
            Rect(left, 0, left + cropW, baseWallpaper.height)
        } else {
            val cropH = (baseWallpaper.width / targetAspect).toInt()
            val top = ((baseWallpaper.height - cropH) / 2).coerceAtLeast(0)
            Rect(0, top, baseWallpaper.width, top + cropH)
        }
        val dstRect = Rect(0, 0, w, h)
        canvas.drawBitmap(baseWallpaper, srcRect, dstRect, Paint(Paint.FILTER_BITMAP_FLAG))

        val marginX = (w * (sideMarginPercent / 100f)).toInt()
        val dockW = (w - marginX * 2).coerceAtLeast(180)
        val dockH = (h * (dockHeightPercent / 100f)).toInt().coerceIn(48, 360)
        val bottomMargin = (h * (bottomOffsetPercent / 100f)).toInt()
        val dockTop = (h - bottomMargin - dockH).coerceAtLeast(0)
        val dockLeft = marginX

        // Downscale by 3x before StackBlur -> ~9x faster & smoother frosted diffusion
        val smallW = (dockW / 3).coerceAtLeast(80)
        val smallH = (dockH / 3).coerceAtLeast(24)
        val small = Bitmap.createBitmap(smallW, smallH, Bitmap.Config.ARGB_8888)
        Canvas(small).drawBitmap(
            output,
            Rect(dockLeft, dockTop, dockLeft + dockW, dockTop + dockH),
            Rect(0, 0, smallW, smallH),
            Paint(Paint.FILTER_BITMAP_FLAG)
        )
        val blurredSmall = stackBlur(small, (blurRadius * 0.75f).toInt().coerceAtLeast(1))
        if (blurredSmall !== small) small.recycle()

        val density = context.resources.displayMetrics.density
        val radiusPx = min(dockH / 2f, cornerRadiusDp * density * (w / 1080f))
        val rect = RectF(
            dockLeft.toFloat(),
            dockTop.toFloat(),
            (dockLeft + dockW).toFloat(),
            (dockTop + dockH).toFloat()
        )

        val clipPath = Path().apply {
            addRoundRect(rect, radiusPx, radiusPx, Path.Direction.CW)
        }

        canvas.save()
        canvas.clipPath(clipPath)
        canvas.drawBitmap(
            blurredSmall,
            Rect(0, 0, blurredSmall.width, blurredSmall.height),
            rect,
            Paint(Paint.FILTER_BITMAP_FLAG)
        )
        blurredSmall.recycle()

        drawGlassLayersAndBorder(canvas, rect, radiusPx, style, opacityPercent, density)

        return output
    }

    private fun drawGlassLayersAndBorder(
        canvas: Canvas,
        rect: RectF,
        radiusPx: Float,
        style: GlassStyle,
        opacityPercent: Int,
        density: Float
    ) {
        val h = rect.height()
        val alphaFactor = opacityPercent / 100f
        val (topColor, midColor, bottomColor, borderTop, borderBottom) = when (style) {
            GlassStyle.LIGHT_FROST -> FiveColors(
                Color.argb((alphaFactor * 185).toInt().coerceIn(24, 235), 255, 255, 255),
                Color.argb((alphaFactor * 125).toInt().coerceIn(16, 200), 240, 244, 252),
                Color.argb((alphaFactor * 145).toInt().coerceIn(18, 215), 225, 232, 245),
                Color.argb(205, 255, 255, 255),
                Color.argb(75, 255, 255, 255)
            )
            GlassStyle.DARK_FROST -> FiveColors(
                Color.argb((alphaFactor * 205).toInt().coerceIn(30, 242), 44, 44, 52),
                Color.argb((alphaFactor * 185).toInt().coerceIn(26, 235), 22, 22, 27),
                Color.argb((alphaFactor * 220).toInt().coerceIn(34, 246), 14, 14, 18),
                Color.argb(140, 255, 255, 255),
                Color.argb(40, 255, 255, 255)
            )
            GlassStyle.ULTRA_CLEAR -> FiveColors(
                Color.argb((alphaFactor * 105).toInt().coerceIn(14, 165), 255, 255, 255),
                Color.argb((alphaFactor * 55).toInt().coerceIn(8, 120), 245, 248, 255),
                Color.argb((alphaFactor * 85).toInt().coerceIn(10, 145), 235, 240, 250),
                Color.argb(180, 255, 255, 255),
                Color.argb(55, 255, 255, 255)
            )
            GlassStyle.NOTHING_FROST -> FiveColors(
                Color.argb((alphaFactor * 210).toInt().coerceIn(36, 242), 30, 30, 36),
                Color.argb((alphaFactor * 195).toInt().coerceIn(30, 238), 16, 16, 20),
                Color.argb((alphaFactor * 225).toInt().coerceIn(40, 248), 10, 10, 13),
                Color.argb(150, 255, 255, 255),
                Color.argb(45, 255, 255, 255)
            )
        }

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, rect.top, 0f, rect.bottom,
                intArrayOf(topColor, midColor, bottomColor),
                floatArrayOf(0f, 0.48f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(rect, fillPaint)

        if (style == GlassStyle.NOTHING_FROST) {
            drawMicroDotPattern(canvas, rect, density)
        }

        val highlightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, rect.top, 0f, rect.top + h * 0.34f,
                Color.argb(68, 255, 255, 255),
                Color.TRANSPARENT,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(rect.left, rect.top, rect.right, rect.top + h * 0.34f, highlightPaint)

        val bottomGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, rect.bottom - h * 0.22f, 0f, rect.bottom,
                Color.TRANSPARENT,
                Color.argb(28, 255, 255, 255),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(rect.left, rect.bottom - h * 0.22f, rect.right, rect.bottom, bottomGlowPaint)

        canvas.restore()

        val strokeWidth = max(2f, density * 1.15f)
        val borderRect = RectF(
            rect.left + strokeWidth / 2f,
            rect.top + strokeWidth / 2f,
            rect.right - strokeWidth / 2f,
            rect.bottom - strokeWidth / 2f
        )
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.style = Paint.Style.STROKE
            this.strokeWidth = strokeWidth
            shader = LinearGradient(
                0f, borderRect.top, 0f, borderRect.bottom,
                borderTop, borderBottom, Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(borderRect, radiusPx, radiusPx, borderPaint)
    }

    fun drawableToBitmap(drawable: Drawable, sizePx: Int = 144): Bitmap {
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            return Bitmap.createScaledBitmap(drawable.bitmap, sizePx, sizePx, true)
        }
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bitmap
    }

    private data class FiveColors(val a: Int, val b: Int, val c: Int, val d: Int, val e: Int)

    private fun drawMicroDotPattern(canvas: Canvas, rect: RectF, density: Float) {
        val step = max(14f, density * 7f)
        val dotR = max(1.1f, density * 0.55f)
        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(18, 255, 255, 255)
        }
        var y = rect.top + step * 0.5f
        while (y < rect.bottom) {
            var x = rect.left + step * 0.5f
            while (x < rect.right) {
                canvas.drawCircle(x, y, dotR, dotPaint)
                x += step
            }
            y += step
        }
    }

    /**
     * Fast in-memory StackBlur for frosted wallpaper backgrounds.
     */
    private fun stackBlur(sentBitmap: Bitmap, radius: Int): Bitmap {
        if (radius < 1) return sentBitmap
        val bitmap = sentBitmap.copy(Bitmap.Config.ARGB_8888, true)
        val w = bitmap.width
        val h = bitmap.height
        val pix = IntArray(w * h)
        bitmap.getPixels(pix, 0, w, 0, 0, w, h)

        val wm = w - 1
        val hm = h - 1
        val wh = w * h
        val div = radius + radius + 1

        val r = IntArray(wh)
        val g = IntArray(wh)
        val b = IntArray(wh)
        var rsum: Int
        var gsum: Int
        var bsum: Int
        var x: Int
        var y: Int
        var i: Int
        var p: Int
        var yp: Int
        var yi: Int
        var yw: Int
        val vmin = IntArray(max(w, h))

        var divsum = (div + 1) shr 1
        divsum *= divsum
        val dv = IntArray(256 * divsum)
        i = 0
        while (i < 256 * divsum) {
            dv[i] = i / divsum
            i++
        }

        yi = 0
        yw = 0

        val stack = Array(div) { IntArray(3) }
        var stackpointer: Int
        var stackstart: Int
        var sir: IntArray
        var rbs: Int
        val r1 = radius + 1
        var routsum: Int
        var goutsum: Int
        var boutsum: Int
        var rinsum: Int
        var ginsum: Int
        var binsum: Int

        y = 0
        while (y < h) {
            bsum = 0; gsum = 0; rsum = 0
            boutsum = 0; goutsum = 0; routsum = 0
            binsum = 0; ginsum = 0; rinsum = 0
            i = -radius
            while (i <= radius) {
                p = pix[yi + min(wm, max(i, 0))]
                sir = stack[i + radius]
                sir[0] = (p and 0xff0000) shr 16
                sir[1] = (p and 0x00ff00) shr 8
                sir[2] = p and 0x0000ff
                rbs = r1 - abs(i)
                rsum += sir[0] * rbs
                gsum += sir[1] * rbs
                bsum += sir[2] * rbs
                if (i > 0) {
                    rinsum += sir[0]; ginsum += sir[1]; binsum += sir[2]
                } else {
                    routsum += sir[0]; goutsum += sir[1]; boutsum += sir[2]
                }
                i++
            }
            stackpointer = radius

            x = 0
            while (x < w) {
                r[yi] = dv[rsum]
                g[yi] = dv[gsum]
                b[yi] = dv[bsum]

                rsum -= routsum; gsum -= goutsum; bsum -= boutsum
                stackstart = stackpointer - radius + div
                sir = stack[stackstart % div]
                routsum -= sir[0]; goutsum -= sir[1]; boutsum -= sir[2]

                if (y == 0) vmin[x] = min(x + radius + 1, wm)
                p = pix[yw + vmin[x]]
                sir[0] = (p and 0xff0000) shr 16
                sir[1] = (p and 0x00ff00) shr 8
                sir[2] = p and 0x0000ff

                rinsum += sir[0]; ginsum += sir[1]; binsum += sir[2]
                rsum += rinsum; gsum += ginsum; bsum += binsum

                stackpointer = (stackpointer + 1) % div
                sir = stack[stackpointer % div]
                routsum += sir[0]; goutsum += sir[1]; boutsum += sir[2]
                rinsum -= sir[0]; ginsum -= sir[1]; binsum -= sir[2]
                yi++
                x++
            }
            yw += w
            y++
        }

        x = 0
        while (x < w) {
            bsum = 0; gsum = 0; rsum = 0
            boutsum = 0; goutsum = 0; routsum = 0
            binsum = 0; ginsum = 0; rinsum = 0
            yp = -radius * w
            i = -radius
            while (i <= radius) {
                yi = max(0, yp) + x
                sir = stack[i + radius]
                sir[0] = r[yi]; sir[1] = g[yi]; sir[2] = b[yi]
                rbs = r1 - abs(i)
                rsum += r[yi] * rbs
                gsum += g[yi] * rbs
                bsum += b[yi] * rbs
                if (i > 0) {
                    rinsum += sir[0]; ginsum += sir[1]; binsum += sir[2]
                } else {
                    routsum += sir[0]; goutsum += sir[1]; boutsum += sir[2]
                }
                if (i < hm) yp += w
                i++
            }
            yi = x
            stackpointer = radius
            y = 0
            while (y < h) {
                pix[yi] = (-0x1000000 and pix[yi]) or (dv[rsum] shl 16) or (dv[gsum] shl 8) or dv[bsum]
                rsum -= routsum; gsum -= goutsum; bsum -= boutsum
                stackstart = stackpointer - radius + div
                sir = stack[stackstart % div]
                routsum -= sir[0]; goutsum -= sir[1]; boutsum -= sir[2]
                if (x == 0) vmin[y] = min(y + r1, hm) * w
                p = x + vmin[y]
                sir[0] = r[p]; sir[1] = g[p]; sir[2] = b[p]
                rinsum += sir[0]; ginsum += sir[1]; binsum += sir[2]
                rsum += rinsum; gsum += ginsum; bsum += binsum
                stackpointer = (stackpointer + 1) % div
                sir = stack[stackpointer]
                routsum += sir[0]; goutsum += sir[1]; boutsum += sir[2]
                rinsum -= sir[0]; ginsum -= sir[1]; binsum -= sir[2]
                yi += w
                y++
            }
            x++
        }

        bitmap.setPixels(pix, 0, w, 0, 0, w, h)
        return bitmap
    }
}
