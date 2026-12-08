# Wasmdroid (Android)

Android application rewrite of [wasmdroid](https://github.com/Hossainbinmonir/wasmdroid), built with Kotlin and Jetpack Compose (Material 3).

## Features

- **Verification Gate & Snapshot Preloader**: Reproduces the Turnstile verification card, 618 MB snapshot download progress ring, and Start screen.
- **LineageOS 24 Virtual Phone Launcher**: Pastel gradient wallpaper, status bar, digital clock, home screen grid, searchable app drawer, recents switcher, and 3-button navigation bar.
- **Built-in Virtual Apps**:
  - `2048` (playable game with persistent best score)
  - `Calculator`
  - `Notes` (DataStore-persisted CRUD)
  - `Files` & `File Manager` (virtual EROFS/WASM/snapshot tree and interactive HTTP `Range` & R2 key validator)
  - `Fennec` & `FOSS Browser` (embedded `WebView` gated by the Wisp proxy toggle)
  - `Clock`, `Etar`, `AudioFX`, `Music`, `Gallery`
  - `Settings` (snapshot profile `1080`/`1440` & `dark`/`light`/`dark-8`/`light-8`, Wisp IPv6 `/64` `limitKey` inspector, and live Worker `smoke.sh` endpoint diagnostics)
- **Wasmdroid Protocol Port (`WasmdroidProtocol.kt`)**: Implements RFC 9110 `bytes=` range parsing, R2 key path-traversal checks, HMAC-SHA256 `wd` cookie signing/verification, and IPv6 `/64` rate-limit canonicalization.

## Build APK via GitHub Actions

This repository includes `.github/workflows/android-apk.yml` to automatically run unit tests and build both Debug and Release APKs on GitHub.

### Step 1: Push Project to GitHub

1. Create a repository on GitHub (or use your existing `wasmdroid` repository).
2. Ensure the following files are committed:
   - `app/`, `gradle/`, `gradlew`, `build.gradle.kts`, `settings.gradle.kts`, `gradle.properties`
   - `.github/workflows/android-apk.yml`
   - `debug.keystore.base64` (optional — if omitted, the workflow automatically generates a `debug.keystore` for CI signing)
3. Push to the `main` or `master` branch:
   ```bash
   git add .
   git commit -m "Add Android app and GitHub Actions APK workflow"
   git push origin main
   ```

### Step 2: Run or Monitor the Workflow

1. Open your GitHub repository and click the **Actions** tab.
2. Select **Build Android APK**.
   - It triggers automatically on every push/PR to `main` or `master`.
   - You can also trigger it manually anytime via **Run workflow**.

### Step 3: Download the APK

1. Click on the completed workflow run in the **Actions** tab.
2. Scroll down to **Artifacts**.
3. Download **`wasmdroid-debug-apk`** (`app-debug.apk`) or **`wasmdroid-release-apk`** (`app-release.apk`), unzip it, and install the `.apk` on your Android phone.

### Step 4 (Optional): Auto-Publish GitHub Releases

Push a version tag (e.g., `v1.0.0`) to automatically attach both APKs to a GitHub Release:

```bash
git tag v1.0.0
git push origin v1.0.0
```

## Local Build & Test

- Build Debug APK: `./gradlew assembleDebug`
- Build Release APK: `./gradlew assembleRelease`
- Run unit tests: `./gradlew :app:testDebugUnitTest`
