# Contributing to DailyCommit

Thank you for your interest in contributing to DailyCommit. Please review our [Code of Conduct](./CODE_OF_CONDUCT.md) before participating.

## Prerequisites

- **JDK 25** (or let Gradle download it automatically via Foojay toolchains configured in `gradle/gradle-daemon-jvm.properties`)
- **Android SDK** (`compileSdk` 37.1) for building and testing Android targets
- **Xcode** (macOS only) for running or testing the iOS app
- **just** (optional) for running shortcut commands defined in `justfile`

## Project Structure

- `:core`: shared domain models, logic, and serialization across all targets
- `:core-testing`: shared tests that every `HabitRepository` implementation must pass
- `:data`: local database (Room), used by the Android and desktop apps
- `:sync`: exchanges changes between devices, with the client for all of them and the server routes for the JVM
- `:app:shared`: shared Compose Multiplatform UI and presentation code
- `:app:androidApp`: Android application entry point
- `:app:benchmark`: measures the Android app and records its Baseline Profile
- `:app:desktopApp`: Desktop (JVM) application entry point
- `:app:webApp`: Web (Wasm and JS) application entry point
- `app/iosApp`: iOS Xcode project wrapper
- `:server`: Ktor backend server
- `website`: the website, built with Astro

## UI design

For interface changes, follow the [DailyCommit UI guide](./docs/design/README.md). It covers both themes, habit colors, typography, spacing and interaction patterns. Check the affected layouts in True Black and White, and say in the pull request what you checked. Screenshots are optional.

## Development Workflow

