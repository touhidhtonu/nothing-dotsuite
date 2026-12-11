package com.nothing.glassdock.widgets.dock

import android.Manifest
import android.app.WallpaperManager
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.google.android.material.button.MaterialButtonToggleGroup
import com.google.android.material.chip.ChipGroup
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.slider.Slider
import com.nothing.glassdock.R
import com.nothing.glassdock.core.BaseGlassWidgetProvider
import com.nothing.glassdock.core.GlassAppearanceBinder
import com.nothing.glassdock.core.GlassRenderer
import com.nothing.glassdock.core.GlassStyle
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger

/**
 * Configuration activity for both Wallpaper-baked Stock Glass Dock and 4-slot Home Widget Dock.
 */
class DockConfigActivity : AppCompatActivity() {

    private var appWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
    private var isConfigureLaunch = false
    private var isWallpaperMode = true
    private var awaitingAllFilesPermission = false

    private lateinit var config: DockConfig

    private lateinit var modeToggleGroup: MaterialButtonToggleGroup
    private lateinit var sectionWallpaperMode: LinearLayout
    private lateinit var sectionWidgetMode: LinearLayout
    private lateinit var btnPrimaryAction: MaterialButton

    private lateinit var previewBg: ImageView
    private lateinit var previewSlots: List<ImageView>
    private lateinit var chipGroupStyle: ChipGroup
    private lateinit var sliderOpacity: Slider
    private lateinit var sliderRadius: Slider
    private lateinit var sliderBlur: Slider
    private lateinit var labelOpacity: TextView
    private lateinit var labelRadius: TextView
    private lateinit var labelBlur: TextView

    private lateinit var previewWallpaperDock: ImageView
    private lateinit var sliderWpBottom: Slider
    private lateinit var sliderWpHeight: Slider
    private lateinit var sliderWpMargin: Slider
    private lateinit var labelWpBottom: TextView
    private lateinit var labelWpHeight: TextView
    private lateinit var labelWpMargin: TextView

    private val bgExecutor: ExecutorService = Executors.newSingleThreadExecutor()
    private val previewExecutor: ExecutorService = Executors.newSingleThreadExecutor()
    private val previewGeneration = AtomicInteger(0)
    private var cachedApps: List<DockAppPickerDialog.AppEntry>? = null
    private var baseWallpaperBitmap: Bitmap? = null
    private var previewBaseBitmap: Bitmap? = null
    private var wpBottomPercent = 3.2f
    private var wpHeightPercent = 7.2f
    private var wpMarginPercent = 4.5f

