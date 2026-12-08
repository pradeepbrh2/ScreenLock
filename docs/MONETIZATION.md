# Screen Lock monetization and delivery plan

## Product decision

- Business model: freemium.
- Pro price target: ₹199 one-time purchase in India.
- Product type: non-consumable lifetime unlock, not a subscription.
- Free core functionality remains useful and safe without payment.
- Ads are limited to suitable home-screen surfaces for free users.
- Pro entitlement removes all in-app ads.

The ₹199 amount is a Play Console regional price target. Do not hard-code a currency amount in the Android app; retrieve/display the configured product price from Google Play where possible.

## Product tiers

### Free

- Manual activation and deactivation.
- Transparent touch-blocking overlay.
- Basic double-tap unlock.
- Quick Settings tile.
- Foreground-service notification and emergency Stop lock action.
- Essential permission guidance and recovery help.
- Home-screen ad placement only, after consent requirements are addressed.

### Pro — ₹199 lifetime

Candidate paid features, to be prioritized after usability testing:

- Floating lock control.
- Advanced Baby Mode with additional lock configuration.
- Configurable unlock gestures and timing.
- Multiple lock profiles (for example, video, call, and baby use).
- Scheduled profiles and automatic profile activation where Android platform and Play policies permit.
- Additional appearance and customization options.
- Ad-free experience.

The exact Pro feature list should be shown clearly before purchase. Do not advertise features that are not implemented.

## Non-negotiable product rules

1. Core lock activation, unlock, and emergency stop remain free.
2. Never show ads on top of the lock overlay, unlock interaction, emergency recovery UI, or foreground-service notification.
3. Never block or delay emergency recovery to show an ad or upsell.
4. Do not make touch protection unexpectedly expire because a user did not pay.
5. Do not request accessibility, notification, overlay, or other sensitive permissions solely for advertising or monetization.
6. Explain any permission in context and request it only when the corresponding feature needs it.
7. Avoid collecting personal data unless strictly needed. Disclose any SDK data collection accurately in the privacy policy and Play Console Data safety form.

## Technical architecture

### Entitlement boundary

Introduce a small billing-independent entitlement abstraction before adding paid feature checks. UI and feature code should ask whether a capability is available; they should not directly inspect billing SDK objects.

Suggested concepts (names are illustrative):

- `EntitlementRepository`: exposes current Pro entitlement and refresh/restore operations.
- `EntitlementState`: loading, free, pro, and recoverable error states.
- `FeatureAccess`: central mapping of feature identifiers to Free/Pro access.
- `BillingRepository`: owns Google Play Billing connection, product query, purchase launch, purchase updates, acknowledgement, and entitlement refresh.

Do not use a locally persisted boolean as the source of truth for a lifetime purchase. A cached entitlement can support responsive UI, but it must be reconciled with Google Play purchase data. Handle pending purchases, cancellation, billing unavailable, reinstall, and device-change scenarios. Acknowledge eligible purchases within the Google Play Billing requirements. Do not grant Pro merely because the purchase flow was opened or returned to the app.

Use the Google Play Billing Library version current at implementation time and follow the official integration and policy documentation. Keep billing logic out of the touch-blocking foreground service.

### Product configuration

- Suggested product ID: `screenlock_pro_lifetime`
- Product type: one-time product / non-consumable entitlement.
- Target India price: ₹199, configured in Play Console.
- Query product details from Play; do not assume the displayed price is identical in every country.
- Add a clear purchase screen with included features, price, one-time nature, and restore/recheck action.
- Provide a restore/recheck purchases action in Settings and after app reinstall/account change.
- Test purchase, cancellation, pending, acknowledgement, refund/revocation, and offline states with Play test tracks and license testers.

### Advertising

- Add Google Mobile Ads SDK only after the app's core experience is stable.
- Start with one restrained banner or native placement on the home screen; avoid interstitials at launch.
- Do not place ads on the overlay, lock/unlock path, notification, or emergency stop.
- Do not load/show ads for Pro users.
- Obtain and honor required consent before requesting ads; configure the applicable privacy/consent flow for supported regions.
- Keep ad SDK initialization and UI lifecycle separate from the foreground service.
- Ensure ad failure never blocks app startup or lock functionality.
- Complete privacy policy and Data safety disclosures based on the actual SDK configuration and observed data practices.

## Delivery phases and acceptance criteria

### Phase 0 — Stabilize the current MVP (first)

- Build succeeds in CI.
- Test overlay permission grant/denial/revocation.
- Test lock start, double-tap unlock, notification Stop action, service destruction, and tile state synchronization.
- Test on physical devices and more than one Android OEM/version.
- Verify system navigation, incoming calls, screen rotation, app switching, and battery restrictions.
- Confirm a user can always recover if the overlay behaves unexpectedly.
- Resolve Play policy eligibility and declaration requirements for the specialUse foreground service before public release.

