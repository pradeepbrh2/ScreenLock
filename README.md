# Screen Lock

A native Android application that protects video calls from accidental touches by placing a transparent, touch-consuming overlay above the current app.

## MVP features

- Manual activation from the Screen Lock app
- Full-screen transparent overlay using Android WindowManager
- All touches are consumed instead of reaching the app below
- Double-tap the central lock control to unlock
- Ongoing foreground-service notification with emergency Stop lock action
- No account, network access, analytics, subscription, or duration limit

Automatic call detection and a Quick Settings tile are deliberately out of scope for this first milestone.

## Requirements

- Android Studio (current stable)
- JDK 17
- Android SDK 35
- Android 8.0 (API 26) or newer

## Build

Open the repository root in Android Studio and allow Gradle sync. Build the app configuration.

The APK is generated at app/build/outputs/apk/debug/app-debug.apk.

## First run

1. Install and open Screen Lock.
2. Tap Grant overlay permission and enable Display over other apps in Android Settings.
3. Return to Screen Lock.
4. Tap Activate touch lock.
5. Double-tap the lock symbol in the centre to unlock. The persistent notification also provides an emergency Stop lock action.

## Android behavior and limitations

- The user must explicitly grant SYSTEM_ALERT_WINDOW permission.
- Android 13+ may require notification permission for the notification to be visible.
- This app uses a user-started foreground service with the specialUse foreground-service type. Play Store eligibility and the required declaration must be reviewed before distribution; acceptance is not guaranteed.
- OEM battery-management behavior differs. Test on the target handset.
- Android system navigation, status-bar behavior, secure windows, permission screens, and some system UI surfaces may behave differently from ordinary app windows.
- This MVP has not yet been validated on a physical device. Test touch interception and emergency recovery before relying on it during an important call.

## Project structure

```
ScreenLock/
├── app/
│   ├── build.gradle.kts
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── java/com/screenlock/app/
│       │   ├── MainActivity.kt
│       │   └── TouchBlockService.kt
│       └── res/values/styles.xml
├── build.gradle.kts
├── gradle.properties
└── settings.gradle.kts
```

## Roadmap

1. Validate overlay and unlock behavior on a real handset.
2. Add a Quick Settings tile and improve activation UX.
3. Explore app-specific call-screen detection with Android accessibility APIs, with transparent disclosure, explicit consent, and Play policy review.
4. Prepare release signing, accessibility checks, and Play Store compliance review.
