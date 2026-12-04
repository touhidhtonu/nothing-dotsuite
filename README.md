# DotSuite

[![Build DotSuite APK](https://github.com/touhidhtonu/nothing-dotsuite/actions/workflows/build-apk.yml/badge.svg)](https://github.com/touhidhtonu/nothing-dotsuite/actions/workflows/build-apk.yml)
[![License: MIT](https://img.shields.io/badge/License-MIT-D71920.svg)](LICENSE)
[![Android API](https://img.shields.io/badge/API-26%2B-black.svg)](https://developer.android.com/about/versions/oreo)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.0-7F52FF.svg)](https://kotlinlang.org)

An open-source, lightweight customization & widget suite crafted for **Nothing OS** (Phone 3a, 4a, and any Android 8.0+ device), blending Nothing's dot-matrix industrial design with iOS-style frosted liquid glass.

---

## Features

- **Stock Dock (Wallpaper Mode):**
  - Bake an iPhone-style frosted glass dock pill directly behind your **stock Nothing Launcher dock icons**—no third-party launcher required.
  - **Direct Stock Wallpaper Reader:** Reads your active system wallpaper directly (or pick any image from Gallery).
  - **Pixel-Accurate Alignment:** Fine-tune **Bottom Offset**, **Dock Height**, and **Side Margin** with a real-time 60fps preview.
- **Home Widget (4 Apps):**
  - Resizable `4x1` / `5x1` frosted glass dock widget with 4 customizable app shortcuts.
  - Tap any slot in the preview to assign any installed app via a searchable app picker.
  - Optional per-widget cropped wallpaper blur.
- **4 Glass Styles:**
  - `iOS Light` · `iOS Dark` · `Ultra Clear` · `Nothing Frost` (with subtle `#D71920` rim accent)
  - Adjustable **Opacity**, **Corner Radius**, and **Frost Blur** intensity.
- **Lightweight & Battery-Friendly:**
  - Zero background services or periodic polling (`updatePeriodMillis="0"`).
  - Downscaled in-memory StackBlur and background-thread wallpaper rendering so the UI stays smooth and responsive.

---

## Download & Install

| Release | Date | Download |
| :--- | :--- | :--- |
| **DotSuite Latest** | Dec 2026 | [⬇ **DotSuite.apk**](https://github.com/touhidhtonu/nothing-dotsuite/releases/latest/download/DotSuite.apk) |

1. Tap **DotSuite.apk** above *(or visit the [Releases Page](https://github.com/touhidhtonu/nothing-dotsuite/releases))*.
2. Open the APK on your Nothing Phone and allow installation if prompted.
3. Launch **DotSuite** to customize your **Stock Dock** or add the **4-App Glass Widget**.

> **Manual CI Builds:** You can also trigger a fresh **`DotSuite-APK`** build anytime from [**Actions → Build DotSuite APK**](https://github.com/touhidhtonu/nothing-dotsuite/actions).

### Build from Source

```bash
git clone https://github.com/touhidhtonu/nothing-dotsuite.git
cd nothing-dotsuite
./gradlew assembleDebug
```
Or open the project directly in **Android Studio** (JDK 17, Android SDK 35).

---

## Project Structure

```text
.
├── .github/workflows/build-apk.yml        # CI workflow (JDK 17 + Gradle 9.9.3)
├── app/src/main/
│   ├── AndroidManifest.xml
│   ├── java/com/nothing/glassdock/
│   │   ├── DockConfigActivity.kt          # Main Nothing-themed UI & live preview
│   │   ├── DockPrefs.kt                   # Per-widget SharedPreferences storage
│   │   ├── GlassDockWidgetProvider.kt     # 4-slot home screen AppWidgetProvider
│   │   └── GlassRenderer.kt               # Frosted glass & StackBlur renderer
│   └── res/
│       ├── font/ndot.ttf                  # Doto dot-matrix typography (OFL)
│       ├── layout/                        # Material 3 OLED dark layouts
│       └── xml/glass_dock_widget_info.xml # Widget metadata
├── CONTRIBUTING.md
└── LICENSE
```

---

## Roadmap

- [ ] Additional Nothing-inspired frosted glass widgets (Clock, Weather, Quick Toggles)
- [ ] Export/import dock presets
- [ ] Adaptive monochrome icon tinting inside the widget

---

## Contributing

Contributions are welcome! Please read [CONTRIBUTING.md](CONTRIBUTING.md) before opening a pull request.

## Credits

Crafted with care for the **Nothing OS Community** as a free, open-source project.

- **Creator & Maintainer:** Touhid Hasan
- **Developed by:** [**Codium Digital**](https://codiumdigital.com)

## License

This project is licensed under the **MIT License** — see the [LICENSE](LICENSE) file for details.
