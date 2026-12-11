package com.nothing.glassdock.gallery

import android.appwidget.AppWidgetManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.SystemClock
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.button.MaterialButton
import com.google.android.material.chip.ChipGroup
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.nothing.glassdock.R
import com.nothing.glassdock.core.BaseGlassWidgetProvider
import com.nothing.glassdock.core.GlassRenderer
import com.nothing.glassdock.presets.PresetCodec
import com.nothing.glassdock.presets.PresetManager
import com.nothing.glassdock.registry.DotWidgetRegistry
import com.nothing.glassdock.registry.DotWidgetSpec
import com.nothing.glassdock.widgets.clock.DotClockBinder
import com.nothing.glassdock.widgets.clock.DotClockPrefs
import com.nothing.glassdock.widgets.clock.DotClockWidgetProvider
import com.nothing.glassdock.widgets.dock.DockPrefs
import com.nothing.glassdock.widgets.dock.GlassDockWidgetProvider
import com.nothing.glassdock.widgets.focus.FocusEngine
import com.nothing.glassdock.widgets.focus.FocusPhase
import com.nothing.glassdock.widgets.focus.FocusPrefs
import com.nothing.glassdock.widgets.focus.FocusRenderer
import com.nothing.glassdock.widgets.focus.FocusWidgetProvider
import com.nothing.glassdock.widgets.music.DotMediaListenerService
import com.nothing.glassdock.widgets.music.MusicPrefs
import com.nothing.glassdock.widgets.music.MusicRenderer
import com.nothing.glassdock.widgets.music.MusicStateHelper
import com.nothing.glassdock.widgets.music.MusicWidgetProvider
import com.nothing.glassdock.widgets.prayer.PrayerPrefs
import com.nothing.glassdock.widgets.prayer.PrayerRenderer
import com.nothing.glassdock.widgets.prayer.PrayerWidgetProvider
import com.nothing.glassdock.widgets.progress.ProgressPrefs
import com.nothing.glassdock.widgets.progress.ProgressRenderer
import com.nothing.glassdock.widgets.progress.ProgressWidgetProvider
import com.nothing.glassdock.widgets.speeddial.SpeedDialPrefs
import com.nothing.glassdock.widgets.speeddial.SpeedDialWidgetProvider
import com.nothing.glassdock.widgets.telemetry.TelemetryPrefs
import com.nothing.glassdock.widgets.telemetry.TelemetryRenderer
import com.nothing.glassdock.widgets.telemetry.TelemetryWidgetProvider
import com.nothing.glassdock.widgets.weather.WeatherPrefs
import com.nothing.glassdock.widgets.weather.WeatherRenderer
import com.nothing.glassdock.widgets.weather.WeatherWidgetProvider
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private var selectedCategory: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_widget_gallery)

        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }

        val rootScroll = findViewById<View>(R.id.gallery_root_scroll)
        val baseTop = rootScroll.paddingTop
        val baseBottom = rootScroll.paddingBottom
        ViewCompat.setOnApplyWindowInsetsListener(rootScroll) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(view.paddingLeft, baseTop + bars.top, view.paddingRight, baseBottom + bars.bottom)
            insets
        }

        renderWidgetGallery()
        refreshAllActiveWidgets()
        setupCategoryFilters()
        setupPresetControls()

        findViewById<Button>(R.id.btn_gallery_codium).setOnClickListener {
            openUrl("https://codiumdigital.com")
        }
        findViewById<Button>(R.id.btn_gallery_github).setOnClickListener {
            openUrl("https://github.com/touhidhtonu/nothing-dotsuite")
        }
    }

    override fun onResume() {
        super.onResume()
        renderWidgetGallery()
        refreshAllActiveWidgets()
    }

    private fun refreshAllActiveWidgets() {
        DotClockWidgetProvider.updateAllWidgets(this)
        DotClockWidgetProvider.scheduleNextMidnightUpdate(this)
        ProgressWidgetProvider.updateAllWidgets(this)
        PrayerWidgetProvider.updateAllWidgets(this)
        PrayerWidgetProvider.scheduleNextPrayerTick(this)
        FocusWidgetProvider.updateAllWidgets(this)
        TelemetryWidgetProvider.updateAllWidgets(this)
        WeatherWidgetProvider.updateAllWidgets(this)
        MusicWidgetProvider.updateAllWidgets(this)
    }

    private fun setupCategoryFilters() {
        findViewById<ChipGroup>(R.id.gal_chip_category).setOnCheckedStateChangeListener { _, checkedIds ->
            selectedCategory = when (checkedIds.firstOrNull()) {
                R.id.gal_cat_clock -> "CLOCK"
                R.id.gal_cat_prod -> "PRODUCTIVITY"
                R.id.gal_cat_util -> "UTILITY"
                R.id.gal_cat_media -> "MEDIA"
                else -> null
            }
            renderWidgetGallery()
        }
    }

    private fun setupPresetControls() {
        val applyTheme: (Int, String) -> Unit = { idx, label ->
            val preset = PresetCodec.builtInPresets[idx].second
            PresetManager.applyGlobally(this, preset)
            renderWidgetGallery()
            Toast.makeText(this, "Applied $label across suite!", Toast.LENGTH_SHORT).show()
        }
        findViewById<MaterialButton>(R.id.gal_preset_red).setOnClickListener { applyTheme(0, "Nothing Red") }
        findViewById<MaterialButton>(R.id.gal_preset_mono).setOnClickListener { applyTheme(1, "Mono Dark") }
        findViewById<MaterialButton>(R.id.gal_preset_light).setOnClickListener { applyTheme(2, "Light Frost") }
        findViewById<MaterialButton>(R.id.gal_preset_clear).setOnClickListener { applyTheme(3, "Ultra Clear") }

        findViewById<MaterialButton>(R.id.gal_btn_export_preset).setOnClickListener {
            val encoded = PresetCodec.encode(PresetManager.exportCurrent(this))
            val cb = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            cb?.setPrimaryClip(ClipData.newPlainText("DotSuite Preset", encoded))
            Toast.makeText(this, "Preset copied! Share with community", Toast.LENGTH_SHORT).show()
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, "DotSuite Glass Preset")
                putExtra(Intent.EXTRA_TEXT, encoded)
            }
            runCatching { startActivity(Intent.createChooser(shareIntent, "Share DotSuite Preset")) }
        }

        findViewById<MaterialButton>(R.id.gal_btn_import_preset).setOnClickListener {
            val input = EditText(this).apply {
                hint = "Paste DotSuite JSON preset..."
                setTextColor(0xFFF5F5F7.toInt())
                setHintTextColor(0xFF8E8E98.toInt())
                setPadding(44, 28, 44, 28)
            }
            MaterialAlertDialogBuilder(this)
                .setTitle("Import DotSuite Preset")
                .setView(input)
                .setPositiveButton("Apply") { _, _ ->
                    val parsed = PresetCodec.decode(input.text.toString())
                    if (parsed == null) {
                        Toast.makeText(this, "Invalid preset JSON format", Toast.LENGTH_SHORT).show()
                    } else {
                        PresetManager.applyGlobally(this, parsed)
                        renderWidgetGallery()
                        Toast.makeText(this, "Preset imported across all widgets!", Toast.LENGTH_SHORT).show()
                    }
                }
                .setNegativeButton("Cancel", null)
                .show()
        }
    }

    private fun renderWidgetGallery() {
        val allWidgets = DotWidgetRegistry.widgets
        val widgets = if (selectedCategory == null) {
            allWidgets
        } else {
            allWidgets.filter { it.category.equals(selectedCategory, ignoreCase = true) }
        }
        findViewById<TextView>(R.id.badge_widget_count).text =
            if (allWidgets.size == 1) "1 WIDGET" else "${allWidgets.size} WIDGETS"

        val container = findViewById<LinearLayout>(R.id.widget_gallery_container)
        container.removeAllViews()
        val inflater = LayoutInflater.from(this)

        for (spec in widgets) {
            val card = inflater.inflate(R.layout.item_widget_card, container, false)
            card.findViewById<TextView>(R.id.widget_size_badge).text = spec.sizeLabel
            card.findViewById<TextView>(R.id.widget_author).text = "by ${spec.author} · ${spec.authorGithub}"
            card.findViewById<TextView>(R.id.widget_title).text = spec.title
            card.findViewById<TextView>(R.id.widget_description).text = spec.description

            val previewHolder = card.findViewById<FrameLayout>(R.id.widget_preview_holder)
            bindWidgetPreview(inflater, previewHolder, spec)

            val openBtn = card.findViewById<MaterialButton>(R.id.btn_widget_open)
            val pinBtn = card.findViewById<MaterialButton>(R.id.btn_widget_pin)

            val lp = openBtn.layoutParams as LinearLayout.LayoutParams
            if (spec.configActivityClass != null) {
                lp.marginEnd = (8 * resources.displayMetrics.density).toInt()
                openBtn.layoutParams = lp
                openBtn.text = "OPEN & CUSTOMIZE"
                openBtn.setOnClickListener {
                    startActivity(Intent(this, spec.configActivityClass))
                }
                pinBtn.visibility = View.VISIBLE
                pinBtn.setOnClickListener { pinWidget(spec) }
            } else {
                lp.marginEnd = 0
                openBtn.layoutParams = lp
                openBtn.text = "ADD TO HOME SCREEN"
                openBtn.setOnClickListener { pinWidget(spec) }
                pinBtn.visibility = View.GONE
            }

            card.setOnClickListener {
                if (spec.configActivityClass != null) {
                    startActivity(Intent(this, spec.configActivityClass))
                } else {
                    pinWidget(spec)
                }
            }

            container.addView(card)
        }
    }

    private fun bindWidgetPreview(
        inflater: LayoutInflater,
        holder: FrameLayout,
        spec: DotWidgetSpec
    ) {
        holder.removeAllViews()
        val layoutRes = if (spec.id == "dot_clock") {
            val id = AppWidgetManager.getInstance(this)
                .getAppWidgetIds(ComponentName(this, DotClockWidgetProvider::class.java))
                .firstOrNull() ?: 0
            DotClockPrefs.load(this, id).design.layoutRes
        } else {
            spec.previewLayoutResId
        }
        if (layoutRes == null) {
            holder.visibility = View.GONE
            return
        }
        holder.visibility = View.VISIBLE

        val density = resources.displayMetrics.density
        val isCompact = spec.id == "glass_dock" || spec.id == "dot_progress" || spec.id == "music_bar"
        val targetH = when (spec.id) {
            "glass_dock" -> (72 * density).toInt()
            "music_bar" -> (86 * density).toInt()
            "dot_progress" -> (98 * density).toInt()
            else -> ViewGroup.LayoutParams.MATCH_PARENT
        }
        holder.layoutParams = holder.layoutParams.apply {
            height = if (isCompact) (122 * density).toInt() else (176 * density).toInt()
        }

        val preview = inflater.inflate(layoutRes, holder, false)
        val lp = FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, targetH, Gravity.CENTER)
        holder.addView(preview, lp)

        val mgr = AppWidgetManager.getInstance(this)
        when (spec.id) {
            "glass_dock" -> {
                val id = mgr.getAppWidgetIds(ComponentName(this, GlassDockWidgetProvider::class.java)).firstOrNull() ?: 0
                val cfg = DockPrefs.load(this, id)
                preview.findViewById<ImageView>(R.id.dock_glass_bg)?.setImageBitmap(
                    GlassRenderer.renderDockBackground(
                        context = this,
                        style = cfg.style,
                        opacityPercent = cfg.opacityPercent,
                        cornerRadiusDp = cfg.cornerRadiusDp,
                        blurRadius = cfg.blurRadius,
                        wallpaperFile = DockPrefs.wallpaperFile(this, id)
                    )
                )
                val slotIds = intArrayOf(R.id.slot_1, R.id.slot_2, R.id.slot_3, R.id.slot_4)
                slotIds.forEachIndexed { idx, id ->
                    val pkg = cfg.slots.getOrNull(idx)
                    val img = preview.findViewById<ImageView>(id)
                    if (pkg != null && img != null) {
                        runCatching { img.setImageDrawable(packageManager.getApplicationIcon(pkg)) }
                    }
                }
            }
            "speed_dial_ice" -> {
                val id = mgr.getAppWidgetIds(ComponentName(this, SpeedDialWidgetProvider::class.java)).firstOrNull() ?: 0
                val cfg = SpeedDialPrefs.load(this, id)
                preview.findViewById<ImageView>(R.id.sd_glass_bg)?.setImageBitmap(
                    GlassRenderer.renderDockBackground(
                        context = this,
                        style = cfg.style,
                        opacityPercent = cfg.opacityPercent,
                        cornerRadiusDp = cfg.cornerRadiusDp,
                        blurRadius = cfg.blurRadius,
                        wallpaperFile = SpeedDialPrefs.backgroundFile(this, id),
                        widthPx = 640,
                        heightPx = 360
                    )
                )
                preview.findViewById<TextView>(R.id.sd_blood_badge)?.text = cfg.bloodGroup
                preview.findViewById<TextView>(R.id.sd_ice_btn)?.text = "SOS ${cfg.emergencyNumber}"
                val nameIds = intArrayOf(R.id.sd_name_1, R.id.sd_name_2, R.id.sd_name_3)
                val avatarIds = intArrayOf(R.id.sd_avatar_1, R.id.sd_avatar_2, R.id.sd_avatar_3)
                val subIds = intArrayOf(R.id.sd_sub_1, R.id.sd_sub_2, R.id.sd_sub_3)
                val sampleSubs = arrayOf("+880 17XX-XXXXXX", "+880 18XX-XXXXXX", "+880 19XX-XXXXXX")
                val sampleNames = arrayOf("Amma", "Abbu", "Home ICE")
                for (i in 0 until 3) {
                    val c = cfg.contacts.getOrNull(i)
                    val name = c?.name?.takeIf { it.isNotBlank() && !it.startsWith("Family") && it != "Close Friend" }
                        ?: sampleNames[i]
                    val phone = c?.phone?.takeIf { it.isNotBlank() } ?: sampleSubs[i]
                    preview.findViewById<TextView>(nameIds[i])?.text = name
                    preview.findViewById<TextView>(avatarIds[i])?.text = name.firstOrNull()?.uppercaseChar()?.toString() ?: "A"
                    preview.findViewById<TextView>(subIds[i])?.text = phone
                }
            }
            "dot_clock" -> {
                val id = mgr.getAppWidgetIds(ComponentName(this, DotClockWidgetProvider::class.java)).firstOrNull() ?: 0
                val cfg = DotClockPrefs.load(this, id)
                DotClockBinder.bindPreviewView(this, preview, cfg, id)
            }
            "dot_progress" -> {
                val id = mgr.getAppWidgetIds(ComponentName(this, ProgressWidgetProvider::class.java)).firstOrNull() ?: 0
                val cfg = ProgressPrefs.load(this, id)
                preview.findViewById<ImageView>(R.id.progress_glass_bg)?.setImageBitmap(
                    GlassRenderer.renderDockBackground(
                        context = this,
                        style = cfg.style,
                        opacityPercent = cfg.opacityPercent,
                        cornerRadiusDp = cfg.cornerRadiusDp,
                        blurRadius = cfg.blurRadius,
                        wallpaperFile = ProgressPrefs.backgroundFile(this, id),
                        widthPx = 640,
                        heightPx = 220
                    )
                )
                preview.findViewById<ImageView>(R.id.progress_content_img)?.setImageBitmap(
                    ProgressRenderer.renderProgressBitmap(
                        context = this,
                        config = cfg,
                        widthPx = 640,
                        heightPx = 220
                    )
                )
            }
            "prayer_times" -> {
                val id = mgr.getAppWidgetIds(ComponentName(this, PrayerWidgetProvider::class.java)).firstOrNull() ?: 0
                val cfg = PrayerPrefs.load(this, id)
                preview.findViewById<ImageView>(R.id.prayer_glass_bg)?.setImageBitmap(
                    GlassRenderer.renderDockBackground(
                        context = this,
                        style = cfg.style,
                        opacityPercent = cfg.opacityPercent,
                        cornerRadiusDp = cfg.cornerRadiusDp,
                        blurRadius = cfg.blurRadius,
                        wallpaperFile = PrayerPrefs.backgroundFile(this, id),
                        widthPx = 640,
                        heightPx = 300
                    )
                )
                preview.findViewById<ImageView>(R.id.prayer_content_img)?.setImageBitmap(
                    PrayerRenderer.renderPrayerBitmap(
                        context = this,
                        config = cfg,
                        widthPx = 640,
                        heightPx = 300
                    )
                )
            }
            "dot_focus" -> {
                val id = mgr.getAppWidgetIds(ComponentName(this, FocusWidgetProvider::class.java)).firstOrNull() ?: 0
                val cfg = FocusPrefs.loadConfig(this, id)
                val state = FocusEngine.syncIfExpired(FocusPrefs.loadState(this, id), SystemClock.elapsedRealtime())
                val primary = cfg.visual.resolvedPrimaryTextColor()
                val secondary = cfg.visual.resolvedSecondaryTextColor()
                val accent = cfg.visual.accent.colorInt

                preview.findViewById<ImageView>(R.id.focus_glass_bg)?.setImageBitmap(
                    GlassRenderer.renderDockBackground(
                        context = this,
                        style = cfg.visual.style,
                        opacityPercent = cfg.visual.opacityPercent,
                        cornerRadiusDp = cfg.visual.cornerRadiusDp,
                        blurRadius = cfg.visual.blurRadius,
                        wallpaperFile = FocusPrefs.backgroundFile(this, id),
                        widthPx = 640,
                        heightPx = 300
                    )
                )
                preview.findViewById<ImageView>(R.id.focus_dot_indicator)?.setColorFilter(if (state.isRunning) accent else secondary)
                val mins = if (state.phase == FocusPhase.FOCUS) state.preset.focusMinutes else state.preset.breakMinutes
                preview.findViewById<TextView>(R.id.focus_phase_text)?.apply {
                    text = "${state.phase.label} · ${mins}M"
                    setTextColor(secondary)
                }
                preview.findViewById<TextView>(R.id.focus_sessions_text)?.apply {
                    text = String.format(Locale.ENGLISH, "%02d DONE", state.completedSessions)
                    setTextColor(accent)
                }
                preview.findViewById<View>(R.id.focus_chrono)?.visibility = View.GONE
                preview.findViewById<TextView>(R.id.focus_time_static)?.apply {
                    visibility = View.VISIBLE
                    text = FocusEngine.formatMmSs(FocusEngine.remainingMs(state, SystemClock.elapsedRealtime()))
                    setTextColor(primary)
                }
                preview.findViewById<ImageView>(R.id.focus_dots_img)?.setImageBitmap(
                    FocusRenderer.renderDotProgressStrip(
                        fraction = if (state.isRunning) FocusEngine.progressFraction(state, SystemClock.elapsedRealtime()) else 0.35f,
                        accentColor = accent,
                        primaryTextColor = primary
                    )
                )
                preview.findViewById<TextView>(R.id.focus_btn_toggle)?.apply {
                    text = if (state.isRunning) "❚❚ PAUSE" else "▶ START"
                    setTextColor(accent)
                }
                preview.findViewById<TextView>(R.id.focus_btn_reset)?.setTextColor(primary)
                preview.findViewById<TextView>(R.id.focus_btn_mode)?.apply {
                    text = "⇄ ${state.preset.focusMinutes}M"
                    setTextColor(secondary)
                }
            }
            "system_stats" -> {
                val id = mgr.getAppWidgetIds(ComponentName(this, TelemetryWidgetProvider::class.java)).firstOrNull() ?: 0
                val cfg = TelemetryPrefs.load(this, id)
                preview.findViewById<ImageView>(R.id.tel_glass_bg)?.setImageBitmap(
                    GlassRenderer.renderDockBackground(
                        context = this,
                        style = cfg.visual.style,
                        opacityPercent = cfg.visual.opacityPercent,
                        cornerRadiusDp = cfg.visual.cornerRadiusDp,
                        blurRadius = cfg.visual.blurRadius,
                        wallpaperFile = TelemetryPrefs.backgroundFile(this, id),
                        widthPx = 640,
                        heightPx = 300
                    )
                )
                preview.findViewById<ImageView>(R.id.tel_content_img)?.setImageBitmap(
                    TelemetryRenderer.renderTelemetryBitmap(
                        context = this,
                        config = cfg,
                        widthPx = 640,
                        heightPx = 300
                    )
                )
                preview.findViewById<ImageView>(R.id.tel_refresh_btn)?.setColorFilter(cfg.visual.resolvedSecondaryTextColor())
            }
            "dot_weather" -> {
                val id = mgr.getAppWidgetIds(ComponentName(this, WeatherWidgetProvider::class.java)).firstOrNull() ?: 0
                val cfg = WeatherPrefs.loadConfig(this, id)
                val snap = WeatherPrefs.loadCachedSnapshot(this, id)
                preview.findViewById<ImageView>(R.id.wth_glass_bg)?.setImageBitmap(
                    GlassRenderer.renderDockBackground(
                        context = this,
                        style = cfg.visual.style,
                        opacityPercent = cfg.visual.opacityPercent,
                        cornerRadiusDp = cfg.visual.cornerRadiusDp,
                        blurRadius = cfg.visual.blurRadius,
                        wallpaperFile = WeatherPrefs.backgroundFile(this, id),
                        widthPx = 640,
                        heightPx = 300
                    )
                )
                preview.findViewById<ImageView>(R.id.wth_content_img)?.setImageBitmap(
                    WeatherRenderer.renderWeatherBitmap(
                        context = this,
                        config = cfg,
                        snapshot = snap,
                        widthPx = 640,
                        heightPx = 300
                    )
                )
                preview.findViewById<ImageView>(R.id.wth_refresh_btn)?.setColorFilter(cfg.visual.resolvedSecondaryTextColor())
            }
            "music_bar" -> {
                val id = mgr.getAppWidgetIds(ComponentName(this, MusicWidgetProvider::class.java)).firstOrNull() ?: 0
                val cfg = MusicPrefs.loadConfig(this, id)
                val primary = cfg.visual.resolvedPrimaryTextColor()
                val secondary = cfg.visual.resolvedSecondaryTextColor()
                val accent = cfg.visual.accent.colorInt
                preview.findViewById<ImageView>(R.id.mus_glass_bg)?.setImageBitmap(
                    GlassRenderer.renderDockBackground(
                        context = this,
                        style = cfg.visual.style,
                        opacityPercent = cfg.visual.opacityPercent,
                        cornerRadiusDp = cfg.visual.cornerRadiusDp,
                        blurRadius = cfg.visual.blurRadius,
                        wallpaperFile = MusicPrefs.backgroundFile(this, id),
                        widthPx = 640,
                        heightPx = 220
                    )
                )
                val snap = MusicPrefs.loadTrack(this)
                val (title, artist, playing) = MusicStateHelper.resolveDisplayLines(
                    snapshot = snap,
                    audioManagerActive = false,
                    hasListenerAccess = DotMediaListenerService.isEnabled(this)
                )
                preview.findViewById<ImageView>(R.id.mus_status_dot)?.setColorFilter(if (playing) accent else secondary)
                preview.findViewById<TextView>(R.id.mus_title)?.apply {
                    text = if (snap.title.isNotBlank()) title else "NOTHING AUDIO"
                    setTextColor(primary)
                }
                preview.findViewById<TextView>(R.id.mus_artist)?.apply {
                    text = if (snap.artist.isNotBlank()) artist else "TAP PLAY TO CONTROL"
                    setTextColor(secondary)
                }
                preview.findViewById<TextView>(R.id.mus_btn_prev)?.setTextColor(primary)
                preview.findViewById<TextView>(R.id.mus_btn_play)?.apply {
                    text = if (playing) "❚❚" else "▶"
                    setTextColor(accent)
                }
                preview.findViewById<TextView>(R.id.mus_btn_next)?.setTextColor(primary)
                preview.findViewById<ImageView>(R.id.mus_eq_img)?.apply {
                    visibility = if (cfg.showEqualizer) View.VISIBLE else View.GONE
                    if (cfg.showEqualizer) {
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
        }
    }

    private fun pinWidget(spec: DotWidgetSpec) {
        val mgr = AppWidgetManager.getInstance(this)
        val previewId = mgr.getAppWidgetIds(ComponentName(this, spec.providerClass)).firstOrNull() ?: 0
        val previewViews = when (spec.id) {
            "glass_dock" -> GlassDockWidgetProvider.buildPreviewRemoteViews(this, previewId)
            "speed_dial_ice" -> SpeedDialWidgetProvider.buildPreviewRemoteViews(this, previewId)
            "dot_clock" -> DotClockWidgetProvider.buildPreviewRemoteViews(this, previewId)
            "dot_progress" -> ProgressWidgetProvider.buildPreviewRemoteViews(this, previewId)
            "prayer_times" -> PrayerWidgetProvider.buildPreviewRemoteViews(this, previewId)
            "dot_focus" -> FocusWidgetProvider.buildPreviewRemoteViews(this, previewId)
            "system_stats" -> TelemetryWidgetProvider.buildPreviewRemoteViews(this, previewId)
            "dot_weather" -> WeatherWidgetProvider.buildPreviewRemoteViews(this, previewId)
            "music_bar" -> MusicWidgetProvider.buildPreviewRemoteViews(this, previewId)
            else -> null
        }
        if (!BaseGlassWidgetProvider.requestPinWithPreview(this, spec.providerClass, previewViews)) {
            Toast.makeText(
                this,
                "Long-press your home screen -> Widgets -> DotSuite -> ${spec.title}",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private fun openUrl(url: String) {
        runCatching {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }.onFailure {
            Toast.makeText(this, "No browser found", Toast.LENGTH_SHORT).show()
        }
    }
}
