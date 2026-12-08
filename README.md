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

## Build & Test

- Build debug APK: `./gradlew assembleDebug`
- Run unit tests: `./gradlew :app:testDebugUnitTest`
