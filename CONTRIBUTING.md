# Contributing to DotSuite

Thank you for contributing to **DotSuite**! Every accepted widget appears automatically in the in-app **Widget Gallery** with **your name & GitHub handle** credited on the card.

## How to Add a New Widget (4 Steps)

1. **Create your widget layout, preview & metadata:**
   - Add `app/src/main/res/layout/widget_<your_name>.xml` and static `preview_<your_name>.xml`.
   - Add `<appwidget-provider>` in `app/src/main/res/xml/<your_name>_widget_info.xml` with `android:previewLayout="@layout/preview_<your_name>"` (avoid frequent polling).

2. **Create a Self-Contained Widget Package:**
   - Place files under `app/src/main/java/com/nothing/glassdock/widgets/<your_widget>/`.
   - Extend `BaseGlassWidgetProvider` and implement `buildPreviewRemoteViews(...)` for `EXTRA_APPWIDGET_PREVIEW`.
   - In your Config Activity, reuse `<include layout="@layout/include_glass_appearance" />`, `GlassAppearanceBinder`, and `GlassBackgroundHelper`.
   - Keep pure calculations/formatting in an Android-free file so unit tests in `app/src/test/` run cleanly on JVM.

3. **Implement `DotWidgetAdapter` & Register in `DotWidgetRegistry`:**
   - Implement `DotWidgetAdapter` (`registry/DotWidgetAdapters.kt`) so the Gallery preview, Pin dialog, refresh, and global theme sync work automatically—no edits to `MainActivity.kt` or `PresetManager.kt` needed.
   - Add your `DotWidgetSpec(...)` in `registry/DotWidgetRegistry.kt`.

4. **Declare in `AndroidManifest.xml`:**
   - Register your `<receiver>` (and optional Config `<activity>`).

## Guidelines

- Follow `kotlin.code.style=official` and keep functions small and single-purpose.
- Run heavy bitmap/network work off the main thread.
- Add unit tests in `app/src/test/` for any new pure-Kotlin logic.

## Reporting Issues

Use the GitHub Issue templates and include your **Device Model** (e.g., Nothing Phone 3a / 4a) and **Nothing OS / Android version**.
