# Android On-Device Voice Search with TinyASR — Design

**Date:** 2026-12-31
**Status:** Proposed for approval
**Related:** [2026-12-23 research](../plans/2026-12-23-android-on-device-voice-search-research.md),
[2026-12-11 voice search plan](../plans/2026-12-11-android-voice-search.md)

## Intent and why

Voice search in the Android app launches the system recognizer through `RecognizerIntent`.
Devices without a recognizer (AOSP TV boxes, aftermarket head units, emulators without Google
apps) get no mic at all, and even where the system recognizer exists the audio is handled by a
system/cloud service. The goal is on-device speech recognition for voice search so it works on
any device and can run fully offline once the needed model files are downloaded. Tapping the
mic starts listening immediately and the spoken language is detected automatically.

The chosen engine is [TinyASR](https://github.com/dkaraush/tinyasr) (pinned commit
`c2e03f26442ab2e4b9e14c3919a85eede2f86d84`, 2026-12-29): a dependency-free Rust library with
INT4 Zipformer models, ~30–38 MiB per language pack, built-in Silero VAD, `tinylid` spoken
language identification, and all seven app languages covered:

| Pack (`models/<name>.tzf.gz`) | Languages | Download | SHA-256 (gz, from HF LFS) |
| --- | --- | ---: | --- |
| `en-es-it-pt` | en, es, it, pt | 32,201,841 B | `7f2dcfcf16abd076769291aff538afa48ae08697c1ec69b90c7b9896f28b2e20` |
| `vi` | vi | 36,794,068 B | `57435cb0ccc03aabd571b15fe550dcb5474f7abc75d4e7f541aaa7d5cf6d25fe` |
| `ja` | ja | 38,764,152 B | `a45ae9ceefd835f445129186d305162ee40a2c7603b2c8bd762e4a51cbb303d7` |
| `ko` | ko | 37,771,646 B | `90628502ceb88b0d06f7d47a0d01f2a2c5be7ff5df940050c8a58837396a24f0` |
| `zh` | zh | 37,248,441 B | `87a92276ab44577626e144665c61dcf3b3d750315ee6575c52ce40e12e4fb6ac` |
| `fr-de` | fr, de | 32,274,593 B | `bad824503ae2250abab9004e36e863746e540209e01200a2294314e185a6b226` |
| `silero_vad.onnx.gz` | shared VAD | 1,936,861 B | `4f4fd094f7d05a852d037c5c190c91fd2c0b87047f4f788da63ad7322e7fbc13` |
| `tinylid.bin.gz` | language ID | 3,877,996 B | `40237963d6012b31ac8a62a3efe887f0a1a1a07ed6dd99bf0b3e48b739029876` |

Model files are pinned to Hugging Face revision
`0b8ad96c026b90e3d47e20fa2b3d7b0c87a68239` of `TelegramMessenger/TinyASR`. `tinypar` is not
used (paragraph splitting is irrelevant to a short query).

## Goals

- Voice search works on phone, Android TV, and car box with no system recognizer, and can be
  forced on any device, using TinyASR fully on device.
- Spoken text goes through the existing `MainViewModel.onSpokenQuery` path: Search opens, the
  query runs, and it is saved in recent searches exactly like a system-recognizer query.
- Tapping the mic or the TV remote Search key starts listening right away; the spoken language
  is detected automatically with `tinylid` across the seven app languages, with no picker step.
  An explicit language can still be pinned in Settings as an optional override; it skips
  detection.
- Model files download on demand with a size/disk-space check, progress, cancel/retry, SHA-256
  verification, and a delete-all action. Only the ~6 MB language detection files are fetched
  before the first query; a language pack is fetched only once that language is spoken or
  pinned. Nothing is bundled in the APK.
- The existing system recognizer flow stays the default where a recognizer exists; the mic and
  the TV remote Search key keep their current entry points.
- Audio never leaves the device. The only network use is downloading model files.

## Non-goals

- Streaming/partial transcription while the person is still speaking. A query is recorded to
  silence or the cap, then transcribed in one full-context pass.
- Voice actions beyond producing a search query (the existing `MEDIA_PLAY_FROM_SEARCH` and media
  session handling is untouched).
- Languages outside the current seven presets, pack sharing/import, or managing models from a
  computer.
- In-car in-app capture while driving; Android Auto continues to rely on the system assistant.
  In-app capture is for parked/head-unit use as today.

## Anti-goals

- No model binaries in the APK or a hidden background download.
- No new Gradle dependency, no ONNX Runtime/JNI library, and no second ASR runtime.
- No uploading or transmitting recorded audio anywhere.
- No regression of system voice search or the TV Search key.

