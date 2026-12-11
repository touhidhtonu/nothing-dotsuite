package com.nothing.glassdock.widgets.focus

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.google.android.material.chip.ChipGroup
import com.nothing.glassdock.R
import com.nothing.glassdock.core.BaseGlassWidgetProvider
import com.nothing.glassdock.core.GlassAppearanceBinder
import com.nothing.glassdock.core.GlassBackgroundHelper
import com.nothing.glassdock.core.GlassRenderer
import java.util.Locale

class FocusConfigActivity : AppCompatActivity() {

    private var appWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
    private var isConfigureLaunch = false
    private lateinit var config: FocusConfig

    private val pickBgLauncher = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val ok = GlassBackgroundHelper.saveCroppedBackground(
                context = this,
                uri = uri,
                targetFile = FocusPrefs.backgroundFile(this, appWidgetId),
                aspectHeightRatio = 0.28f
            )
            if (ok) {
                refreshLivePreview()
                Toast.makeText(this, "Background applied!", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_focus_config)
        GlassAppearanceBinder.setupEdgeToEdgeScreen(this, R.id.foc_root_scroll, R.id.foc_btn_back)

        appWidgetId = intent.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        )
        isConfigureLaunch = appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID
        if (!isConfigureLaunch) {
            val ids = AppWidgetManager.getInstance(this)
                .getAppWidgetIds(ComponentName(this, FocusWidgetProvider::class.java))
            appWidgetId = ids.firstOrNull() ?: 0
        }

        config = FocusPrefs.loadConfig(this, appWidgetId)

        val chipPreset = findViewById<ChipGroup>(R.id.foc_chip_preset)
        chipPreset.check(
            when (config.defaultPreset) {
                FocusPreset.DEEP_45 -> R.id.foc_preset_45
                FocusPreset.SPRINT_15 -> R.id.foc_preset_15
                FocusPreset.CLASSIC_25 -> R.id.foc_preset_25
            }
        )
        chipPreset.setOnCheckedStateChangeListener { _, checkedIds ->
            val preset = when (checkedIds.firstOrNull()) {
                R.id.foc_preset_45 -> FocusPreset.DEEP_45
                R.id.foc_preset_15 -> FocusPreset.SPRINT_15
                else -> FocusPreset.CLASSIC_25
            }
            config = config.copy(defaultPreset = preset)
            val currentState = FocusPrefs.loadState(this, appWidgetId)
            if (!currentState.isRunning) {
                FocusPrefs.saveState(
                    this,
                    appWidgetId,
                    currentState.copy(
                        preset = preset,
                        phase = FocusPhase.FOCUS,
                        remainingPausedMs = FocusEngine.phaseDurationMs(preset, FocusPhase.FOCUS)
                    )
                )
            }
            refreshLivePreview()
        }

        GlassAppearanceBinder.bind(
            activity = this,
            initial = config.visual,
            pickBgLauncher = pickBgLauncher,
            onClearBackground = {
                FocusPrefs.backgroundFile(this, appWidgetId).delete()
                refreshLivePreview()
                Toast.makeText(this, "Background reset", Toast.LENGTH_SHORT).show()
            },
            onStateChanged = { visual ->
                config = config.copy(visual = visual)
                refreshLivePreview()
            }
        )

        findViewById<MaterialButton>(R.id.foc_btn_save).setOnClickListener {
            saveAndApply()
        }

