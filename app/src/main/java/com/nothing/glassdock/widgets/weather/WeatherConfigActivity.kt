package com.nothing.glassdock.widgets.weather

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.google.android.material.chip.ChipGroup
import com.google.android.material.materialswitch.MaterialSwitch
import com.nothing.glassdock.R
import com.nothing.glassdock.core.BaseGlassWidgetProvider
import com.nothing.glassdock.core.GlassAppearanceBinder
import com.nothing.glassdock.core.GlassBackgroundHelper
import com.nothing.glassdock.core.GlassRenderer
import java.util.concurrent.Executors

class WeatherConfigActivity : AppCompatActivity() {

    private var appWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
    private var isConfigureLaunch = false
    private lateinit var config: WeatherConfig
    private val executor = Executors.newSingleThreadExecutor()

    private lateinit var inputLat: EditText
    private lateinit var inputLon: EditText
    private lateinit var customRow: LinearLayout

    private val pickBgLauncher = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val ok = GlassBackgroundHelper.saveCroppedBackground(
                context = this,
                uri = uri,
                targetFile = WeatherPrefs.backgroundFile(this, appWidgetId),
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
        setContentView(R.layout.activity_weather_config)
        GlassAppearanceBinder.setupEdgeToEdgeScreen(this, R.id.wth_root_scroll, R.id.wth_btn_back)

        appWidgetId = intent.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        )
        isConfigureLaunch = appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID
        if (!isConfigureLaunch) {
            val ids = AppWidgetManager.getInstance(this)
                .getAppWidgetIds(ComponentName(this, WeatherWidgetProvider::class.java))
            appWidgetId = ids.firstOrNull() ?: 0
        }

        config = WeatherPrefs.loadConfig(this, appWidgetId)

        inputLat = findViewById(R.id.wth_input_lat)
        inputLon = findViewById(R.id.wth_input_lon)
        customRow = findViewById(R.id.wth_custom_coords_row)
        inputLat.setText(config.latitude.toString())
        inputLon.setText(config.longitude.toString())
        customRow.visibility = if (config.city == WeatherCity.CUSTOM) View.VISIBLE else View.GONE

        val chipCity = findViewById<ChipGroup>(R.id.wth_chip_city)
        chipCity.check(
            when (config.city) {
                WeatherCity.DHAKA -> R.id.wth_city_dhaka
                WeatherCity.CHITTAGONG -> R.id.wth_city_ctg
                WeatherCity.SYLHET -> R.id.wth_city_sylhet
                WeatherCity.LONDON -> R.id.wth_city_london
                WeatherCity.RIYADH -> R.id.wth_city_riyadh
                WeatherCity.CUSTOM -> R.id.wth_city_custom
            }
        )
        chipCity.setOnCheckedStateChangeListener { _, checkedIds ->
            val selected = when (checkedIds.firstOrNull()) {
                R.id.wth_city_ctg -> WeatherCity.CHITTAGONG
                R.id.wth_city_sylhet -> WeatherCity.SYLHET
                R.id.wth_city_london -> WeatherCity.LONDON
                R.id.wth_city_riyadh -> WeatherCity.RIYADH
                R.id.wth_city_custom -> WeatherCity.CUSTOM
                else -> WeatherCity.DHAKA
            }
            customRow.visibility = if (selected == WeatherCity.CUSTOM) View.VISIBLE else View.GONE
            config = if (selected != WeatherCity.CUSTOM) {
                inputLat.setText(selected.lat.toString())
                inputLon.setText(selected.lon.toString())
                config.copy(city = selected, latitude = selected.lat, longitude = selected.lon)
            } else {
                config.copy(city = selected)
            }
            refreshLivePreview()
            triggerLiveFetch()
        }

        val switchF = findViewById<MaterialSwitch>(R.id.wth_switch_fahrenheit)
        switchF.isChecked = config.useFahrenheit
        switchF.setOnCheckedChangeListener { _, checked ->
            config = config.copy(useFahrenheit = checked)
            refreshLivePreview()
        }

        findViewById<MaterialButton>(R.id.wth_btn_sync_now).setOnClickListener {
            syncCustomCoordsFromInputs()
            WeatherPrefs.saveConfig(this, appWidgetId, config)
            Toast.makeText(this, "Fetching weather...", Toast.LENGTH_SHORT).show()
            triggerLiveFetch()
        }

