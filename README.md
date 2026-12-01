# Screen Time Bar (Android)

A minimal Android home-screen widget: one horizontal bar, today's total app foreground time, a configurable daily goal, and green/yellow/red thresholds.

## Build and install

1. Install Android Studio on a computer.
2. Open this folder as an existing Android Studio project.
3. Let Gradle sync and install the Android SDK Platform 35 if prompted.
4. Connect your Samsung phone with USB debugging enabled, or use Android Studio's device pairing.
5. Press **Run** to install the app.
6. Open **Screen Time Bar** and tap **Grant usage access**. Enable access for Screen Time Bar in Android Settings.
7. Return to the app, set your daily goal, and tap **Save goal**.
8. Long-press your home screen → **Widgets** → **Screen Time Bar** → add it.

## Behaviour

- Default goal: 4 hours.
- Green: under 75% of goal.
- Yellow: 75% to under 100%.
- Red: 100% or more.
- Daily usage is read from Android UsageStats, not estimated from display on/off events.
- The widget refreshes on Android's widget update schedule (30 minutes), and when the app saves a new goal.
- Usage resets naturally at local midnight because each query starts at midnight.

## Notes / limitations

- Android's Usage Access permission is required. This is a system-level permission the user must grant manually.
- The total is the sum of per-app foreground usage reported by Android. Some multi-window/split-screen situations can cause small differences from a strict device screen-on timer.
- Android launchers may vary in how they size widgets. Resize it horizontally for the cleanest bar.
- Android may defer periodic widget refreshes to save battery, so updates are approximate rather than guaranteed at exactly 30-minute intervals.
- This is a source project, not a signed APK. It needs to be built and installed with Android Studio.


## Build an APK without installing Android Studio (GitHub Actions)

This project includes `.github/workflows/build-apk.yml`. To build in GitHub's cloud:
1. Create a new empty GitHub repository.
2. Upload the contents of this project ZIP (including the hidden `.github` folder) to the repository's `main` branch.
3. Open the repository's **Actions** tab. The workflow runs on the push; alternatively choose **Build Android APK** → **Run workflow**.
4. Open the completed workflow run and download the `ScreenTimeBar-debug-apk` artifact.
5. Extract `app-debug.apk` and install it on your phone. Android will ask you to allow installation from that source.

The APK produced is a debug-signed installable APK. It is suitable for personal use, not Play Store publishing.
