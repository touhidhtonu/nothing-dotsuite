# DotSuite

[![Build DotSuite APK](https://github.com/touhidhtonu/nothing-dotsuite/actions/workflows/build-apk.yml/badge.svg)](https://github.com/touhidhtonu/nothing-dotsuite/actions/workflows/build-apk.yml)
[![License: MIT](https://img.shields.io/badge/License-MIT-D71920.svg)](LICENSE)
[![Android API](https://img.shields.io/badge/API-26%2B-black.svg)](https://developer.android.com/about/versions/oreo)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.0-7F52FF.svg)](https://kotlinlang.org)

An open-source, lightweight customization & widget suite crafted for **Nothing OS** (Phone 3a, 4a, and any Android 8.0+ device), blending Nothing's dot-matrix industrial design with iOS-style frosted liquid glass.

---

## Features

- **In-App Widget Gallery:**
  - Browse all built-in and community-contributed widgets in one Nothing-themed gallery with **contributor credits** on every card.
  - One-tap **Add to Home Screen** (pinning) or **Open & Customize**.
- **iPhone Glass Dock (`4×1`):**
  - Bake a frosted glass dock pill directly behind your **stock Nothing Launcher dock icons**—or use it as a 4-app home widget.
  - Reads your active stock wallpaper directly and backs up a clean copy so re-editing never stacks double docks.
  - Fine-tune **Bottom Offset**, **Dock Height**, and **Side Margin** with a 60fps preview.
- **Speed Dial & ICE (`4×2`):**
  - One-tap Call & WhatsApp for your top 3 family/close contacts, plus a **Blood Group** badge and **SOS** emergency dial button.
- **Dot Glass Clock (`4×2`):**
  - 5 selectable clock designs (**Digital Split**, **Digital Center**, **Nothing Analog**, **Analog + Digital**, and **Analog + Calendar**), live battery %, and zero background drain (`TextClock` / `AnalogClock`).
- **Dot Progress (`4×1`):**
  - Nothing LED dot-matrix progress bar for **Day + Year**, **Day Only**, **Month Only**, or **Year Only** with customizable dot density, accent color, and auto updates.
- **Prayer Times (`4×2`):**
  - Offline 5-Waqt prayer schedule (Fajr, Dhuhr, Asr, Maghrib, Isha), Hijri date, and automatic next-prayer countdown with city presets & Hanafi/Shafi support.
- **Customizable Glass Engine:**
  - Every widget supports `iOS Light`, `iOS Dark`, `Ultra Clear`, and `Nothing Frost` styles with adjustable **Opacity** and **Corner Radius**.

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
│   │   ├── core/                          # Shared GlassRenderer, GlassStyle & BaseGlassWidgetProvider
│   │   ├── gallery/MainActivity.kt        # In-app Widget Gallery UI
│   │   ├── registry/                      # DotWidgetSpec & DotWidgetRegistry catalog
│   │   └── widgets/
│   │       ├── clock/                     # Dot Glass Clock & Calendar widget
│   │       ├── dock/                      # iPhone Glass Dock widget & config
│   │       ├── prayer/                    # Offline 5-Waqt Prayer Times widget
│   │       ├── progress/                  # Day, Month & Year Dot Progress widget
│   │       └── speeddial/                 # Speed Dial & ICE Emergency widget
│   └── res/
│       ├── font/ndot.ttf                  # Doto dot-matrix typography (OFL)
│       ├── layout/                        # Material 3 OLED dark layouts
│       └── xml/glass_dock_widget_info.xml # Widget metadata
├── CONTRIBUTING.md
└── LICENSE
```

---

## Contributing

Contributions are welcome! Please read [CONTRIBUTING.md](CONTRIBUTING.md) before opening a pull request.

## Credits

Crafted with care for the **Nothing OS Community** as a free, open-source project.

- **Creator & Maintainer:** Touhid Hasan
- **Developed by:** [**Codium Digital**](https://codiumdigital.com)

## License

This project is licensed under the **MIT License** — see the [LICENSE](LICENSE) file for details.