    private val pickWallpaperLauncher = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            if (!DockWallpaperHelper.saveCroppedDockBackground(this, uri, appWidgetId)) {
                Toast.makeText(this, "Could not load image", Toast.LENGTH_SHORT).show()
            }
            renderPreview()
        }
    }

    private val pickFullWallpaperLauncher = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            bgExecutor.execute {
                val bmp = DockWallpaperHelper.loadBitmapFromUri(this, uri)
                if (bmp != null) {
                    DockWallpaperHelper.saveOriginalBackup(this, bmp)
                    setBaseWallpaper(bmp)
                    runOnUiThread { renderWallpaperDockPreview() }
                }
            }
        }
    }

    private val requestLegacyReadPerm = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            tryLoadSystemWallpaper()
        } else {
            Toast.makeText(this, "Permission denied", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setResult(RESULT_CANCELED)
        setContentView(R.layout.activity_dock_config)
        GlassAppearanceBinder.setupEdgeToEdgeScreen(this, R.id.root_scroll, R.id.btn_back_gallery)

        appWidgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        isConfigureLaunch = appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID
        isWallpaperMode = !isConfigureLaunch

        if (!isConfigureLaunch) {
            val mgr = AppWidgetManager.getInstance(this)
            val ids = mgr.getAppWidgetIds(ComponentName(this, GlassDockWidgetProvider::class.java))
            appWidgetId = if (ids.isNotEmpty()) ids[0] else 0
        }

        config = DockPrefs.load(this, appWidgetId)
        wpBottomPercent = config.wpBottomPercent
        wpHeightPercent = config.wpHeightPercent
        wpMarginPercent = config.wpMarginPercent

        bindViews()
        syncUiFromConfig()
        setupListeners()
        updateModeVisibility()

        // Prefer cached clean original wallpaper so re-editing never stacks two glass docks
        val backupFile = DockPrefs.originalStockWallpaperFile(this)
        if (backupFile.exists()) {
            bgExecutor.execute {
                val bmp = BitmapFactory.decodeFile(backupFile.absolutePath)
                if (bmp != null) {
                    runOnUiThread {
                        if (!isFinishing && !isDestroyed) {
                            setBaseWallpaper(bmp)
                            renderWallpaperDockPreview()
                        }
                    }
                }
            }
        } else if (DockWallpaperHelper.hasWallpaperReadPermission(this)) {
            tryLoadSystemWallpaper(silent = true)
        }
        renderPreview()
    }

    override fun onResume() {
        super.onResume()
        if (awaitingAllFilesPermission) {
            awaitingAllFilesPermission = false
            if (DockWallpaperHelper.hasWallpaperReadPermission(this)) {
                tryLoadSystemWallpaper(silent = false)
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        bgExecutor.shutdownNow()
        previewExecutor.shutdownNow()
        baseWallpaperBitmap?.recycle()
        previewBaseBitmap?.recycle()
    }

    private fun bindViews() {
        modeToggleGroup = findViewById(R.id.mode_toggle_group)
        sectionWallpaperMode = findViewById(R.id.section_wallpaper_mode)
        sectionWidgetMode = findViewById(R.id.section_widget_mode)
        btnPrimaryAction = findViewById(R.id.btn_primary_action)

        previewBg = findViewById(R.id.preview_glass_bg)
        previewSlots = listOf(
            findViewById(R.id.preview_slot_1),
            findViewById(R.id.preview_slot_2),
            findViewById(R.id.preview_slot_3),
            findViewById(R.id.preview_slot_4)
        )
        chipGroupStyle = findViewById(R.id.chip_group_style)
        sliderOpacity = findViewById(R.id.slider_opacity)
        sliderRadius = findViewById(R.id.slider_radius)
        sliderBlur = findViewById(R.id.slider_blur)
        labelOpacity = findViewById(R.id.label_opacity)
        labelRadius = findViewById(R.id.label_radius)
        labelBlur = findViewById(R.id.label_blur)

        previewWallpaperDock = findViewById(R.id.preview_wallpaper_dock)
        sliderWpBottom = findViewById(R.id.slider_wp_bottom)
        sliderWpHeight = findViewById(R.id.slider_wp_height)
        sliderWpMargin = findViewById(R.id.slider_wp_margin)
        labelWpBottom = findViewById(R.id.label_wp_bottom)
        labelWpHeight = findViewById(R.id.label_wp_height)
        labelWpMargin = findViewById(R.id.label_wp_margin)
    }

    private fun syncUiFromConfig() {
        modeToggleGroup.check(if (isWallpaperMode) R.id.btn_mode_wallpaper else R.id.btn_mode_widget)
        chipGroupStyle.check(
            when (config.style) {
                GlassStyle.LIGHT_FROST -> R.id.chip_light
                GlassStyle.DARK_FROST -> R.id.chip_dark
                GlassStyle.ULTRA_CLEAR -> R.id.chip_clear
                GlassStyle.NOTHING_FROST -> R.id.chip_nothing
            }
        )
        sliderOpacity.value = config.opacityPercent.toFloat().coerceIn(5f, 90f)
        sliderRadius.value = config.cornerRadiusDp.toFloat().coerceIn(6f, 40f)
        sliderBlur.value = config.blurRadius.toFloat().coerceIn(1f, 25f)
        sliderWpBottom.value = wpBottomPercent.coerceIn(1.0f, 12.0f)
        sliderWpHeight.value = wpHeightPercent.coerceIn(4.5f, 12.0f)
        sliderWpMargin.value = wpMarginPercent.coerceIn(2.0f, 12.0f)
        updateLabels()
    }

    private fun updateLabels() {
        labelOpacity.text = "${config.opacityPercent}%"
        labelRadius.text = "${config.cornerRadiusDp}dp"
        labelBlur.text = "${config.blurRadius}"
        labelWpBottom.text = "%.1f%%".format(wpBottomPercent)
        labelWpHeight.text = "%.1f%%".format(wpHeightPercent)
        labelWpMargin.text = "%.1f%%".format(wpMarginPercent)
    }

    private fun updateModeVisibility() {
        sectionWallpaperMode.visibility = if (isWallpaperMode) View.VISIBLE else View.GONE
        sectionWidgetMode.visibility = if (isWallpaperMode) View.GONE else View.VISIBLE
        btnPrimaryAction.text = if (isWallpaperMode) "APPLY TO HOME WALLPAPER" else "SAVE & APPLY WIDGET"
    }

    private fun setupListeners() {
        modeToggleGroup.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (!isChecked) return@addOnButtonCheckedListener
            isWallpaperMode = checkedId == R.id.btn_mode_wallpaper
            updateModeVisibility()
        }

        previewSlots.forEachIndexed { index, img ->
            img.setOnClickListener { showAppPicker(index) }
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

        val glassSliderListener = Slider.OnChangeListener { _, _, fromUser ->
            if (!fromUser) return@OnChangeListener
            config = config.copy(
                opacityPercent = sliderOpacity.value.toInt(),
                cornerRadiusDp = sliderRadius.value.toInt(),
                blurRadius = sliderBlur.value.toInt()
            )
            updateLabels()
            renderPreview()
        }
        sliderOpacity.addOnChangeListener(glassSliderListener)
        sliderRadius.addOnChangeListener(glassSliderListener)
        sliderBlur.addOnChangeListener(glassSliderListener)

        val wpSliderListener = Slider.OnChangeListener { _, _, fromUser ->
            if (!fromUser) return@OnChangeListener
            wpBottomPercent = sliderWpBottom.value
            wpHeightPercent = sliderWpHeight.value
            wpMarginPercent = sliderWpMargin.value
            updateLabels()
            renderWallpaperDockPreview()
        }
        sliderWpBottom.addOnChangeListener(wpSliderListener)
        sliderWpHeight.addOnChangeListener(wpSliderListener)
        sliderWpMargin.addOnChangeListener(wpSliderListener)

        findViewById<Button>(R.id.btn_load_current_wp).setOnClickListener {
            val backupFile = DockPrefs.originalStockWallpaperFile(this)
            if (backupFile.exists()) {
                bgExecutor.execute {
                    val bmp = BitmapFactory.decodeFile(backupFile.absolutePath)
                    runOnUiThread {
                        if (bmp != null && !isFinishing && !isDestroyed) {
                            setBaseWallpaper(bmp)
                            renderWallpaperDockPreview()
                            Toast.makeText(this, "Loaded clean original wallpaper", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            } else {
                requestAndLoadStockWallpaper()
            }
        }

        findViewById<Button>(R.id.btn_pick_wp_image).setOnClickListener {
            pickFullWallpaperLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }
        findViewById<Button>(R.id.btn_restore_wp).setOnClickListener { restoreOriginalWallpaper() }
        findViewById<Button>(R.id.btn_pick_wallpaper).setOnClickListener {
            pickWallpaperLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }
        findViewById<Button>(R.id.btn_clear_wallpaper).setOnClickListener {
            DockPrefs.wallpaperFile(this, appWidgetId).delete()
            renderPreview()
            Toast.makeText(this, "Widget blur reset", Toast.LENGTH_SHORT).show()
        }
        btnPrimaryAction.setOnClickListener {
            if (isWallpaperMode) applyGlassDockWallpaper() else applyWidgetAndFinish()
        }
        findViewById<Button>(R.id.btn_codium_link).setOnClickListener { openUrl("https://codiumdigital.com") }
        findViewById<Button>(R.id.btn_github_link).setOnClickListener {
            openUrl("https://github.com/touhidhtonu/nothing-dotsuite")
        }
    }

    private fun openUrl(url: String) {
        runCatching { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
            .onFailure { Toast.makeText(this, "No browser found", Toast.LENGTH_SHORT).show() }
    }

    private fun requestAndLoadStockWallpaper() {
        if (DockWallpaperHelper.hasWallpaperReadPermission(this)) {
            tryLoadSystemWallpaper(silent = false)
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            MaterialAlertDialogBuilder(this)
                .setTitle("Allow Stock Wallpaper Access")
                .setMessage("Android 13–15 requires 'All files access' to read your active Nothing OS stock wallpaper directly without picking from Gallery.")
                .setPositiveButton("Open Settings") { _, _ ->
                    awaitingAllFilesPermission = true
                    startActivity(
                        Intent(
                            Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                            Uri.parse("package:$packageName")
                        )
                    )
                }
                .setNegativeButton("Pick from Gallery") { _, _ ->
                    pickFullWallpaperLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }
                .show()
        } else {
            requestLegacyReadPerm.launch(Manifest.permission.READ_EXTERNAL_STORAGE)
        }
    }

    private fun setBaseWallpaper(bmp: Bitmap) {
        val oldFull = baseWallpaperBitmap
        val oldPreview = previewBaseBitmap
        baseWallpaperBitmap = bmp
        previewBaseBitmap = Bitmap.createScaledBitmap(bmp, 360, 800, true)
        if (oldFull != null && oldFull !== bmp) oldFull.recycle()
        if (oldPreview != null) oldPreview.recycle()
    }

    private fun restoreOriginalWallpaper() {
        val backupFile = DockPrefs.originalStockWallpaperFile(this)
        if (!backupFile.exists()) {
            Toast.makeText(this, "No original wallpaper backup saved yet", Toast.LENGTH_SHORT).show()
            return
        }
        bgExecutor.execute {
            val bmp = BitmapFactory.decodeFile(backupFile.absolutePath)
            val result = runCatching {
                if (bmp != null) {
                    WallpaperManager.getInstance(this).setBitmap(bmp, null, true, WallpaperManager.FLAG_SYSTEM)
                }
            }
            runOnUiThread {
                if (isFinishing || isDestroyed) return@runOnUiThread
                result.onSuccess {
                    backupFile.delete()
                    if (bmp != null) {
                        setBaseWallpaper(bmp)
                        renderWallpaperDockPreview()
                    }
                    Toast.makeText(this, "Original wallpaper restored!", Toast.LENGTH_SHORT).show()
                }.onFailure {
                    Toast.makeText(this, "Restore failed: ${it.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun tryLoadSystemWallpaper(silent: Boolean = false) {
        bgExecutor.execute {
            val loaded = DockWallpaperHelper.readSystemWallpaper(this)
            if (loaded != null) DockWallpaperHelper.saveOriginalBackup(this, loaded)

            runOnUiThread {
                if (isFinishing || isDestroyed) return@runOnUiThread
                if (loaded != null) {
                    setBaseWallpaper(loaded)
                    renderWallpaperDockPreview()
                    if (!silent) Toast.makeText(this, "Stock wallpaper loaded!", Toast.LENGTH_SHORT).show()
                } else if (!silent) {
                    Toast.makeText(this, "Could not read live/system wallpaper — try Gallery instead", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun renderPreview() {
        previewBg.setImageBitmap(
            GlassRenderer.renderDockBackground(
                context = this,
                style = config.style,
                opacityPercent = config.opacityPercent,
                cornerRadiusDp = config.cornerRadiusDp,
                blurRadius = config.blurRadius,
                wallpaperFile = DockPrefs.wallpaperFile(this, appWidgetId)
            )
        )
        previewSlots.forEachIndexed { idx, img ->
            val pkg = config.slots.getOrNull(idx)
            if (pkg != null) {
                runCatching { img.setImageDrawable(packageManager.getApplicationIcon(pkg)) }
                    .onFailure { img.setImageResource(R.drawable.ic_placeholder_app) }
            } else {
                img.setImageResource(R.drawable.ic_placeholder_app)
            }
        }
        renderWallpaperDockPreview()
    }

    private fun renderWallpaperDockPreview() {
        val gen = previewGeneration.incrementAndGet()
        val snapshotConfig = config
        val bottom = wpBottomPercent
        val height = wpHeightPercent
        val margin = wpMarginPercent
        val base = previewBaseBitmap?.takeIf { !it.isRecycled }
            ?: DockWallpaperHelper.createFallbackGradientBitmap(360, 800).also { previewBaseBitmap = it }

        previewExecutor.execute {
            if (gen != previewGeneration.get()) return@execute
            val full = GlassRenderer.renderWallpaperWithGlassDock(
                context = this,
                baseWallpaper = base,
                style = snapshotConfig.style,
                opacityPercent = snapshotConfig.opacityPercent,
                cornerRadiusDp = snapshotConfig.cornerRadiusDp,
                blurRadius = snapshotConfig.blurRadius,
                screenWidth = 360,
                screenHeight = 800,
                bottomOffsetPercent = bottom,
                dockHeightPercent = height,
                sideMarginPercent = margin
            )
            val cropY = (full.height * 0.72f).toInt()
            val bottomCrop = Bitmap.createBitmap(full, 0, cropY, full.width, full.height - cropY)
            full.recycle()

            runOnUiThread {
                if (!isFinishing && !isDestroyed && gen == previewGeneration.get()) {
                    previewWallpaperDock.setImageBitmap(bottomCrop)
                } else {
                    bottomCrop.recycle()
                }
            }
        }
    }

    private fun applyGlassDockWallpaper() {
        btnPrimaryAction.isEnabled = false
        btnPrimaryAction.text = "APPLYING..."

        config = config.copy(
            wpBottomPercent = wpBottomPercent,
            wpHeightPercent = wpHeightPercent,
            wpMarginPercent = wpMarginPercent
        )
        val snapshotConfig = config
        val bottom = wpBottomPercent
        val height = wpHeightPercent
        val margin = wpMarginPercent
        val dm = resources.displayMetrics
        val screenW = dm.widthPixels.coerceIn(1080, 1440)
        val screenH = dm.heightPixels.coerceIn(2200, 3200)

        bgExecutor.execute {
            DockPrefs.save(this, appWidgetId, snapshotConfig)
            val base = baseWallpaperBitmap?.takeIf { !it.isRecycled }
                ?: DockWallpaperHelper.createFallbackGradientBitmap(1080, 2400).also { baseWallpaperBitmap = it }
            val baked = GlassRenderer.renderWallpaperWithGlassDock(
                context = this,
                baseWallpaper = base,
                style = snapshotConfig.style,
                opacityPercent = snapshotConfig.opacityPercent,
                cornerRadiusDp = snapshotConfig.cornerRadiusDp,
                blurRadius = snapshotConfig.blurRadius,
                screenWidth = screenW,
                screenHeight = screenH,
                bottomOffsetPercent = bottom,
                dockHeightPercent = height,
                sideMarginPercent = margin
            )
            val result = runCatching {
                WallpaperManager.getInstance(this).setBitmap(baked, null, true, WallpaperManager.FLAG_SYSTEM)
            }
            baked.recycle()

            runOnUiThread {
                if (isFinishing || isDestroyed) return@runOnUiThread
                btnPrimaryAction.isEnabled = true
                btnPrimaryAction.text = "APPLY TO HOME WALLPAPER"
                result.onSuccess {
                    Toast.makeText(this, "iPhone Glass Dock applied!", Toast.LENGTH_SHORT).show()
                }.onFailure {
                    Toast.makeText(this, "Failed: ${it.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun showAppPicker(slotIndex: Int) {
        val existing = cachedApps
        if (existing != null) {
            DockAppPickerDialog.show(this, slotIndex, existing) { pkg -> onSlotAppSelected(slotIndex, pkg) }
            return
        }
        Toast.makeText(this, "Loading apps...", Toast.LENGTH_SHORT).show()
        bgExecutor.execute {
            val apps = DockAppPickerDialog.loadInstalledApps(packageManager)
            cachedApps = apps
            runOnUiThread {
                if (!isFinishing && !isDestroyed) {
                    DockAppPickerDialog.show(this, slotIndex, apps) { pkg -> onSlotAppSelected(slotIndex, pkg) }
                }
            }
        }
    }

    private fun onSlotAppSelected(slotIndex: Int, pkg: String) {
        val updatedSlots = config.slots.toMutableList()
        updatedSlots[slotIndex] = pkg
        config = config.copy(slots = updatedSlots)
        renderPreview()
    }

    private fun applyWidgetAndFinish() {
        DockPrefs.save(this, appWidgetId, config)
        val mgr = AppWidgetManager.getInstance(this)
        if (isConfigureLaunch) {
            GlassDockWidgetProvider.updateWidget(this, mgr, appWidgetId)
            setResult(RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId))
            finish()
            return
        }

        val existingIds = mgr.getAppWidgetIds(ComponentName(this, GlassDockWidgetProvider::class.java))
        if (existingIds.isNotEmpty()) {
            existingIds.forEach { id ->
                DockPrefs.save(this, id, config)
                GlassDockWidgetProvider.updateWidget(this, mgr, id)
            }
            Toast.makeText(this, "Glass Dock widget updated!", Toast.LENGTH_SHORT).show()
            finish()
        } else if (BaseGlassWidgetProvider.requestPinWithPreview(
                context = this,
                providerClass = GlassDockWidgetProvider::class.java,
                previewViews = GlassDockWidgetProvider.buildPreviewRemoteViews(this, appWidgetId)
            )
        ) {
            // Pin confirmation dialog opened with live RemoteViews preview
        } else {
            Toast.makeText(
                this,
                "Saved! Long-press home screen -> Widgets -> DotSuite Glass Dock.",
                Toast.LENGTH_LONG
            ).show()
        }
    }
}