Planned work and the roadmap are tracked in [GitHub Issues](https://github.com/hazefyro/DailyCommit/issues).

1. Fork the repository and create a new branch from `main`.
2. Make focused, self-contained changes (one feature or fix per pull request).
3. Format and lint your code before committing:
   - With `just`: `just format && just lint`
   - With Gradle: `./gradlew ktlintFormat && ./gradlew ktlintCheck detekt`
4. Run relevant tests:
   - JVM tests (`:core`, `:data`, `:sync`, `:app:shared` and `:app:desktopApp`): `just test` (or `./gradlew :core:jvmTest :data:jvmTest :sync:jvmTest :app:shared:jvmTest :app:desktopApp:test`)
   - Server tests: `just test-server` (or `./gradlew :server:test`)
   - Android host tests: `just test-android` (or `./gradlew :core:testAndroidHostTest :app:shared:testAndroidHostTest`)
   - Web (Wasm) tests: `just test-web` (or `./gradlew :app:shared:wasmJsTest`)
   - iOS Simulator tests (macOS): `just test-ios` (or `./gradlew :data:iosSimulatorArm64Test :app:shared:iosSimulatorArm64Test`)
5. Open a pull request against `main` with a clear title (Conventional Commits style such as `feat:`, `fix:`, or `chore:` is preferred) and describe what changed and how it was tested.

## Text and translations

Everything the user reads is in `app/shared/src/commonMain/composeResources/values/strings.xml`, including text for screen readers and notifications. Only the errors that the desktop app shows before its window opens, and the menu of its icon in the menu bar or system tray, are in `app/desktopApp/src/main/composeResources/values/strings.xml`. The app follows the language of the system.

To add text:

- Give it a name that starts with its screen, such as `settings_theme`, and add a comment when a translator could not know what a placeholder holds.
- Write whole sentences with numbered placeholders, such as `%1$s of %2$d`, so that a translation can change the order. Do not join pieces of text in code.
- Use `<plurals>` for everything that depends on a number, even if the English forms are the same.
- Read it with `stringResource` in a composable. Functions outside of one return a `UiText` (`uiText`, `uiTextFor`), and view models return a state or an error, not text.
- Names such as DailyCommit, Geist and GitHub stay in code, and so do messages of `require`, which users never see.

To add a language, for example German:

1. Copy `values/strings.xml` to `values-de/strings.xml` and translate it, and do the same with the one in `app/desktopApp`. Add the plural forms that the language needs, such as `few` and `many`.
2. Add `<locale android:name="de" />` to `app/androidApp/src/main/res/xml/locales_config.xml`.
3. Translate `reminder_channel_name`, `widget_name` and `widget_description` in `app/androidApp/src/main/res/values-de/strings.xml`. Android shows them in the system settings and the list of widgets.
4. Run `just test`. `TranslationsTest` finds missing texts, wrong placeholders and a missing entry in `locales_config.xml`.

Tests that compare English text belong in `jvmTest`, because Android host tests and web tests cannot read the resources.

## Data of the desktop app

The desktop app keeps the database, the settings and the position of its window in one folder:

| System | Folder |
| --- | --- |
| macOS | `~/Library/Application Support/DailyCommit` |
| Windows | `%APPDATA%\DailyCommit` |
| Linux | `$XDG_DATA_HOME/dailycommit` or `~/.local/share/dailycommit` |

`just desktop` and the other Gradle runs add `-dev` to the name, so they never touch your own habits. A packaged app, also one started with `runDistributable`, uses the real folder. Set `DAILYCOMMIT_DATA_DIR` to use any other one.

The folder also gets `sync-certificate.p12` when someone turns on sync. Phones trust exactly this certificate, so without the file they have to be connected again. The file contains a private key. On Windows it gets the permissions of its folder, so point `DAILYCOMMIT_DATA_DIR` only to a folder that other users cannot read.

Only one app can use a folder at a time. A second one brings the window of the first to the front and quits.

## Changing the database

Room writes the schema of each database version to `data/schemas`. Commit these files and never edit them by hand. After a version has been released, any change to an entity needs a higher `version` in `DailyCommitDatabase` and a migration, so that people keep their data.

`DatabaseMigrationTest` opens real files made by released versions, from `data/src/jvmTest/resources/released`, and compares them with an export made by the same version. When a release changes the database, add its file and export there.

Every saved habit and entry gets a `revision`, which tells other devices what is new. Save records only through `RoomHabitRepository.save`, never with a query of their own, or their changes are not synced.

## Changing the export file

The export in settings writes the models from `:core` as JSON (`BackupFormat.kt`). A new field, icon or color changes that file, so raise `FORMAT_VERSION` and keep reading files of all older versions. `BackupFormatTest` holds an example of each version.

## Website

`website` is a static page made with [Astro](https://astro.build). It is separate from Gradle and needs Node.js 22.23.4 or newer. Run it with `just site`, and check and build it with `just site-dist`.

- Colors and the sizes of the grid come from `docs/design/tokens.json`. Change them there.
- The version, size and link of the download come from the newest GitHub release while the site is built. The workflow in `.github/workflows/website.yml` publishes the site on Cloudflare (<https://dailycommit.fyro.dev>) after a change on `main` and after every release.
- The screenshots in `website/src/assets/screens` come from a released version, which the page names. Replace them, in both themes, when the app looks clearly different.
- Say so on the page when it shows something that is not in the newest release yet.

## Changing the sync

Devices send each other the models from `:core` as JSON, and check first that both have the same `SYNC_PROTOCOL_VERSION`. A new field, icon or color changes these messages, just like the export file, so raise the version. `SyncProtocolTest` holds an example of each message. Devices with different versions do not sync until both apps are updated.

The desktop app runs the server on port 28373, or on another one when that is taken. It is off until someone turns on sync in settings. The firewall of the system may ask whether the app can accept connections, and a phone cannot reach it without that. "Start with the computer" shows only in a packaged app, such as one started with `runDistributable`.

## Speed on Android

A Baseline Profile tells Android which code to compile before it is used, so that the app starts faster. An app store can do that during the installation. After installing an APK from a file, Android usually does it later, while the phone is idle and charging. It is committed in `app/androidApp/src/release/generated/baselineProfiles`, and a release needs no device to use it. Never edit it by hand.

- `just baseline-profile` records it again. Do that after larger changes to the start or to the Today screen, and before a release.
- `just benchmark` measures a cold start and scrolling, with and without the profile. Compare the results from before and after a change on the same device.

Both need a connected device or emulator and take several minutes. Measuring works from Android 9, and recording the profile from Android 13 (or from Android 9 on a rooted device). They install a separate app, `dev.fyro.dailycommit.benchmark`, and remove it afterwards, so your own data is safe. On an emulator, add `emulator`, as in `just benchmark emulator`. Its numbers are only good for comparisons, because it does not run like a phone. If the run fails with `UiAutomationService already registered`, another tool is controlling the device.

## Releasing

See [docs/releasing.md](./docs/releasing.md) for signing setup, version bumping, and cutting releases from Git tags.

## Reporting Bugs and Requesting Features

Please use the provided GitHub [Issue Templates](.github/ISSUE_TEMPLATE) so reports include affected platforms, reproduction steps, and context.

For security issues, see [SECURITY.md](./SECURITY.md).

## License

By contributing to DailyCommit, you agree that your contributions will be licensed under the Apache License, Version 2.0. See [LICENSE](./LICENSE) for details.
