# Contributing to DotSuite

Thank you for your interest in contributing to **DotSuite**! Contributions, bug reports, and feature ideas for Nothing OS customization are always welcome.

## How to Contribute

1. **Fork** the repository on GitHub.
2. **Create a branch** for your feature or fix:
   ```bash
   git checkout -b feat/your-feature-name
   ```
3. **Keep changes clean & lightweight:**
   - Follow standard Kotlin formatting (`kotlin.code.style=official`).
   - Avoid background services or periodic polling (`updatePeriodMillis = 0` for static widgets) to keep battery usage near zero.
   - Run heavy bitmap/blur work off the main UI thread.
4. **Commit & Push** your branch, then open a **Pull Request** describing what you changed and why.

## Reporting Issues

Use the GitHub Issue templates and include your **Device Model** (e.g., Nothing Phone 3a / 4a) and **Nothing OS / Android version**.
