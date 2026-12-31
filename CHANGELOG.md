# Changelog

Android releases of this fork. The desktop app's releases belong to
[upstream grapedjuice/ytm-rs](https://github.com/grapedjuice/ytm-rs/releases/latest)
and are not published here.

The Android app is versioned separately from the desktop app, in
[`android/app/build.gradle.kts`](android/app/build.gradle.kts), and tagged
`android-v<versionName>` (for example `android-v0.1.0`). That prefix keeps
Android tags out of the desktop workflow's `v*` tags. This first Android
release tracks upstream v0.4.2, the latest upstream release.

## 0.6.0 (2026-12-31, tag android-v0.6.0)

Feature release with on-device voice search powered by TinyASR.

### Which file do I download?

- **Android** (phones, Android TV, car boxes): `ytm-rs-android-0.6.0.apk` —
  one universal APK with `arm64-v8a` (most phones and TVs), `armeabi-v7a`
  (older devices), and `x86_64` (emulators) libraries. Android 8.0
  (API 26) or newer is required. Download it, allow installs from your
  browser or Files app if prompted, and open it. The
  `ytm-rs-android-0.6.0.apk.sha256` file next to it is the APK's SHA-256
  checksum.

### Changes in 0.6.0

- **On-device voice search:** tapping the mic or the TV remote's Search key
  now listens immediately and automatically detects the spoken language
  (English, Vietnamese, Japanese, Korean, Chinese, Spanish, and French) with
  TinyASR, without a language picker. Speech is transcribed on the device.
- **Small on-demand models:** the first use downloads only the ~6 MB
  language-detection files; a language's model downloads when that language is
  first spoken (32–39 MB) or pinned in Settings. Downloads are checksum-verified,
  show progress, and can be retried or cancelled. Models are stored in the
  app's private storage and can be deleted from Settings.
- **Auto and manual language:** Settings › Language & region on phone/car and
  Settings on TV keep an optional language pin; the on-device switch controls
  whether the system recognizer or on-device recognition is used (on-device is
  automatic on devices without a system recognizer).
- **Playback and reliability:** playback pauses while listening and resumes
  afterward; the TV search dialog keeps D-pad focus stable; downloads handle
  low storage separately from network errors.
- **Settings and docs:** "On-device voice search" switch and downloaded-model
  size/delete on phone, car, and TV; privacy notes cover Hugging Face model
  downloads and no audio leaves the device; TinyASR Apache-2.0 attribution is
  included in `THIRD_PARTY_NOTICES.md`.

## 0.5.0 (2026-12-31, tag android-v0.5.0)

Feature release synced with [upstream ytm-rs](https://github.com/grapedjuice/ytm-rs) through `v0.5.2` (`fefcf5b`), with the first mobile ports of the new lyrics, translation, sign-in, and Song info work, plus a download-service crash fix.

### Which file do I download?

- **Android** (phones, Android TV, car boxes): `ytm-rs-android-0.5.0.apk` —
  one universal APK with `arm64-v8a` (most phones and TVs), `armeabi-v7a`
  (older devices), and `x86_64` (emulators) libraries. Android 8.0
  (API 26) or newer is required. Download it, allow installs from your
  browser or Files app if prompted, and open it. The
  `ytm-rs-android-0.5.0.apk.sha256` file next to it is the APK's SHA-256
  checksum.

### Changes in 0.5.0

- **LRCLib word-timed lyrics:** LRCLib's word-timed lyrics are available as a
  selectable `LRCLib (word)` source and light up word by word in karaoke view.
- **LRC fixes:** a line written once with several timestamps is sung each time,
  out-of-order timestamps no longer shorten a line, and `[mm:ss]` stamps without
  hundredths are read.
- **Translation improvements:** lyrics already in the main translation language
  can use a separate **Fallback translation language**, and languages excluded
  from translation stay untranslated even when the source does not report its
  language, using the language detected while translating.
- **Lyrics proxy handling:** hosted Better Lyrics access is restricted to builds
  with a `LYRICS_PROXY_KEY`; builds without one show a note in Settings and fall
  back to the other lyrics sources. The Android release workflow can read the
  optional `LYRICS_PROXY_KEY_ANDROID` secret.
- **Sign-in reliability:** a fresh sign-in cookie is accepted when YouTube's
  results page omits its old signed-in marker, by checking YouTube Music's
  account menu.
- **Song info:** shows the song's **Plays** count and **Upload date** when
  YouTube Music provides them.
- **Download crash fix:** downloads now start their foreground service with
  the required `dataSync` type, permission, notification channel, and small
  icon, fixing a crash on Android 14+ devices.

## 0.4.1 (2026-12-28, tag android-v0.4.1)

Hotfix for two phone player regressions in 0.4.0.

### Which file do I download?

- **Android** (phones, Android TV, car boxes): `ytm-rs-android-0.4.1.apk` —
  one universal APK with `arm64-v8a` (most phones and TVs), `armeabi-v7a`
  (older devices), and `x86_64` (emulators) libraries. Android 8.0
  (API 26) or newer is required. Download it, allow installs from your
  browser or Files app if prompted, and open it. The
  `ytm-rs-android-0.4.1.apk.sha256` file next to it is the APK's SHA-256
  checksum.

### Changes in 0.4.1

- **Compact seek bar:** the player timeline keeps its 48dp touch target and
  TalkBack controls, but draws a thin 3dp track and 10dp thumb again so it no
  longer crowds the sticky player bar.
- **Up Next highlight:** queue rows now have an opaque background, so the red
  swipe-to-remove layer no longer shows through every row; only the current
  song gets a subtle accent tint.

## 0.4.0 (2026-12-28, tag android-v0.4.0)

Design and accessibility release: Settings is now a searchable index with focused pages, primary actions and lyrics meet contrast targets, and navigation controls work with TalkBack and larger touch targets.

### Which file do I download?

- **Android** (phones, Android TV, car boxes): `ytm-rs-android-0.4.0.apk` —
  one universal APK with `arm64-v8a` (most phones and TVs), `armeabi-v7a`
  (older devices), and `x86_64` (emulators) libraries. Android 8.0
  (API 26) or newer is required. Download it, allow installs from your
  browser or Files app if prompted, and open it. The
  `ytm-rs-android-0.4.0.apk.sha256` file next to it is the APK's SHA-256
  checksum.

### Changes in 0.4.0

- **Searchable Settings:** Settings is split into a category index with search
  and focused pages (Account, Playback, Sound effects, Appearance, Lyrics,
  Connections, Audio sources, Advanced, About) instead of one long scroll.
- **Safer destructive actions:** clearing history, signing out, forgetting all
  sound effects, and deleting a playlist ask for confirmation first; removing
  an audio source, unhiding all songs, and hiding a Home shelf offer Undo.
- **Readable colors:** accent-filled buttons and chips choose dark or light ink
  automatically to meet 4.5:1 contrast across presets and cover-art accents.
  Lyrics keep inactive lines and translations readable, and instrumental
  breaks are labeled.
- **TalkBack and touch targets:** tabs, bottom navigation, chips, and the car
  sidebar expose selected state; the seek bar is 48dp high with adjustable
  progress semantics; primary buttons keep readable labels.
- **Player and Home layout:** Player tabs get their own scrollable row with
  edge fades, the track title can use two lines, the track options sheet is
  grouped, and the car player bar fits a full-width seek strip. Home caps long
  inline track shelves with "Show all", the signed-out Library explains local
  downloads and privacy, and Up Next removes songs by swipe with styled Sleep
  timer and Speed controls.
- **Small fixes:** solid mini-player and bottom-navigation backgrounds, system
  navigation inset clearance, large-font picker wrapping, pluralized play
  counts, and diagnostics hidden on release builds.

## 0.3.2 (2026-12-28, tag android-v0.3.2)

Hotfix for songs still stopping around 30 seconds on some networks, including car boxes.

### Which file do I download?

- **Android** (phones, Android TV, car boxes): `ytm-rs-android-0.3.2.apk` —
  one universal APK with `arm64-v8a` (most phones and TVs), `armeabi-v7a`
  (older devices), and `x86_64` (emulators) libraries. Android 8.0
  (API 26) or newer is required. Download it, allow installs from your
  browser or Files app if prompted, and open it. The
  `ytm-rs-android-0.3.2.apk.sha256` file next to it is the APK's SHA-256
  checksum.

### Changes in 0.3.2

- **Playback hotfix:** Android playback now resolves the HLS audio rendition
  first, so the first song no longer stops around 30 seconds on networks where
  YouTube cuts progressive URLs off at 1 MiB. HLS falls back to progressive
  when unavailable, and recovery tries HLS first and resumes automatically at
  the same position.

## 0.3.1 (2026-12-26, tag android-v0.3.1)

Hotfix for audio playback stopping around 30 seconds on some networks, including on car boxes.

### Which file do I download?

- **Android** (phones, Android TV, car boxes): `ytm-rs-android-0.3.1.apk` —
  one universal APK with `arm64-v8a` (most phones and TVs), `armeabi-v7a`
  (older devices), and `x86_64` (emulators) libraries. Android 8.0
  (API 26) or newer is required. Download it, allow installs from your
  browser or Files app if prompted, and open it. The
  `ytm-rs-android-0.3.1.apk.sha256` file next to it is the APK's SHA-256
  checksum.

### Changes in 0.3.1

- **Playback hotfix:** songs no longer stop around 30 seconds when YouTube
  refuses progressive stream URLs past the first 1 MiB. Playback now retries
  with a fresh URL and falls back to the HLS audio rendition at the same
  position, remembering HLS for the rest of the session. Premature stream ends
  before the known content length are now treated as errors so recovery runs.

## 0.3.0 (2026-12-26, tag android-v0.3.0)

Feature and reliability release synced with [upstream ytm-rs](https://github.com/grapedjuice/ytm-rs) through `1925c4f` (`v0.5.1` nightly 2026-12-25), bringing timed YouTube Music lyrics, on-device Japanese romanization, podcast fixes, and an updater security fix.

### Which file do I download?

- **Android** (phones, Android TV, car boxes): `ytm-rs-android-0.3.0.apk` —
  one universal APK with `arm64-v8a` (most phones and TVs), `armeabi-v7a`
  (older devices), and `x86_64` (emulators) libraries. Android 8.0
  (API 26) or newer is required. Download it, allow installs from your
  browser or Files app if prompted, and open it. The
  `ytm-rs-android-0.3.0.apk.sha256` file next to it is the APK's SHA-256
  checksum.

### Changes in 0.3.0

- **Timed YouTube Music lyrics:** YouTube Music's own lyrics now come with each
  line's timing when available, are offered as a synced lyrics source, and old
  cached plain lyrics are refreshed once.
- **Japanese romanization on-device:** Japanese lyrics are read with an on-device
  dictionary (downloaded once on first use) instead of online guessing, fixing
  kanji readings and small っ spelling; other languages still fall back online.
- **Lyrics and cache fixes:** whole-number `.lrc` `[offset:...]` values are read
  as milliseconds, and translation extras only request romanization when it is
  actually shown.
- **Podcast fixes:** episodes keep their show link in lists, cards, queues, and
  show pages.
- **Playback reliability:** updated to the EJS 0.9.0 player solver, including the
  hourly check that could briefly make a song fall back to standard quality.
- **Safer in-app updates:** releases without a SHA-256 digest/checksum are
  refused instead of downloaded and installed unchecked.

## 0.2.1 (2026-12-22, tag android-v0.2.1)

Signed release-key build of `0.2.0` (`android/release.jks` + GitHub Actions release signing), establishing a consistent signing identity for future in-app updates via **Settings › Updates**.

### Which file do I download?

- **Android** (phones, Android TV, car boxes): `ytm-rs-android-0.2.1.apk` —
  one universal APK with `arm64-v8a` (most phones and TVs), `armeabi-v7a`
  (older devices), and `x86_64` (emulators) libraries. Android 8.0
  (API 26) or newer is required. Download it, allow installs from your
  browser or Files app if prompted, and open it. The
  `ytm-rs-android-0.2.1.apk.sha256` file next to it is the APK's SHA-256
  checksum.

> [!NOTE]
> Starting with `0.2.1`, official GitHub Releases are signed with a persistent
> release key rather than an ephemeral runner debug key. If you previously
> installed a debug-key build (`0.1.0` or `0.2.0`), uninstall it once before
> installing `0.2.1`; future updates from `0.2.1` onward can install in-place
> via **Settings › Updates**.

### Changes in 0.2.1

- Configured persistent release APK signing in Gradle (`android/app/build.gradle.kts`)
  and the Android Release GitHub Actions workflow (`ANDROID_KEYSTORE_*` secrets).
- Includes all features and fixes from `0.2.0` (custom audio sources + DASH FLAC,
  local SQLite listening history, Loud normalization, audio format & public likes
  in Song credits, per-song sound memory, lyrics language filters & romanized-only
  mode, playlist suggestions, hide/unhide songs, Undo removal toasts, cross-service
  links, SponsorBlock Song → Video fix, and in-app updater).

## 0.2.0 (2026-12-22, tag android-v0.2.0)

Feature and reliability release synced with [upstream ytm-rs](https://github.com/grapedjuice/ytm-rs) through `v0.5.0` (`6401346`), adding in-app updates, custom audio sources, local SQLite listening history, and playback/lyrics upgrades.

### Which file do I download?

- **Android** (phones, Android TV, car boxes): `ytm-rs-android-0.2.0.apk` —
  one universal APK with `arm64-v8a` (most phones and TVs), `armeabi-v7a`
  (older devices), and `x86_64` (emulators) libraries. Android 8.0
  (API 26) or newer is required. Download it, allow installs from your
  browser or Files app if prompted, and open it. The
  `ytm-rs-android-0.2.0.apk.sha256` file next to it is the APK's SHA-256
  checksum.

> [!WARNING]
> This APK is signed with the debug key, because that is the current
> release signing configuration (`signingConfig = signingConfigs.getByName("debug")`
> in `android/app/build.gradle.kts`). Sideloading works fine, but it is not
> a Play Store build.

Already have `0.1.0`? Open **Settings › Updates** (or install `ytm-rs-android-0.2.0.apk` directly over `0.1.0`). Starting with `0.2.0`, the built-in updater checks GitHub Releases automatically and downloads verified updates in-app.

### New in 0.2.0

- **In-app updates:** Automatic and manual update checks against GitHub
  Releases (`android-v*` tags), SHA-256 verification, release notes in
  Settings, and PackageInstaller handoff across phone and TV.
- **Custom audio sources & DASH playback:** Optional user-configured audio
  source add-ons (stored encrypted on-device) supporting FLAC and MPEG-DASH
  streams (`Media3 DASH`), plus optional source downloads and automatic fallback
  to YouTube Music if a custom stream fails.
- **Local listening history:** On-device SQLite `history.db` recording plays,
  heard time, counted/skipped status, crash recovery, summary stats, and JSON
  Lines export (`Settings › Listening history`).
- **Playback & sound upgrades:** **Loud** volume normalization preset, audio
  codec/bitrate and source labels in **Song credits**, public like counts,
  per-song speed/pitch/transpose/EQ/reverb memory, hide/unhide songs, and
  `H:MM:SS` duration formatting for ≥1-hour tracks.
- **Lyrics & library UX:** Romanized-only display mode, skip-translation
  language filters, clean non-romanized ListenBrainz scrobble titles,
  suggested songs on owned playlists, Undo actions when removing library or
  playlist items, and cross-service link resolution (Spotify, Apple Music,
  Shazam, TikTok).
- **Reliability fixes (from upstream through `v0.5.0`):** Improved bot-check and
  region error handling, YouTube Music Premium detection + manual override in
  Settings, mid-video HLS fallback and URL refresh, `lyrics.aerimusic.app`
  endpoint and atomic bounded caches, dark cover backdrop preservation, and
  SponsorBlock segment re-fetching on mid-track Song → Video switches.

## 0.1.0 (2026-12-14, tag android-v0.1.0)

The first release of ytm-rs for Android: a native YouTube Music client for
phones, Android TV, and Android Auto / car head units, built on the shared
Rust core (`crates/ytm-core`, exposed to Kotlin through UniFFI) extracted
from upstream ytm-rs.

This release tracks [upstream ytm-rs v0.4.2](https://github.com/grapedjuice/ytm-rs/releases/tag/v0.4.2),
the latest upstream release. It also merges upstream `main` through
2026-12-13, so a few fixes that landed upstream after v0.4.2 are included
too (for example, songs YouTube Music greys out are left out of playlist
lists and queues, and play/subscriber/listener counts are shortened as the
language writes them). For desktop builds (Windows, macOS, Linux), use the
upstream release linked above; this fork does not publish desktop builds.

### Which file do I download?

- **Android** (phones, Android TV, car boxes): `ytm-rs-android-0.1.0.apk` —
  one universal APK with `arm64-v8a` (most phones and TVs), `armeabi-v7a`
  (older devices), and `x86_64` (emulators) libraries. Android 8.0
  (API 26) or newer is required. Download it, allow installs from your
  browser or Files app if prompted, and open it. The
  `ytm-rs-android-0.1.0.apk.sha256` file next to it is the APK's SHA-256
  checksum.

> [!WARNING]
> This APK is signed with the debug key, because that is the current
> release signing configuration (`signingConfig = signingConfigs.getByName("debug")`
> in `android/app/build.gradle.kts`). Sideloading works fine, but it is not
> a Play Store build. If the signing key changes in a later release, you
> will need to uninstall first.

Already have ytm-rs? There is no Android auto-update yet; download the new
APK over the old one.

### New on Android in this release

- **Phone:** Home with mood chips and shelves, Explore (ranked new
  releases, charts, mood groups, shelf straplines), search with suggestions
  and YouTube Music's own top result (plus search scopes), your library
  (playlists, saved albums, followed artists, history, podcasts, uploads,
  and downloads), album/playlist and artist pages (About, credits, readable
  counts), related and comments panels, like/dislike ratings synced to your
  account, explicit-song marking, queue editing, song radio and shuffle,
  and a Now playing screen with queue access.
- **Android TV:** a 10-foot Leanback layout with full D-pad/remote
  navigation, a Home hero, panel tabs (related, comments, and the full
  track-action set), artist subscribe/pin/more-releases, collection save
  and owned-playlist actions, the full settings surface, cheaper
  animations and backdrops tuned for TV hardware, and the remote's Search
  key (and system search) opening voice search.
- **Car box / head unit:** a wide-screen layout for displays of 600dp and
  wider, with an optional high-contrast mode.
- **Android Auto / Android Automotive OS:** the playback service also
  publishes a media library (Home, Explore, Library, playlists, albums,
  artists, history, moods) so the car renders its own browse UI, and voice
  actions like "play \<song\>" work in the car.
- **Listening:** background playback through a Media3/ExoPlayer foreground
  service with media-session notifications — music keeps playing with the
  screen off or the app swiped away. Songs play as their album recordings;
  where a song has an official music video, the video version can be opened
  (fullscreen on phone, picture-in-picture from the video HUD) and switched
  back. Offline downloads land on a Media3 DownloadManager over the shared
  stream cache (a fresh signed URL per open, offline playback from cache,
  and mobile-data gating). Playlists can be imported from a file and
  exported as CSV or JSON, whole and in order.
- **Lyrics:** karaoke-style synced lyrics with word-by-word timing,
  romanization and translation where the source provides them, over an
  animated artwork backdrop that follows the accent color of the artwork.
  Manual multi-provider lyrics search, local `.lrc`/plain-text import, a
  separate lyrics font, and the screen stays awake while you read them,
  even paused.
- **Voice search** on phone, TV, and car, with an automatic (device) or
  hand-picked spoken language.
- **Recognize song:** records a short clip from the microphone and
  identifies it (Shazam fingerprinting in the Rust core), then matches it
  to a YouTube Music track you can play, queue, or search.
- **Song info locale:** pick the language and country YouTube is asked for
  (or leave it automatic from your device), so titles, shelves, and charts
  come in your language where YouTube has them.
- **Sign-in:** Google sign-in in a WebView on phone (the session cookie is
  stored encrypted on device and restored on launch), and QR-code sign-in
  on Android TV (a phone on the same Wi-Fi submits the cookie over the LAN,
  so nothing has to be typed with a remote). Browsing, search, and playback
  work signed out; signing in unlocks your feed, library, likes, and
  history.

### From upstream v0.4.2, in the shared core

- **Lyrics:** Better Lyrics comes through ytm-rs's own lyrics cache, kept
  on disk, so a replay or a restart doesn't fetch them again.
- **Playback core:** stream resolution, SponsorBlock, canvas, translation,
  play reporting, ratings, and the library suite (subscribe, save to
  library, server queue, the full playlist edit suite, deep-link resolve,
  song credits, comments, search paging/scopes) are ported from the desktop
  app into the shared core the Android app consumes.
- **Counts and credits:** plays, subscribers, and listeners are shortened
  as the language being viewed writes them; album credits resolve artist
  profiles unambiguously, and artist release cards show the year.

### Not on Android yet

Downloads aside (now included above), some upstream desktop features are
not part of this Android build: Listen together jams, Last.fm/ListenBrainz
scrobbling and Discord Rich Presence, AirPlay/Chromecast output, the
equalizer, and Spotify transfer. The Android build follows the desktop
app's direction, but feature parity is not complete — check the upstream
repo for the desktop list.

The first song after launch can take a few seconds while the app prepares
YouTube's player; after that, songs start quickly. This is true upstream
as well.

Thanks to [grapedjuice](https://github.com/grapedjuice) and the upstream
ytm-rs contributors for the desktop app and the shared core this Android
build is built on — see the [upstream v0.4.2 release](https://github.com/grapedjuice/ytm-rs/releases/tag/v0.4.2)
for their full thanks list — and to everyone who reported Android issues
and tested builds on phones, TVs, and car screens.
