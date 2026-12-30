# PowerShell has no sh on its PATH. Bypass applies to this process only and lets npm.ps1 run
set windows-shell := ["powershell.exe", "-NoLogo", "-NoProfile", "-ExecutionPolicy", "Bypass", "-Command"]

# List available recipes by default
default:
    @just --list

# Benchmarks refuse to run on an emulator without this
allow_emulator := "'-Pandroid.testInstrumentationRunnerArguments.androidx.benchmark.suppressErrors=EMULATOR'"

# --- Run targets ---

# Run the Desktop (JVM) app, with its own data folder
desktop:
    ./gradlew :app:desktopApp:run

# Run the Web (Wasm) dev server
web:
    ./gradlew :app:webApp:wasmJsBrowserDevelopmentRun

# Run the Web (JS) dev server
web-js:
    ./gradlew :app:webApp:jsBrowserDevelopmentRun

# Build the Android debug APK
android-build:
    ./gradlew :app:androidApp:assembleDebug

# Record the Baseline Profile again on a connected device ("just baseline-profile emulator" for an emulator)
baseline-profile device="phone":
    ./gradlew :app:androidApp:generateReleaseBaselineProfile {{ if device == "emulator" { allow_emulator } else { "" } }}

# Measure startup and scrolling on a connected device ("just benchmark emulator" for an emulator)
benchmark device="phone":
    ./gradlew :app:benchmark:connectedBenchmarkReleaseAndroidTest {{ if device == "emulator" { allow_emulator } else { "" } }}

# Install the Android debug APK on a connected device or emulator
android-install:
    ./gradlew :app:androidApp:installDebug

# Run the website with live reload
[working-directory: 'website']
site:
    npm install
    npm run dev

# Open the iOS project in Xcode
ios:
    open app/iosApp/iosApp.xcodeproj

# Run the Ktor backend server
server:
    ./gradlew :server:run

# --- Quality & Lint ---

# Run ktlint and detekt checks across all modules
lint:
    ./gradlew ktlintCheck detekt

# Auto-format Kotlin and Gradle files with ktlint
format:
    ./gradlew ktlintFormat

# Regenerate the app icons for every platform (macOS, needs resvg and ImageMagick)
icons:
    python3 docs/design/app-icon/generate.py

# --- Tests & builds ---

# Run fast JVM tests for :core, :data, :sync, :app:shared and :app:desktopApp
test:
    ./gradlew :core:jvmTest :data:jvmTest :sync:jvmTest :app:shared:jvmTest :app:desktopApp:test

# Run Android host unit tests
test-android:
    ./gradlew :core:testAndroidHostTest :app:shared:testAndroidHostTest

# Run Web (Wasm) tests
test-web:
    ./gradlew :app:shared:wasmJsTest

# Run iOS Simulator tests
test-ios:
    ./gradlew :data:iosSimulatorArm64Test :app:shared:iosSimulatorArm64Test

# Run Ktor server tests
test-server:
    ./gradlew :server:test

# Generate Kover coverage reports and verify thresholds
coverage:
    ./gradlew :core:koverVerifyJvm :koverLogJvmOnly :koverHtmlReportJvmOnly

# Build the production Web (Wasm) bundle for static hosting (e.g. GitHub Pages)
web-dist:
    ./gradlew :app:webApp:wasmJsBrowserDistribution

# Update Yarn lockfiles for Web (Wasm and JS) after dependency changes
web-lock:
    ./gradlew kotlinWasmUpgradeYarnLock kotlinUpgradeYarnLock

# Check and build the website
[working-directory: 'website']
site-dist:
    npm ci
    npm run check
    npm run build

# Clean all Gradle build outputs
clean:
    ./gradlew clean
