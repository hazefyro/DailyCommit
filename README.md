# DailyCommit

[![CI](https://github.com/hazefyro/DailyCommit/actions/workflows/ci.yml/badge.svg)](https://github.com/hazefyro/DailyCommit/actions/workflows/ci.yml)
[![License](https://img.shields.io/badge/License-Apache_2.0-blue.svg)](./LICENSE)

Track your habits like GitHub commits. DailyCommit is a habit tracker for Android, iOS, desktop
and web: set daily goals, log progress and see your streaks on a GitHub-style contribution grid,
so every day you show up adds another green square.

## Download

### Android

Get the Android app from the [latest release](https://github.com/hazefyro/DailyCommit/releases/latest):
download `DailyCommit-<version>.apk` and open it on a phone with Android 8.0 or newer. It runs on almost
every phone. If it does not install, take the file with `universal` in its name, which is bigger but runs on
all of them. To update, install a newer version over it. Your data stays on the phone.

Once a day, when it opens, the Android app asks GitHub whether there is a newer version and shows it in
Settings. The request says nothing about you, your phone or your habits, and you can turn it off there.
The app uses the network for nothing else.

Uninstalling the Android app deletes your data. Export it in Settings first.

### Desktop

Every [release](https://github.com/hazefyro/DailyCommit/releases/latest) after 0.1.1 also has the desktop app.
The project does not pay for developer certificates, so macOS and Windows warn you the first time:

- **macOS** (Apple silicon): open the `.dmg` and drag DailyCommit to Applications. Open it once and close the
  warning. Then go to System Settings > Privacy & Security, scroll down and click **Open Anyway**.
- **Windows:** open the `.msi`. If a blue window stops it, click **More info** and then **Run anyway**. It installs
  the app for your account only and needs no administrator.
- **Linux** (Debian 13, Ubuntu 24.04 or newer, x64): run `sudo apt install ./DailyCommit-<version>.deb` in the
  folder with the file.

To update, install a newer version over it. Your data stays, also after you uninstall the app. The desktop app does
not tell you about new versions yet.

> [!NOTE]
> The iOS and web apps have no release yet, and they lose their data when they close. There is no sync yet.

![DailyCommit design preview showing the Desktop app in White and the Android app in True Black](./docs/design/desktop-android.png)

## Features

- **Three kinds of habits:** yes/no ("Meditate"), count ("Drink 8 glasses of water")
  and measurable with a unit ("Run 5 km").
- **Contribution graph:** each habit has its own grid, and a day's color shows how much
  of the goal you reached.
- **Streaks:** current and longest streak for every habit.
- **Month calendar:** each day is marked as complete, partial or missed.
- **Daily summary:** how many of today's habits are done.
- **Your own style:** pick an icon and a color for each habit. The palette is checked
  against WCAG contrast rules in light and dark mode.
- **Reminders (Android):** get a reminder at a time you choose, unless the goal is already met.
- **Widget (Android):** see the grid of a habit on the home screen and check it off there.
- **App lock (Android):** open the app only with your fingerprint, face or screen lock.
- **Archive:** hide habits you no longer track without losing their history.

## Platforms

One Kotlin codebase with Compose Multiplatform runs on:

- Android
- iOS
- Desktop (Windows, macOS, Linux on the JVM)
- Web (Kotlin/Wasm, with a Kotlin/JS fallback for older browsers)

A [Ktor](https://ktor.io) server lives next to the apps and will handle sync later.

## Project structure

This Kotlin Multiplatform project shares code across the four apps and a server.

| Module | What's inside |
| --- | --- |
| [`core`](./core/src/commonMain/kotlin) | Platform-independent domain: habits, completions, progress, streaks, calendar. |
| [`core-testing`](./core-testing/src/commonMain/kotlin) | Tests that every habit repository must pass. |
| [`data`](./data/src/commonMain/kotlin) | Local database, used by the Android and desktop apps. |
| [`sync`](./sync/src/commonMain/kotlin) | Exchange of changes between devices, not used by the apps yet. |
| [`app/shared`](./app/shared/src/commonMain/kotlin) | Compose Multiplatform UI shared by all apps (habit card, contribution grid, dialogs). |
| [`app/androidApp`](./app/androidApp), [`app/desktopApp`](./app/desktopApp), [`app/webApp`](./app/webApp) | Entry points for each platform. |
| [`app/benchmark`](./app/benchmark) | Speed measurements and the Baseline Profile of the Android app. |
| [`app/iosApp`](./app/iosApp) | Xcode project for iOS. |
| [`server`](./server/src/main/kotlin) | Ktor backend. |
| [`website`](./website) | Website with the download, built with Astro. |

## Development

The [`justfile`](./justfile) has shortcuts for the common tasks. Run `just` to list them, for example:

- `just desktop`, `just web`, `just server`, `just ios`: run an app
- `just site`: run the website (needs Node.js 22.23.4 or newer)
- `just test`: fast JVM tests for `core`, `data`, `sync`, `app/shared` and `app/desktopApp`
- `just lint` / `just format`: ktlint and detekt

For interface changes, follow the [UI guide](./docs/design/README.md).

The plain Gradle commands are below.

### Running the apps

Use the run configurations provided by the run widget in your IDE's toolbar. You can also use these commands and options:

- Android app:
  - Build debug APK: `./gradlew :app:androidApp:assembleDebug`
  - Install on a connected device or emulator: `./gradlew :app:androidApp:installDebug`
- Desktop app:
  - Hot reload: `./gradlew :app:desktopApp:hotRun --auto`
  - Standard run: `./gradlew :app:desktopApp:run`
- Server: `./gradlew :server:run`
- Web app:
  - Wasm target (faster, modern browsers): `./gradlew :app:webApp:wasmJsBrowserDevelopmentRun`
  - JS target (slower, supports older browsers): `./gradlew :app:webApp:jsBrowserDevelopmentRun`
- iOS app: open the [`app/iosApp`](./app/iosApp) directory in Xcode and run it from there.

### Running tests

Use the run button in your IDE's editor gutter, or run tests using Gradle tasks:

- Core, data, sync, shared and desktop JVM tests: `./gradlew :core:jvmTest :data:jvmTest :sync:jvmTest :app:shared:jvmTest :app:desktopApp:test`
- Android host tests: `./gradlew :core:testAndroidHostTest :app:shared:testAndroidHostTest`
- Server tests: `./gradlew :server:test`
- Web tests:
  - Wasm target: `./gradlew :app:shared:wasmJsTest`
  - JS target: `./gradlew :app:shared:jsTest`
- iOS Simulator tests (macOS): `./gradlew :data:iosSimulatorArm64Test :app:shared:iosSimulatorArm64Test`

## Roadmap & Contributing

Planned work and open milestones are tracked in [GitHub Issues](https://github.com/hazefyro/DailyCommit/issues)
(current milestone: [Android offline v0.1](https://github.com/hazefyro/DailyCommit/issues/11)).

Contributions are welcome. Read [CONTRIBUTING.md](./CONTRIBUTING.md) for setup, coding standards,
and pull request guidelines, and review our [Code of Conduct](./CODE_OF_CONDUCT.md). To report a
security vulnerability, see [SECURITY.md](./SECURITY.md).

## License

Licensed under the Apache License, Version 2.0. See [LICENSE](./LICENSE) for details.
