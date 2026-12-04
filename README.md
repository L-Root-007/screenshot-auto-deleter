# Screenshot Auto Deleter (Android)

Android app that runs in the background, detects newly taken screenshots, and shows a notification popup with a preview and delete-timer actions.

## What it does

- Runs a foreground service to watch `MediaStore.Images` for new screenshots.
- When a screenshot is detected, posts a high-priority notification with:
  - screenshot preview
  - screenshot name and taken time
  - actions: **45 min**, **1 hour**, **2 hours**, **24 hours**, **Keep**
- If you pick a timer, it schedules exact deletion with WorkManager after the selected delay.
- "Keep" dismisses the prompt and leaves the screenshot alone.

## Project

- Path: `android-screenshot-deleter/`
- Language: Kotlin
- Min SDK: 29 (Android 10)
- Target SDK: 35

## Build

1. Open `android-screenshot-deleter` in Android Studio.
2. Let Gradle sync / generate wrapper if needed.
3. Run on a physical Android device (recommended for screenshot/media behavior).
4. Grant image/media and notification permissions.
5. Tap **Start monitoring**.

## Important Android behavior / limitations

- **Background detection**: uses a foreground service + MediaStore observer. The user must allow notifications; OEM battery optimizations may still restrict background behavior.
- **Deletion on Android 10+**: deleting media not owned by this app may throw `RecoverableSecurityException` and require user consent. This prototype schedules deletion via WorkManager; if consent is required at delete time, deletion may fail unless the app owns the item or the flow is extended with a user-consent prompt.
- **Screenshot detection heuristic**: checks display name / relative path for "screenshot". This covers most devices but can vary by OEM/gallery app.
- **Exact timing**: WorkManager delays are best-effort; doze/battery restrictions can affect exact execution on some devices. For stricter alarms, add `SCHEDULE_EXACT_ALARM`/`AlarmManager` handling.

## Key files

- `app/src/main/AndroidManifest.xml` - permissions, service, receivers
- `app/src/main/java/com/example/screenshotautodeleter/ScreenshotMonitorService.kt` - foreground monitor + notification popup
- `app/src/main/java/com/example/screenshotautodeleter/DeleteActionReceiver.kt` - handles timer/keep actions
- `app/src/main/java/com/example/screenshotautodeleter/DeleteScreenshotWorker.kt` - deletes screenshot after delay
- `app/src/main/java/com/example/screenshotautodeleter/MainActivity.kt` - permission + start/stop UI
