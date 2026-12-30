# Releasing DailyCommit

Pushing a version tag matching `v*` (such as `v0.1.0`) triggers [`.github/workflows/release.yml`](../.github/workflows/release.yml). The workflow:

1. Verifies that the tag matches `app.versionName` in [`gradle.properties`](../gradle.properties) (for example, `v0.1.0` matches `0.1.0`) and that `app.versionCode` is a positive integer.
2. Runs the JVM and Android host tests (`:core`, `:data`, `:sync`, and `:app:shared`). Steps 3 to 5 run at the same time in other jobs.
3. Builds and signs the Android release APKs using credentials from GitHub Actions secrets: one for `arm64-v8a`, the processor type of almost every phone, and one that runs on all types (`arm64-v8a`, `armeabi-v7a`, `x86`, `x86_64`).
4. Runs [`prepare-release-apks.sh`](../.github/scripts/prepare-release-apks.sh), which verifies every signature with `apksigner`, checks that each APK has native code for exactly the right processor types, and lists the SHA-256 checksums in the summary of the workflow.
5. Runs [`desktop.yml`](../.github/workflows/desktop.yml), which tests the desktop app and builds its installer on macOS, Windows and Linux. [`check-installer.sh`](../.github/scripts/check-installer.sh) then installs the app there, starts it and waits until its window is open.
6. When all of this passed, publishes a GitHub Release with `DailyCommit-<tag>.apk` for almost every phone, the bigger `DailyCommit-<tag>-universal.apk` for everything else, and the desktop installers `DailyCommit-<tag>.dmg`, `.msi` and `.deb`. If one of them fails, nothing is published. GitHub shows the SHA-256 checksum next to each file. The note at the top of the release comes from [`release-notes.md`](../.github/release-notes.md).

## One-time signing setup (repository owner)

> [!CAUTION]
> **Losing the release signing key makes future updates impossible.**
> Android requires every update to an installed app to be signed with the exact same key. If the keystore file or its passwords are lost, Android will reject updates and users will have to uninstall the app (losing local data) before installing a build signed with a new key.
>
> Never commit the keystore file or passwords to Git, and keep verified backups in more than one place before cutting the first release.

### 1. Create the release keystore

Create the keystore **outside** the repository folder so it cannot be committed by accident:

```bash
keytool -genkeypair \
  -v \
  -storetype PKCS12 \
  -keystore ~/dailycommit-release.keystore \
  -alias dailycommit \
  -keyalg RSA \
  -keysize 4096 \
  -validity 10000
```

When prompted:

- **Keystore password:** generate a strong random password (20+ characters) and save it in your password manager immediately. With `PKCS12`, the same password is used for both the keystore and the key.
- **Certificate details** (name, organization, country): fill in your maintainer details (for example, `CN=DailyCommit`).
- Confirm with `yes` when asked if the details are correct.

### 2. Back up the keystore and record its fingerprint

Before adding the key to GitHub, back it up safely:

1. Store `~/dailycommit-release.keystore`, the alias (`dailycommit`), and the password in at least **two independent secure locations** (for example, an encrypted attachment in your password manager plus an encrypted offline drive).
2. Print and save the certificate's SHA-256 fingerprint so you can verify future builds:

   ```bash
   keytool -list -v \
     -keystore ~/dailycommit-release.keystore \
     -alias dailycommit
   ```

3. Test that you can restore a copy from your backup and run the `keytool -list` command above against the restored copy.

### 3. Add GitHub Actions secrets

Encode the keystore file as Base64:

- **macOS** (copies directly to clipboard without line breaks):

  ```bash
  base64 -i ~/dailycommit-release.keystore | tr -d '\n' | pbcopy
  ```

- **Linux:**

  ```bash
  base64 -w 0 ~/dailycommit-release.keystore
  ```

Then add these four repository secrets in GitHub under **Settings → Secrets and variables → Actions → New repository secret**:

| Secret name | Value |
| --- | --- |
| `ANDROID_KEYSTORE_BASE64` | Base64-encoded contents of `dailycommit-release.keystore` |
| `ANDROID_KEYSTORE_PASSWORD` | Keystore password chosen in step 1 |
| `ANDROID_KEY_ALIAS` | Key alias (for example, `dailycommit`) |
| `ANDROID_KEY_PASSWORD` | Key password (for `PKCS12`, the same value as `ANDROID_KEYSTORE_PASSWORD`) |

Alternatively, if you use the GitHub CLI (`gh`), you can upload all four secrets from the terminal without pasting them into a browser:

