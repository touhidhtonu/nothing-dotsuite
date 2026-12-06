# Contributing to DotSuite

Thank you for contributing to **DotSuite**! Every accepted widget appears automatically in the in-app **Widget Gallery** with **your name & GitHub handle** credited on the card.

## How to Add a New Widget (3 Steps)

1. **Create your widget layout & metadata:**
   - Add a layout in `app/src/main/res/layout/widget_<your_name>.xml`
   - Add an `<appwidget-provider>` XML in `app/src/main/res/xml/<your_name>_widget_info.xml` (keep `updatePeriodMillis="0"` or use native `TextClock` for zero battery drain).

2. **Create your Widget Provider (extend `BaseGlassWidgetProvider`):**
   - Create a dedicated package: `app/src/main/java/com/nothing/glassdock/widgets/<your_widget>/YourWidgetProvider.kt`.
   - Call `renderGlassCard(...)` from `BaseGlassWidgetProvider` to get a matching Nothing frosted-glass background automatically.
   - See `widgets/clock/DotClockWidgetProvider.kt` as a 20-line reference template.

3. **Register in `DotWidgetRegistry` & `AndroidManifest.xml`:**
   - Add your `DotWidgetSpec(...)` (with `title`, `description`, `author`, `authorGithub`, `sizeLabel`) in `app/src/main/java/com/nothing/glassdock/registry/DotWidgetRegistry.kt`.
   - Declare your `<receiver>` in `app/src/main/AndroidManifest.xml`.

## Guidelines

- Follow `kotlin.code.style=official`.
- Avoid background services or periodic polling; keep widgets lightweight.
- Run heavy bitmap work off the main thread.

## Reporting Issues

Use the GitHub Issue templates and include your **Device Model** (e.g., Nothing Phone 3a / 4a) and **Nothing OS / Android version**.