**Exit gate:** no known blocker in core lock/recovery flows; documented device test results.

### Phase 1 — Define Free/Pro capability model

- Finalize the feature matrix and user-facing Pro description.
- Add entitlement state/repository interfaces and centralized feature access checks.
- Keep all existing MVP functionality available to Free users.
- Add tests proving Pro-only features are gated while emergency recovery remains accessible in every entitlement state.

**Exit gate:** feature gates work with Free, Pro, loading, and billing-error states without breaking core lock use.

### Phase 2 — Build Pro value

Recommended order:

1. Floating lock control.
2. Advanced Baby Mode and configurable unlock gestures.
3. Lock profiles.
4. Scheduling and additional customization, subject to platform feasibility and policy review.

**Exit gate:** each Pro feature is independently tested, accessible from the app, and accurately represented on the upgrade screen.

### Phase 3 — Google Play one-time billing

- Configure `screenlock_pro_lifetime` as a one-time product in Play Console.
- Integrate the current supported Play Billing Library.
- Query product details and show the Play-provided localized price.
- Implement purchase launch, purchase update handling, acknowledgement, entitlement refresh, and restore/recheck.
- Handle pending, cancelled, failed, refunded/revoked, and offline cases.
- Test with license testers and internal/closed testing tracks.

**Exit gate:** successful purchase unlocks Pro; cancellation does not; reinstall/recheck restores valid ownership; billing errors never block Free functionality.

### Phase 4 — AdMob for Free users

- Create/configure the AdMob app and ad unit(s).
- Add one home-screen placement initially.
- Add consent and privacy handling appropriate to the distribution regions.
- Suppress all ad requests for Pro users.
- Verify no ad is visible or requested from the overlay, unlock, emergency stop, or foreground service.
- Verify ad network failures do not affect locking.

**Exit gate:** ads are limited to approved home UI, consent is respected, and Pro is ad-free.

### Phase 5 — Store and release readiness

- Publish an accurate privacy policy and support contact.
- Complete Play Console Data safety and ads declarations based on actual behavior and SDKs.
- Complete specialUse foreground-service declaration and any required review.
- Prepare screenshots, listing copy, content rating, signing, and release notes.
- Run internal testing, closed testing if required, and staged rollout.
- Monitor crashes, ANRs, reviews, retention, purchase conversion, refunds, and support requests.

## Initial success metrics

Measure before optimizing:

- Install-to-first-successful-lock activation.
- Weekly active users and repeat lock usage.
- Crash-free sessions and emergency-stop success.
- Free-to-Pro purchase conversion.
- Purchase failure/refund rate.
- Ad impressions per active free user and user complaints/uninstalls.
- Store rating and support issues.

Do not optimize ad impressions at the expense of retention, trust, or reliable emergency recovery.

## Decisions intentionally deferred

- Subscription: not planned for launch.
- Backend account system: not required for the initial lifetime purchase; reassess only if cross-platform/cloud features become necessary.
- Automatic call detection: not part of monetization MVP; assess technical feasibility, user consent, and Play policy separately.
- Exact Pro feature list: validate demand and usability before locking the final store description.

## Primary physical test device: OnePlus 12

The first physical-device acceptance target is the OnePlus 12 (India variant, if applicable). Record the exact Android version, OxygenOS version/build number, security patch, and model variant in every test report; menu labels and background-management behaviour can vary by software release.

### OnePlus 12 test checklist

- Install the debug build and launch the app.
- Grant Screen Lock the special app access for **Display over other apps**. On OxygenOS 14 documentation, the path is Settings > Apps > Special app access > Display over other apps; verify the exact path on the installed OS build.
- Start the lock from the app and verify the overlay appears above a foreground video app.
- Verify touches are blocked, while the double-tap unlock gesture remains responsive.
- Verify the foreground notification's emergency Stop action removes the overlay immediately.
- Add Screen Lock to Quick Settings, then test tile activation/deactivation and state refresh.
- Test after switching apps, returning to the launcher, locking/unlocking the phone, rotating the device, and receiving a call.
- Test after force-stopping the app, swiping it from Recents, and rebooting; document expected versus observed behaviour. Do not assume the service should auto-start after reboot.
- If the OS exposes battery/background or auto-launch controls for the app, test default settings first, then repeat with the least restrictive supported setting. Document the exact labels shown on the device.
- Repeat key tests after an OS update.

### Device test report template

Record: date/time; device model/region; Android version; OxygenOS version/build; app commit and APK version; permission state; battery/background settings; test case; expected result; actual result; pass/fail; reproduction notes; logcat or screen recording where useful.

**Release gate:** do not call OnePlus 12 support verified until the overlay, unlock, emergency stop, Quick Settings tile, and lifecycle scenarios pass on the physical handset. Emulator/CI success is not a substitute.