## Constraints and verified facts

- GPL-3.0 project. TinyASR's current LICENSE/Cargo.toml/README are Apache-2.0 (an open issue asks
  about contributor consent for the 2026-12-29 relicensing from GPL-3.0-or-later). Both Apache-2.0
  and GPL-3.0-or-later are compatible with this GPL-3.0 app. Add TinyASR attribution and the
  Apache-2.0 notice.
- crates.io `tinyasr 0.1.0` is the older API/model format (GPL-3.0-or-later). Pin the git
  revision above instead; it implements model/API version 10.
- Verified cross-compilation with `cargo-ndk` and NDK 27.3 for all three ABIs:
  - `arm64-v8a` and `x86_64` build as-is.
  - `armeabi-v7a` fails on TinyASR's inline NEON assembly unless compiled with
    `-C target-feature=+neon`; with that flag `libtinyasr` builds. All API 26+ ARMv7 Android
    devices have NEON.
- `tinyasr::Models` and `tinyasr::lid::Model` are `Send + Sync`, so they can live in a shared
  cache. `Models::load_file` streams the `.tzf` from disk, avoiding a second full copy in RAM.
- TinyASR takes mono 16 kHz `f32` in `[-1, 1]`, and its `Transcription` yields `Word { text,
  join, start, end }` pieces; `join` means "no space before this word" (needed for CJK).
- Target device floor is the connected Chromecast (`sabrina`): `armeabi-v7a`, API 34, 2 GB RAM.
  A low-end Snapdragon 680 was measured at ~RTF 0.1 for a long file and ~165 MB steady RSS;
  short-query latency and memory on the Chromecast must still be measured.
- Existing pieces to reuse: `RECORD_AUDIO` is declared; `RecognizeSongCapture.kt` is the
  16 kHz mono `AudioRecord` pattern; `AppUpdater.kt` shows `HttpURLConnection` with the app's
  proxy settings; `SessionStore` stores the voice language; the seven language presets and the
  Settings language choices stay. The mic-flow `YtmVoiceSearchLanguageDialog` picker is removed.

## Approaches considered

- **TinyASR in the Rust core (chosen).** Fits the existing UniFFI/cargo-ndk layout, covers all
  seven languages, best tiny-model accuracy, VAD and language ID included, Apache-2.0.
  Trade-offs: young v0.1 project, per-language packs, armv7 needs the NEON flag and a real
  device check.
- **Whisper via `whisper-rs` (previous research recommendation).** One 57 MB base model covers
  all languages with auto-detect, but weaker tiny/base accuracy outside English, a fixed
  30-second encoder window is slower on TV hardware, and cross-compiling whisper.cpp is fussier.
  Not chosen now that TinyASR exists.
- **Moonshine Android AAR.** Fast streaming SDK, but no French, Korean under a non-commercial
  license, no language detection, and it adds an ONNX Runtime AAR outside the Rust core.
- **Model delivery:** bundle vs download. Chosen: download on demand. Bundling adds 32–80+ MB to
  the universal APK for languages a person may never use. First Auto use fetches only VAD +
  `tinylid` (~6 MB); the pack for a language is downloaded after speech is detected in it (or
  when a language is pinned in Settings). Nothing is fetched for languages never spoken.

## Design

### 1. Rust core (`crates/ytm-android-ffi`)

Add `tinyasr` as a pinned git dependency in `crates/ytm-android-ffi/Cargo.toml`
(`rev = "c2e03f26442ab2e4b9e14c3919a85eede2f86d84"`), and add these UniFFI exports in a new
`src/voice.rs`:

- `preload_voice_model(pack_path: String, vad_path: String)` — loads and caches the pack so it
  can warm up while the person is speaking. Non-fatal on failure; the later transcription
  reports the real error.
- `preload_voice_language_id(lid_path: String, vad_path: String)` — same for `tinylid` + VAD.
- `VoiceLanguageGuess { language_code: String, probability: f32 }` record, returned by
  `detect_voice_language(pcm_le: Vec<u8>, sample_rate: u32, lid_path: String, vad_path: String,
  candidates: Vec<String>) -> Result<Option<VoiceLanguageGuess>, AndroidCoreError>` — converts
  PCM, resamples to 16 kHz if needed, runs `tinylid` with the candidate codes, and returns the
  detected code and its probability (`None` for no speech).
- `transcribe_voice_query(pcm_le: Vec<u8>, sample_rate: u32, pack_path: String, vad_path:
  String, language_code: String, beam: u32) -> Result<String, AndroidCoreError>` — loads/uses
  the cached pack, resamples to 16 kHz if needed, runs a `Transcription` over the clip with the
  chosen language and beam, joins words respecting `Word.join`, trims, and returns the query
  text.
