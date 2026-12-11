package com.nothing.glassdock.widgets.telemetry

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.google.android.material.chip.ChipGroup
import com.google.android.material.materialswitch.MaterialSwitch
import com.google.android.material.slider.Slider
import com.nothing.glassdock.R
import com.nothing.glassdock.core.BaseGlassWidgetProvider
import com.nothing.glassdock.core.GlassAppearanceBinder
import com.nothing.glassdock.core.GlassBackgroundHelper
import com.nothing.glassdock.core.GlassRenderer

class TelemetryConfigActivity : AppCompatActivity() {

    private var appWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
    private var isConfigureLaunch = false
    private lateinit var config: TelemetryConfig

    private val pickBgLauncher = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val ok = GlassBackgroundHelper.saveCroppedBackground(
                context = this,
                uri = uri,
                targetFile = TelemetryPrefs.backgroundFile(this, appWidgetId),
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
        setContentView(R.layout.activity_telemetry_config)
        GlassAppearanceBinder.setupEdgeToEdgeScreen(this, R.id.tel_root_scroll, R.id.tel_btn_back)

        appWidgetId = intent.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        )
        isConfigureLaunch = appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID
        if (!isConfigureLaunch) {
            val ids = AppWidgetManager.getInstance(this)
                .getAppWidgetIds(ComponentName(this, TelemetryWidgetProvider::class.java))
            appWidgetId = ids.firstOrNull() ?: 0
        }

        config = TelemetryPrefs.load(this, appWidgetId)

        val chipMode = findViewById<ChipGroup>(R.id.tel_chip_mode)
        chipMode.check(if (config.mode == TelemetryMode.COMPACT_2) R.id.tel_mode_2 else R.id.tel_mode_3)
        chipMode.setOnCheckedStateChangeListener { _, checkedIds ->
            val m = if (checkedIds.firstOrNull() == R.id.tel_mode_2) TelemetryMode.COMPACT_2 else TelemetryMode.FULL_3
            config = config.copy(mode = m)
            refreshLivePreview()
        }

        val switchF = findViewById<MaterialSwitch>(R.id.tel_switch_fahrenheit)
        switchF.isChecked = config.useFahrenheit
        switchF.setOnCheckedChangeListener { _, checked ->
            config = config.copy(useFahrenheit = checked)
            refreshLivePreview()
        }

        val sliderDots = findViewById<Slider>(R.id.tel_slider_dots)
        val labelDots = findViewById<TextView>(R.id.tel_label_dots)
        sliderDots.value = config.dotCount.toFloat().coerceIn(12f, 26f)
        labelDots.text = "${config.dotCount}"
        sliderDots.addOnChangeListener { _, value, fromUser ->
            if (!fromUser) return@addOnChangeListener
            val dots = value.toInt()
            labelDots.text = "$dots"
            config = config.copy(dotCount = dots)
            refreshLivePreview()
        }

        GlassAppearanceBinder.bind(
            activity = this,
            initial = config.visual,
            pickBgLauncher = pickBgLauncher,
            onClearBackground = {
                TelemetryPrefs.backgroundFile(this, appWidgetId).delete()
                refreshLivePreview()
                Toast.makeText(this, "Background reset", Toast.LENGTH_SHORT).show()
            },
            onStateChanged = { visual ->
                config = config.copy(visual = visual)
                refreshLivePreview()
            }
        )

        findViewById<MaterialButton>(R.id.tel_btn_save).setOnClickListener {
            saveAndApply()
        }

        refreshLivePreview()
    }

    private fun refreshLivePreview() {
        findViewById<ImageView>(R.id.tel_glass_bg)?.setImageBitmap(
            GlassRenderer.renderDockBackground(
                context = this,
                style = config.visual.style,
                opacityPercent = config.visual.opacityPercent,
                cornerRadiusDp = config.visual.cornerRadiusDp,
                blurRadius = config.visual.blurRadius,
                wallpaperFile = TelemetryPrefs.backgroundFile(this, appWidgetId),
                widthPx = 640,
                heightPx = 300
            )
        )
        findViewById<ImageView>(R.id.tel_content_img)?.setImageBitmap(
            TelemetryRenderer.renderTelemetryBitmap(
                context = this,
                config = config,
                widthPx = 640,
                heightPx = 300
            )
        )
        findViewById<ImageView>(R.id.tel_refresh_btn)?.setColorFilter(
            config.visual.resolvedSecondaryTextColor()
        )
    }

    private fun saveAndApply() {
        TelemetryPrefs.save(this, appWidgetId, config)
        val mgr = AppWidgetManager.getInstance(this)
        if (isConfigureLaunch) {
            TelemetryWidgetProvider.updateWidget(this, mgr, appWidgetId)
            setResult(RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId))
            finish()
            return
        }

        val existingIds = mgr.getAppWidgetIds(ComponentName(this, TelemetryWidgetProvider::class.java))
        if (existingIds.isNotEmpty()) {
            existingIds.forEach { id ->
                TelemetryPrefs.save(this, id, config)
                TelemetryWidgetProvider.updateWidget(this, mgr, id)
            }
            Toast.makeText(this, "Telemetry updated!", Toast.LENGTH_SHORT).show()
            finish()
        } else if (BaseGlassWidgetProvider.requestPinWithPreview(
                context = this,
                providerClass = TelemetryWidgetProvider::class.java,
                previewViews = TelemetryWidgetProvider.buildPreviewRemoteViews(this, appWidgetId)
            )
        ) {
            // Pin dialog opened
        } else {
            Toast.makeText(
                this,
                "Saved! Long-press home screen -> Widgets -> DotSuite -> System Telemetry",
                Toast.LENGTH_LONG
            ).show()
        }
    }
}
