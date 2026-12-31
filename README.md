<div align="center">
  <img src="assets/icon/icon.png" alt="ytm-rs app icon" width="96">
  <h1>ytm-rs for Android</h1>
  <p><strong>YouTube Music on Android - phone, Android TV, and Android Auto - built on the native Rust core of ytm-rs.</strong></p>
  <p>A fork of <a href="https://github.com/grapedjuice/ytm-rs">grapedjuice/ytm-rs</a> that adds a separately built Android app. The desktop app is still upstream's; the Android build is this fork's.</p>

  <p>
    <img src="https://img.shields.io/badge/Android-API%2026%2B-3ddc84?style=flat-square&logo=android&logoColor=white" alt="Android API 26+">
    <img src="https://img.shields.io/badge/phone%20%C2%B7%20TV%20%C2%B7%20Auto-333?style=flat-square" alt="Phone, TV and Android Auto">
    <a href="https://github.com/thanhhungtn1/ytm-rs-android/releases/latest"><img src="https://img.shields.io/github/v/release/thanhhungtn1/ytm-rs-android?style=flat-square&color=333&label=Android%20release" alt="Latest Android release"></a>
    <a href="LICENSE"><img src="https://img.shields.io/github/license/thanhhungtn1/ytm-rs-android?style=flat-square&color=333" alt="License: GPL-3.0"></a>
    <a href="https://github.com/grapedjuice/ytm-rs"><img src="https://img.shields.io/badge/upstream-grapedjuice%2Fytm--rs-5865f2?style=flat-square" alt="Forked from grapedjuice/ytm-rs"></a>
  </p>

  <p>
    <a href="https://github.com/thanhhungtn1/ytm-rs-android/releases/latest">Download for Android</a> ·
    <a href="https://github.com/grapedjuice/ytm-rs">Upstream ytm-rs</a> ·
    <a href="#building-the-android-app">Build Android</a> ·
    <a href="#android-features">Android features</a> ·
    <a href="#the-desktop-app">Desktop app</a> ·
    <a href="#contributing">Contributing</a> ·
    <a href="CONTRIBUTING.md">Contributing guide</a>
  </p>
</div>

