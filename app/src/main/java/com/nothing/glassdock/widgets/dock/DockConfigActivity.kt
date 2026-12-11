package com.nothing.glassdock.widgets.dock

import android.Manifest
import android.app.WallpaperManager
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.Settings
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.button.MaterialButton
import com.google.android.material.button.MaterialButtonToggleGroup
import com.google.android.material.chip.ChipGroup
import com.google.android.material.slider.Slider
import com.nothing.glassdock.R
import com.nothing.glassdock.core.BaseGlassWidgetProvider
import com.nothing.glassdock.core.GlassRenderer
import com.nothing.glassdock.core.GlassStyle
import java.io.FileOutputStream
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger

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
    private var cachedApps: List<AppEntry>? = null
    private var baseWallpaperBitmap: Bitmap? = null
    private var previewBaseBitmap: Bitmap? = null
    private var wpBottomPercent = 3.2f
    private var wpHeightPercent = 7.2f
    private var wpMarginPercent = 4.5f

    private val pickWallpaperLauncher = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            saveCroppedDockWallpaper(uri)
            renderPreview()
        }
    }

    private val pickFullWallpaperLauncher = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            bgExecutor.execute {
                val bmp = loadBitmapFromUri(uri)
                if (bmp != null) {
                    saveOriginalBackup(bmp)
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

        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }

        val rootScroll = findViewById<View>(R.id.root_scroll)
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
        } else if (hasWallpaperReadPermission()) {
            tryLoadSystemWallpaper(silent = true)
        }
        renderPreview()
    }

    override fun onResume() {
        super.onResume()
        if (awaitingAllFilesPermission) {
            awaitingAllFilesPermission = false
            if (hasWallpaperReadPermission()) {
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

        val chipId = when (config.style) {
            GlassStyle.LIGHT_FROST -> R.id.chip_light
            GlassStyle.DARK_FROST -> R.id.chip_dark
            GlassStyle.ULTRA_CLEAR -> R.id.chip_clear
            GlassStyle.NOTHING_FROST -> R.id.chip_nothing
        }
        chipGroupStyle.check(chipId)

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
        btnPrimaryAction.text = if (isWallpaperMode) {
            "APPLY TO HOME WALLPAPER"
        } else {
            "SAVE & APPLY WIDGET"
        }
    }

    private fun setupListeners() {
        modeToggleGroup.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (!isChecked) return@addOnButtonCheckedListener
            isWallpaperMode = checkedId == R.id.btn_mode_wallpaper
            updateModeVisibility()
        }

        // Tap any icon directly in the widget preview to change that app slot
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
            labelWpBottom.text = "%.1f%%".format(wpBottomPercent)
            labelWpHeight.text = "%.1f%%".format(wpHeightPercent)
            labelWpMargin.text = "%.1f%%".format(wpMarginPercent)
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
            pickFullWallpaperLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        }

        findViewById<Button>(R.id.btn_restore_wp).setOnClickListener {
            restoreOriginalWallpaper()
        }

        findViewById<Button>(R.id.btn_pick_wallpaper).setOnClickListener {
            pickWallpaperLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        }

        findViewById<Button>(R.id.btn_clear_wallpaper).setOnClickListener {
            DockPrefs.wallpaperFile(this, appWidgetId).delete()
            renderPreview()
            Toast.makeText(this, "Widget blur reset", Toast.LENGTH_SHORT).show()
        }

        btnPrimaryAction.setOnClickListener {
            if (isWallpaperMode) {
                applyGlassDockWallpaper()
            } else {
                applyWidgetAndFinish()
            }
        }

        findViewById<View>(R.id.btn_back_gallery).setOnClickListener {
            finish()
        }

        findViewById<Button>(R.id.btn_codium_link).setOnClickListener {
            openUrl("https://codiumdigital.com")
        }

        findViewById<Button>(R.id.btn_github_link).setOnClickListener {
            openUrl("https://github.com/touhidhtonu/nothing-dotsuite")
        }
    }

    private fun openUrl(url: String) {
        runCatching {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }.onFailure {
            Toast.makeText(this, "No browser found", Toast.LENGTH_SHORT).show()
        }
    }

    private fun hasWallpaperReadPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Environment.isExternalStorageManager()
        } else {
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.READ_EXTERNAL_STORAGE
            ) == PackageManager.PERMISSION_GRANTED
        }
    }

    private fun requestAndLoadStockWallpaper() {
        if (hasWallpaperReadPermission()) {
            tryLoadSystemWallpaper(silent = false)
            return
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            AlertDialog.Builder(this)
                .setTitle("Allow Stock Wallpaper Access")
                .setMessage("Android 13–15 requires 'All files access' to read your active Nothing OS stock wallpaper directly without picking from Gallery.")
                .setPositiveButton("Open Settings") { _, _ ->
                    awaitingAllFilesPermission = true
                    val intent = Intent(
                        Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                        Uri.parse("package:$packageName")
                    )
                    startActivity(intent)
                }
                .setNegativeButton("Pick from Gallery") { _, _ ->
                    pickFullWallpaperLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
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

    private fun saveOriginalBackup(bmp: Bitmap) {
        runCatching {
            FileOutputStream(DockPrefs.originalStockWallpaperFile(this)).use { out ->
                bmp.compress(Bitmap.CompressFormat.PNG, 95, out)
            }
        }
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
            val loaded = runCatching {
                val wm = WallpaperManager.getInstance(this)
                val pfd = wm.getWallpaperFile(WallpaperManager.FLAG_SYSTEM)
                if (pfd != null) {
                    pfd.use { fd ->
                        BitmapFactory.decodeFileDescriptor(fd.fileDescriptor)
                    }
                } else {
                    val drawable = wm.wallpaperInfo?.loadThumbnail(packageManager) ?: wm.drawable
                    if (drawable != null) {
                        val w = drawable.intrinsicWidth.coerceIn(720, 1440)
                        val h = drawable.intrinsicHeight.coerceIn(1280, 2880)
                        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                        val c = Canvas(bmp)
                        drawable.setBounds(0, 0, w, h)
                        drawable.draw(c)
                        bmp
                    } else {
                        null
                    }
                }
            }.getOrNull()

            if (loaded != null) {
                saveOriginalBackup(loaded)
            }

            runOnUiThread {
                if (isFinishing || isDestroyed) return@runOnUiThread
                if (loaded != null) {
                    setBaseWallpaper(loaded)
                    renderWallpaperDockPreview()
                    if (!silent) {
                        Toast.makeText(this, "Stock wallpaper loaded!", Toast.LENGTH_SHORT).show()
                    }
                } else if (!silent) {
                    Toast.makeText(
                        this,
                        "Could not read live/system wallpaper — try Gallery instead",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    private fun renderPreview() {
        val bg = GlassRenderer.renderDockBackground(
            context = this,
            style = config.style,
            opacityPercent = config.opacityPercent,
            cornerRadiusDp = config.cornerRadiusDp,
            blurRadius = config.blurRadius,
            wallpaperFile = DockPrefs.wallpaperFile(this, appWidgetId)
        )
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

        renderWallpaperDockPreview()
    }

    private fun loadBitmapFromUri(uri: Uri): Bitmap? {
        return runCatching {
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
            var sample = 1
            while (opts.outWidth / sample > 1440 || opts.outHeight / sample > 3000) {
                sample *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
            contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, decodeOpts) }
        }.getOrNull()
    }

    private fun getOrCreatePreviewBase(): Bitmap {
        previewBaseBitmap?.let { if (!it.isRecycled) return it }
        val bmp = Bitmap.createBitmap(360, 800, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val paint = Paint().apply {
            shader = LinearGradient(
                0f, 0f, 360f, 800f,
                intArrayOf(Color.parseColor("#141418"), Color.parseColor("#23232A"), Color.parseColor("#0A0A0D")),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, 360f, 800f, paint)
        previewBaseBitmap = bmp
        return bmp
    }

    private fun getOrCreateFullBase(): Bitmap {
        baseWallpaperBitmap?.let { if (!it.isRecycled) return it }
        val bmp = Bitmap.createBitmap(1080, 2400, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val paint = Paint().apply {
            shader = LinearGradient(
                0f, 0f, 1080f, 2400f,
                intArrayOf(Color.parseColor("#141418"), Color.parseColor("#23232A"), Color.parseColor("#0A0A0D")),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, 1080f, 2400f, paint)
        baseWallpaperBitmap = bmp
        return bmp
    }

    private fun renderWallpaperDockPreview() {
        val gen = previewGeneration.incrementAndGet()
        val snapshotConfig = config
        val bottom = wpBottomPercent
        val height = wpHeightPercent
        val margin = wpMarginPercent
        val base = getOrCreatePreviewBase()

        previewExecutor.execute {
            // Skip stale frames when user drags sliders rapidly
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
            val base = getOrCreateFullBase()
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
                val wm = WallpaperManager.getInstance(this)
                wm.setBitmap(baked, null, true, WallpaperManager.FLAG_SYSTEM)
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

    private fun saveCroppedDockWallpaper(uri: Uri) {
        runCatching {
            contentResolver.openInputStream(uri)?.use { stream ->
                val full = BitmapFactory.decodeStream(stream) ?: return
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
        val existing = cachedApps
        if (existing != null) {
            openAppPickerDialog(slotIndex, existing)
            return
        }

        Toast.makeText(this, "Loading apps...", Toast.LENGTH_SHORT).show()
        bgExecutor.execute {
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
            cachedApps = apps
            runOnUiThread {
                if (!isFinishing && !isDestroyed) {
                    openAppPickerDialog(slotIndex, apps)
                }
            }
        }
    }

    private fun openAppPickerDialog(slotIndex: Int, apps: List<AppEntry>) {

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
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
            renderPreview()
            dialog.dismiss()
        }

        dialog.show()
    }

    private fun applyWidgetAndFinish() {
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
            Toast.makeText(this, "Glass Dock Widget updated!", Toast.LENGTH_SHORT).show()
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
                "Saved! Long-press home screen -> Widgets -> Nothing Glass Dock to add.",
                Toast.LENGTH_LONG
            ).show()
        }
    }
}
