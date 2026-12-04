# Screenshot Auto Deleter (Android)

Android app that runs in the background, detects newly taken screenshots, and shows the **Mark** popup — a dark overlay with a preview, a “Keep the Best, Shred the Rest” shredder illustration, and delete-timer actions.

## What it does

- Runs a foreground service watching `MediaStore.Images` for new screenshots.
- When a screenshot is detected, shows a dark **Mark** popup over the current screen (requires “Display over other apps”):
  - screenshot preview on the left
  - shredder illustration + tagline on the right
  - actions: **45 minutes**, **2 hours**, **3 days**, **Keep**
- If overlay permission is not granted, falls back to a high-priority notification with the same actions.
- Choosing a timer schedules deletion with WorkManager after the selected delay.
- “Keep” dismisses the popup and leaves the screenshot alone.

## Setup on the phone

1. Install the APK.
2. Grant photo/media and notification permissions.
3. Tap **Allow popups over other apps** so the Mark popup can appear over other apps.
4. Tap **Start monitoring**.

## Project

- Path: `android-screenshot-deleter/`
- Language: Kotlin
- Min SDK: 29 (Android 10)
- Target SDK: 35

## Build

- **Android Studio**: open `android-screenshot-deleter`, let Gradle sync, then **Build > Build Bundle(s) / APK(s) > Build APK(s)**. Output: `app/build/outputs/apk/debug/app-debug.apk`.
- **CLI** (JDK 17 + Android SDK installed): `gradlew.bat assembleDebug`
- **GitHub Actions**: workflow `.github/workflows/build-apk.yml` builds the debug APK and uploads the `screenshot-auto-deleter-debug-apk` artifact.

## Important Android behavior / limitations

- **Overlay popup**: uses `SYSTEM_ALERT_WINDOW` (`TYPE_APPLICATION_OVERLAY`) from the foreground service. The user must enable “Display over other apps”.
- **Deletion on Android 10+**: deleting media not owned by this app may throw `RecoverableSecurityException` and require user consent. This prototype schedules deletion via WorkManager; if consent is required at delete time, deletion may fail unless the app owns the item or the flow is extended with a user-consent prompt.
- **Screenshot detection heuristic**: checks display name / relative path for “screenshot”. Covers most devices but can vary by OEM/gallery app.
- **Exact timing**: WorkManager delays are best-effort; doze/battery restrictions can affect exact execution on some devices.

## Key files

- `app/src/main/res/layout/dialog_screenshot_prompt.xml` — the dark **Mark** popup design
- `app/src/main/java/com/example/screenshotautodeleter/ScreenshotPromptOverlay.kt` — shows/dismisses the overlay
- `app/src/main/java/com/example/screenshotautodeleter/ScreenshotMonitorService.kt` — foreground monitor + notification fallback
- `app/src/main/java/com/example/screenshotautodeleter/DeleteScheduler.kt` — schedules timed deletion
- `app/src/main/java/com/example/screenshotautodeleter/DeleteScreenshotWorker.kt` — deletes the screenshot
- `app/src/main/java/com/example/screenshotautodeleter/MainActivity.kt` — permissions + start/stop UI
