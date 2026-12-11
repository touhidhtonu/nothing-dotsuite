package com.nothing.glassdock.core

import android.app.Activity
import android.view.View
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import android.widget.TextView
import com.google.android.material.button.MaterialButton
import com.google.android.material.chip.ChipGroup
import com.google.android.material.slider.Slider
import com.nothing.glassdock.R
import com.nothing.glassdock.widgets.clock.ClockAccent
import com.nothing.glassdock.widgets.clock.ClockTextMode

/**
 * Shared visual configuration properties common across all DotSuite glass widgets.
 */
data class GlassVisualState(
    val style: GlassStyle = GlassStyle.NOTHING_FROST,
    val opacityPercent: Int = 54,
    val cornerRadiusDp: Int = 28,
    val blurRadius: Int = 18,
    val accent: ClockAccent = ClockAccent.NOTHING_RED,
    val textMode: ClockTextMode = ClockTextMode.AUTO
) {
    fun resolvedPrimaryTextColor(): Int = when (textMode) {
        ClockTextMode.LIGHT -> 0xFFFFFFFF.toInt()
        ClockTextMode.DARK -> 0xFF141418.toInt()
        ClockTextMode.AUTO -> if (style == GlassStyle.LIGHT_FROST) 0xFF141418.toInt() else 0xFFFFFFFF.toInt()
    }

    fun resolvedSecondaryTextColor(): Int = when (textMode) {
        ClockTextMode.LIGHT -> 0xB8FFFFFF.toInt()
        ClockTextMode.DARK -> 0xB0141418.toInt()
        ClockTextMode.AUTO -> if (style == GlassStyle.LIGHT_FROST) 0xB0141418.toInt() else 0xB8FFFFFF.toInt()
    }
}

/**
 * Shared activity & UI binding helpers for consistent Nothing-inspired edge-to-edge padding
 * and glass appearance customization across all widget config screens.
 */
object GlassAppearanceBinder {

