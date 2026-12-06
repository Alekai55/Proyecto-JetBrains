# Car Check

**Know what your car really costs.** Log refuels and washes in seconds; Car Check works out the real consumption between full tanks, the cost per kilometre and what every month costs you, and shows it as a fuel gauge.

One Kotlin Multiplatform codebase for **Android, iOS, desktop and Android Auto**. Logic, storage and the whole user interface (Compose Multiplatform) live in `shared/`.

Built by Alejandro (Patochos) for the [Kotlin Multiplatform Contest](https://kotlinconf.com/contest-rules/) 2026. Read the [essay](docs/ESSAY.md).

<p>
  <img src="docs/screenshots/fuel_en.png" width="240" alt="Fuel tab: spending gauge, key figures and consumption chart">
  <img src="docs/screenshots/washes_en.png" width="240" alt="Washes tab">
  <img src="docs/screenshots/fuel_es_dark.png" width="240" alt="Fuel tab in Spanish and dark mode">
</p>

## Features

- **Fuel gauge for your wallet.** The needle shows this month's fuel spending against your monthly average. Past half way the arc turns red.
- **Real consumption.** L/100 km measured between two full tanks, adding any partial refuels in between, weighted by distance. A bar chart of the last tanks highlights the thirsty ones.
- **Cost per km, average €/L, total spent**, all from the data you typed, nothing estimated.
- **Washes**: type (exterior, interior, full), place (tunnel, self-service, by hand), optional price and notes, and "last wash 9 days ago".
- **Android Auto**: the same figures on the car screen, the latest refuels, and *I washed the car* in two taps.
- **Your data stays on the device.** One JSON file in the app's private folder. Export a backup through the share sheet (or a save dialog on desktop) and import it from a file or the clipboard. The format is the same as the original Car Check web app, so backups move between versions.
- **English and Spanish**, with numbers and dates in each language's style (`1,459 €/L` or `1.459 €/L`). Light and dark themes.
- **Try it in one tap**: an empty app offers to load half a year of sample data.

## Platforms and how to run them

Requirements for every platform: **Git** and a **JDK 17 or newer** (Gradle downloads the JDK 25 it runs on automatically). Clone the repository first:

```bash
git clone https://github.com/Alekai55/Proyecto-JetBrains.git
cd Proyecto-JetBrains
```

On Windows use `gradlew.bat` instead of `./gradlew`.

### Android (phone)

- **Android Studio**: open the project folder, wait for the Gradle sync, choose the `androidApp` run configuration and a device or emulator (Android 8.0+), and press Run.
- **Command line** (Android SDK installed and `ANDROID_HOME` or `local.properties` pointing to it): `./gradlew :androidApp:installDebug` with a device connected.
- **No build needed**: every CI run on GitHub Actions uploads the APK. Open the latest *Android and desktop* run in the Actions tab and download `car-check-android-debug`.

### Android Auto

The car screen is served by `CarCheckCarAppService` (Car App Library templates).

1. Install the app on the phone (above) and open it once. Tap *Try it with sample data* to have something to show.
2. On the phone, open **Android Auto settings**, tap *Version* ten times to unlock developer settings, and in the ⋮ menu enable **Unknown sources** (needed for apps not installed from Google Play). Then choose *Start head unit server*.
3. In Android Studio's SDK Manager, *SDK Tools* tab, install **Android Auto Desktop Head Unit Emulator**.
4. Connect the phone by USB and run:
   ```bash
   adb forward tcp:5277 tcp:5277
   $ANDROID_HOME/extras/google/auto/desktop-head-unit      # desktop-head-unit.exe on Windows
   ```
5. Car Check appears in the launcher of the head unit: dashboard → *Latest refuels* or *I washed the car* → type → place.

### iOS

Needs a Mac with **Xcode 16** or newer.

1. Open `iosApp/iosApp.xcodeproj` in Xcode (the first build compiles the Kotlin framework through Gradle, so it takes a few minutes).
2. Choose an iPhone simulator and press Run.
3. To run on a real iPhone, set your team in *Signing & Capabilities* (or `TEAM_ID` in `iosApp/Configuration/Config.xcconfig`).

Without a Mac: the *iOS* workflow on GitHub Actions builds the app for the simulator on every pull request and uploads `car-check-ios-simulator.zip`. On any Mac it runs with `xcrun simctl install booted "Car Check.app"`.

### Desktop (Windows, macOS, Linux)

```bash
./gradlew :shared:run
```

Data is stored in `~/.car-check/garage.json`. `./gradlew :shared:packageDistributionForCurrentOS` builds an installer (MSI, DMG or DEB).

## Architecture

```
shared/                         Kotlin Multiplatform module: everything that is not glue
  src/commonMain/kotlin/
    domain/                     models, statistics, form validation, backup format (pure Kotlin)
    data/                       GarageRepository (StateFlow + JSON file), sample data
    ui/                         App, screens, gauge and chart (Canvas), theme, formats
  src/commonMain/composeResources/  strings (en, es) and vector icons
  src/androidMain/              file store, share sheet (FileProvider), file picker, clipboard
  src/iosMain/                  MainViewController, Documents store, UIActivityViewController, UIPasteboard
  src/desktopMain/              main window, file dialogs, clipboard, screenshot renderer
  src/commonTest/               tests run on the JVM, Android and the iOS simulator
androidApp/                     MainActivity, Application, Android Auto screens (+ Robolectric tests)
iosApp/                         Xcode project hosting the shared UI
```

- **About 80 % of the code is common**, including 100 % of the phone and desktop UI. Platform code is limited to `actual fun rememberPlatformActions()` (share, pick a file, clipboard), a `TextStore` per platform and the entry points. Android Auto reuses the shared repository, statistics and formatting; only its templates are Android code.
- **Single source of truth**: `GarageRepository` exposes a `StateFlow<Garage?>`. The phone UI and Android Auto observe the same instance, so a wash logged in the car shows up on the phone at once. Writes are serialized with a `Mutex` and go to a temporary file first.
- **Pure domain**: statistics and validation are plain functions over immutable data classes; validation returns a `sealed interface Validated` with a `FormError` enum that the UI turns into localized text.
- **Libraries**: Compose Multiplatform 1.13, Material 3, kotlinx.coroutines, kotlinx.serialization, kotlinx-datetime, AndroidX Lifecycle, Car App Library 1.7. No analytics, no network.

## Tests and code style

```bash
./gradlew :shared:desktopTest :shared:testAndroidHostTest :androidApp:testDebugUnitTest   # JVM, Android, Android Auto
./gradlew :shared:iosSimulatorArm64Test                                                    # on a Mac
./gradlew ktlintCheck                                                                      # Kotlin coding conventions
./gradlew :shared:screenshots                                                              # renders docs/screenshots without a window
```

The code follows the [Kotlin coding conventions](https://kotlinlang.org/docs/coding-conventions.html) (`kotlin.code.style=official`), checked by ktlint with the `intellij_idea` style. Following the multiplatform recommendation, source folders omit the common `com.carcheck` package prefix.

## Backup format

```json
{
  "app": "car-check",
  "version": 1,
  "exportedAt": "2026-12-07T10:00:00Z",
  "vehicle": { "plate": "1234KMP", "model": "Daewoo Lacetti", "currentKm": 187290 },
  "refuels": [{ "date": "2026-12-04", "liters": 39.5, "pricePerLiter": 1.439, "odometerKm": 187290, "isFullTank": true }],
  "washes": [{ "date": "2026-11-28", "type": "exterior", "place": "tunnel", "price": 8.5, "notes": null }]
}
```

An import validates the whole file first and replaces the data only if every record is valid.

## License

[MIT](LICENSE)