        GlassAppearanceBinder.bind(
            activity = this,
            initial = config.visual,
            pickBgLauncher = pickBgLauncher,
            onClearBackground = {
                WeatherPrefs.backgroundFile(this, appWidgetId).delete()
                refreshLivePreview()
                Toast.makeText(this, "Background reset", Toast.LENGTH_SHORT).show()
            },
            onStateChanged = { visual ->
                config = config.copy(visual = visual)
                refreshLivePreview()
            }
        )

        findViewById<MaterialButton>(R.id.wth_btn_save).setOnClickListener {
            saveAndApply()
        }

        refreshLivePreview()
        triggerLiveFetch()
    }

    private fun triggerLiveFetch() {
        WeatherPrefs.saveConfig(this, appWidgetId, config)
        executor.execute {
            val ok = WeatherWidgetProvider.fetchAndCacheWeather(applicationContext, appWidgetId)
            runOnUiThread {
                if (!isFinishing && !isDestroyed && ok) {
                    refreshLivePreview()
                }
            }
        }
    }

    private fun syncCustomCoordsFromInputs() {
        if (config.city == WeatherCity.CUSTOM) {
            val lat = inputLat.text.toString().toDoubleOrNull()?.coerceIn(-89.9, 89.9) ?: config.latitude
            val lon = inputLon.text.toString().toDoubleOrNull()?.coerceIn(-180.0, 180.0) ?: config.longitude
            config = config.copy(latitude = lat, longitude = lon)
        }
    }

    private fun refreshLivePreview() {
        val snap = WeatherPrefs.loadCachedSnapshot(this, appWidgetId)
        findViewById<ImageView>(R.id.wth_glass_bg)?.setImageBitmap(
            GlassRenderer.renderDockBackground(
                context = this,
                style = config.visual.style,
                opacityPercent = config.visual.opacityPercent,
                cornerRadiusDp = config.visual.cornerRadiusDp,
                blurRadius = config.visual.blurRadius,
                wallpaperFile = WeatherPrefs.backgroundFile(this, appWidgetId),
                widthPx = 640,
                heightPx = 300
            )
        )
        findViewById<ImageView>(R.id.wth_content_img)?.setImageBitmap(
            WeatherRenderer.renderWeatherBitmap(
                context = this,
                config = config,
                snapshot = snap,
                widthPx = 640,
                heightPx = 300
            )
        )
        findViewById<ImageView>(R.id.wth_refresh_btn)?.setColorFilter(
            config.visual.resolvedSecondaryTextColor()
        )
    }

    private fun saveAndApply() {
        syncCustomCoordsFromInputs()
        WeatherPrefs.saveConfig(this, appWidgetId, config)
        val mgr = AppWidgetManager.getInstance(this)
        if (isConfigureLaunch) {
            WeatherWidgetProvider.updateWidget(this, mgr, appWidgetId)
            executor.execute {
                if (WeatherWidgetProvider.fetchAndCacheWeather(applicationContext, appWidgetId)) {
                    WeatherWidgetProvider.updateWidget(applicationContext, mgr, appWidgetId)
                }
            }
            setResult(RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId))
            finish()
            return
        }

        val existingIds = mgr.getAppWidgetIds(ComponentName(this, WeatherWidgetProvider::class.java))
        if (existingIds.isNotEmpty()) {
            existingIds.forEach { id ->
                WeatherPrefs.saveConfig(this, id, config)
                WeatherWidgetProvider.updateWidget(this, mgr, id)
            }
            executor.execute {
                existingIds.forEach { id ->
                    if (WeatherWidgetProvider.fetchAndCacheWeather(applicationContext, id)) {
                        WeatherWidgetProvider.updateWidget(applicationContext, mgr, id)
                    }
                }
            }
            Toast.makeText(this, "Nothing Weather updated!", Toast.LENGTH_SHORT).show()
            finish()
        } else if (BaseGlassWidgetProvider.requestPinWithPreview(
                context = this,
                providerClass = WeatherWidgetProvider::class.java,
                previewViews = WeatherWidgetProvider.buildPreviewRemoteViews(this, appWidgetId)
            )
        ) {
            // Pin confirmation dialog opened
        } else {
            Toast.makeText(
                this,
                "Saved! Long-press home screen -> Widgets -> DotSuite -> Nothing Weather",
                Toast.LENGTH_LONG
            ).show()
        }
    }
}