        refreshLivePreview()
    }

    private fun refreshLivePreview() {
        val primary = config.visual.resolvedPrimaryTextColor()
        val secondary = config.visual.resolvedSecondaryTextColor()
        val accent = config.visual.accent.colorInt

        findViewById<ImageView>(R.id.focus_glass_bg)?.setImageBitmap(
            GlassRenderer.renderDockBackground(
                context = this,
                style = config.visual.style,
                opacityPercent = config.visual.opacityPercent,
                cornerRadiusDp = config.visual.cornerRadiusDp,
                blurRadius = config.visual.blurRadius,
                wallpaperFile = FocusPrefs.backgroundFile(this, appWidgetId),
                widthPx = 640,
                heightPx = 300
            )
        )

        findViewById<ImageView>(R.id.focus_dot_indicator)?.setColorFilter(accent)
        findViewById<TextView>(R.id.focus_phase_text)?.apply {
            text = "FOCUS · ${config.defaultPreset.focusMinutes}M"
            setTextColor(secondary)
        }
        findViewById<TextView>(R.id.focus_sessions_text)?.apply {
            val done = FocusPrefs.loadState(this@FocusConfigActivity, appWidgetId).completedSessions
            text = String.format(Locale.ENGLISH, "%02d DONE", done)
            setTextColor(accent)
        }
        findViewById<View>(R.id.focus_chrono)?.visibility = View.GONE
        findViewById<TextView>(R.id.focus_time_static)?.apply {
            visibility = View.VISIBLE
            text = FocusEngine.formatMmSs(config.defaultPreset.focusMinutes * 60_000L)
            setTextColor(primary)
        }
        findViewById<ImageView>(R.id.focus_dots_img)?.setImageBitmap(
            FocusRenderer.renderDotProgressStrip(
                fraction = 0.35f,
                accentColor = accent,
                primaryTextColor = primary
            )
        )
        findViewById<TextView>(R.id.focus_btn_toggle)?.apply {
            text = "▶ START"
            setTextColor(accent)
        }
        findViewById<TextView>(R.id.focus_btn_reset)?.setTextColor(primary)
        findViewById<TextView>(R.id.focus_btn_mode)?.apply {
            text = "⇄ ${config.defaultPreset.focusMinutes}M"
            setTextColor(secondary)
        }
    }

    private fun saveAndApply() {
        FocusPrefs.saveConfig(this, appWidgetId, config)
        val cur = FocusPrefs.loadState(this, appWidgetId)
        val updatedState = if (!cur.isRunning) {
            cur.copy(
                preset = config.defaultPreset,
                phase = FocusPhase.FOCUS,
                remainingPausedMs = FocusEngine.phaseDurationMs(config.defaultPreset, FocusPhase.FOCUS)
            )
        } else {
            cur
        }
        FocusPrefs.saveState(this, appWidgetId, updatedState)

        val mgr = AppWidgetManager.getInstance(this)
        if (isConfigureLaunch) {
            FocusWidgetProvider.syncAlarm(this, appWidgetId, updatedState)
            FocusWidgetProvider.updateWidget(this, mgr, appWidgetId)
            setResult(RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId))
            finish()
            return
        }

        val existingIds = mgr.getAppWidgetIds(ComponentName(this, FocusWidgetProvider::class.java))
        if (existingIds.isNotEmpty()) {
            existingIds.forEach { id ->
                FocusPrefs.saveConfig(this, id, config)
                val s = FocusPrefs.loadState(this, id)
                if (!s.isRunning) {
                    FocusPrefs.saveState(
                        this,
                        id,
                        s.copy(
                            preset = config.defaultPreset,
                            phase = FocusPhase.FOCUS,
                            remainingPausedMs = FocusEngine.phaseDurationMs(config.defaultPreset, FocusPhase.FOCUS)
                        )
                    )
                }
                FocusWidgetProvider.updateWidget(this, mgr, id)
            }
            Toast.makeText(this, "Dot Focus updated!", Toast.LENGTH_SHORT).show()
            finish()
        } else if (BaseGlassWidgetProvider.requestPinWithPreview(
                context = this,
                providerClass = FocusWidgetProvider::class.java,
                previewViews = FocusWidgetProvider.buildPreviewRemoteViews(this, appWidgetId)
            )
        ) {
            // Pin dialog opened with live RemoteViews preview
        } else {
            Toast.makeText(
                this,
                "Saved! Long-press home screen -> Widgets -> DotSuite -> Dot Focus",
                Toast.LENGTH_LONG
            ).show()
        }
    }
}
