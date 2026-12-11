package com.nothing.glassdock.widgets.progress

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.button.MaterialButton
import com.google.android.material.chip.ChipGroup
import com.google.android.material.slider.Slider
import com.nothing.glassdock.R
import com.nothing.glassdock.core.BaseGlassWidgetProvider
import com.nothing.glassdock.core.GlassBackgroundHelper
import com.nothing.glassdock.core.GlassRenderer
import com.nothing.glassdock.core.GlassStyle
import com.nothing.glassdock.widgets.clock.ClockAccent
import com.nothing.glassdock.widgets.clock.ClockTextMode

class ProgressConfigActivity : AppCompatActivity() {

    private var appWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
    private var isConfigureLaunch = false
    private lateinit var config: ProgressConfig

    private lateinit var previewBg: ImageView
    private lateinit var previewContent: ImageView
    private lateinit var chipMode: ChipGroup
    private lateinit var chipAccent: ChipGroup
    private lateinit var chipText: ChipGroup
    private lateinit var chipStyle: ChipGroup

    private lateinit var sliderDots: Slider
    private lateinit var sliderOpacity: Slider
    private lateinit var sliderRadius: Slider
    private lateinit var sliderBlur: Slider
    private lateinit var labelDots: TextView
    private lateinit var labelOpacity: TextView
    private lateinit var labelRadius: TextView
    private lateinit var labelBlur: TextView

    private val pickBgLauncher = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val ok = GlassBackgroundHelper.saveCroppedBackground(
                this, uri, ProgressPrefs.backgroundFile(this, appWidgetId), 0.25f
            )
            if (ok) {
                refreshPreview()
            } else {
                Toast.makeText(this, "Failed to load image", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setResult(RESULT_CANCELED)
        setContentView(R.layout.activity_progress_config)

        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }

        val rootScroll = findViewById<View>(R.id.prg_root_scroll)
        val baseTop = rootScroll.paddingTop
        val baseBottom = rootScroll.paddingBottom
        ViewCompat.setOnApplyWindowInsetsListener(rootScroll) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(view.paddingLeft, baseTop + bars.top, view.paddingRight, baseBottom + bars.bottom)
            insets
        }

        appWidgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        isConfigureLaunch = appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID
        if (!isConfigureLaunch) {
            val mgr = AppWidgetManager.getInstance(this)
            val ids = mgr.getAppWidgetIds(ComponentName(this, ProgressWidgetProvider::class.java))
            appWidgetId = if (ids.isNotEmpty()) ids[0] else 0
        }

        config = ProgressPrefs.load(this, appWidgetId)

