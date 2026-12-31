# Product

<!-- impeccable:product-schema 1 -->

## Platform

android

## Users

Android users listening to YouTube Music on three form factors, treated as equally first-class: phones, Android TV / Chromecast (10-foot, remote and D-pad), and car boxes / head units (wide screens, 600dp and up, with an optional high-contrast mode). Android Auto and Android Automotive OS are served too: the playback service publishes a media library and the car renders its own browse UI.

The project scope for design work is the Android app in `android/` only. The desktop app in `src/` and the website in `site/` are upstream's and are out of scope.

## Product Purpose

A native Android client for YouTube Music: browse, search, play, download, read synced lyrics, use voice search and song recognition, and manage your library, built on the shared Rust core extracted from the upstream ytm-rs desktop client. Success means the Android app follows the desktop app's direction with strong native quality on every Android form factor it ships to; feature parity with desktop is not complete.

## Positioning

One APK adapts to phone, Android TV and car box / head unit, and the same shared Rust core also powers Android Auto / AAOS through a media library service. The engine (browsing, search, library, stream resolution, lyrics, cover-art accent colors, Shazam recognition, playlist import/export) lives in `crates/ytm-core`, exposed to Kotlin through UniFFI (`crates/ytm-android-ffi`), with a Kotlin + Jetpack Compose + Media3 app in `android/` - no Electron and no hidden browser.

## Operating Context

- Android 8.0 (API 26) or newer; package `com.ytmrs.android`, current release line 0.3.x (versionName 0.3.2).
- Installed mainly by sideloading the universal APK from GitHub Releases; in-app update checks live under Settings › Updates.
- Browsing, search and playback work signed out; signing in unlocks feed, library, likes and history. Phone sign-in is Google sign-in in a WebView; Android TV sign-in is a QR code submitted by a phone on the same Wi-Fi, with WebView sign-in also available.
- User-visible text is American English, stored in `android/app/src/main/res/values/strings.xml`.
- Verification happens on real devices: release APK pushed with adb to a phone and/or TV, with the release build used for any performance judgement.

## Capabilities and Constraints

Capabilities:
- Phone: Home with mood chips and shelves, Explore, search with suggestions and scopes, library (playlists, saved albums, followed artists, history, podcasts, uploads, downloads), album/playlist, artist and Now playing screens, related and comments panels.
- TV: Leanback 10-foot layout with D-pad/remote navigation, Home hero, Related/Comments panel tabs, full track actions (including sleep timer and speed), full settings surface, and remote Search key opening voice search.
- Car box: wide-screen layout for 600dp+ displays with optional high-contrast mode.
- Listening: Media3/ExoPlayer background playback with media-session notification; song radio, shuffle, queue editing, synced like/dislike ratings, explicit marking; audio/video version switching with phone fullscreen and picture-in-picture; offline downloads with mobile-data gating; karaoke-style synced lyrics with word timing, romanization, translation, accent-following artwork backdrop, manual lyrics search, local `.lrc`/plain-text import; on-device voice search with automatic language detection; Recognize song (Shazam fingerprinting); song info locale; playlist CSV/JSON import and export.
- Not on Android yet (do not promise): Listen together jams, Last.fm / ListenBrainz scrobbling, Discord Rich Presence, AirPlay/Chromecast output, equalizer, Spotify transfer.

Constraints:
- Unofficial client, not affiliated with YouTube or Google; changes to YouTube Music or third parties can affect playback, sign-in or lyrics.
- Licensed GPL-3.0; fork of grapedjuice/ytm-rs. Desktop behavior stays upstream's; no desktop or website builds are published from this fork.
- Privacy: Google cookie stored encrypted on device; microphone used for on-device voice search and Recognize song; voice models download from Hugging Face when needed and no audio is uploaded; notifications permission only for the media-session notification.
- Generated `jniLibs/`, generated UniFFI bindings, APKs, `local.properties` and signing keys are never committed.

## Brand Commitments

- Must stay clearly unofficial and never present itself as an official YouTube or Google app.
- Product facts (native Rust core, one APK for phone/TV/car, Android Auto support) must be preserved.
- Visual identity may evolve: the launcher label currently shown as "YT Music" (`strings.xml`), the app icon (`assets/icon/icon.png`) and the current colors are not locked. The README uses the name "ytm-rs for Android".

## Evidence on Hand

- `README.md` - product description, Android features, missing features, build and verification notes.
- `CHANGELOG.md` - Android release notes.
- `android/app/src/main/` - Compose UI source, theme, strings and manifest; `assets/icon/icon.png` - app icon.
- No testimonials, press, benchmarks or user research are on hand; do not fabricate them.

## Product Principles

1. Treat phone, Android TV and car box as equally first-class: no form factor is an afterthought.
2. Stay a native Android app: Material 3 patterns, system Back, edge-to-edge insets, and the shared Rust core rather than a web wrapper.
3. Keep core listening usable signed out; let sign-in unlock personal feed and library.
4. Stay clearly unofficial while keeping product facts accurate.
5. Verify UI changes on real devices with the release build, across dark theme and font scale where relevant.

## Accessibility & Inclusion

No formal accessibility standard is established. Known aids in the product: full D-pad/remote navigation on TV, optional high-contrast mode on car boxes, and lyrics font choice.
