package com.nothing.glassdock

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.ListView
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.chip.ChipGroup
import java.io.FileOutputStream

class DockConfigActivity : AppCompatActivity() {

    private var appWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
    private var isConfigureLaunch = false

    private lateinit var config: DockConfig

    private lateinit var previewBg: ImageView
    private lateinit var previewSlots: List<ImageView>
    private lateinit var slotButtons: List<Button>
    private lateinit var chipGroupStyle: ChipGroup
    private lateinit var seekOpacity: SeekBar
    private lateinit var seekRadius: SeekBar
    private lateinit var seekBlur: SeekBar
    private lateinit var labelOpacity: TextView
    private lateinit var labelRadius: TextView
    private lateinit var labelBlur: TextView

    private val pickWallpaperLauncher = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            saveCroppedDockWallpaper(uri)
            renderPreview()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setResult(RESULT_CANCELED)
        setContentView(R.layout.activity_dock_config)

        appWidgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        isConfigureLaunch = appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID

        if (!isConfigureLaunch) {
            // Launched from app drawer: edit existing widget if present, else use ID 0 for preview/pinning
            val mgr = AppWidgetManager.getInstance(this)
            val ids = mgr.getAppWidgetIds(ComponentName(this, GlassDockWidgetProvider::class.java))
            appWidgetId = if (ids.isNotEmpty()) ids[0] else 0
        }

        config = DockPrefs.load(this, appWidgetId)

