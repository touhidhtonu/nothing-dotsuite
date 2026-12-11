package com.nothing.glassdock.widgets.music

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
import com.google.android.material.materialswitch.MaterialSwitch
import com.nothing.glassdock.R
import com.nothing.glassdock.core.BaseGlassWidgetProvider
import com.nothing.glassdock.core.GlassAppearanceBinder
import com.nothing.glassdock.core.GlassBackgroundHelper
import com.nothing.glassdock.core.GlassRenderer
import com.nothing.glassdock.widgets.dock.DockAppPickerDialog
import java.util.concurrent.Executors

class MusicConfigActivity : AppCompatActivity() {

    private var appWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
    private var isConfigureLaunch = false
    private lateinit var config: MusicConfig
    private lateinit var playerStatusText: TextView

    private val bgExecutor = Executors.newSingleThreadExecutor()
    private var cachedApps: List<DockAppPickerDialog.AppEntry>? = null

    private val pickBgLauncher = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val ok = GlassBackgroundHelper.saveCroppedBackground(
                context = this,
                uri = uri,
                targetFile = MusicPrefs.backgroundFile(this, appWidgetId),
                aspectHeightRatio = 0.22f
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
        setContentView(R.layout.activity_music_config)
        GlassAppearanceBinder.setupEdgeToEdgeScreen(this, R.id.mus_root_scroll, R.id.mus_btn_back)

        appWidgetId = intent.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        )
        isConfigureLaunch = appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID
        if (!isConfigureLaunch) {
            val ids = AppWidgetManager.getInstance(this)
                .getAppWidgetIds(ComponentName(this, MusicWidgetProvider::class.java))
            appWidgetId = ids.firstOrNull() ?: 0
        }

        config = MusicPrefs.loadConfig(this, appWidgetId)
        playerStatusText = findViewById(R.id.mus_listener_status)

        findViewById<MaterialButton>(R.id.mus_btn_grant_listener).setOnClickListener {
            openPlayerPicker()
        }

        val switchEq = findViewById<MaterialSwitch>(R.id.mus_switch_eq)
        switchEq.isChecked = config.showEqualizer
        switchEq.setOnCheckedChangeListener { _, checked ->
            config = config.copy(showEqualizer = checked)
            refreshLivePreview()
        }

        GlassAppearanceBinder.bind(
            activity = this,
            initial = config.visual,
            pickBgLauncher = pickBgLauncher,
            onClearBackground = {
                MusicPrefs.backgroundFile(this, appWidgetId).delete()
                refreshLivePreview()
                Toast.makeText(this, "Background reset", Toast.LENGTH_SHORT).show()
            },
            onStateChanged = { visual ->
                config = config.copy(visual = visual)
                refreshLivePreview()
            }
        )

        findViewById<MaterialButton>(R.id.mus_btn_save).setOnClickListener {
            saveAndApply()
        }

