repo := "hazefyro/DailyCommit"

# List available recipes by default
default:
    @just --list

# --- Run targets ---

# Run the Desktop (JVM) app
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

# Install the Android debug APK on a connected device or emulator
android-install:
    ./gradlew :app:androidApp:installDebug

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

# Run fast JVM tests for :core, :data and :app:shared
test:
    ./gradlew :core:jvmTest :data:jvmTest :app:shared:jvmTest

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

# Clean all Gradle build outputs
clean:
    ./gradlew clean

# --- Tasks ---

# List free tasks: open, not blocked and not claimed (see AGENTS.md)
tasks:
    #!/usr/bin/env bash
    set -euo pipefail
    claimed=$(gh api --paginate "repos/{{ repo }}/git/matching-refs/heads/issue/" --jq '.[].ref | ltrimstr("refs/heads/issue/")')
    gh issue list --repo {{ repo }} --state open --author hazefyro --limit 500 --json number,title,labels,blockedBy \
        --jq 'sort_by(.number)[]
            | select(([.labels[].name] - ["epic", "needs-human", "needs-design"]) == [.labels[].name])
            | select(all(.blockedBy.nodes[]; .state == "CLOSED"))
            | "\(.number)\t\(.title)"' |
        while IFS=$'\t' read -r number title; do
            grep -qx "$number" <<< "$claimed" || printf '#%s  %s\n' "$number" "$title"
        done

# Claim a task by creating its issue/<number> branch on GitHub (fails if already claimed)
claim number:
    #!/usr/bin/env bash
    set -euo pipefail
    number={{ quote(number) }}
    [[ "$number" =~ ^[0-9]+$ ]] || { echo "Not an issue number: $number" >&2; exit 1; }
    sha=$(gh api "repos/{{ repo }}/git/ref/heads/main" --jq .object.sha)
    gh api "repos/{{ repo }}/git/refs" -f ref="refs/heads/issue/$number" -f sha="$sha" --silent
    echo "Claimed #$number. Run: git fetch origin, then add a worktree for issue/$number"
