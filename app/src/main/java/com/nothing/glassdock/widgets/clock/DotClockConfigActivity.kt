package com.nothing.glassdock.widgets.clock

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.FrameLayout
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
import com.google.android.material.materialswitch.MaterialSwitch
import com.google.android.material.slider.Slider
import com.nothing.glassdock.R
import com.nothing.glassdock.core.BaseGlassWidgetProvider
import com.nothing.glassdock.core.GlassBackgroundHelper
import com.nothing.glassdock.core.GlassStyle

class DotClockConfigActivity : AppCompatActivity() {

    private var appWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
    private var isConfigureLaunch = false
    private lateinit var config: DotClockConfig

    private lateinit var previewHolder: FrameLayout
    private lateinit var chipDesign: ChipGroup
    private lateinit var chipFormat: ChipGroup
    private lateinit var chipWeek: ChipGroup
    private lateinit var chipAccent: ChipGroup
    private lateinit var chipText: ChipGroup
    private lateinit var chipTap: ChipGroup
    private lateinit var chipStyle: ChipGroup

    private lateinit var switchSeconds: MaterialSwitch
    private lateinit var switchBattery: MaterialSwitch
    private lateinit var switchDate: MaterialSwitch

    private lateinit var sliderOpacity: Slider
    private lateinit var sliderRadius: Slider
    private lateinit var sliderBlur: Slider
    private lateinit var labelOpacity: TextView
    private lateinit var labelRadius: TextView
    private lateinit var labelBlur: TextView

    private val pickBgLauncher = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val ok = GlassBackgroundHelper.saveCroppedBackground(
                this, uri, DotClockPrefs.backgroundFile(this, appWidgetId), 0.35f
            )
            if (ok) {
                refreshLivePreview()
            } else {
                Toast.makeText(this, "Failed to load image", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setResult(RESULT_CANCELED)
        setContentView(R.layout.activity_dot_clock_config)

        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }

        val rootScroll = findViewById<View>(R.id.clk_root_scroll)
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
            val ids = mgr.getAppWidgetIds(ComponentName(this, DotClockWidgetProvider::class.java))
            appWidgetId = if (ids.isNotEmpty()) ids[0] else 0
        }

        config = DotClockPrefs.load(this, appWidgetId)