```bash
base64 -i ~/dailycommit-release.keystore | tr -d '\n' | gh secret set ANDROID_KEYSTORE_BASE64
gh secret set ANDROID_KEYSTORE_PASSWORD
gh secret set ANDROID_KEY_ALIAS
gh secret set ANDROID_KEY_PASSWORD
```

If you copied the Base64 string to your clipboard on macOS, clear your clipboard afterward (`pbcopy < /dev/null`).

## Creating a release

1. **Set the version in [`gradle.properties`](../gradle.properties):**
   - Set `app.versionName` to the release version without the leading `v` (for example, `0.1.0`, then `0.1.1` or `0.2.0`).
   - Increment `app.versionCode` by at least `1` for every new release (`1`, `2`, `3`, ...). Android refuses to install an update with a lower or equal `versionCode`.
   - For the first release (`v0.1.0`), `app.versionName=0.1.0` and `app.versionCode=1` are already configured.
   - Commit the version bump and merge it into `main`.

2. **Tag `main` and push the tag:**

   ```bash
   git checkout main
   git pull --ff-only origin main
   git tag -a v0.1.0 -m "Release v0.1.0"
   git push origin v0.1.0
   ```

   Tags containing a hyphen (such as `v0.1.0-rc.1`) are automatically marked as pre-releases on GitHub.

3. **Check the workflow and release:**
   - Watch the **Release** workflow in the repository's **Actions** tab.
   - Once it succeeds, open **Releases** and confirm that `DailyCommit-v0.1.0.apk` and `DailyCommit-v0.1.0-universal.apk` are attached, next to the `.dmg`, `.msi` and `.deb`.
   - Optionally compare the checksum of a downloaded APK with the one that GitHub shows next to the file:

     ```bash
     # macOS
     shasum -a 256 DailyCommit-v0.1.0.apk

     # Linux
     sha256sum DailyCommit-v0.1.0.apk
     ```

## Desktop installers

- Their version is `app.versionName` without a suffix, so `0.2.0-rc.1` becomes `0.2.0`: installers accept only numbers.
- They have no paid certificate. The README explains how to open the app in spite of the warnings of macOS and Windows.
- Never change `upgradeUuid` in [`app/desktopApp/build.gradle.kts`](../app/desktopApp/build.gradle.kts). With another one, a new Windows version is installed next to the old one instead of replacing it.
- Pull requests that touch the desktop app or the build make them too. To try one, download it from the summary of the **Desktop Installers** workflow.
- Locally, `./gradlew :app:desktopApp:packageDistributionForCurrentOS` builds the one for your system in `app/desktopApp/build/compose/binaries/main`. On macOS the name of that file always says `1.0.0`, but the app inside has the right version.

## Local Android release builds

R8 removes unused code and shortens names in every release build, so check changes that depend on reflection or new libraries there and not only in a debug build. The rules are in [`proguard-rules.pro`](../app/androidApp/proguard-rules.pro).

Without `-Papp.splitApk=true` the build makes only the APK that runs on every processor type.

### Unsigned release APK (no secrets required)

When the signing environment variables are not set, a local release build still succeeds and outputs an unsigned APK:

```bash
./gradlew :app:androidApp:assembleRelease
```

Output: `app/androidApp/build/outputs/apk/release/androidApp-release-unsigned.apk`.

### Signed release APK (local testing)

To test signing locally (for example, with a throwaway keystore created in `/tmp`), pass the four environment variables to Gradle:

```bash
ANDROID_KEYSTORE_PATH=/tmp/throwaway.keystore \
ANDROID_KEYSTORE_PASSWORD=throwaway-password \
ANDROID_KEY_ALIAS=throwaway \
ANDROID_KEY_PASSWORD=throwaway-password \
./gradlew :app:androidApp:assembleRelease
```

Output: `app/androidApp/build/outputs/apk/release/androidApp-release.apk`.

If only a subset of the four environment variables is set, the build fails immediately rather than silently producing an unsigned APK.

You can verify the signature with Android SDK's `apksigner`:

```bash
"$ANDROID_HOME/build-tools/<version>/apksigner" verify --verbose \
  app/androidApp/build/outputs/apk/release/androidApp-release.apk
```

## Troubleshooting

- **Tag does not match `app.versionName`:** Check `gradle.properties` on the tagged commit. Either update `app.versionName` on `main` or push the tag matching `v<app.versionName>`.
- **Missing signing secret(s):** Verify all four secret names under **Settings → Secrets and variables → Actions** match the table above exactly.
- **Re-trying a failed tag before a release was published:** If the workflow failed before creating the GitHub Release, fix the issue on `main`, delete the tag (`git push --delete origin v0.1.0 && git tag -d v0.1.0`), and tag the fixed commit. Never move a tag after a GitHub Release has already been published.
