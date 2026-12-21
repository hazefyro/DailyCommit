# DailyCommit

[![CI](https://github.com/hazefyro/DailyCommit/actions/workflows/ci.yml/badge.svg)](https://github.com/hazefyro/DailyCommit/actions/workflows/ci.yml)
[![License](https://img.shields.io/badge/License-Apache_2.0-blue.svg)](./LICENSE)

Track your habits like GitHub commits. DailyCommit is a habit tracker for Android, iOS, desktop
and web: set daily goals, log progress and see your streaks on a GitHub-style contribution grid,
so every day you show up adds another green square.

> [!NOTE]
> DailyCommit is in early development. The Android app keeps your data on the device. The other
> apps still lose it when they close, and there is no sync yet.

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
| [`data`](./data/src/commonMain/kotlin) | Local database, used by the Android app. |
| [`app/shared`](./app/shared/src/commonMain/kotlin) | Compose Multiplatform UI shared by all apps (habit card, contribution grid, dialogs). |
| [`app/androidApp`](./app/androidApp), [`app/desktopApp`](./app/desktopApp), [`app/webApp`](./app/webApp) | Entry points for each platform. |
| [`app/iosApp`](./app/iosApp) | Xcode project for iOS. |
| [`server`](./server/src/main/kotlin) | Ktor backend. |

## Development

The [`justfile`](./justfile) has shortcuts for the common tasks. Run `just` to list them, for example:

- `just desktop`, `just web`, `just server`, `just ios`: run an app
- `just test`: fast JVM tests for `core`, `data` and `app/shared`
- `just lint` / `just format`: ktlint and detekt

For interface changes, follow the [UI guide](./docs/design/README.md).

The plain Gradle commands are below.

### Running the apps

Use the run configurations provided by the run widget in your IDE's toolbar. You can also use these commands and options:

- Android app: `./gradlew :app:androidApp:assembleDebug`
- Desktop app:
  - Hot reload: `./gradlew :app:desktopApp:hotRun --auto`
  - Standard run: `./gradlew :app:desktopApp:run`
- Server: `./gradlew :server:run`
- Web app:
  - Wasm target (faster, modern browsers): `./gradlew :app:webApp:wasmJsBrowserDevelopmentRun`
  - JS target (slower, supports older browsers): `./gradlew :app:webApp:jsBrowserDevelopmentRun`
- iOS app: open the [/app/iosApp](./app/iosApp) directory in Xcode and run it from there.

### Running tests

Use the run button in your IDE's editor gutter, or run tests using Gradle tasks:

- Android tests: `./gradlew :app:shared:testAndroidHostTest`
- Desktop tests: `./gradlew :app:shared:jvmTest`
- Server tests: `./gradlew :server:test`
- Web tests:
  - Wasm target: `./gradlew :app:shared:wasmJsTest`
  - JS target: `./gradlew :app:shared:jsTest`
- iOS tests: `./gradlew :app:shared:iosSimulatorArm64Test`

## License

Licensed under the Apache License, Version 2.0. See [LICENSE](./LICENSE) for details.