    fun setupEdgeToEdgeScreen(activity: Activity, rootScrollId: Int, backButtonId: Int? = null) {
        WindowCompat.getInsetsController(activity.window, activity.window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }
        val rootScroll = activity.findViewById<View>(rootScrollId)
        val baseTop = rootScroll.paddingTop
        val baseBottom = rootScroll.paddingBottom
        val baseLeft = rootScroll.paddingLeft
        val baseRight = rootScroll.paddingRight
        ViewCompat.setOnApplyWindowInsetsListener(rootScroll) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(
                baseLeft + bars.left,
                baseTop + bars.top,
                baseRight + bars.right,
                baseBottom + bars.bottom
            )
            insets
        }
        if (backButtonId != null) {
            activity.findViewById<View>(backButtonId)?.setOnClickListener { activity.finish() }
        }
    }

    fun bind(
        activity: Activity,
        initial: GlassVisualState,
        pickBgLauncher: ActivityResultLauncher<PickVisualMediaRequest>,
        onClearBackground: () -> Unit,
        onStateChanged: (GlassVisualState) -> Unit
    ) {
        var state = initial

        val chipAccent = activity.findViewById<ChipGroup>(R.id.inc_chip_accent)
        val chipText = activity.findViewById<ChipGroup>(R.id.inc_chip_text)
        val chipStyle = activity.findViewById<ChipGroup>(R.id.inc_chip_style)

        val sliderOpacity = activity.findViewById<Slider>(R.id.inc_slider_opacity)
        val labelOpacity = activity.findViewById<TextView>(R.id.inc_label_opacity)
        val sliderRadius = activity.findViewById<Slider>(R.id.inc_slider_radius)
        val labelRadius = activity.findViewById<TextView>(R.id.inc_label_radius)
        val sliderBlur = activity.findViewById<Slider>(R.id.inc_slider_blur)
        val labelBlur = activity.findViewById<TextView>(R.id.inc_label_blur)

        chipAccent.check(
            when (state.accent) {
                ClockAccent.NOTHING_RED -> R.id.inc_acc_red
                ClockAccent.AMBER -> R.id.inc_acc_amber
                ClockAccent.PURE_WHITE -> R.id.inc_acc_white
                ClockAccent.ICE_BLUE -> R.id.inc_acc_blue
                ClockAccent.MATRIX_GREEN -> R.id.inc_acc_green
            }
        )
        chipText.check(
            when (state.textMode) {
                ClockTextMode.AUTO -> R.id.inc_txt_auto
                ClockTextMode.LIGHT -> R.id.inc_txt_light
                ClockTextMode.DARK -> R.id.inc_txt_dark
            }
        )
        chipStyle.check(
            when (state.style) {
                GlassStyle.LIGHT_FROST -> R.id.inc_style_light
                GlassStyle.DARK_FROST -> R.id.inc_style_dark
                GlassStyle.ULTRA_CLEAR -> R.id.inc_style_clear
                GlassStyle.NOTHING_FROST -> R.id.inc_style_nothing
            }
        )

        sliderOpacity.value = state.opacityPercent.toFloat().coerceIn(5f, 90f)
        labelOpacity.text = "${state.opacityPercent}%"
        sliderRadius.value = state.cornerRadiusDp.toFloat().coerceIn(6f, 40f)
        labelRadius.text = "${state.cornerRadiusDp}dp"
        sliderBlur.value = state.blurRadius.toFloat().coerceIn(1f, 25f)
        labelBlur.text = "${state.blurRadius}"

        chipAccent.setOnCheckedStateChangeListener { _, checkedIds ->
            val acc = when (checkedIds.firstOrNull()) {
                R.id.inc_acc_amber -> ClockAccent.AMBER
                R.id.inc_acc_white -> ClockAccent.PURE_WHITE
                R.id.inc_acc_blue -> ClockAccent.ICE_BLUE
                R.id.inc_acc_green -> ClockAccent.MATRIX_GREEN
                else -> ClockAccent.NOTHING_RED
            }
            state = state.copy(accent = acc)
            onStateChanged(state)
        }

        chipText.setOnCheckedStateChangeListener { _, checkedIds ->
            val mode = when (checkedIds.firstOrNull()) {
                R.id.inc_txt_light -> ClockTextMode.LIGHT
                R.id.inc_txt_dark -> ClockTextMode.DARK
                else -> ClockTextMode.AUTO
            }
            state = state.copy(textMode = mode)
            onStateChanged(state)
        }

        chipStyle.setOnCheckedStateChangeListener { _, checkedIds ->
            val style = when (checkedIds.firstOrNull()) {
                R.id.inc_style_light -> GlassStyle.LIGHT_FROST
                R.id.inc_style_dark -> GlassStyle.DARK_FROST
                R.id.inc_style_clear -> GlassStyle.ULTRA_CLEAR
                else -> GlassStyle.NOTHING_FROST
            }
            state = state.copy(style = style)
            onStateChanged(state)
        }

        sliderOpacity.addOnChangeListener { _, value, fromUser ->
            if (!fromUser) return@addOnChangeListener
            val pct = value.toInt()
            labelOpacity.text = "${pct}%"
            state = state.copy(opacityPercent = pct)
            onStateChanged(state)
        }

        sliderRadius.addOnChangeListener { _, value, fromUser ->
            if (!fromUser) return@addOnChangeListener
            val dp = value.toInt()
            labelRadius.text = "${dp}dp"
            state = state.copy(cornerRadiusDp = dp)
            onStateChanged(state)
        }

        sliderBlur.addOnChangeListener { _, value, fromUser ->
            if (!fromUser) return@addOnChangeListener
            val blur = value.toInt()
            labelBlur.text = "$blur"
            state = state.copy(blurRadius = blur)
            onStateChanged(state)
        }

        activity.findViewById<MaterialButton>(R.id.inc_btn_bg_image).setOnClickListener {
            pickBgLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        }

        activity.findViewById<MaterialButton>(R.id.inc_btn_bg_reset).setOnClickListener {
            onClearBackground()
        }
    }
}
