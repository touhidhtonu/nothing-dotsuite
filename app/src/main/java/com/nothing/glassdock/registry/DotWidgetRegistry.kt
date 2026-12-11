package com.nothing.glassdock.registry

import com.nothing.glassdock.R
import com.nothing.glassdock.widgets.clock.DotClockConfigActivity
import com.nothing.glassdock.widgets.clock.DotClockWidgetProvider
import com.nothing.glassdock.widgets.dock.DockConfigActivity
import com.nothing.glassdock.widgets.dock.GlassDockWidgetProvider
import com.nothing.glassdock.widgets.prayer.PrayerConfigActivity
import com.nothing.glassdock.widgets.prayer.PrayerWidgetProvider
import com.nothing.glassdock.widgets.progress.ProgressConfigActivity
import com.nothing.glassdock.widgets.progress.ProgressWidgetProvider
import com.nothing.glassdock.widgets.speeddial.SpeedDialConfigActivity
import com.nothing.glassdock.widgets.speeddial.SpeedDialWidgetProvider

/**
 * Central catalog of all widgets available in DotSuite.
 * To add a new community widget, register a [DotWidgetSpec] here.
 */
object DotWidgetRegistry {
    val widgets: List<DotWidgetSpec> = listOf(
        DotWidgetSpec(
            id = "glass_dock",
            title = "iPhone Glass Dock",
            description = "Frosted liquid-glass dock for stock Nothing Launcher or as a 4-app home widget.",
            author = "Touhid Hasan",
            authorGithub = "@touhidhtonu",
            sizeLabel = "4×1 · DOCK",
            category = "DOCK",
            providerClass = GlassDockWidgetProvider::class.java,
            configActivityClass = DockConfigActivity::class.java,
            previewLayoutResId = R.layout.widget_glass_dock
        ),
        DotWidgetSpec(
            id = "speed_dial_ice",
            title = "Speed Dial & ICE",
            description = "One-tap Call & WhatsApp for top 3 contacts with Blood Group and SOS emergency dial.",
            author = "Touhid Hasan",
            authorGithub = "@touhidhtonu",
            sizeLabel = "4×2 · EMERGENCY",
            category = "EMERGENCY",
            providerClass = SpeedDialWidgetProvider::class.java,
            configActivityClass = SpeedDialConfigActivity::class.java,
            previewLayoutResId = R.layout.widget_speed_dial
        ),
        DotWidgetSpec(
            id = "dot_clock",
            title = "Dot Glass Clock",
            description = "Editorial frosted-glass clock, date & live battery widget in Nothing dot-matrix style.",
            author = "Touhid Hasan",
            authorGithub = "@touhidhtonu",
            sizeLabel = "4×2 · CLOCK",
            category = "CLOCK",
            providerClass = DotClockWidgetProvider::class.java,
            configActivityClass = DotClockConfigActivity::class.java,
            previewLayoutResId = R.layout.widget_dot_clock
        ),
        DotWidgetSpec(
            id = "dot_progress",
            title = "Dot Progress",
            description = "Nothing LED dot-matrix progress bar tracking Day, Month, and Year progress.",
            author = "Touhid Hasan",
            authorGithub = "@touhidhtonu",
            sizeLabel = "4×1 · PROGRESS",
            category = "PRODUCTIVITY",
            providerClass = ProgressWidgetProvider::class.java,
            configActivityClass = ProgressConfigActivity::class.java,
            previewLayoutResId = R.layout.widget_dot_progress
        ),
        DotWidgetSpec(
            id = "prayer_times",
            title = "Prayer Times",
            description = "Offline 5-Waqt prayer schedule, Hijri date & next namaz countdown.",
            author = "Touhid Hasan",
            authorGithub = "@touhidhtonu",
            sizeLabel = "4×2 · ISLAMIC",
            category = "UTILITY",
            providerClass = PrayerWidgetProvider::class.java,
            configActivityClass = PrayerConfigActivity::class.java,
            previewLayoutResId = R.layout.widget_prayer_times
        )
    )
}
