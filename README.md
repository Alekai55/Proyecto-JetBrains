# Círculo

Contacts app that works as a small private social network. Everyone keeps their own card up to date and decides what each **circle** (Family, Work, close friends…) and each person can see.

Built with **Kotlin Multiplatform** and **Compose Multiplatform** for Android, iOS and Android Auto.

## Project structure

| Module | Content |
|---|---|
| `shared/` | Domain (profiles, circles, privacy resolver), Firebase repositories (GitLive) and the whole UI in `commonMain`. |
| `androidApp/` | Android entry point and the Android Auto service (`car/`). |
| `iosApp/` | Xcode project that embeds the `Shared` framework. |
| `legacy-app/` | First Android-only prototype, kept as reference while it is migrated. Not part of the build. |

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

`./gradlew :shared:allTests` runs the shared tests (privacy resolver, shared circles, "My day").

## License

[MIT](LICENSE)
