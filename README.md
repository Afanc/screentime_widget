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
- The white outline stays visible around the bar. At displayed 0%, the unfilled interior is clear. After the bar starts filling, choose a fixed white track opacity (default 35%) or a gradual fade from clear to white by a selected goal percentage (default 70%).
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
- This is a source project. After the one-time signing setup below, GitHub Actions produces a release-signed APK for personal installation.


## Signed APKs from GitHub Actions

This checkout's signing key is stored in `signing/screentime-release.p12`, and its password in `signing/password.txt`. Both files are ignored by Git. **Back up both files securely**: losing the key prevents updates to apps installed from its APKs. Restore the backup into `signing/` on any new checkout. Never commit either file or upload the `signing/` directory.

The release certificate SHA-256 is `e252d38ff243113a967bcc211e8acdaf6a68eb7939db29c5e88df07875aa7ae8`. The workflow checks this fingerprint so it cannot silently switch signing keys.

In the repository's **Settings → Secrets and variables → Actions**, create these two repository secrets:

1. `SCREEN_TIME_SIGNING_PASSWORD`: the contents of `signing/password.txt`.
2. `SCREEN_TIME_SIGNING_KEYSTORE_BASE64`: the single-line output of `base64 -w 0 signing/screentime-release.p12`.

After these source changes are pushed to `main`, the workflow runs automatically; you can also run **Build Android APK** from the **Actions** tab. Download the `ScreenTimeBar-signed-apk` artifact from the completed run, extract `app-release.apk`, and install it. The workflow fails if either signing secret is missing. Its APK version code increases with each workflow run.

## Updating the installed app

The first release-signed APK cannot update a previously installed debug-signed APK. Uninstall the debug version once, then install the signed release APK and add the widget again. Later signed APKs from this workflow can install over it without clearing settings, provided the same signing key remains in the repository secrets. Actions artifacts still require GitHub sign-in and expire after 14 days, so this does not add in-app download or installation.