- `release_voice_models()` — drops the cached pack and language-ID models (called after deleting
  model files).

Details:

- One cache behind a `Mutex` holds at most one loaded recognizer pack and one `tinylid` model,
  keyed by path; a different path replaces the previous one so only one pack occupies memory.
  Paths are matched against the files the app passes in `<filesDir>/voice-models/`.
- Thread count: `Models::set_threads(min(available_parallelism, 4))` on load. No CPU-affinity
  pinning in this version; tune from the Chromecast measurements.
- Beam width: 4 by default (TinyASR's default). The parameter lets the app lower it to 1 if TV
  measurements require it; the first release can pass 4.
- PCM input is mono 16-bit little-endian bytes; reject empty, odd-length, unsupported sample
  rates, or over-10-second input, convert `i16 -> f32 / 32768.0`. Non-16 kHz input is
  resampled to 16 kHz in Rust (TinyASR's public resampler or a small tested helper) so devices
  that refuse 16 kHz capture still work. Word joining is a pure helper with unit tests
  (spacing, `join = true` for CJK, punctuation, empty result).
- `AndroidCoreError::RequestFailed { reason }` carries load/transcription errors with a concise
  message.

Build: in `android/build-rust.ps1`, set the armv7-only rustflag (append to any existing
`CARGO_TARGET_ARMV7_LINUX_ANDROIDEABI_RUSTFLAGS`; add `-C target-feature=+neon`). Lift the
limit if Cargo rejects per-target rustflags when several `-t` targets are passed in one
`cargo ndk` invocation.

### 2. Android model store and catalog (`com.ytmrs.android.voice`)

- `VoiceModels.kt` (no Android dependencies; unit-tested): the catalog above (pack id, file name,
  compressed byte count, SHA-256, languages, URL built from the pinned Hugging Face revision),
  shared VAD and `tinylid` entries, and mappings:
  - preset tag → `(packId, languageCode)`: `en-US` → `(en-es-it-pt, en)`, `vi-VN` → `(vi, vi)`,
    `ja-JP` → `(ja, ja)`, `ko-KR` → `(ko, ko)`, `zh-CN` → `(zh, zh)`, `es-ES` →
    `(en-es-it-pt, es)`, `fr-FR` → `(fr-de, fr)`.
  - Auto detection candidates: the seven app language codes `en`, `vi`, `ja`, `ko`, `zh`, `es`,
    `fr`. `packForLanguage(code)` maps a detected code to its pack; `packForLanguageTag(tag)`
    maps an explicit Settings choice.
  - Download sets: explicit language → its pack + VAD; Auto before listening → VAD + `tinylid`
    (~6 MB) only; after detection, the detected language's pack if it is not installed. No
    language pack is downloaded before the person speaks.
- `VoiceModelStore.kt`: files under `<filesDir>/voice-models/`:
  - `packs/<packId>.tzf`, `vad/silero_vad.onnx`, `lid/tinylid.bin`.
  - `isInstalled(...)` checks the final file exists and is non-empty; temp files are named
    `*.part` and removed at startup and on failure/cancel.
  - `ensure(...)`: check free space (`usableSpace` > 2× remaining compressed bytes), show
    progress by updating UI state on byte counts while streaming through `DigestInputStream`
    (hash compressed bytes) → `GZIPInputStream` → `.part` file, verify SHA-256, rename to final
    file. Uses `HttpURLConnection` with the app's proxy settings, a user agent, 10 s connect /
    30 s read timeouts, and HTTPS only. Errors map to short messages for the dialog.
  - `deleteAll()` removes the directory and clears the Rust cache via `release_voice_models()`.
  - Downloads run in the `MainViewModel` coroutine scope (no new service, no background
    download). Cancelling deletes the `.part` file.

### 3. Capture and flow

- `VoiceQueryCapture.kt`: same `AudioRecord` pattern as `RecognizeSongCapture`, mono PCM16
  (source `MIC`), max 8 seconds, 20 ms chunks. It tries 16 kHz first and falls back to 44.1 kHz
  then 48 kHz if the device refuses 16 kHz, like `RecognizeSongCapture`; the captured sample
  rate is returned and passed to the Rust calls for resampling. A pure `VoiceActivityGate`
  decides when to auto-stop: stop after ~0.3 s of speech followed by ~1.2 s of silence, or at
  the 8 s cap; returns PCM bytes, sample rate, and whether speech was heard. A Stop action ends
  capture early. Missing permission/initialization failures raise a typed exception like
  `RecognizeSongCapture`.
- Playback while listening: if music is playing when the microphone opens, pause it and
  remember that this flow paused it; resume when the flow ends without new playback (cancel,
  silent result, error, permission denial, download cancel). Resume only if playback is still
  paused on the same track, so a track the person started meanwhile is never disturbed. If
  playback was already paused, leave it paused. No ducking in this version: TV speakers leak
  music into the microphone even at reduced volume, and pause/resume is simpler to get right.
- One microphone owner at a time: starting a voice query cancels an active Recognize song
  capture (and closes its dialog), and starting Recognize song cancels an active voice query,
  transcribe, or model download (closing its dialogs and deleting any `.part` file). The last
  request wins; a pending permission result applies to the latest request only.
- Effective engine: `systemRecognizerAvailable` is checked once at Activity start.
  On-device is used when the stored "On-device voice search" switch is on **or** no system
  recognizer exists; otherwise the existing `RecognizerIntent` flow runs. The mic and TV Search
  key are always available now because models can be downloaded (previously hidden without a
  recognizer); if offline with no models the flow reports that a download is needed.
- No language picker in the mic flow. Tapping the mic, the TV Search key, or a search pill's mic
  calls `requestVoiceSearch()` directly; the saved Settings value `voiceSearchLanguage` chooses
  the mode: null = Auto (default), any preset tag = pinned language.
  - System engine: launch `voiceSearchIntent` with the saved tag as today (null = device
    default / Android 14+ system detection).
  - On-device engine: the Activity first requests `RECORD_AUDIO` if not granted (the existing
    permission launcher remembers whether the pending action is Recognize song or voice
    search), then calls `MainViewModel.startVoiceSearch()`:
    1. Ensure prerequisites: Auto → VAD + `tinylid`; explicit → that language's pack + VAD. If
       any are missing, post a download prompt listing items/size; Cancel stops. Confirm
       downloads with progress, cancel, and retry, then continue. The first Auto use therefore
       asks for ~6 MB; language packs are only fetched after a language is spoken or pinned.
    2. Show the listening dialog (level meter, Stop), pausing playback if it was playing. On
       listening start, preload `tinylid` + VAD for Auto (or the pinned pack + VAD) on
       `Dispatchers.IO` so load overlaps the speech.
    3. When capture ends: no speech → toast "Didn't catch that" (new string), no search, resume
       playback if this flow paused it, return to idle. Otherwise:
       - Pinned language: go to step 4 with its pack and language code.
       - Auto: show a brief identifying/transcribing state and call `detect_voice_language` with
         the seven app codes. `None` → "Didn't catch that", resume, no search. A detected code
         whose pack is installed → step 4. A detected code whose pack is missing → show a
         prompt naming the detected language and its download size (for example "Japanese —
         download 39 MB"); Cancel discards the clip, resumes playback, and returns to idle;
         Confirm downloads the pack (progress/cancel/retry) while the clip (≤ 8 s PCM16, at
         most 768 KB at 48 kHz) stays in memory, then continues to step 4.
    4. Call `transcribe_voice_query` with the clip, sample rate, pack, VAD, language code, and
       beam. Return to idle (resuming paused playback) before calling `onSpokenQuery(text)`;
       empty text uses the same "didn't catch that" toast. Errors show a short toast/dialog and
       leave search alone.
  - Only one voice query, download, or song recognition runs at a time (see the microphone
    ownership rule above); dismissing cancels the job, discards any held clip, and releases the
    recorder. Rotation is safe because the ViewModel owns the flow.
- New composables/dialogs (phone, TV, and car shells share them, mirroring the Recognize song
  dialog): download confirm/progress, detected-language pack prompt, listening (level + Stop,
  D-pad focusable), transcribing. All new text goes in `res/values/strings.xml`.
- Model packs are verified before each use by existence/size; `tinyasr` itself validates the
  loaded model format and returns a clear error.

### 4. Settings, privacy, and attribution

- Settings › Language & region's existing voice-search language chips become an optional
  override (Auto first and default; presets after), and the page gets a "Voice search" card:
  an "On-device voice search" switch (stored in `SessionStore`; on and non-toggleable when the
  device has no system recognizer) and, when models are installed, a "Downloaded voice models"
  row showing total size with a confirmed Delete action. State is refreshed after
  download/delete.
- Remove the mic-flow `YtmVoiceSearchLanguageDialog` and the picker-only helpers/tests; other
  callers move to the direct flow.
- Docs updated where they claim the microphone is only for Recognize song and list network
  services: `PRIVACY.md`, `README.md` (Android features line and privacy paragraph), and
  `PRODUCT.md`. State that on-device voice search records and transcribes on the device, that
  model files are fetched from `huggingface.co` on request, and that no audio is uploaded.
- Add TinyASR attribution and the Apache-2.0 notice (`THIRD_PARTY_NOTICES.md` referenced from
  the README).

## Failure handling

| Case | Behavior |
| --- | --- |
| No network / Hugging Face unreachable | Download dialog shows failure and Retry; no partial file kept. |
| SHA-256 mismatch | Delete temp, show failure; pack stays not installed. |
| Low storage | Refuse before download and say how much is needed. |
| Download cancelled or app killed | `.part` deleted now or cleaned next start; final files untouched. |
| Permission denied | Toast explaining voice search needs the microphone; nothing recorded; resume if this flow paused playback. |
| Microphone init failure | Same kind of unavailable message as Recognize song; resume if this flow paused playback. |
| 16 kHz capture refused | Capture retries 44.1 kHz then 48 kHz; Rust resamples to 16 kHz. |
| Silence / empty transcript | "Didn't catch that" toast; query unchanged; resume if this flow paused playback. |
| Model load/transcription error | Toast with the reason; search unchanged; resume if this flow paused playback. |
| Auto detects nothing | "Didn't catch that"; no search; resume if this flow paused playback. |
| Detected language's pack is missing | Prompt naming the language and download size; the clip stays in memory; Cancel discards the clip and resumes playback. |
| Download fails while holding a clip | Prompt shows failure and Retry; Cancel discards the clip and resumes playback. |
| Voice query and Recognize song overlap | The latest request wins; the other is cancelled and its dialog closed. |

## Testing and verification

- Rust: unit tests for PCM decoding (odd/empty/over-long/clamping) and word joining (`join`,
  spaces, CJK, punctuation, empty). Run `cargo clippy --locked --all-targets -- -D warnings`
  and `cargo test --locked` (plus the repo-root checks from `AGENTS.md`, and the same checks
  inside `crates/` since `ytm-android-ffi` is a separate workspace). `android/build-rust.ps1`
  must build all three ABIs and regenerate the UniFFI Kotlin bindings.
- Kotlin JVM tests (`VoiceModelLogicTest.kt`): catalog covers every preset and pack language;
  tag→pack/code mapping; Auto candidate list (seven codes) and detected-code→pack lookup;
  prerequisite vs post-detection download sets; pinned mapping; and the `VoiceActivityGate` stop
  decisions at its thresholds. Run `.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug` in
  `android/`.
- Device check on the Chromecast with the **release** APK (`:app:assembleRelease`, `adb install
  -r -d`, launch): turn on On-device voice search; the first mic tap should prompt for the ~6 MB
  language detection files with no picker; speak "daft punk" in English and confirm Search
  results and recent searches; test the TV Search key; speak a language whose pack is missing
  (for example Japanese) and confirm the detected-language download prompt, then transcribe the
  same clip after download; install Vietnamese and confirm Auto switches between English and
  Vietnamese; test airplane mode after downloads; delete models and test re-download. Record
  detection results for short song-title queries in each installed language, cold load time,
  transcription time after stop for 3 s and 6 s queries, and peak memory (`dumpsys meminfo`).
  If a 3 s query is not usable on the Chromecast, try beam 1 and thread tuning and report
  numbers before treating the feature as done.
- If a phone is available, check one phone flow (Auto in English and one other language, plus a
  pinned language) as well.

## Open risks

- TinyASR is a young project; the pinned revision and the thin UniFFI surface keep it
  replaceable. Model format/API version 10 must match the pinned pack files.
- License provenance discussion is open upstream; both possible licenses are compatible with
  this app. Attribution/notice is included either way.
- ARMv7 performance and memory on a 2 GB Chromecast are unmeasured; this is the main unknown
  and is checked before declarations of done. `tinylid`'s 4 MB file dequantizes to roughly
  31 MB RAM while loaded, which adds to the memory floor while a query runs.
- `tinylid` runs on a 4-bit Whisper-tiny encoder and may misdetect very short song-title
  queries. Detection returns the probability so device trials can tune a confidence fallback;
  the Settings language pin is the escape hatch for anyone who wants detection skipped.

## Decisions left to the builder

- Exact UI layout/typography of the new dialogs and the level meter.
- Exact voice-activity RMS thresholds and timing constants (within the bounds above).
- Rust cache data structures, resampler implementation details, and error wording.
- Whether to split the work into separate PRs (suggested: Rust engine + build; model store +
  settings/docs; capture + flow + UI).
