package com.nothing.glassdock.registry

import com.nothing.glassdock.R
import com.nothing.glassdock.widgets.clock.DotClockConfigActivity
import com.nothing.glassdock.widgets.clock.DotClockWidgetProvider
import com.nothing.glassdock.widgets.dock.DockConfigActivity
import com.nothing.glassdock.widgets.dock.GlassDockWidgetProvider
import com.nothing.glassdock.widgets.focus.FocusConfigActivity
import com.nothing.glassdock.widgets.focus.FocusWidgetProvider
import com.nothing.glassdock.widgets.music.MusicConfigActivity
import com.nothing.glassdock.widgets.music.MusicWidgetProvider
import com.nothing.glassdock.widgets.prayer.PrayerConfigActivity
import com.nothing.glassdock.widgets.prayer.PrayerWidgetProvider
import com.nothing.glassdock.widgets.progress.ProgressConfigActivity
import com.nothing.glassdock.widgets.progress.ProgressWidgetProvider
import com.nothing.glassdock.widgets.speeddial.SpeedDialConfigActivity
import com.nothing.glassdock.widgets.speeddial.SpeedDialWidgetProvider
import com.nothing.glassdock.widgets.telemetry.TelemetryConfigActivity
import com.nothing.glassdock.widgets.telemetry.TelemetryWidgetProvider
import com.nothing.glassdock.widgets.weather.WeatherConfigActivity
import com.nothing.glassdock.widgets.weather.WeatherWidgetProvider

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
            previewLayoutResId = R.layout.widget_glass_dock,
            adapter = DockWidgetAdapter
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
            previewLayoutResId = R.layout.widget_speed_dial,
            adapter = SpeedDialWidgetAdapter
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
            previewLayoutResId = R.layout.widget_dot_clock,
            adapter = DotClockWidgetAdapter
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
            previewLayoutResId = R.layout.widget_dot_progress,
            adapter = ProgressWidgetAdapter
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
            previewLayoutResId = R.layout.widget_prayer_times,
            adapter = PrayerWidgetAdapter
        ),
        DotWidgetSpec(
            id = "dot_focus",
            title = "Dot Focus",
            description = "One-tap Pomodoro focus & break countdown with LED dot progress.",
            author = "Touhid Hasan",
            authorGithub = "@touhidhtonu",
            sizeLabel = "4×2 · FOCUS",
            category = "PRODUCTIVITY",
            providerClass = FocusWidgetProvider::class.java,
            configActivityClass = FocusConfigActivity::class.java,
            previewLayoutResId = R.layout.widget_dot_focus,
            adapter = FocusWidgetAdapter
        ),
        DotWidgetSpec(
            id = "system_stats",
            title = "System Telemetry",
            description = "Live Battery temp, RAM, and Disk LED dot-matrix hardware monitor.",
            author = "Touhid Hasan",
            authorGithub = "@touhidhtonu",
            sizeLabel = "4×2 · TELEMETRY",
            category = "UTILITY",
            providerClass = TelemetryWidgetProvider::class.java,
            configActivityClass = TelemetryConfigActivity::class.java,
            previewLayoutResId = R.layout.widget_telemetry,
            adapter = TelemetryWidgetAdapter
        ),
        DotWidgetSpec(
            id = "dot_weather",
            title = "Nothing Weather",
            description = "Dot-matrix weather glyph, temperature & humidity with offline cache.",
            author = "Touhid Hasan",
            authorGithub = "@touhidhtonu",
            sizeLabel = "4×2 · WEATHER",
            category = "UTILITY",
            providerClass = WeatherWidgetProvider::class.java,
            configActivityClass = WeatherConfigActivity::class.java,
            previewLayoutResId = R.layout.widget_weather,
            adapter = WeatherWidgetAdapter
        ),
        DotWidgetSpec(
            id = "music_bar",
            title = "Music Bar",
            description = "Glass media transport controls & Nothing dot-matrix equalizer.",
            author = "Touhid Hasan",
            authorGithub = "@touhidhtonu",
            sizeLabel = "4×1 · MEDIA",
            category = "MEDIA",
            providerClass = MusicWidgetProvider::class.java,
            configActivityClass = MusicConfigActivity::class.java,
            previewLayoutResId = R.layout.widget_music_bar,
            adapter = MusicWidgetAdapter
        )
    )
}
