package com.nothing.glassdock.widgets.weather

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import androidx.core.content.res.ResourcesCompat
import com.nothing.glassdock.R
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Renders Nothing-inspired dot-matrix weather glyphs + balanced atmospheric telemetry onto a Bitmap.
 * Scales top/bottom text safely so no labels overlap at narrower widget widths.
 */
object WeatherRenderer {

    private fun glyphMatrix(glyph: WeatherGlyph): Array<String> = when (glyph) {
        WeatherGlyph.CLEAR_DAY -> arrayOf(
            "....#....",
            ".#..#..#.",
            "...###...",
            "..#####..",
            "##.###.##",
            "..#####..",
            "...###...",
            ".#..#..#.",
            "....#...."
        )
        WeatherGlyph.CLEAR_NIGHT -> arrayOf(
            "....###..",
            "..#####..",
            ".####....",
            "####.....",
            "####.....",
            "####.....",
            ".####....",
            "..#####..",
            "....###.."
        )
        WeatherGlyph.PARTLY_CLOUDY -> arrayOf(
            "..#.#....",
            ".#####...",
            "..###....",
            "....###..",
            "..#######",
            ".########",
            "#########",
            ".#######.",
            "........."
        )
        WeatherGlyph.CLOUDY, WeatherGlyph.FOG -> arrayOf(
            ".........",
            "...###...",
            "..#####..",
            ".#######.",
            "#########",
            "#########",
            ".#######.",
            ".........",
            ".#.#.#.#."
        )
        WeatherGlyph.RAIN -> arrayOf(
            "...###...",
            "..#####..",
            ".#######.",
            "#########",
            ".#######.",
            ".........",
            ".#..#..#.",
            "#..#..#..",
            "........."
        )
        WeatherGlyph.STORM -> arrayOf(
            "...###...",
            "..#####..",
            ".#######.",
            "#########",
            "....##...",
            "...##....",
            "..####...",
            "....#....",
            "...#....."
        )
        WeatherGlyph.SNOW -> arrayOf(
            "...###...",
            "..#####..",
            ".#######.",
            "#########",
            ".........",
            ".#..#..#.",
            "..#...#..",
            ".#..#..#.",
            "........."
        )
    }

    fun renderWeatherBitmap(
        context: Context,
        config: WeatherConfig,
        snapshot: WeatherSnapshot,
        widthPx: Int = 640,
        heightPx: Int = 300
    ): Bitmap {
        val w = widthPx.coerceIn(360, 960)
        val h = heightPx.coerceIn(170, 520)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val ndot = runCatching { ResourcesCompat.getFont(context, R.font.ndot) }.getOrNull()
            ?: Typeface.MONOSPACE

        val primary = config.visual.resolvedPrimaryTextColor()
        val secondary = config.visual.resolvedSecondaryTextColor()
        val accent = config.visual.accent.colorInt

        val padX = w * 0.056f
        val usableW = w - padX * 2f

        val (glyph, conditionName) = WeatherEngine.mapWmoCode(snapshot.wmoCode, snapshot.isDay)
        val cityText = if (config.city == WeatherCity.CUSTOM) "CUSTOM" else config.city.label.uppercase(Locale.ENGLISH)
        val syncText = if (snapshot.isCached && snapshot.fetchedEpochMs > 0L) {
            SimpleDateFormat("HH:mm", Locale.ENGLISH).format(Date(snapshot.fetchedEpochMs))
        } else {
            "OFFLINE"
        }

        // Top Bar
        val topY = h * 0.165f
        val dotR = h * 0.02f
        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent }
        canvas.drawCircle(padX + dotR, topY - h * 0.025f, dotR, dotPaint)

        val cityPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primary
            typeface = ndot
            textSize = h * 0.075f
        }
        val syncPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = secondary
            typeface = ndot
            textSize = h * 0.065f
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText(cityText, padX + dotR * 2.9f, topY, cityPaint)
        canvas.drawText(syncText, w - padX - h * 0.09f, topY, syncPaint)

        // Left: 9x9 Dot-Matrix Glyph
        val glyphSize = minOf(h * 0.48f, w * 0.24f)
        val glyphLeft = padX + w * 0.01f
        val glyphTop = h * 0.27f
        val matrix = glyphMatrix(glyph)
        val cell = glyphSize / 9f
        val gRadius = cell * 0.36f
        val gAccentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent }
        val gPrimaryPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = primary }

        for (r in 0 until 9) {
            val rowStr = matrix[r]
            for (c in 0 until 9) {
                if (rowStr[c] == '#') {
                    val cx = glyphLeft + cell * (c + 0.5f)
                    val cy = glyphTop + cell * (r + 0.5f)
                    val useAccent = (glyph == WeatherGlyph.CLEAR_DAY || glyph == WeatherGlyph.STORM && r >= 4 || glyph == WeatherGlyph.RAIN && r >= 6)
                    canvas.drawCircle(cx, cy, gRadius, if (useAccent) gAccentPaint else gPrimaryPaint)
                }
            }
        }

        // Right: Temperature + Condition + Metrics
        val rightX = glyphLeft + glyphSize + w * 0.055f
        val rightMaxW = (w - padX) - rightX

        val tempStr = WeatherEngine.formatTemperature(snapshot.tempC, config.useFahrenheit)
        val tempPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primary
            typeface = ndot
            textSize = h * 0.34f
        }
        canvas.drawText(tempStr, rightX, h * 0.55f, tempPaint)

        val condPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accent
            typeface = ndot
        }
        var condScale = 1f
        while (condScale > 0.55f) {
            condPaint.textSize = h * 0.088f * condScale
            if (condPaint.measureText(conditionName) <= rightMaxW) break
            condScale -= 0.05f
        }
        canvas.drawText(conditionName, rightX, h * 0.69f, condPaint)

        val feelsStr = WeatherEngine.formatTemperature(snapshot.feelsLikeC, config.useFahrenheit)
        val metaLine = "FEELS $feelsStr · HUM ${snapshot.humidityPct}% · ${snapshot.windKmh.roundToInt()}KM/H"
        val metaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = secondary
            typeface = ndot
        }
        var metaScale = 1f
        while (metaScale > 0.52f) {
            metaPaint.textSize = h * 0.068f * metaScale
            if (metaPaint.measureText(metaLine) <= usableW) break
            metaScale -= 0.05f
        }
        canvas.drawText(metaLine, padX, h * 0.88f, metaPaint)

        return bmp
    }
}
