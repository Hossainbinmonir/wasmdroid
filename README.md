# Wasmdroid (Android)

Android application rewrite of [wasmdroid](https://github.com/Hossainbinmonir/wasmdroid), built with Kotlin and Jetpack Compose (Material 3).

## Features

- **Shizuku Work Profile Manager (`Work Space`)**: Uses a privileged Shizuku `UserService` (`IWorkProfileService.aidl`) to create, start, freeze, and remove Android Managed Profiles (`User 10+`), clone apps (`pm install-existing`), freeze/unfreeze individual apps (`pm suspend` / `unsuspend`), and launch cloned apps directly (`am start --user` + `LauncherApps` fallback).
- **Meizu / FlymeOS & GMS/IME Repair Toolkit**: One-tap repair installs and enables Google Play Services (`com.google.android.gms`), Play Store (`com.android.vending`), GSF, System WebView, PermissionController, unblocks background AppOps / standby buckets, and enables/activates Work Profile keyboards (`ime enable --user` / `ime set --user`).
- **Real SAF File Manager (`Files` & `File Manager`)**: Grants persistent phone folder access via Storage Access Framework (`OpenDocumentTree`) to browse, open, create folders, and delete real files alongside container diagnostics.
- **Verification Gate & LineageOS 24 Launcher**: Turnstile verification gate, snapshot loader, pastel gradient launcher, searchable app drawer, recents switcher, and built-in mini apps (`2048`, `Calculator`, `Notes`, `Fennec`, `FOSS Browser`, `Clock`, `Etar`, `AudioFX`, `Music`, `Gallery`, `Settings`).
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
