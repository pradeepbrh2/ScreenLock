# Screen Lock

A native Android application that protects video calls and video watching from accidental touches by placing a transparent, touch-consuming overlay above the current app.

## Current MVP features

- Manual activation from the Screen Lock app
- Full-screen transparent overlay using Android WindowManager
- Touches are consumed instead of reaching the app below
- Drag the semi-transparent lock control to any convenient screen position; its position is remembered
- Double-tap the lock control to unlock
- Ongoing foreground-service notification with emergency Stop lock action
- Quick Settings tile to toggle the lock without opening the app
- Tile state synchronized with the foreground lock service
- No account or backend required

Automatic call detection is not implemented.

## Monetization direction

Screen Lock will use a **freemium** model:

- **Free:** reliable core touch lock, manual activation, Quick Settings tile, basic unlock and emergency stop.
- **Pro:** advanced convenience and customization features, sold as a **₹199 one-time purchase** (Google Play regional price configured in Play Console).
- **Ads:** limited home-screen ads for free users only, introduced after the core experience is stable. Pro users see no ads.
- No subscription is planned for launch.

Ads must never appear over the lock overlay, unlock interaction, emergency recovery flow, or foreground-service notification. Core lock activation, unlocking, and emergency stop must never be paywalled.

See [docs/MONETIZATION.md](docs/MONETIZATION.md) for product tiers, technical implementation sequence, billing and ads architecture, release gates, and acceptance criteria.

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
4. Tap Activate touch lock, or add the Screen Lock tile to Quick Settings and use it to toggle the lock.
5. To add the tile, open Android Quick Settings, tap Edit, and drag Screen Lock into your active tiles.
6. Drag the lock symbol away from important video content, then double-tap it to unlock. The persistent notification also provides an emergency Stop lock action.

## Android behavior and limitations

- The user must explicitly grant SYSTEM_ALERT_WINDOW permission.
- Android 13+ may require notification permission for the notification to be visible.
- This app uses a user-started foreground service with the specialUse foreground-service type. Play Store eligibility and the required declaration must be reviewed before distribution; acceptance is not guaranteed.
- OEM battery-management behavior differs. Test on the target handset.
- Android system navigation, status-bar behavior, secure windows, permission screens, and some system UI surfaces may behave differently from ordinary app windows.
- The MVP has not yet been validated on a physical device. Test touch interception and emergency recovery before relying on it during an important call.

## Project structure

```
ScreenLock/
├── .github/workflows/android.yml
├── app/
│   ├── build.gradle.kts
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── java/com/screenlock/app/
│       │   ├── MainActivity.kt
│       │   ├── ScreenLockTileService.kt
│       │   └── TouchBlockService.kt
│       └── res/values/styles.xml
├── docs/
│   └── MONETIZATION.md
├── build.gradle.kts
├── gradle.properties
└── settings.gradle.kts
```

## Roadmap

1. **MVP stabilization:** validate overlay, Quick Settings tile, unlock behavior, foreground-service lifecycle, and emergency recovery on physical devices and multiple OEMs.
2. **Free/Pro feature boundary:** keep all essential locking and recovery free; implement the Pro entitlement abstraction and feature gates.
3. **Pro features:** floating lock control, advanced Baby Mode, configurable unlock gestures, lock profiles, schedules, and customization.
4. **One-time purchase:** integrate Google Play Billing for the non-consumable `screenlock_pro_lifetime` product, purchase acknowledgement, entitlement verification, and restore/re-query flows. Target price: ₹199 in India, configured in Play Console.
5. **Ads:** add a restrained AdMob placement on the home screen for free users only; remove ads for Pro. Implement consent/privacy handling before serving ads.
6. **Release readiness:** privacy policy, Data safety form, Play Console declarations (including specialUse foreground service), store listing, signing, internal testing, and staged rollout.
7. **Post-launch:** monitor crashes, retention, conversion, reviews, and support issues before expanding the feature set.

## CI

GitHub Actions runs the Android debug build on pushes. A successful CI build does not replace physical-device validation or Play policy review.