        refreshPlayerLabel()
        refreshLivePreview()
    }

    override fun onDestroy() {
        super.onDestroy()
        bgExecutor.shutdownNow()
    }

    private fun openPlayerPicker() {
        val existing = cachedApps
        if (existing != null) {
            DockAppPickerDialog.show(this, 0, existing) { pkg ->
                config = config.copy(playerPackage = pkg)
                refreshPlayerLabel()
                refreshLivePreview()
            }
            return
        }
        Toast.makeText(this, "Loading apps...", Toast.LENGTH_SHORT).show()
        bgExecutor.execute {
            val apps = DockAppPickerDialog.loadInstalledApps(packageManager)
            cachedApps = apps
            runOnUiThread {
                if (!isFinishing && !isDestroyed) {
                    DockAppPickerDialog.show(this, 0, apps) { pkg ->
                        config = config.copy(playerPackage = pkg)
                        refreshPlayerLabel()
                        refreshLivePreview()
                    }
                }
            }
        }
    }

    private fun refreshPlayerLabel() {
        val label = MusicWidgetProvider.resolvePlayerLabel(this, config.playerPackage)
        playerStatusText.text = if (label.isNotBlank()) {
            "PLAYER: ${label.uppercase()} · TAP BAR TO OPEN"
        } else {
            "PLAYER: NOT SET · CONTROLS WORK UNIVERSALLY"
        }
    }

    private fun refreshLivePreview() {
        val primary = config.visual.resolvedPrimaryTextColor()
        val secondary = config.visual.resolvedSecondaryTextColor()
        val accent = config.visual.accent.colorInt

        findViewById<ImageView>(R.id.mus_glass_bg)?.setImageBitmap(
            GlassRenderer.renderDockBackground(
                context = this,
                style = config.visual.style,
                opacityPercent = config.visual.opacityPercent,
                cornerRadiusDp = config.visual.cornerRadiusDp,
                blurRadius = config.visual.blurRadius,
                wallpaperFile = MusicPrefs.backgroundFile(this, appWidgetId),
                widthPx = 640,
                heightPx = 220
            )
        )

        val snap = MusicPrefs.loadTrack(this)
        val playerLabel = MusicWidgetProvider.resolvePlayerLabel(this, config.playerPackage)
        val (title, artist, isPlaying) = MusicStateHelper.resolveDisplayLines(
            snapshot = snap,
            audioManagerActive = false,
            playerLabel = playerLabel
        )
        findViewById<ImageView>(R.id.mus_status_dot)?.setColorFilter(if (isPlaying) accent else secondary)
        findViewById<TextView>(R.id.mus_title)?.apply {
            text = if (snap.title.isNotBlank()) title else "NOTHING AUDIO"
            setTextColor(primary)
        }
        findViewById<TextView>(R.id.mus_artist)?.apply {
            text = artist
            setTextColor(secondary)
        }
        findViewById<TextView>(R.id.mus_btn_prev)?.setTextColor(primary)
        findViewById<TextView>(R.id.mus_btn_play)?.apply {
            text = if (isPlaying) "❚❚" else "▶"
            setTextColor(accent)
        }
        findViewById<TextView>(R.id.mus_btn_next)?.setTextColor(primary)
        findViewById<ImageView>(R.id.mus_eq_img)?.apply {
            visibility = if (config.showEqualizer) View.VISIBLE else View.GONE
            if (config.showEqualizer) {
                setImageBitmap(
                    MusicRenderer.renderEqualizerDots(
                        isPlaying = true,
                        accentColor = accent,
                        primaryTextColor = primary
                    )
                )
            }
        }
    }

    private fun saveAndApply() {
        MusicPrefs.saveConfig(this, appWidgetId, config)
        val mgr = AppWidgetManager.getInstance(this)
        if (isConfigureLaunch) {
            MusicWidgetProvider.updateWidget(this, mgr, appWidgetId)
            setResult(RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId))
            finish()
            return
        }

        val existingIds = mgr.getAppWidgetIds(ComponentName(this, MusicWidgetProvider::class.java))
        if (existingIds.isNotEmpty()) {
            existingIds.forEach { id ->
                MusicPrefs.saveConfig(this, id, config)
                MusicWidgetProvider.updateWidget(this, mgr, id)
            }
            Toast.makeText(this, "Music Bar updated!", Toast.LENGTH_SHORT).show()
            finish()
        } else if (BaseGlassWidgetProvider.requestPinWithPreview(
                context = this,
                providerClass = MusicWidgetProvider::class.java,
                previewViews = MusicWidgetProvider.buildPreviewRemoteViews(this, appWidgetId)
            )
        ) {
            // Pin confirmation dialog opened
        } else {
            Toast.makeText(
                this,
                "Saved! Long-press home screen -> Widgets -> DotSuite -> Music Bar",
                Toast.LENGTH_LONG
            ).show()
        }
    }
}
