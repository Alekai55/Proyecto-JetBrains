# Círculo

Contacts app that works as a small private social network. Everyone keeps their own card up to date and decides what each **circle** (Family, Work, close friends…) and each person can see.

Built with **Kotlin Multiplatform** and **Compose Multiplatform** for Android, iOS and Android Auto.

![Contacts, circles dial, my card and news](docs/screenshots/resumen.png)

## Beyond the app (Android)

Círculo is meant to replace the contacts app, so the people you call most are also reachable without opening it.

**Android Auto.** A calling app built with Car App Library templates: *Circles → person → call*. It lists shared and private circles, but only the people who share their phone number with you. Without a session on the phone the car shows a short message instead.

**Home screen widget.** One circle on the home screen, drawn in the same paper-and-ink style as the app (light and dark). Each person has a call button; the subtitle shows a birthday coming up this week or their status. You pick the circle when you add the widget and can change it later from the widget's settings. Built with Jetpack Glance.

<p>
  <img src="docs/screenshots/widget.png" alt="Widget with the circle Los 4 on the home screen" width="300">
  <img src="docs/screenshots/widget_elegir.png" alt="Choosing which circle the widget shows" width="300">
</p>

**Birthday reminder.** A daily WorkManager job (9:00) checks your contacts and posts a notification with a *Call* button. On the lock screen it only says that someone has a birthday, not who. It needs no server and follows the birthday switch in Settings.

## Project structure

| Module | Content |
|---|---|
| `core/` | Pure domain logic (privacy resolver, shared circles, feed events), tested on Android and iOS. |
| `shared/` | Firebase repository (GitLive), demo repository, settings and the whole UI in `commonMain`. |
| `androidApp/` | Android entry point, Android Auto (`car/`), home screen widget (`widget/`) and birthday reminder (`notify/`). |
| `iosApp/` | Xcode project that embeds the `Shared` framework. |

## Shared code

About **88 %** of the Kotlin code lives in common source sets (`core/commonMain` and `shared/commonMain`): the domain logic, the Firebase data layer, settings and the entire Compose Multiplatform UI. Platform code is limited to entry points, system pickers (photos, contacts, location, share sheet), Android Auto, the widget and notifications.

| Source set | Non-blank Kotlin lines |
|---|---|
| `core/commonMain` + `shared/commonMain` | ~6,800 |
| `shared/androidMain` + `shared/iosMain` | ~380 |
| `androidApp` (entry point, Android Auto, widget, notifications) | ~570 |

## Requirements

- JDK 21+, Android Studio (latest stable) with the Kotlin Multiplatform plugin.
- For iOS: macOS with Xcode 16+.
- A Firebase project (free Spark plan) with Email/Password auth and Firestore.

## Run it

### Android
1. Firebase console → add an Android app with package `com.circulo.app` → copy `google-services.json` into `androidApp/`.
2. `./gradlew :androidApp:installDebug` or run `androidApp` from Android Studio.

### iOS
1. Firebase console → add an iOS app with bundle id `com.circulo.app` → copy `GoogleService-Info.plist` into `iosApp/iosApp/`.
2. Open `iosApp/iosApp.xcodeproj` in Xcode, set your team in `Configuration/Config.xcconfig` and run. Xcode builds the shared framework with Gradle automatically.

### Android Auto
1. Install the app on the phone (see Android).
2. On the computer, install the **Desktop Head Unit** from the Android SDK Manager (SDK Tools → Android Auto Desktop Head Unit Emulator).
3. On the phone, open Android Auto settings, tap the version 10 times to enable developer mode, then choose **Start head unit server** and enable **Unknown sources**.
4. `adb forward tcp:5277 tcp:5277` and start `desktop-head-unit` from `$ANDROID_SDK/extras/google/auto/`.
5. Open **Círculo** in the head unit: circles → person → call.

### Firestore rules
`firebase deploy --only firestore:rules,firestore:indexes`

## Tests

`./gradlew ktlintCheck :core:allTests :shared:testAndroidHostTest :androidApp:testDebugUnitTest` checks the code style and runs the domain, UI and Android tests. The Android Auto screens are tested with the Car App Library test host (`androidx.car.app:app-testing`) and the reminder notification with Robolectric. The iOS build and the domain tests on the iOS simulator run in GitHub Actions (`.github/workflows/ios.yml`).

## Demo mode

Without `google-services.json` / `GoogleService-Info.plist` the app starts in demo mode with sample people and circles, so every screen can be tried without a Firebase project.

## License

[MIT](LICENSE)
