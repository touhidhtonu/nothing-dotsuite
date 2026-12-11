package com.nothing.glassdock.gallery

import android.appwidget.AppWidgetManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.google.android.material.chip.ChipGroup
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.nothing.glassdock.R
import com.nothing.glassdock.core.BaseGlassWidgetProvider
import com.nothing.glassdock.core.GlassAppearanceBinder
import com.nothing.glassdock.presets.PresetCodec
import com.nothing.glassdock.presets.PresetManager
import com.nothing.glassdock.registry.DotWidgetRegistry
import com.nothing.glassdock.registry.DotWidgetSpec

/**
 * Main entry screen showcasing all widgets registered in [DotWidgetRegistry],
 * category filters, global preset sync, and open-source contributor credits.
 */
class MainActivity : AppCompatActivity() {

    private var selectedCategory: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_widget_gallery)
        GlassAppearanceBinder.setupEdgeToEdgeScreen(this, R.id.gallery_root_scroll)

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
        DotWidgetRegistry.widgets.forEach { spec ->
            spec.adapter?.refreshAll(this)
        }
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
            PresetManager.applyGlobally(this, PresetCodec.builtInPresets[idx].second)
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
                openBtn.setOnClickListener { startActivity(Intent(this, spec.configActivityClass)) }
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
        val mgr = AppWidgetManager.getInstance(this)
        val existingId = mgr.getAppWidgetIds(ComponentName(this, spec.providerClass)).firstOrNull() ?: 0
        val adapter = spec.adapter
        val layoutRes = adapter?.resolvePreviewLayoutRes(this, spec.previewLayoutResId, existingId)
            ?: spec.previewLayoutResId

        if (layoutRes == null) {
            holder.visibility = View.GONE
            return
        }
        holder.visibility = View.VISIBLE

        val density = resources.displayMetrics.density
        val customHeightDp = adapter?.previewHeightDp
        val targetH = if (customHeightDp != null) {
            (customHeightDp * density).toInt()
        } else {
            ViewGroup.LayoutParams.MATCH_PARENT
        }
        holder.layoutParams = holder.layoutParams.apply {
            height = if (customHeightDp != null) ((customHeightDp + 34) * density).toInt() else (176 * density).toInt()
        }

        val preview = inflater.inflate(layoutRes, holder, false)
        holder.addView(preview, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, targetH, Gravity.CENTER))
        adapter?.bindGalleryPreview(this, preview, existingId)
    }

    private fun pinWidget(spec: DotWidgetSpec) {
        val mgr = AppWidgetManager.getInstance(this)
        val previewId = mgr.getAppWidgetIds(ComponentName(this, spec.providerClass)).firstOrNull() ?: 0
        val previewViews = spec.adapter?.buildPinPreview(this, previewId)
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
