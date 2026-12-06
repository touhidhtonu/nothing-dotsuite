package com.nothing.glassdock.gallery

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.Button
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
import com.nothing.glassdock.registry.DotWidgetRegistry
import com.nothing.glassdock.registry.DotWidgetSpec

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

        findViewById<Button>(R.id.btn_gallery_codium).setOnClickListener {
            openUrl("https://codiumdigital.com")
        }
        findViewById<Button>(R.id.btn_gallery_github).setOnClickListener {
            openUrl("https://github.com/touhidhtonu/nothing-dotsuite")
        }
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

            val openBtn = card.findViewById<MaterialButton>(R.id.btn_widget_open)
            val pinBtn = card.findViewById<MaterialButton>(R.id.btn_widget_pin)

            if (spec.configActivityClass != null) {
                openBtn.text = "OPEN & CUSTOMIZE"
                openBtn.setOnClickListener {
                    startActivity(Intent(this, spec.configActivityClass))
                }
                pinBtn.visibility = View.VISIBLE
                pinBtn.setOnClickListener { pinWidget(spec) }
            } else {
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

    private fun pinWidget(spec: DotWidgetSpec) {
        val mgr = AppWidgetManager.getInstance(this)
        val provider = ComponentName(this, spec.providerClass)
        if (mgr.isRequestPinAppWidgetSupported) {
            mgr.requestPinAppWidget(provider, null, null)
        } else {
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