        bindViews()
        syncUi()
        setupListeners()
        refreshPreview()
    }

    private fun bindViews() {
        previewBg = findViewById(R.id.progress_glass_bg)
        previewContent = findViewById(R.id.progress_content_img)
        chipMode = findViewById(R.id.prg_chip_mode)
        chipAccent = findViewById(R.id.prg_chip_accent)
        chipText = findViewById(R.id.prg_chip_text)
        chipStyle = findViewById(R.id.prg_chip_style)

        sliderDots = findViewById(R.id.prg_slider_dots)
        sliderOpacity = findViewById(R.id.prg_slider_opacity)
        sliderRadius = findViewById(R.id.prg_slider_radius)
        sliderBlur = findViewById(R.id.prg_slider_blur)

        labelDots = findViewById(R.id.prg_label_dots)
        labelOpacity = findViewById(R.id.prg_label_opacity)
        labelRadius = findViewById(R.id.prg_label_radius)
        labelBlur = findViewById(R.id.prg_label_blur)
    }

    private fun syncUi() {
        chipMode.check(
            when (config.mode) {
                ProgressMode.DAY_AND_YEAR -> R.id.prg_mode_both
                ProgressMode.DAY_ONLY -> R.id.prg_mode_day
                ProgressMode.MONTH_ONLY -> R.id.prg_mode_month
                ProgressMode.YEAR_ONLY -> R.id.prg_mode_year
            }
        )
        chipAccent.check(
            when (config.accent) {
                ClockAccent.AMBER -> R.id.prg_acc_amber
                ClockAccent.NOTHING_RED -> R.id.prg_acc_red
                ClockAccent.PURE_WHITE -> R.id.prg_acc_white
                ClockAccent.ICE_BLUE -> R.id.prg_acc_blue
                ClockAccent.MATRIX_GREEN -> R.id.prg_acc_green
            }
        )
        chipText.check(
            when (config.textMode) {
                ClockTextMode.AUTO -> R.id.prg_txt_auto
                ClockTextMode.LIGHT -> R.id.prg_txt_light
                ClockTextMode.DARK -> R.id.prg_txt_dark
            }
        )
        chipStyle.check(
            when (config.style) {
                GlassStyle.LIGHT_FROST -> R.id.prg_chip_light
                GlassStyle.DARK_FROST -> R.id.prg_chip_dark
                GlassStyle.ULTRA_CLEAR -> R.id.prg_chip_clear
                GlassStyle.NOTHING_FROST -> R.id.prg_chip_nothing
            }
        )

        sliderDots.value = config.dotCount.toFloat().coerceIn(12f, 28f)
        sliderOpacity.value = config.opacityPercent.toFloat().coerceIn(5f, 90f)
        sliderRadius.value = config.cornerRadiusDp.toFloat().coerceIn(6f, 40f)
        sliderBlur.value = config.blurRadius.toFloat().coerceIn(1f, 25f)

        labelDots.text = "${config.dotCount}"
        labelOpacity.text = "${config.opacityPercent}%"
        labelRadius.text = "${config.cornerRadiusDp}dp"
        labelBlur.text = "${config.blurRadius}"
    }

    private fun setupListeners() {
        findViewById<View>(R.id.prg_btn_back).setOnClickListener { finish() }

        chipMode.setOnCheckedStateChangeListener { _, checkedIds ->
            val checked = checkedIds.firstOrNull() ?: return@setOnCheckedStateChangeListener
            val mode = when (checked) {
                R.id.prg_mode_day -> ProgressMode.DAY_ONLY
                R.id.prg_mode_month -> ProgressMode.MONTH_ONLY
                R.id.prg_mode_year -> ProgressMode.YEAR_ONLY
                else -> ProgressMode.DAY_AND_YEAR
            }
            config = config.copy(mode = mode)
            refreshPreview()
        }

        chipAccent.setOnCheckedStateChangeListener { _, checkedIds ->
            val checked = checkedIds.firstOrNull() ?: return@setOnCheckedStateChangeListener
            val accent = when (checked) {
                R.id.prg_acc_amber -> ClockAccent.AMBER
                R.id.prg_acc_white -> ClockAccent.PURE_WHITE
                R.id.prg_acc_blue -> ClockAccent.ICE_BLUE
                R.id.prg_acc_green -> ClockAccent.MATRIX_GREEN
                else -> ClockAccent.NOTHING_RED
            }
            config = config.copy(accent = accent)
            refreshPreview()
        }

        chipText.setOnCheckedStateChangeListener { _, checkedIds ->
            val checked = checkedIds.firstOrNull() ?: return@setOnCheckedStateChangeListener
            val mode = when (checked) {
                R.id.prg_txt_light -> ClockTextMode.LIGHT
                R.id.prg_txt_dark -> ClockTextMode.DARK
                else -> ClockTextMode.AUTO
            }
            config = config.copy(textMode = mode)
            refreshPreview()
        }

        chipStyle.setOnCheckedStateChangeListener { _, checkedIds ->
            val checked = checkedIds.firstOrNull() ?: return@setOnCheckedStateChangeListener
            val style = when (checked) {
                R.id.prg_chip_light -> GlassStyle.LIGHT_FROST
                R.id.prg_chip_dark -> GlassStyle.DARK_FROST
                R.id.prg_chip_clear -> GlassStyle.ULTRA_CLEAR
                else -> GlassStyle.NOTHING_FROST
            }
            config = config.copy(style = style)
            refreshPreview()
        }

        sliderDots.addOnChangeListener { _, value, fromUser ->
            if (!fromUser) return@addOnChangeListener
            config = config.copy(dotCount = value.toInt())
            labelDots.text = "${config.dotCount}"
            refreshPreview()
        }

        sliderOpacity.addOnChangeListener { _, value, fromUser ->
            if (!fromUser) return@addOnChangeListener
            config = config.copy(opacityPercent = value.toInt())
            labelOpacity.text = "${config.opacityPercent}%"
            refreshPreview()
        }

        sliderRadius.addOnChangeListener { _, value, fromUser ->
            if (!fromUser) return@addOnChangeListener
            config = config.copy(cornerRadiusDp = value.toInt())
            labelRadius.text = "${config.cornerRadiusDp}dp"
            refreshPreview()
        }

        sliderBlur.addOnChangeListener { _, value, fromUser ->
            if (!fromUser) return@addOnChangeListener
            config = config.copy(blurRadius = value.toInt())
            labelBlur.text = "${config.blurRadius}"
            refreshPreview()
        }

        findViewById<MaterialButton>(R.id.prg_btn_bg_image).setOnClickListener {
            pickBgLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        }
        findViewById<MaterialButton>(R.id.prg_btn_bg_reset).setOnClickListener {
            ProgressPrefs.backgroundFile(this, appWidgetId).delete()
            refreshPreview()
            Toast.makeText(this, "Background reset", Toast.LENGTH_SHORT).show()
        }

        findViewById<MaterialButton>(R.id.prg_btn_save).setOnClickListener {
            saveAndApply()
        }
    }

    private fun refreshPreview() {
        previewBg.setImageBitmap(
            GlassRenderer.renderDockBackground(
                context = this,
                style = config.style,
                opacityPercent = config.opacityPercent,
                cornerRadiusDp = config.cornerRadiusDp,
                blurRadius = config.blurRadius,
                wallpaperFile = ProgressPrefs.backgroundFile(this, appWidgetId),
                widthPx = 640,
                heightPx = 220
            )
        )
        previewContent.setImageBitmap(
            ProgressRenderer.renderProgressBitmap(
                context = this,
                config = config,
                widthPx = 640,
                heightPx = 220
            )
        )
    }

    private fun saveAndApply() {
        ProgressPrefs.save(this, appWidgetId, config)
        val mgr = AppWidgetManager.getInstance(this)

        if (isConfigureLaunch) {
            ProgressWidgetProvider.updateWidget(this, mgr, appWidgetId)
            val resultValue = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            setResult(RESULT_OK, resultValue)
            finish()
            return
        }

        val existingIds = mgr.getAppWidgetIds(ComponentName(this, ProgressWidgetProvider::class.java))
        if (existingIds.isNotEmpty()) {
            existingIds.forEach { id ->
                ProgressPrefs.save(this, id, config)
                ProgressWidgetProvider.updateWidget(this, mgr, id)
            }
            Toast.makeText(this, "Dot Progress updated!", Toast.LENGTH_SHORT).show()
            finish()
        } else if (BaseGlassWidgetProvider.requestPinWithPreview(
                context = this,
                providerClass = ProgressWidgetProvider::class.java,
                previewViews = ProgressWidgetProvider.buildPreviewRemoteViews(this, appWidgetId)
            )
        ) {
            // Pin confirmation dialog opened with live RemoteViews preview
        } else {
            Toast.makeText(
                this,
                "Saved! Long-press home screen -> Widgets -> DotSuite -> Dot Progress",
                Toast.LENGTH_LONG
            ).show()
        }
    }
}