> [!NOTE]
> This repository is a **fork** of [grapedjuice/ytm-rs](https://github.com/grapedjuice/ytm-rs), the native Rust YouTube Music desktop client by [grapedjuice](https://github.com/grapedjuice) and contributors. It is unofficial and not affiliated with YouTube or Google. Desktop releases, signing, and the full desktop feature set belong to upstream - see [the desktop app](#the-desktop-app) below. Everything Android-specific lives in this fork.

## Table of contents

- [About this fork](#about-this-fork)
- [Installing the Android app](#installing-the-android-app)
- [Android features](#android-features)
- [What's not on Android yet](#whats-not-on-android-yet)
- [Repository layout](#repository-layout)
- [Building the Android app](#building-the-android-app)
- [The desktop app](#the-desktop-app)
- [Notes](#notes)
- [Contributing](#contributing)
- [License](#license)
- [Acknowledgements](#acknowledgements)

## About this fork

Upstream ytm-rs draws its whole interface itself in Rust (egui) and plays audio natively (rodio) - no Electron, no hidden browser - which keeps it fast and light on Windows, macOS and Linux.

This fork keeps that desktop app as-is and adds a **separate Android build** next to it:

- The YouTube Music engine used by upstream (browsing, search, library, stream resolution, lyrics, song recognition) was extracted into a shared Rust crate, `crates/ytm-core`.
- `crates/ytm-android-ffi` exposes that core to Kotlin through [UniFFI](https://mozilla.github.io/uniffi-rs/).
- A new native Android app in `android/` (Kotlin + Jetpack Compose, Media3 for playback) uses it. One APK adapts to three form factors: **phone**, **Android TV**, and **car box / head unit** - and the same core also serves **Android Auto / Android Automotive OS** through a media library service.

The Android app is versioned separately from the desktop app (see `versionName` in [`android/app/build.gradle.kts`](android/app/build.gradle.kts)), and it is built separately: the Rust core must be compiled for Android ABIs first, then the APK is assembled with Gradle. See [Building the Android app](#building-the-android-app).

The first Android release, **0.1.0** (tag `android-v0.1.0`), tracks upstream desktop [v0.4.2](https://github.com/grapedjuice/ytm-rs/releases/tag/v0.4.2), the latest upstream release; see [CHANGELOG.md](CHANGELOG.md) for its notes. GitHub Actions in this fork are configured for Android only: the Android Release workflow publishes `android-v` tags, and no desktop or website workflows run here.

## Installing the Android app

The current Android release is [ytm-rs for Android 0.5.0](https://github.com/thanhhungtn1/ytm-rs-android/releases/tag/android-v0.5.0) — or grab whatever is newest from [Releases](https://github.com/thanhhungtn1/ytm-rs-android/releases/latest):

- **`ytm-rs-android-0.5.0.apk`** — one universal APK (`arm64-v8a` for most phones and TVs, `armeabi-v7a` for older devices, `x86_64` for emulators). Android 8.0 (API 26) or newer is required. Download it, allow installs from your browser or Files app if prompted, and open it.
- **`ytm-rs-android-0.5.0.apk.sha256`** — the APK's SHA-256 checksum, for verifying your download.

> [!NOTE]
> Release builds sign with `android/keystore.properties` locally or GitHub Secrets (`ANDROID_KEYSTORE_*`) in CI, falling back to the debug key when no release keystore is configured. Built-in in-app update checks are included under **Settings › Updates**. If you previously installed a debug-signed build, uninstall it once before switching to release-key builds.

## Android features

**One APK, three screens**

- **Phone:** Home with mood chips and shelves, Explore (ranked new releases, charts, mood groups, shelf straplines), search with suggestions, YouTube Music's own top result and search scopes, your library (playlists, saved albums, followed artists, history, podcasts, uploads, and downloads), album/playlist and artist pages (About, credits, readable play/subscriber/listener counts), related and comments panels, and a Now playing screen with queue access.
- **Android TV:** a 10-foot Leanback layout with full D-pad/remote navigation, a Home hero, panel tabs for Related and Comments, the full track-action set (including sleep timer and speed), artist subscribe/pin/more-releases and collection Save actions, the full settings surface, and cheaper animations tuned for TV hardware. The remote's Search key (and system search) opens voice search.
- **Car box / head unit:** a wide-screen layout for ≥600dp displays with an optional high-contrast mode.
- **Android Auto / AAOS:** the playback service also publishes a media library (Home, Explore, Library, playlists, albums, artists, history, moods), so the car renders its own browse UI - and voice actions like "play \<song\>" work in the car.

**Listening**

- Background playback through a Media3/ExoPlayer foreground service with media-session notifications; music keeps playing with the screen off or the app swiped away.
- Song radio, shuffle, queue editing, like/dislike ratings synced to your account, and explicit-song marking.
- Songs play as their album recordings; where a song has an official music video, the video version can be opened (with fullscreen on phone, and picture-in-picture from the video HUD) and switched back.
- **Offline downloads** on a Media3 DownloadManager over the shared stream cache: a fresh signed URL per open, offline playback from cache, and mobile-data gating.
- Karaoke-style synced lyrics with word-by-word timing, romanization and translation where the source provides them, over an animated artwork backdrop that follows the accent color of the artwork. Manual multi-provider lyrics search, local `.lrc`/plain-text lyrics import, a separate lyrics font setting, and the screen stays awake while reading lyrics, even paused.
- **Voice search** on phone, TV and car: on-device TinyASR recognizes the spoken language automatically (English, Vietnamese, Japanese, Korean, Chinese, Spanish, and French models download as needed), and the language can be pinned in Settings.
- **Recognize song:** records a short clip from the microphone and identifies it (Shazam fingerprinting in the Rust core), then matches it to a YouTube Music track you can play, queue, or search.
- **Song info locale:** pick the language and country YouTube is asked for (or leave it automatic from your device), so titles, shelves and charts come in your language where YouTube has them.
- **Playlist import and export:** import a playlist file (this app's CSV/JSON exports taken as-is by video id; foreign rows matched by search with a duration check), and export playlists as CSV or JSON, whole and in order.

**Sign-in**

- **Phone:** Google sign-in in a WebView; the session cookie is stored encrypted on device and restored on launch.
- **Android TV:** sign in with a QR code - a phone on the same Wi-Fi submits the cookie over the LAN, so nothing has to be typed with a remote. WebView sign-in is also available.
- Browsing, search and playback work signed out; signing in unlocks your feed, library, likes and history.

## What's not on Android yet

Some upstream desktop features are not part of the Android build: Listen together jams, Last.fm / ListenBrainz scrobbling and Discord Rich Presence, AirPlay/Chromecast output, the equalizer, and Spotify transfer. The Android build follows the desktop app's direction, but feature parity is not complete - check the upstream repo for the desktop list.

## Repository layout

| Path | What lives there |
| --- | --- |
| `src/` | Upstream desktop app (Rust + egui). Unchanged by this fork except for keeping pace with upstream. |
| `crates/ytm-core/` | Fork addition: the shared pure-Rust engine extracted for mobile - Innertube browsing/search/library, stream and video resolution, lyrics (with its on-disk cache), cover-art accent colors, Shazam recognition, playlist import/export, SponsorBlock/canvas/translate ports. |
| `crates/ytm-android-ffi/` | Fork addition: the UniFFI bridge (`ytm_android_ffi`) plus the `uniffi-bindgen` binary that generates the Kotlin bindings. |
| `android/` | Fork addition: the Kotlin/Compose Android app - phone, TV and car-box UIs, `PlaybackService` (Media3 + Android Auto), offline downloads, WebView/QR sign-in, voice search, recognize-song capture. |
| `CHANGELOG.md` | Android release notes, newest first. The `.github/workflows/android-release.yml` workflow publishes each `android-v<versionName>` tag's section as its GitHub release notes. |
| `android/app/src/main/jniLibs/`, `android/app/src/main/java/uniffi/` | **Generated** by `build-rust.ps1`; gitignored, never commit them. |
| `server/`, `linux/`, `macos/`, `installer/`, `site/` | Upstream desktop pieces (Listen together relay, packaging, website). |
| `locales/` | Upstream desktop translations. Android strings live in `android/app/src/main/res/values/`. |

## Building the Android app

The Android build has two steps, in this order: **Rust core first, then Gradle.** A fresh clone will not compile until step 1 has produced the generated JNI libraries and Kotlin bindings.

### Prerequisites

- [Rust](https://rustup.rs/) (stable) and [`cargo-ndk`](https://github.com/bbqsrc/cargo-ndk) (`cargo install cargo-ndk`).
- Android SDK with platform 35 installed, and an Android NDK (`ANDROID_NDK_HOME`, or let the script find the newest NDK under your SDK).
- JDK 17 (the Gradle wrapper and Android Studio both work).
- Windows: MinGW-w64 with `libclang.dll` on your PATH (the script looks in `%USERPROFILE%\.mingw64\bin`) - `rquickjs` bindgen needs it.

| | Value |
| --- | --- |
| Package | `com.ytmrs.android` |
| minSdk / targetSdk / compileSdk | 26 (Android 8.0) / 35 / 35 |
| ABIs built by the script | `arm64-v8a`, `armeabi-v7a`, `x86_64` (emulators) |
| APK output | `android/app/build/outputs/apk/release/app-release.apk` |

### Step 1 - build the Rust core and generate bindings

From the repository root (Windows PowerShell):

```powershell
.\android\build-rust.ps1 -Release
```

Without `-Release` you get a debug core. To build only one ABI (faster iteration on a real phone):

```powershell
.\android\build-rust.ps1 -Release -Abis arm64-v8a
```

On macOS/Linux there is no script yet; run the same commands by hand (this is also what `.github/workflows/android-release.yml` runs). The host build is only for UniFFI metadata extraction, because the release-profile `.so` is stripped:

```sh
cargo ndk -t arm64-v8a -t armeabi-v7a -t x86_64 \
  -o android/app/src/main/jniLibs --platform 26 \
  build --manifest-path crates/Cargo.toml -p ytm-android-ffi --release

cargo build --manifest-path crates/Cargo.toml -p ytm-android-ffi

cargo run --manifest-path crates/Cargo.toml --bin uniffi-bindgen -- generate \
  --library crates/target/debug/libytm_android_ffi.so \
  --language kotlin --out-dir android/app/src/main/java
```

On macOS the host library is `crates/target/debug/libytm_android_ffi.dylib` instead of `.so`.

Re-run this step whenever anything under `crates/` changes.

### Step 2 - assemble the APK

```powershell
cd android
.\gradlew.bat :app:assembleRelease   # or :app:assembleDebug while iterating
```

```sh
cd android
./gradlew :app:assembleRelease
```

Install and launch on a device or emulator:

```sh
adb install -r -d app/build/outputs/apk/release/app-release.apk
adb shell am start -n com.ytmrs.android/.MainActivity
```

> [!NOTE]
> When `android/keystore.properties` or `ANDROID_KEYSTORE_*` environment variables are configured, `:app:assembleRelease` signs with your release keystore; otherwise it falls back to the debug key (`signingConfigs.getByName("debug")` in `android/app/build.gradle.kts`). Judge performance on the **release** APK — a debuggable build is several times slower on TV hardware (e.g. Chromecast) and gives false "lag" readings.

### Tests

```powershell
cd crates; cargo test                     # Rust core (ytm-core, ytm-android-ffi)
cd ../android; .\gradlew.bat :app:testDebugUnitTest
```

### Releasing Android

To cut an Android release: bump `versionName`/`versionCode` in `android/app/build.gradle.kts`, add that version's section to [CHANGELOG.md](CHANGELOG.md), then tag `android-v<versionName>` (for example `android-v0.1.0`) and push the tag. The Android Release workflow builds the APK on a runner, attaches it and its SHA-256 to a draft GitHub release titled "ytm-rs for Android \<version\>", and publishes it as the latest release. The `android-v` prefix keeps the tag distinct from upstream desktop `v*` tags. A manual workflow_dispatch run only builds the APK as a workflow artifact and publishes nothing.

## The desktop app

The desktop app in `src/` is upstream ytm-rs, unchanged in spirit and build:

```sh
cargo build --release
```

For installers, portable builds, auto-update, and the full desktop feature list (themes, downloads, Listen together, scrobbling, AirPlay, and more), use upstream:

- [grapedjuice/ytm-rs](https://github.com/grapedjuice/ytm-rs) - source, releases and the complete upstream README.
- [Latest upstream release](https://github.com/grapedjuice/ytm-rs/releases/latest) - Windows, macOS and Linux downloads.

This fork does not publish desktop builds; sync from upstream instead of patching desktop behavior here.

## Notes

- ytm-rs (both builds) is an unofficial client. Changes to YouTube Music or third-party services can affect playback, sign-in or lyrics in either build.
- The Android app reaches the same services the desktop app does (YouTube Music's own API, lyrics providers, Shazam for recognition). See [Privacy](PRIVACY.md) for the upstream service list. On Android, the Google cookie is kept in encrypted storage, the microphone is used for on-device voice search and Recognize song, voice-search models download from `huggingface.co` when needed, and notifications permission is for the media-session notification.
- The first song after launch can take a few seconds while the app prepares YouTube's player; after that, songs start quickly. This is true upstream as well.
- No audio goes through the Listen together relay on desktop; every listener streams from YouTube Music themselves.
- Third-party notices are in [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).

## Contributing

Inspired by upstream's [Contributing guide](CONTRIBUTING.md) - bug reports, ideas, fixes, features and translations are all welcome. The short version:

- **Bugs and ideas:** [open an issue](https://github.com/thanhhungtn1/ytm-rs-android/issues) (use upstream's tracker for purely desktop problems). Say what you did, what you expected and what happened, plus your device/OS and the app version; a screenshot or log helps. Search open issues first - your bug may already be reported, and if the bug is in the shared core it may already be known upstream.
- **Before you start on code:** small fixes (a bug, a typo) - go ahead and open a pull request. Large changes (a feature, a new dependency, a behavior change) - open or comment on an issue first, check open pull requests and recent commits so two people don't build the same thing, and say so on the issue if you take it. **At most two open pull requests at a time**; wait until one is merged or closed before opening another.
- **Writing the change:** one pull request, one change (a fix and an unrelated cleanup are two). Keep it small; reuse what exists before adding something new, and say why any new dependency is needed. User-visible text is **American English** ("color", "center") - on desktop through `tr!` and `locales/en-US/`; on Android in `android/app/src/main/res/values/`. Add a small test next to new parsers or calculations. Comments say **why**, not what the next line does.
- **Pull requests:** title by user impact, area first ("Android TV: …", "ytm-core: …"), fill in the [pull request template](.github/pull_request_template.md), link the issue ("Fixes #13"), and say what you tried. Push review fixes to the same branch and reply on the comment when done.

**Android checks, in addition to upstream's:**

```sh
cargo clippy --locked --all-targets -- -D warnings   # desktop (repo root)
cargo test --locked                                  # desktop (repo root)
cargo test --manifest-path crates/Cargo.toml         # Rust core for Android
```

From `android/`: `.\gradlew.bat :app:testDebugUnitTest`, then **build the release APK, push it to a real device/TV** (`adb install -r -d ...`), launch `com.ytmrs.android/.MainActivity`, and smoke-check the flows you changed - say what you tried in the pull request. Never judge TV performance from a debug APK. After changing anything in `crates/`, re-run `android/build-rust.ps1` (step 1 above) so the JNI libraries and bindings match. Never commit generated `jniLibs/`, generated UniFFI bindings, APKs, `local.properties`, or signing keys.

For desktop builds, Last.fm stays off in your own builds unless you set `YTM_LASTFM_API_KEY` / `YTM_LASTFM_API_SECRET` - see [Contributing](CONTRIBUTING.md). Never commit a key.

## License

ytm-rs is licensed under [GPL-3.0](LICENSE), and this fork - including the Android app and the Rust core - is distributed under the same license. By contributing, you agree that your contribution is licensed under GPL-3.0.

## Acknowledgements

- **[grapedjuice](https://github.com/grapedjuice) and the ytm-rs contributors** - the upstream desktop app this fork is built on. Full upstream acknowledgements (egui, rodio, Better Lyrics themes and lyrics providers, SongRec fingerprinting, fonts and icons) are in the [upstream README](https://github.com/grapedjuice/ytm-rs#acknowledgements); this fork inherits them.
- Browsing, search and your library come from YouTube Music's own web API, as upstream does.
- Android stack: [Mozilla UniFFI](https://mozilla.github.io/uniffi-rs/) for the Rust↔Kotlin bridge, Jetpack Compose and Media3 (ExoPlayer, MediaSession, Android Auto) for the app shell and playback, Coil for images, and ZXing for the TV sign-in QR code.