        bindViews()
        syncUiFromConfig()
        setupListeners()
        renderPreview()
    }

    private fun bindViews() {
        previewBg = findViewById(R.id.preview_glass_bg)
        previewSlots = listOf(
            findViewById(R.id.preview_slot_1),
            findViewById(R.id.preview_slot_2),
            findViewById(R.id.preview_slot_3),
            findViewById(R.id.preview_slot_4)
        )
        slotButtons = listOf(
            findViewById(R.id.btn_slot_1),
            findViewById(R.id.btn_slot_2),
            findViewById(R.id.btn_slot_3),
            findViewById(R.id.btn_slot_4)
        )
        chipGroupStyle = findViewById(R.id.chip_group_style)
        seekOpacity = findViewById(R.id.seek_opacity)
        seekRadius = findViewById(R.id.seek_radius)
        seekBlur = findViewById(R.id.seek_blur)
        labelOpacity = findViewById(R.id.label_opacity)
        labelRadius = findViewById(R.id.label_radius)
        labelBlur = findViewById(R.id.label_blur)
    }

    private fun syncUiFromConfig() {
        val chipId = when (config.style) {
            GlassStyle.LIGHT_FROST -> R.id.chip_light
            GlassStyle.DARK_FROST -> R.id.chip_dark
            GlassStyle.ULTRA_CLEAR -> R.id.chip_clear
            GlassStyle.NOTHING_FROST -> R.id.chip_nothing
        }
        chipGroupStyle.check(chipId)

        seekOpacity.progress = (config.opacityPercent - 5).coerceIn(0, 85)
        seekRadius.progress = (config.cornerRadiusDp - 6).coerceIn(0, 34)
        seekBlur.progress = (config.blurRadius - 1).coerceIn(0, 24)

        updateLabels()
        updateSlotButtons()
    }

    private fun updateLabels() {
        labelOpacity.text = "Glass Opacity: ${config.opacityPercent}%"
        labelRadius.text = "Corner Radius: ${config.cornerRadiusDp}dp"
        labelBlur.text = "Wallpaper Blur: ${config.blurRadius}"
    }

    private fun updateSlotButtons() {
        val pm = packageManager
        slotButtons.forEachIndexed { idx, btn ->
            val pkg = config.slots.getOrNull(idx)
            val label = if (pkg != null) {
                runCatching {
                    val info = pm.getApplicationInfo(pkg, 0)
                    pm.getApplicationLabel(info).toString()
                }.getOrDefault("App ${idx + 1}")
            } else {
                "Pick App"
            }
            btn.text = label
        }
    }

    private fun setupListeners() {
        slotButtons.forEachIndexed { index, button ->
            button.setOnClickListener { showAppPicker(index) }
        }

        chipGroupStyle.setOnCheckedStateChangeListener { _, checkedIds ->
            val checked = checkedIds.firstOrNull() ?: return@setOnCheckedStateChangeListener
            val style = when (checked) {
                R.id.chip_dark -> GlassStyle.DARK_FROST
                R.id.chip_clear -> GlassStyle.ULTRA_CLEAR
                R.id.chip_nothing -> GlassStyle.NOTHING_FROST
                else -> GlassStyle.LIGHT_FROST
            }
            config = config.copy(style = style)
            renderPreview()
        }

        val sliderListener = object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                if (!fromUser) return
                config = config.copy(
                    opacityPercent = seekOpacity.progress + 5,
                    cornerRadiusDp = seekRadius.progress + 6,
                    blurRadius = seekBlur.progress + 1
                )
                updateLabels()
                renderPreview()
            }

            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        }
        seekOpacity.setOnSeekBarChangeListener(sliderListener)
        seekRadius.setOnSeekBarChangeListener(sliderListener)
        seekBlur.setOnSeekBarChangeListener(sliderListener)

        findViewById<Button>(R.id.btn_pick_wallpaper).setOnClickListener {
            pickWallpaperLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        }

        findViewById<Button>(R.id.btn_clear_wallpaper).setOnClickListener {
            DockPrefs.wallpaperFile(this, appWidgetId).delete()
            renderPreview()
            Toast.makeText(this, "Wallpaper blur reset", Toast.LENGTH_SHORT).show()
        }

        findViewById<Button>(R.id.btn_apply).setOnClickListener {
            applyAndFinish()
        }
    }

    private fun renderPreview() {
        val bg = GlassRenderer.renderDockBackground(this, appWidgetId, config)
        previewBg.setImageBitmap(bg)

        val pm = packageManager
        previewSlots.forEachIndexed { idx, img ->
            val pkg = config.slots.getOrNull(idx)
            if (pkg != null) {
                runCatching {
                    img.setImageDrawable(pm.getApplicationIcon(pkg))
                }.onFailure {
                    img.setImageResource(R.drawable.ic_placeholder_app)
                }
            } else {
                img.setImageResource(R.drawable.ic_placeholder_app)
            }
        }
    }

    private fun saveCroppedDockWallpaper(uri: Uri) {
        runCatching {
            contentResolver.openInputStream(uri)?.use { stream ->
                val full = BitmapFactory.decodeStream(stream) ?: return
                // Crop the bottom 16% of the wallpaper where the dock sits
                val cropH = (full.height * 0.16f).toInt().coerceAtLeast(60)
                val cropY = (full.height - cropH - (full.height * 0.03f).toInt()).coerceAtLeast(0)
                val cropped = Bitmap.createBitmap(full, 0, cropY, full.width, cropH)
                val scaled = Bitmap.createScaledBitmap(cropped, 480, 110, true)
                FileOutputStream(DockPrefs.wallpaperFile(this, appWidgetId)).use { out ->
                    scaled.compress(Bitmap.CompressFormat.PNG, 90, out)
                }
                if (scaled !== cropped) scaled.recycle()
                if (cropped !== full) cropped.recycle()
                full.recycle()
            }
        }.onFailure {
            Toast.makeText(this, "Could not load image", Toast.LENGTH_SHORT).show()
        }
    }

    private data class AppEntry(val label: String, val packageName: String, val icon: Drawable)

    private fun showAppPicker(slotIndex: Int) {
        val pm = packageManager
        val mainIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val apps = pm.queryIntentActivities(mainIntent, 0)
            .map {
                AppEntry(
                    label = it.loadLabel(pm).toString(),
                    packageName = it.activityInfo.packageName,
                    icon = it.loadIcon(pm)
                )
            }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }

        val container = android.widget.LinearLayout(this).apply {
            orientation = android.widget.LinearLayout.VERTICAL
            setPadding(24, 20, 24, 8)
        }
        val searchBox = EditText(this).apply {
            hint = "Search apps..."
            setSingleLine()
        }
        val listView = ListView(this)
        container.addView(searchBox)
        container.addView(listView)

        val filtered = apps.toMutableList()
        val adapter = object : ArrayAdapter<AppEntry>(this, R.layout.item_app_picker, filtered) {
            override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                val row = convertView ?: LayoutInflater.from(context)
                    .inflate(R.layout.item_app_picker, parent, false)
                val item = getItem(position)!!
                row.findViewById<ImageView>(R.id.app_icon).setImageDrawable(item.icon)
                row.findViewById<TextView>(R.id.app_label).text = item.label
                return row
            }
        }
        listView.adapter = adapter

        searchBox.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val q = s?.toString()?.trim()?.lowercase().orEmpty()
                filtered.clear()
                if (q.isEmpty()) {
                    filtered.addAll(apps)
                } else {
                    filtered.addAll(apps.filter { it.label.lowercase().contains(q) })
                }
                adapter.notifyDataSetChanged()
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        val dialog = AlertDialog.Builder(this)
            .setTitle("Choose App for Slot ${slotIndex + 1}")
            .setView(container)
            .setNegativeButton("Cancel", null)
            .create()

        listView.setOnItemClickListener { _, _, position, _ ->
            val selected = filtered[position]
            val updatedSlots = config.slots.toMutableList()
            updatedSlots[slotIndex] = selected.packageName
            config = config.copy(slots = updatedSlots)
            updateSlotButtons()
            renderPreview()
            dialog.dismiss()
        }

        dialog.show()
    }

    private fun applyAndFinish() {
        DockPrefs.save(this, appWidgetId, config)
        val mgr = AppWidgetManager.getInstance(this)

        if (isConfigureLaunch) {
            GlassDockWidgetProvider.updateWidget(this, mgr, appWidgetId)
            val resultValue = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            setResult(RESULT_OK, resultValue)
            finish()
            return
        }

        val existingIds = mgr.getAppWidgetIds(ComponentName(this, GlassDockWidgetProvider::class.java))
        if (existingIds.isNotEmpty()) {
            existingIds.forEach { id ->
                DockPrefs.save(this, id, config)
                GlassDockWidgetProvider.updateWidget(this, mgr, id)
            }
            Toast.makeText(this, "Glass Dock updated!", Toast.LENGTH_SHORT).show()
        } else if (mgr.isRequestPinAppWidgetSupported) {
            mgr.requestPinAppWidget(
                ComponentName(this, GlassDockWidgetProvider::class.java),
                null,
                null
            )
        } else {
            Toast.makeText(
                this,
                "Saved! Long-press home screen -> Widgets -> Nothing Glass Dock to add.",
                Toast.LENGTH_LONG
            ).show()
        }
    }
}
