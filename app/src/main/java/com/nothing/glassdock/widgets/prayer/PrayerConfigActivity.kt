package com.nothing.glassdock.widgets.prayer

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.EditText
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
import com.google.android.material.materialswitch.MaterialSwitch
import com.google.android.material.slider.Slider
import com.nothing.glassdock.R
import com.nothing.glassdock.core.BaseGlassWidgetProvider
import com.nothing.glassdock.core.GlassBackgroundHelper
import com.nothing.glassdock.core.GlassRenderer
import com.nothing.glassdock.core.GlassStyle
import com.nothing.glassdock.widgets.clock.ClockAccent
import com.nothing.glassdock.widgets.clock.ClockTextMode

class PrayerConfigActivity : AppCompatActivity() {

    private var appWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
    private var isConfigureLaunch = false
    private lateinit var config: PrayerConfig

    private lateinit var previewBg: ImageView
    private lateinit var previewContent: ImageView
    private lateinit var chipCity: ChipGroup
    private lateinit var chipMethod: ChipGroup
    private lateinit var chipAsr: ChipGroup
    private lateinit var chipAccent: ChipGroup
    private lateinit var chipText: ChipGroup
    private lateinit var chipStyle: ChipGroup

    private lateinit var inputLat: EditText
    private lateinit var inputLon: EditText
    private lateinit var switch24h: MaterialSwitch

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
                this, uri, PrayerPrefs.backgroundFile(this, appWidgetId), 0.35f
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
        setContentView(R.layout.activity_prayer_config)

        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }

        val rootScroll = findViewById<View>(R.id.pr_root_scroll)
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
            val ids = mgr.getAppWidgetIds(ComponentName(this, PrayerWidgetProvider::class.java))
            appWidgetId = if (ids.isNotEmpty()) ids[0] else 0
        }

        config = PrayerPrefs.load(this, appWidgetId)

        bindViews()
        syncUi()
        setupListeners()
        refreshPreview()
    }

    private fun bindViews() {
        previewBg = findViewById(R.id.prayer_glass_bg)
        previewContent = findViewById(R.id.prayer_content_img)
        chipCity = findViewById(R.id.pr_chip_city)
        chipMethod = findViewById(R.id.pr_chip_method)
        chipAsr = findViewById(R.id.pr_chip_asr)
        chipAccent = findViewById(R.id.pr_chip_accent)
        chipText = findViewById(R.id.pr_chip_text)
        chipStyle = findViewById(R.id.pr_chip_style)

        inputLat = findViewById(R.id.pr_input_lat)
        inputLon = findViewById(R.id.pr_input_lon)
        switch24h = findViewById(R.id.pr_switch_24h)

        sliderOpacity = findViewById(R.id.pr_slider_opacity)
        sliderRadius = findViewById(R.id.pr_slider_radius)
        sliderBlur = findViewById(R.id.pr_slider_blur)
        labelOpacity = findViewById(R.id.pr_label_opacity)
        labelRadius = findViewById(R.id.pr_label_radius)
        labelBlur = findViewById(R.id.pr_label_blur)
    }

    private fun syncUi() {
        chipCity.check(
            when (config.city) {
                PrayerCity.DHAKA -> R.id.pr_city_dhaka
                PrayerCity.CHITTAGONG -> R.id.pr_city_ctg
                PrayerCity.SYLHET -> R.id.pr_city_syl
                PrayerCity.RAJSHAHI -> R.id.pr_city_raj
                PrayerCity.KHULNA -> R.id.pr_city_khl
                PrayerCity.MECCA -> R.id.pr_city_makkah
                PrayerCity.LONDON -> R.id.pr_city_london
                PrayerCity.DUBAI -> R.id.pr_city_dubai
                PrayerCity.CUSTOM -> R.id.pr_city_custom
            }
        )
        inputLat.setText(config.latitude.toString())
        inputLon.setText(config.longitude.toString())

        chipMethod.check(
            when (config.method) {
                PrayerMethod.KARACHI -> R.id.pr_m_karachi
                PrayerMethod.MWL -> R.id.pr_m_mwl
                PrayerMethod.ISNA -> R.id.pr_m_isna
                PrayerMethod.MAKKAH -> R.id.pr_m_makkah
            }
        )
        chipAsr.check(
            if (config.asrJuristic == AsrJuristic.HANAFI) R.id.pr_asr_hanafi else R.id.pr_asr_standard
        )
        switch24h.isChecked = config.use24Hour

        chipAccent.check(
            when (config.accent) {
                ClockAccent.AMBER -> R.id.pr_acc_amber
                ClockAccent.NOTHING_RED -> R.id.pr_acc_red
                ClockAccent.PURE_WHITE -> R.id.pr_acc_white
                ClockAccent.ICE_BLUE -> R.id.pr_acc_blue
                ClockAccent.MATRIX_GREEN -> R.id.pr_acc_green
            }
        )
        chipText.check(
            when (config.textMode) {
                ClockTextMode.AUTO -> R.id.pr_txt_auto
                ClockTextMode.LIGHT -> R.id.pr_txt_light
                ClockTextMode.DARK -> R.id.pr_txt_dark
            }
        )
        chipStyle.check(
            when (config.style) {
                GlassStyle.LIGHT_FROST -> R.id.pr_chip_light
                GlassStyle.DARK_FROST -> R.id.pr_chip_dark
                GlassStyle.ULTRA_CLEAR -> R.id.pr_chip_clear
                GlassStyle.NOTHING_FROST -> R.id.pr_chip_nothing
            }
        )

        sliderOpacity.value = config.opacityPercent.toFloat().coerceIn(5f, 90f)
        sliderRadius.value = config.cornerRadiusDp.toFloat().coerceIn(6f, 40f)
        sliderBlur.value = config.blurRadius.toFloat().coerceIn(1f, 25f)
        labelOpacity.text = "${config.opacityPercent}%"
        labelRadius.text = "${config.cornerRadiusDp}dp"
        labelBlur.text = "${config.blurRadius}"
    }

    private fun setupListeners() {
        findViewById<View>(R.id.pr_btn_back).setOnClickListener { finish() }

        chipCity.setOnCheckedStateChangeListener { _, checkedIds ->
            val checked = checkedIds.firstOrNull() ?: return@setOnCheckedStateChangeListener
            val city = when (checked) {
                R.id.pr_city_ctg -> PrayerCity.CHITTAGONG
                R.id.pr_city_syl -> PrayerCity.SYLHET
                R.id.pr_city_raj -> PrayerCity.RAJSHAHI
                R.id.pr_city_khl -> PrayerCity.KHULNA
                R.id.pr_city_makkah -> PrayerCity.MECCA
                R.id.pr_city_london -> PrayerCity.LONDON
                R.id.pr_city_dubai -> PrayerCity.DUBAI
                R.id.pr_city_custom -> PrayerCity.CUSTOM
                else -> PrayerCity.DHAKA
            }
            config = if (city == PrayerCity.CUSTOM) {
                config.copy(city = city)
            } else {
                inputLat.setText(city.lat.toString())
                inputLon.setText(city.lon.toString())
                config.copy(city = city, latitude = city.lat, longitude = city.lon)
            }
            refreshPreview()
        }

        chipMethod.setOnCheckedStateChangeListener { _, checkedIds ->
            val checked = checkedIds.firstOrNull() ?: return@setOnCheckedStateChangeListener
            val method = when (checked) {
                R.id.pr_m_mwl -> PrayerMethod.MWL
                R.id.pr_m_isna -> PrayerMethod.ISNA
                R.id.pr_m_makkah -> PrayerMethod.MAKKAH
                else -> PrayerMethod.KARACHI
            }
            config = config.copy(method = method)
            refreshPreview()
        }

        chipAsr.setOnCheckedStateChangeListener { _, checkedIds ->
            val checked = checkedIds.firstOrNull() ?: return@setOnCheckedStateChangeListener
            val asr = if (checked == R.id.pr_asr_standard) AsrJuristic.STANDARD else AsrJuristic.HANAFI
            config = config.copy(asrJuristic = asr)
            refreshPreview()
        }

        switch24h.setOnCheckedChangeListener { _, isChecked ->
            config = config.copy(use24Hour = isChecked)
            refreshPreview()
        }

        chipAccent.setOnCheckedStateChangeListener { _, checkedIds ->
            val checked = checkedIds.firstOrNull() ?: return@setOnCheckedStateChangeListener
            val accent = when (checked) {
                R.id.pr_acc_red -> ClockAccent.NOTHING_RED
                R.id.pr_acc_white -> ClockAccent.PURE_WHITE
                R.id.pr_acc_blue -> ClockAccent.ICE_BLUE
                R.id.pr_acc_green -> ClockAccent.MATRIX_GREEN
                else -> ClockAccent.AMBER
            }
            config = config.copy(accent = accent)
            refreshPreview()
        }

        chipText.setOnCheckedStateChangeListener { _, checkedIds ->
            val checked = checkedIds.firstOrNull() ?: return@setOnCheckedStateChangeListener
            val mode = when (checked) {
                R.id.pr_txt_light -> ClockTextMode.LIGHT
                R.id.pr_txt_dark -> ClockTextMode.DARK
                else -> ClockTextMode.AUTO
            }
            config = config.copy(textMode = mode)
            refreshPreview()
        }

        chipStyle.setOnCheckedStateChangeListener { _, checkedIds ->
            val checked = checkedIds.firstOrNull() ?: return@setOnCheckedStateChangeListener
            val style = when (checked) {
                R.id.pr_chip_light -> GlassStyle.LIGHT_FROST
                R.id.pr_chip_dark -> GlassStyle.DARK_FROST
                R.id.pr_chip_clear -> GlassStyle.ULTRA_CLEAR
                else -> GlassStyle.NOTHING_FROST
            }
            config = config.copy(style = style)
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

        findViewById<MaterialButton>(R.id.pr_btn_bg_image).setOnClickListener {
            pickBgLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        }
        findViewById<MaterialButton>(R.id.pr_btn_bg_reset).setOnClickListener {
            PrayerPrefs.backgroundFile(this, appWidgetId).delete()
            refreshPreview()
            Toast.makeText(this, "Background reset", Toast.LENGTH_SHORT).show()
        }

        findViewById<MaterialButton>(R.id.pr_btn_save).setOnClickListener {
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
                wallpaperFile = PrayerPrefs.backgroundFile(this, appWidgetId),
                widthPx = 640,
                heightPx = 300
            )
        )
        previewContent.setImageBitmap(
            PrayerRenderer.renderPrayerBitmap(
                context = this,
                config = config,
                widthPx = 640,
                heightPx = 300
            )
        )
    }

    private fun saveAndApply() {
        val lat = inputLat.text.toString().toDoubleOrNull() ?: config.latitude
        val lon = inputLon.text.toString().toDoubleOrNull() ?: config.longitude
        config = config.copy(latitude = lat, longitude = lon)

        PrayerPrefs.save(this, appWidgetId, config)
        val mgr = AppWidgetManager.getInstance(this)

        if (isConfigureLaunch) {
            PrayerWidgetProvider.updateWidget(this, mgr, appWidgetId)
            PrayerWidgetProvider.scheduleNextPrayerTick(this)
            val resultValue = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            setResult(RESULT_OK, resultValue)
            finish()
            return
        }

        val existingIds = mgr.getAppWidgetIds(ComponentName(this, PrayerWidgetProvider::class.java))
        if (existingIds.isNotEmpty()) {
            existingIds.forEach { id ->
                PrayerPrefs.save(this, id, config)
                PrayerWidgetProvider.updateWidget(this, mgr, id)
            }
            PrayerWidgetProvider.scheduleNextPrayerTick(this)
            Toast.makeText(this, "Prayer Times updated!", Toast.LENGTH_SHORT).show()
            finish()
        } else if (BaseGlassWidgetProvider.requestPinWithPreview(
                context = this,
                providerClass = PrayerWidgetProvider::class.java,
                previewViews = PrayerWidgetProvider.buildPreviewRemoteViews(this, appWidgetId)
            )
        ) {
            // Pin confirmation dialog opened with live RemoteViews preview
        } else {
            Toast.makeText(
                this,
                "Saved! Long-press home screen -> Widgets -> DotSuite -> Prayer Times",
                Toast.LENGTH_LONG
            ).show()
        }
    }
}
