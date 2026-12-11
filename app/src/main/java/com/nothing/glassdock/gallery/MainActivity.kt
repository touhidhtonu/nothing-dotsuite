package com.nothing.glassdock.gallery

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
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
import com.nothing.glassdock.R
import com.nothing.glassdock.core.BaseGlassWidgetProvider
import com.nothing.glassdock.core.GlassRenderer
import com.nothing.glassdock.registry.DotWidgetRegistry
import com.nothing.glassdock.registry.DotWidgetSpec
import com.nothing.glassdock.widgets.clock.DotClockBinder
import com.nothing.glassdock.widgets.clock.DotClockPrefs
import com.nothing.glassdock.widgets.clock.DotClockWidgetProvider
import com.nothing.glassdock.widgets.dock.DockPrefs
import com.nothing.glassdock.widgets.dock.GlassDockWidgetProvider
import com.nothing.glassdock.widgets.prayer.PrayerPrefs
import com.nothing.glassdock.widgets.prayer.PrayerRenderer
import com.nothing.glassdock.widgets.prayer.PrayerWidgetProvider
import com.nothing.glassdock.widgets.progress.ProgressPrefs
import com.nothing.glassdock.widgets.progress.ProgressRenderer
import com.nothing.glassdock.widgets.progress.ProgressWidgetProvider
import com.nothing.glassdock.widgets.speeddial.SpeedDialPrefs
import com.nothing.glassdock.widgets.speeddial.SpeedDialWidgetProvider

class MainActivity : AppCompatActivity() {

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
        DotClockWidgetProvider.updateAllWidgets(this)
        DotClockWidgetProvider.scheduleNextMidnightUpdate(this)
        ProgressWidgetProvider.updateAllWidgets(this)
        PrayerWidgetProvider.updateAllWidgets(this)
        PrayerWidgetProvider.scheduleNextPrayerTick(this)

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
        DotClockWidgetProvider.updateAllWidgets(this)
        DotClockWidgetProvider.scheduleNextMidnightUpdate(this)
        ProgressWidgetProvider.updateAllWidgets(this)
        PrayerWidgetProvider.updateAllWidgets(this)
        PrayerWidgetProvider.scheduleNextPrayerTick(this)
    }

    private fun renderWidgetGallery() {
        val widgets = DotWidgetRegistry.widgets
        findViewById<TextView>(R.id.badge_widget_count).text =
            if (widgets.size == 1) "1 WIDGET" else "${widgets.size} WIDGETS"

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
        val isCompact = spec.id == "glass_dock" || spec.id == "dot_progress"
        val targetH = if (spec.id == "glass_dock") {
            (72 * density).toInt()
        } else if (spec.id == "dot_progress") {
            (98 * density).toInt()
        } else {
            ViewGroup.LayoutParams.MATCH_PARENT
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