        bindViews()
        syncUi()
        setupListeners()
        rebuildPreviewLayout()
    }

    private fun bindViews() {
        previewHolder = findViewById(R.id.clk_preview_holder)
        chipDesign = findViewById(R.id.clk_chip_design)
        chipFormat = findViewById(R.id.clk_chip_format)
        chipWeek = findViewById(R.id.clk_chip_week)
        chipAccent = findViewById(R.id.clk_chip_accent)
        chipText = findViewById(R.id.clk_chip_text)
        chipTap = findViewById(R.id.clk_chip_tap)
        chipStyle = findViewById(R.id.clk_chip_style)

        switchSeconds = findViewById(R.id.clk_switch_seconds)
        switchBattery = findViewById(R.id.clk_switch_battery)
        switchDate = findViewById(R.id.clk_switch_date)

        sliderOpacity = findViewById(R.id.clk_slider_opacity)
        sliderRadius = findViewById(R.id.clk_slider_radius)
        sliderBlur = findViewById(R.id.clk_slider_blur)
        labelOpacity = findViewById(R.id.clk_label_opacity)
        labelRadius = findViewById(R.id.clk_label_radius)
        labelBlur = findViewById(R.id.clk_label_blur)
    }

    private fun syncUi() {
        chipDesign.check(
            when (config.design) {
                ClockDesign.DIGITAL_SPLIT -> R.id.clk_design_split
                ClockDesign.DIGITAL_MINIMAL -> R.id.clk_design_minimal
                ClockDesign.ANALOG_MINIMAL -> R.id.clk_design_analog
                ClockDesign.ANALOG_HYBRID -> R.id.clk_design_hybrid
                ClockDesign.ANALOG_CALENDAR -> R.id.clk_design_calendar
            }
        )
        chipFormat.check(
            when (config.timeFormat) {
                ClockTimeFormat.AUTO -> R.id.clk_fmt_auto
                ClockTimeFormat.HOUR_12 -> R.id.clk_fmt_12
                ClockTimeFormat.HOUR_24 -> R.id.clk_fmt_24
            }
        )
        chipWeek.check(
            when (config.weekStart) {
                WeekStart.SUNDAY -> R.id.clk_week_sun
                WeekStart.MONDAY -> R.id.clk_week_mon
                WeekStart.SATURDAY -> R.id.clk_week_sat
            }
        )
        chipAccent.check(
            when (config.accent) {
                ClockAccent.NOTHING_RED -> R.id.clk_acc_red
                ClockAccent.PURE_WHITE -> R.id.clk_acc_white
                ClockAccent.AMBER -> R.id.clk_acc_amber
                ClockAccent.ICE_BLUE -> R.id.clk_acc_blue
                ClockAccent.MATRIX_GREEN -> R.id.clk_acc_green
            }
        )
        chipText.check(
            when (config.textMode) {
                ClockTextMode.AUTO -> R.id.clk_txt_auto
                ClockTextMode.LIGHT -> R.id.clk_txt_light
                ClockTextMode.DARK -> R.id.clk_txt_dark
            }
        )
        chipTap.check(
            when (config.tapAction) {
                ClockTapAction.OPEN_CLOCK -> R.id.clk_tap_clock
                ClockTapAction.OPEN_CALENDAR -> R.id.clk_tap_cal
                ClockTapAction.OPEN_SETTINGS -> R.id.clk_tap_cfg
            }
        )
        chipStyle.check(
            when (config.style) {
                GlassStyle.LIGHT_FROST -> R.id.clk_chip_light
                GlassStyle.DARK_FROST -> R.id.clk_chip_dark
                GlassStyle.ULTRA_CLEAR -> R.id.clk_chip_clear
                GlassStyle.NOTHING_FROST -> R.id.clk_chip_nothing
            }
        )

        switchSeconds.isChecked = config.showSeconds
        switchBattery.isChecked = config.showBattery
        switchDate.isChecked = config.showDate

        sliderOpacity.value = config.opacityPercent.toFloat().coerceIn(5f, 90f)
        sliderRadius.value = config.cornerRadiusDp.toFloat().coerceIn(6f, 40f)
        sliderBlur.value = config.blurRadius.toFloat().coerceIn(1f, 25f)
        labelOpacity.text = "${config.opacityPercent}%"
        labelRadius.text = "${config.cornerRadiusDp}dp"
        labelBlur.text = "${config.blurRadius}"
    }

    private fun setupListeners() {
        findViewById<View>(R.id.clk_btn_back).setOnClickListener { finish() }

        chipDesign.setOnCheckedStateChangeListener { _, checkedIds ->
            val checked = checkedIds.firstOrNull() ?: return@setOnCheckedStateChangeListener
            val design = when (checked) {
                R.id.clk_design_minimal -> ClockDesign.DIGITAL_MINIMAL
                R.id.clk_design_analog -> ClockDesign.ANALOG_MINIMAL
                R.id.clk_design_hybrid -> ClockDesign.ANALOG_HYBRID
                R.id.clk_design_calendar -> ClockDesign.ANALOG_CALENDAR
                else -> ClockDesign.DIGITAL_SPLIT
            }
            config = config.copy(design = design)
            rebuildPreviewLayout()
        }

        chipFormat.setOnCheckedStateChangeListener { _, checkedIds ->
            val checked = checkedIds.firstOrNull() ?: return@setOnCheckedStateChangeListener
            val fmt = when (checked) {
                R.id.clk_fmt_12 -> ClockTimeFormat.HOUR_12
                R.id.clk_fmt_24 -> ClockTimeFormat.HOUR_24
                else -> ClockTimeFormat.AUTO
            }
            config = config.copy(timeFormat = fmt)
            refreshLivePreview()
        }

        chipWeek.setOnCheckedStateChangeListener { _, checkedIds ->
            val checked = checkedIds.firstOrNull() ?: return@setOnCheckedStateChangeListener
            val week = when (checked) {
                R.id.clk_week_mon -> WeekStart.MONDAY
                R.id.clk_week_sat -> WeekStart.SATURDAY
                else -> WeekStart.SUNDAY
            }
            config = config.copy(weekStart = week)
            refreshLivePreview()
        }

        chipAccent.setOnCheckedStateChangeListener { _, checkedIds ->
            val checked = checkedIds.firstOrNull() ?: return@setOnCheckedStateChangeListener
            val accent = when (checked) {
                R.id.clk_acc_white -> ClockAccent.PURE_WHITE
                R.id.clk_acc_amber -> ClockAccent.AMBER
                R.id.clk_acc_blue -> ClockAccent.ICE_BLUE
                R.id.clk_acc_green -> ClockAccent.MATRIX_GREEN
                else -> ClockAccent.NOTHING_RED
            }
            config = config.copy(accent = accent)
            refreshLivePreview()
        }

        chipText.setOnCheckedStateChangeListener { _, checkedIds ->
            val checked = checkedIds.firstOrNull() ?: return@setOnCheckedStateChangeListener
            val mode = when (checked) {
                R.id.clk_txt_light -> ClockTextMode.LIGHT
                R.id.clk_txt_dark -> ClockTextMode.DARK
                else -> ClockTextMode.AUTO
            }
            config = config.copy(textMode = mode)
            refreshLivePreview()
        }

        chipTap.setOnCheckedStateChangeListener { _, checkedIds ->
            val checked = checkedIds.firstOrNull() ?: return@setOnCheckedStateChangeListener
            val tap = when (checked) {
                R.id.clk_tap_cal -> ClockTapAction.OPEN_CALENDAR
                R.id.clk_tap_cfg -> ClockTapAction.OPEN_SETTINGS
                else -> ClockTapAction.OPEN_CLOCK
            }
            config = config.copy(tapAction = tap)
        }

        switchSeconds.setOnCheckedChangeListener { _, isChecked ->
            config = config.copy(showSeconds = isChecked)
            refreshLivePreview()
        }
        switchBattery.setOnCheckedChangeListener { _, isChecked ->
            config = config.copy(showBattery = isChecked)
            refreshLivePreview()
        }
        switchDate.setOnCheckedChangeListener { _, isChecked ->
            config = config.copy(showDate = isChecked)
            refreshLivePreview()
        }

        chipStyle.setOnCheckedStateChangeListener { _, checkedIds ->
            val checked = checkedIds.firstOrNull() ?: return@setOnCheckedStateChangeListener
            val style = when (checked) {
                R.id.clk_chip_light -> GlassStyle.LIGHT_FROST
                R.id.clk_chip_dark -> GlassStyle.DARK_FROST
                R.id.clk_chip_clear -> GlassStyle.ULTRA_CLEAR
                else -> GlassStyle.NOTHING_FROST
            }
            config = config.copy(style = style)
            refreshLivePreview()
        }

        sliderOpacity.addOnChangeListener { _, value, fromUser ->
            if (!fromUser) return@addOnChangeListener
            config = config.copy(opacityPercent = value.toInt())
            labelOpacity.text = "${config.opacityPercent}%"
            refreshLivePreview()
        }

        sliderRadius.addOnChangeListener { _, value, fromUser ->
            if (!fromUser) return@addOnChangeListener
            config = config.copy(cornerRadiusDp = value.toInt())
            labelRadius.text = "${config.cornerRadiusDp}dp"
            refreshLivePreview()
        }

        sliderBlur.addOnChangeListener { _, value, fromUser ->
            if (!fromUser) return@addOnChangeListener
            config = config.copy(blurRadius = value.toInt())
            labelBlur.text = "${config.blurRadius}"
            refreshLivePreview()
        }

        findViewById<MaterialButton>(R.id.clk_btn_bg_image).setOnClickListener {
            pickBgLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        }
        findViewById<MaterialButton>(R.id.clk_btn_bg_reset).setOnClickListener {
            DotClockPrefs.backgroundFile(this, appWidgetId).delete()
            refreshLivePreview()
            Toast.makeText(this, "Background reset", Toast.LENGTH_SHORT).show()
        }

        findViewById<MaterialButton>(R.id.clk_btn_save).setOnClickListener {
            saveAndApply()
        }
    }

    private fun refreshLivePreview() {
        DotClockBinder.bindPreviewView(this, previewHolder, config, appWidgetId)
    }

    private fun rebuildPreviewLayout() {
        previewHolder.removeAllViews()
        LayoutInflater.from(this).inflate(config.design.layoutRes, previewHolder, true)
        refreshLivePreview()
    }

    private fun saveAndApply() {
        DotClockPrefs.save(this, appWidgetId, config)
        val mgr = AppWidgetManager.getInstance(this)

        if (isConfigureLaunch) {
            DotClockWidgetProvider.updateWidget(this, mgr, appWidgetId)
            val resultValue = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            setResult(RESULT_OK, resultValue)
            finish()
            return
        }

        val existingIds = mgr.getAppWidgetIds(ComponentName(this, DotClockWidgetProvider::class.java))
        if (existingIds.isNotEmpty()) {
            existingIds.forEach { id ->
                DotClockPrefs.save(this, id, config)
                DotClockWidgetProvider.updateWidget(this, mgr, id)
            }
            Toast.makeText(this, "Dot Glass Clock updated!", Toast.LENGTH_SHORT).show()
            finish()
        } else if (BaseGlassWidgetProvider.requestPinWithPreview(
                context = this,
                providerClass = DotClockWidgetProvider::class.java,
                previewViews = DotClockWidgetProvider.buildPreviewRemoteViews(this, appWidgetId)
            )
        ) {
            // Pin confirmation dialog opened with live RemoteViews preview
        } else {
            Toast.makeText(
                this,
                "Saved! Long-press home screen -> Widgets -> DotSuite -> Dot Glass Clock",
                Toast.LENGTH_LONG
            ).show()
        }
    }
}
