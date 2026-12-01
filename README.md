# Screen Time Bar (Android)

A minimal Android home-screen widget: one horizontal bar, today's screen-on time, a configurable daily goal, and green/yellow/red thresholds.

## Build and install

1. Install Android Studio on a computer.
2. Open this folder as an existing Android Studio project.
3. Let Gradle sync and install the Android SDK Platform 35 if prompted.
4. Connect your Samsung phone with USB debugging enabled, or use Android Studio's device pairing.
5. Press **Run** to install the app.
6. Open **Screen Time Bar** and tap **Grant usage access**. Enable access for Screen Time Bar in Android Settings.
7. Return to the app, choose your widget options, and tap **Save settings**.
8. Long-press your home screen → **Widgets** → **Screen Time Bar** → add it.

## Behaviour

- Default goal: 4 hours.
- Background opacity: 0–100% (default 100%). The text and bar stay opaque.
- The current time and daily goal appear together above the bar. Place them on the left or right (default left); the optional "Total screen time" title appears on the opposite side of the same row.
- Show or hide the current time and goal independently. Text color has five presets; size ranges from 10–20 sp for the time and 12–22 sp for the title. Bold text and a light/dark shaded backing are optional; the shade follows background opacity.
- Green: under 75% of goal.
- Yellow: 75% to under 100%.
- Red: 100% or more.
- On Android 9+, the total is the time between Android's screen-interactive and screen-non-interactive events since local midnight. Screen-off audio playback is excluded. On Android 8, the total still uses Android's per-app foreground-time statistics because screen-state usage events are unavailable.
- The widget requests a refresh about every minute through an inexact, non-wakeup alarm, with Android's 30-minute widget schedule as a fallback. While the screen is off, alarm callbacks skip the usage query. It also refreshes when you open the app, save settings, or tap **Refresh widget now**.
- Usage resets naturally at local midnight because each query clips intervals to midnight.

## Notes / limitations

- Android's Usage Access permission is required. This is a system-level permission the user must grant manually.
- Samsung Digital Wellbeing can show a different total: this widget counts all interactive screen time, including the lock screen and home screen, while Samsung's screen-time view tracks app use. Compare after tapping **Refresh widget now** so the displayed values refer to roughly the same time.
- Android launchers may vary in how they size widgets. The widget now requests at least 240 dp of width so both labels fit on one row; existing widgets may need to be resized or added again.
- Android can batch or defer these alarms, especially in low-power idle, so a one-minute request is not a one-minute guarantee. The alarm does not wake a sleeping device.
- This is a source project. The GitHub Actions workflow produces a debug-signed APK for personal installation.


## Build an APK without installing Android Studio (GitHub Actions)

This project includes `.github/workflows/build-apk.yml`. To build in GitHub's cloud:
1. Create a new empty GitHub repository.
2. Upload the contents of this project ZIP (including the hidden `.github` folder) to the repository's `main` branch.
3. Open the repository's **Actions** tab. The workflow runs on the push; alternatively choose **Build Android APK** → **Run workflow**.
4. Open the completed workflow run and download the `ScreenTimeBar-debug-apk` artifact.
5. Extract `app-debug.apk` and install it on your phone. Android will ask you to allow installation from that source.

The APK produced is a debug-signed installable APK. It is suitable for personal use, not Play Store publishing.

## Updating the installed app

The current Actions artifact is not suitable for an in-app updater. Each GitHub-hosted build uses a new debug signing key, so Android rejects an APK from a later workflow run as an update to an earlier one. Actions artifacts also require GitHub sign-in to download and expire after 14 days. To support updates without uninstalling, the project first needs a persistent private signing key stored securely as a GitHub Actions secret and a distribution endpoint such as GitHub Releases. After that, an optional in-app check could open the new APK in Android's installer for user confirmation. Until signing is set up, uninstalling before installing a new Actions APK may be necessary and will clear app settings and remove the widget.
