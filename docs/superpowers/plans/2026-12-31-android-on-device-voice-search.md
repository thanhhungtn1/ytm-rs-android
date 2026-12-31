# Android On-Device Voice Search with TinyASR — Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Add on-device, automatically language-detected voice search to the Android app with TinyASR, downloading only the model files needed.

**Architecture:** `tinyasr` is pinned as a git dependency of `crates/ytm-android-ffi` and exposed as blocking UniFFI calls with one cached pack and one cached `tinylid` model. Kotlin owns the catalog, verified on-demand model downloads, 16 kHz capture with 44.1/48 kHz fallback, and a ViewModel-owned dialog flow; `MainActivity` keeps the system recognizer as the default where one exists.

**Tech Stack:** Rust (TinyASR crate, UniFFI 0.29, cargo-ndk), Kotlin/Jetpack Compose (Material 3), kotlinx.coroutines, JUnit 4.

**Spec:** [docs/superpowers/specs/2026-12-31-android-on-device-voice-search-design.md](../specs/2026-12-31-android-on-device-voice-search-design.md)

## Global Constraints

- `minSdk = 26`, `compileSdk`/`targetSdk = 35`, ABIs `arm64-v8a`, `armeabi-v7a`, `x86_64`, one universal APK.
- Pin TinyASR to git revision `c2e03f26442ab2e4b9e14c3919a85eede2f86d84`; never use crates.io `tinyasr 0.1.0` (old API/format).
- `armeabi-v7a` Rust builds require `-C target-feature=+neon` via `CARGO_TARGET_ARMV7_LINUX_ANDROIDEABI_RUSTFLAGS`.
- Model files are never bundled or committed. Download only from `https://huggingface.co/TelegramMessenger/TinyASR/resolve/0b8ad96c026b90e3d47e20fa2b3d7b0c87a68239/models/<name>` with the byte counts and SHA-256 values from the spec table. Production downloads are HTTPS only. Recorded audio is never uploaded.
- No new Gradle dependencies. `tinyasr` is the only new Rust crate.
- New user-visible text goes in `android/app/src/main/res/values/strings.xml` in American English. No hard-coded English UI strings in new code.
- Never commit generated `android/app/src/main/java/uniffi/**`, `android/app/src/main/jniLibs/**`, APKs, or `local.properties`.
- Before each PR: repo-root `cargo clippy --locked --all-targets -- -D warnings` and `cargo test --locked`; Android workspace `cargo clippy --locked --manifest-path crates/Cargo.toml --all-targets -- -D warnings` and `cargo test --locked --manifest-path crates/Cargo.toml`; from `android/`, `.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug`. If generated UniFFI bindings are missing in a fresh checkout, run `.\android\build-rust.ps1` from the repo root first.
- Final device verification uses the **release** APK: build `:app:assembleRelease` in `android/`, install `app/build/outputs/apk/release/app-release.apk` with `adb install -r -d`, launch `com.ytmrs.android/.MainActivity`. Never leave a debug APK installed as the final state.
- Commit after each task with area-first messages like `Android voice search: ...`. Do not name other apps or clients in commits.
- Keep the system `RecognizerIntent` as the default where available. On-device is used when the saved switch is on or no system recognizer exists. `voiceSearchLanguage == null` means Auto (TinyASR `tinylid` across `en, vi, ja, ko, zh, es, fr`); a preset tag means pinned language. There is no language picker in the mic flow.

## Review Focus

1. **Silence / quiet audio:** capture returns `heard = false` and the flow shows "Didn't catch that", runs no search, and resumes playback. Pinned by gate tests in Task 3 and the no-speech branch in Task 4.
2. **Bad PCM input to Rust:** empty, odd-length, unsupported sample rate, or over-10-second clips return an error without panicking. Pinned by Task 1 helper tests.
3. **Model download failures:** HTTP error, SHA-256 mismatch, truncated gzip, or low disk surface a failure, leave no final file, and leave no `.part` file. Pinned by Task 2 store tests.
4. **Non-16 kHz capture:** 44.1/48 kHz fallback is resampled to 16 kHz with the right sample count, and activity timing is duration-based, not frame-based. Pinned by Task 1 resample test and Task 3 gate test.
5. **Detected language mapping:** every Auto candidate maps to a pack that contains it, and unknown/pinned-invalid tags never select a wrong pack. Pinned by Task 2 catalog tests and Task 4 `shouldUseOnDeviceVoiceSearch` tests.

---

### Task 1: TinyASR engine in the Rust core and Android build

**Files:**
- Modify: `crates/ytm-android-ffi/Cargo.toml`
- Create: `crates/ytm-android-ffi/src/voice.rs`
- Modify: `crates/ytm-android-ffi/src/lib.rs` (add `pub mod voice;`)
- Modify: `android/build-rust.ps1` (armv7 NEON rustflag)
- Modify: `crates/Cargo.lock` (generated)

**Interfaces:**
- Produces (UniFFI, generated Kotlin package `uniffi.ytm_android_ffi`):
  - `data class VoiceLanguageGuess(val languageCode: String, val probability: Float)`
  - `fun preloadVoiceModel(packPath: String, vadPath: String)`
  - `fun preloadVoiceLanguageId(lidPath: String, vadPath: String)`
  - `fun detectVoiceLanguage(pcmLe: ByteArray, sampleRate: UInt, lidPath: String, vadPath: String, candidates: List<String>): VoiceLanguageGuess?` (throws `AndroidCoreException` on failure)
  - `fun transcribeVoiceQuery(pcmLe: ByteArray, sampleRate: UInt, packPath: String, vadPath: String, languageCode: String, beam: UInt): String` (throws `AndroidCoreException` on failure)
  - `fun releaseVoiceModels()`
- Rust signatures:
  - `pub fn detect_voice_language(pcm_le: Vec<u8>, sample_rate: u32, lid_path: String, vad_path: String, candidates: Vec<String>) -> Result<Option<VoiceLanguageGuess>, AndroidCoreError>`
  - `pub fn transcribe_voice_query(pcm_le: Vec<u8>, sample_rate: u32, pack_path: String, vad_path: String, language_code: String, beam: u32) -> Result<String, AndroidCoreError>`
  - `pub fn preload_voice_model(pack_path: String, vad_path: String)`
  - `pub fn preload_voice_language_id(lid_path: String, vad_path: String)`
  - `pub fn release_voice_models()`
- Internal helpers: `decode_pcm16_le(&[u8]) -> Result<Vec<f32>, &'static str>`, `prepare_clip(&[u8], u32) -> Result<Vec<f32>, &'static str>`, `join_words(&[tinyasr::Word]) -> String`.

- [ ] **Step 1: Add the pinned dependency and failing tests**

In `crates/ytm-android-ffi/Cargo.toml` add:

```toml
tinyasr = { git = "https://github.com/dkaraush/tinyasr", rev = "c2e03f26442ab2e4b9e14c3919a85eede2f86d84" }
```

In `crates/ytm-android-ffi/src/lib.rs` add `pub mod voice;`. Create `crates/ytm-android-ffi/src/voice.rs` with only this test module:

```rust
#[cfg(test)]
mod tests {
    use super::*;

    fn word(text: &str, join: bool) -> tinyasr::Word {
        tinyasr::Word { text: text.into(), start: 0.0, end: 0.0, join }
    }

    #[test]
    fn decode_pcm16_le_rejects_empty_and_odd_lengths() {
        assert!(decode_pcm16_le(&[]).is_err());
        assert!(decode_pcm16_le(&[0, 0, 1]).is_err());
    }

    #[test]
    fn decode_pcm16_le_scales_signed_samples() {
        let v = decode_pcm16_le(&[0x00, 0x80, 0xff, 0x7f, 0x00, 0xc0]).unwrap();
        assert_eq!(v[0], -1.0);
        assert!((v[1] - 32767.0 / 32768.0).abs() < 1e-6);
        assert_eq!(v[2], -0.5);
    }

    #[test]
    fn prepare_clip_rejects_unsupported_rates_and_long_clips() {
        assert!(prepare_clip(&[0; 4], 8_000).is_err());
        let too_long = vec![0u8; 2 * 16_000 * 10 + 2];
        assert!(prepare_clip(&too_long, 16_000).is_err());
        let ten_seconds = vec![0u8; 2 * 16_000 * 10];
        assert_eq!(prepare_clip(&ten_seconds, 16_000).unwrap().len(), 16_000 * 10);
    }

    #[test]
    fn prepare_clip_resamples_48k_to_16k() {
        let three_seconds = vec![0u8; 2 * 48_000 * 3];
        let out = prepare_clip(&three_seconds, 48_000).unwrap();
        assert_eq!(out.len(), 16_000 * 3);
    }

    #[test]
    fn join_words_respects_the_join_flag() {
        assert_eq!(join_words(&[]), "");
        assert_eq!(join_words(&[word("Hello", false), word(",", true), word("world", false)]), "Hello, world");
        assert_eq!(join_words(&[word("你", false), word("好", true)]), "你好");
    }
}
```

- [ ] **Step 2: Run the tests and verify they fail**

Run (from repo root): `cargo test --manifest-path crates/Cargo.toml`
Expected: compile errors for the missing helpers (`decode_pcm16_le`, `prepare_clip`, `join_words`).

- [ ] **Step 3: Implement the helpers, cache, and UniFFI functions in `voice.rs`**

Implementation requirements:

- `decode_pcm16_le`: reject empty or odd-length input; convert little-endian `i16` to `f32 / 32768.0`.
- `prepare_clip`: accept sample rates `16_000`, `44_100`, `48_000` only; decode; reject more than 10 seconds (`samples > sample_rate * 10`); if not 16 kHz, resample with `tinyasr::lid::resample(&samples, sample_rate, 16_000)`; error if the result is empty.
- `join_words`: append `word.text`; before a word other than the first, append `' '` only when `word.join` is false; trim trailing whitespace. Empty list returns `""`.
- `VoiceLanguageGuess` is a `#[derive(Clone, Debug, uniffi::Record)]` struct with `language_code: String`, `probability: f32`.
- Cache with `std::sync::LazyLock<std::sync::Mutex<VoiceCache>>`: at most one `(pack_path, vad_path, tinyasr::Models)` and one `(lid_path, vad_path, tinyasr::lid::Model)`. Loading a different path replaces the previous entry; `release_voice_models()` clears both.
- Pack load: `tinyasr::Models::load_file(pack_path, vad_path)`; then `set_threads(available_parallelism capped at 4)`.
- LID load: `tinyasr::lid::Model::from_file(lid_path)`, `set_vad(&std::fs::read(vad_path)?)`, `set_threads(capped at 4)`.
- `detect_voice_language`: validate non-empty `candidates`; `prepare_clip`; cached LID; `detect(&audio, &candidate_refs)`; map `Some((language_code, probability))` to `VoiceLanguageGuess`.
- `transcribe_voice_query`: `beam.max(1)`; `prepare_clip`; cached pack; `tinyasr::Transcription::new(&models, &language_code, beam as usize)`, `push(&audio)`, `finish()`; collect every `Vec<tinyasr::Word>` from the iterator in order and pass the flat list to `join_words`.
- Preload functions load into the cache and ignore errors. All failures map to `AndroidCoreError::RequestFailed { reason }` with a concise message. Do not unwrap on bad input.

- [ ] **Step 4: Run the tests and clippy and verify they pass**

Run:
- `cargo test --manifest-path crates/Cargo.toml --locked`
- `cargo clippy --manifest-path crates/Cargo.toml --locked --all-targets -- -D warnings`

Expected: 5 tests pass and clippy is clean.

- [ ] **Step 5: Add the ARMv7 NEON flag to `android/build-rust.ps1`**

Before the `cargo ndk` invocation, append `-C target-feature=+neon` to `CARGO_TARGET_ARMV7_LINUX_ANDROIDEABI_RUSTFLAGS` (preserving any existing value). Do not add it for arm64 or x86_64.

- [ ] **Step 6: Build all three Android ABIs and regenerate bindings**

Run (from repo root): `.\android\build-rust.ps1`
Expected: exit 0 for `arm64-v8a`, `armeabi-v7a`, `x86_64`; generated `android/app/src/main/java/uniffi/ytm_android_ffi/ytm_android_ffi.kt` contains `transcribeVoiceQuery`, `detectVoiceLanguage`, and `VoiceLanguageGuess`.

- [ ] **Step 7: Commit**

```bash
git add crates/ytm-android-ffi/Cargo.toml crates/ytm-android-ffi/src/lib.rs crates/ytm-android-ffi/src/voice.rs crates/Cargo.lock android/build-rust.ps1
git commit -m "Android voice search: add TinyASR transcription to the Rust core"
```

---

### Task 2: Model catalog, verified downloads, and shared proxy helper

**Files:**
- Create: `android/app/src/main/kotlin/com/ytmrs/android/voice/VoiceModels.kt`
- Create: `android/app/src/main/kotlin/com/ytmrs/android/voice/VoiceModelStore.kt`
- Create: `android/app/src/main/kotlin/com/ytmrs/android/auth/ProxyConfig.kt`
- Modify: `android/app/src/main/kotlin/com/ytmrs/android/updater/AppUpdater.kt`
- Test: `android/app/src/test/kotlin/com/ytmrs/android/VoiceModelsLogicTest.kt`
- Test: `android/app/src/test/kotlin/com/ytmrs/android/VoiceModelStoreTest.kt`
- Test: `android/app/src/test/kotlin/com/ytmrs/android/ProxyConfigTest.kt`

**Interfaces:**
- Produces in `com.ytmrs.android.voice`:
  - `data class VoiceModelFile(val id: String, val urlName: String, val installedName: String, val compressedBytes: Long, val sha256: String, val languages: List<String>)`
  - `data class VoiceLanguageSpec(val presetTag: String, val languageCode: String, val languageLabel: String, val pack: VoiceModelFile)`
  - `const val VOICE_MODELS_BASE_URL = "https://huggingface.co/TelegramMessenger/TinyASR/resolve/0b8ad96c026b90e3d47e20fa2b3d7b0c87a68239/models/"`
  - `val VOICE_VAD_FILE`, `val VOICE_LID_FILE`, `val VOICE_PACKS`, `val VOICE_LANGUAGE_SPECS`, `val VOICE_AUTO_CANDIDATES` (`listOf("en", "vi", "ja", "ko", "zh", "es", "fr")`)
  - `fun voiceSpecForPreset(tag: String?): VoiceLanguageSpec?`
  - `fun voiceSpecForLanguage(code: String): VoiceLanguageSpec?`
  - `fun voiceModelUrl(file: VoiceModelFile): String`
  - `fun missingFilesForDetectionSetup(isInstalled: (String) -> Boolean): List<VoiceModelFile>`
  - `fun missingFilesForPinnedLanguage(spec: VoiceLanguageSpec, isInstalled: (String) -> Boolean): List<VoiceModelFile>`
  - `fun missingFilesForLanguage(code: String, isInstalled: (String) -> Boolean): List<VoiceModelFile>`
  - `class VoiceModelStore(rootDir: File, baseUrl: String = VOICE_MODELS_BASE_URL, proxy: () -> Proxy = { Proxy.NO_PROXY }, userAgent: String = "ytm-rs-android", usableSpace: () -> Long = { rootDir.usableSpace }, connectTimeoutMs: Int = 10_000, readTimeoutMs: Int = 30_000)` with:
    - `fun fileFor(file: VoiceModelFile): File`
    - `fun isInstalled(file: VoiceModelFile): Boolean`
    - `fun installedFiles(): List<VoiceModelFile>`
    - `fun installedBytes(): Long`
    - `fun deleteAll()`
    - `fun cleanPartials()`
    - `suspend fun ensure(files: List<VoiceModelFile>, onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit): Result<Unit>`
- Produces in `com.ytmrs.android.auth`: `fun proxyForRequest(context: Context, sessionStore: SessionStore): Proxy` and `internal fun parseProxySpec(spec: String?): Proxy?`.

- [ ] **Step 1: Write the failing catalog tests**

Create `VoiceModelsLogicTest.kt`:

```kotlin
package com.ytmrs.android

import com.ytmrs.android.voice.*
import org.junit.Assert.*
import org.junit.Test

class VoiceModelsLogicTest {
    @Test fun catalog_matchesPinnedPacksAndHashes() {
        val expected = mapOf(
            "en-es-it-pt" to (32_201_841L to "7f2dcfcf16abd076769291aff538afa48ae08697c1ec69b90c7b9896f28b2e20"),
            "fr-de" to (32_274_593L to "bad824503ae2250abab9004e36e863746e540209e01200a2294314e185a6b226"),
            "vi" to (36_794_068L to "57435cb0ccc03aabd571b15fe550dcb5474f7abc75d4e7f541aaa7d5cf6d25fe"),
            "ja" to (38_764_152L to "a45ae9ceefd835f445129186d305162ee40a2c7603b2c8bd762e4a51cbb303d7"),
            "ko" to (37_771_646L to "90628502ceb88b0d06f7d47a0d01f2a2c5be7ff5df940050c8a58837396a24f0"),
            "zh" to (37_248_441L to "87a92276ab44577626e144665c61dcf3b3d750315ee6575c52ce40e12e4fb6ac"),
        )
        assertEquals(expected, VOICE_PACKS.associate { it.id to (it.compressedBytes to it.sha256) })
        assertEquals(1_936_861L, VOICE_VAD_FILE.compressedBytes)
        assertEquals("4f4fd094f7d05a852d037c5c190c91fd2c0b87047f4f788da63ad7322e7fbc13", VOICE_VAD_FILE.sha256)
        assertEquals(3_877_996L, VOICE_LID_FILE.compressedBytes)
        assertEquals("40237963d6012b31ac8a62a3efe887f0a1a1a07ed6dd99bf0b3e48b739029876", VOICE_LID_FILE.sha256)
    }

    @Test fun presetsMapToTheirPackAndLanguageCode() {
        assertEquals("en-es-it-pt" to "en", voiceSpecForPreset("en-US")!!.let { it.pack.id to it.languageCode })
        assertEquals("es" to "en-es-it-pt", voiceSpecForPreset("es-ES")!!.let { it.languageCode to it.pack.id })
        assertEquals("vi" to "vi", voiceSpecForPreset("vi-VN")!!.let { it.languageCode to it.pack.id })
        assertEquals("fr" to "fr-de", voiceSpecForPreset("fr-FR")!!.let { it.languageCode to it.pack.id })
        assertEquals("ja" to "ja", voiceSpecForPreset("ja-JP")!!.let { it.languageCode to it.pack.id })
        assertEquals("ko" to "ko", voiceSpecForPreset("ko-KR")!!.let { it.languageCode to it.pack.id })
        assertEquals("zh" to "zh", voiceSpecForPreset("zh-CN")!!.let { it.languageCode to it.pack.id })
        assertNull(voiceSpecForPreset(null))
        assertNull(voiceSpecForPreset("de-DE"))
    }

    @Test fun everyAutoCandidateMapsToItsOwnLanguageInItsPack() {
        assertEquals(listOf("en", "vi", "ja", "ko", "zh", "es", "fr"), VOICE_AUTO_CANDIDATES)
        for (code in VOICE_AUTO_CANDIDATES) {
            val spec = voiceSpecForLanguage(code)!!
            assertEquals(code, spec.languageCode)
            assertTrue(spec.pack.languages.contains(code))
        }
        assertNull(voiceSpecForLanguage("it"))
    }

    @Test fun missingFiles_followSetupPinnedAndDetectedRules() {
        val none: (String) -> Boolean = { false }
        assertEquals(listOf("vad", "lid"), missingFilesForDetectionSetup(none).map { it.id })
        assertEquals(emptyList<String>(), missingFilesForDetectionSetup { it == "vad" || it == "lid" }.map { it.id })

        val vi = voiceSpecForPreset("vi-VN")!!
        assertEquals(listOf("vad", "vi"), missingFilesForPinnedLanguage(vi, none).map { it.id })
        assertEquals(listOf("vi"), missingFilesForPinnedLanguage(vi) { it == "vad" }.map { it.id })

        assertEquals(listOf("vad", "en-es-it-pt"), missingFilesForLanguage("es", none).map { it.id })
        assertEquals(listOf("en-es-it-pt"), missingFilesForLanguage("es") { it == "vad" }.map { it.id })
        assertTrue(missingFilesForLanguage("it", none).isEmpty())
    }
}
```

- [ ] **Step 2: Write the failing store and proxy tests**

Create `VoiceModelStoreTest.kt` with a tiny `ServerSocket`-based HTTP helper (serve one response per request, close after each) and these tests:

```kotlin
@Test fun ensure_downloadsVerifiesAndDecompresses() = runBlocking {
    val gz = gzip("hello voice")
    val file = testFile("ok", gz)
    TestServer(gz).use { server ->
        val store = VoiceModelStore(tempDir, baseUrl = server.baseUrl)
        val progress = mutableListOf<Pair<Long, Long>>()
        store.ensure(listOf(file)) { done, total -> progress += done to total }.getOrThrow()
        assertEquals("hello voice", File(tempDir, "ok.tzf").readText())
        assertTrue(store.isInstalled(file))
        assertFalse(File(tempDir, "ok.tzf.part").exists())
        assertEquals(gz.size.toLong() to gz.size.toLong(), progress.last())
    }
}

@Test fun ensure_hashMismatch_leavesNoFile() = runBlocking {
    val gz = gzip("hello voice")
    val file = testFile("bad", gz).copy(sha256 = "0".repeat(64))
    TestServer(gz).use { server ->
        val store = VoiceModelStore(tempDir, baseUrl = server.baseUrl)
        assertTrue(store.ensure(listOf(file)) { _, _ -> }.isFailure)
        assertFalse(store.isInstalled(file))
        assertFalse(File(tempDir, "bad.tzf").exists())
        assertFalse(File(tempDir, "bad.tzf.part").exists())
    }
}

@Test fun ensure_httpErrorFails() = runBlocking {
    val gz = gzip("hello voice")
    TestServer(gz, status = 404).use { server ->
        val store = VoiceModelStore(tempDir, baseUrl = server.baseUrl)
        assertTrue(store.ensure(listOf(testFile("missing", gz))) { _, _ -> }.isFailure)
        assertFalse(File(tempDir, "missing.tzf").exists())
    }
}

@Test fun ensure_lowSpaceFailsBeforeAnyRequest() = runBlocking {
    val gz = gzip("hello voice")
    TestServer(gz).use { server ->
        val requests = server.requestCount
        val store = VoiceModelStore(tempDir, baseUrl = server.baseUrl, usableSpace = { 1L })
        assertTrue(store.ensure(listOf(testFile("small", gz))) { _, _ -> }.isFailure)
        assertEquals(requests, server.requestCount)
    }
}

@Test fun cleanPartialsAndDeleteAll_removeFiles() {
    val store = VoiceModelStore(tempDir)
    File(tempDir, "x.tzf.part").writeText("partial")
    store.cleanPartials()
    assertFalse(File(tempDir, "x.tzf.part").exists())
    store.deleteAll()
    assertFalse(tempDir.exists())
}
```

(`gzip`, `testFile`, and `TestServer` are helpers in the test file; `testFile` uses `sha256(gz)`, `compressedBytes = gz.size.toLong()`, `installedName = "<id>.tzf"`.)

Create `ProxyConfigTest.kt` (package `com.ytmrs.android`, importing `com.ytmrs.android.auth.parseProxySpec`):

```kotlin
@Test fun parseProxySpec_parsesHostPortAndScheme() {
    val p = parseProxySpec("127.0.0.1:8080")!!
    assertEquals("127.0.0.1", (p.address() as InetSocketAddress).hostString)
    assertEquals(8080, (p.address() as InetSocketAddress).port)
    assertNull(parseProxySpec(""))
    assertNull(parseProxySpec(null))
}
```

- [ ] **Step 3: Run the tests and verify they fail**

Run (from `android/`): `.\gradlew.bat :app:testDebugUnitTest --tests "com.ytmrs.android.VoiceModelsLogicTest" --tests "com.ytmrs.android.VoiceModelStoreTest" --tests "com.ytmrs.android.ProxyConfigTest"` (run `.\android\build-rust.ps1` from the repo root first if bindings are missing).
Expected: compile errors for the missing classes/functions.

- [ ] **Step 4: Implement the catalog, store, and proxy helper**

`VoiceModels.kt`:

- `VOICE_VAD_FILE = VoiceModelFile("vad", "silero_vad.onnx.gz", "vad/silero_vad.onnx", 1_936_861L, <hash from test>, emptyList())`.
- `VOICE_LID_FILE = VoiceModelFile("lid", "tinylid.bin.gz", "lid/tinylid.bin", 3_877_996L, <hash from test>, emptyList())`.
- `VOICE_PACKS` in spec table order with `installedName = "packs/<id>.tzf"`, exact byte counts and hashes, languages as in the spec table (`fr-de` = `listOf("fr", "de")`, `en-es-it-pt` = `listOf("en", "es", "it", "pt")`, others one code).
- `VOICE_LANGUAGE_SPECS` for `en-US` (English, code `en`), `vi-VN` (`Tiếng Việt`, `vi`), `ja-JP` (`日本語`, `ja`), `ko-KR` (`한국어`, `ko`), `zh-CN` (`中文`, `zh`), `es-ES` (`Español`, `es`), `fr-FR` (`Français`, `fr`), reusing the same label strings as `VOICE_LANGUAGE_PRESETS`.
- `voiceSpecForPreset`: trim input, return null for null/blank/unknown; match `presetTag` exactly.
- `voiceSpecForLanguage`: match `languageCode` over `VOICE_LANGUAGE_SPECS`, else null.
- `voiceModelUrl`: `VOICE_MODELS_BASE_URL + file.urlName`.
- Missing-file helpers filter `isInstalled(file.id)` and keep the order `[VAD, LID]`, `[VAD, pack]`, or `[VAD, pack]`; unknown language returns empty list.

`ProxyConfig.kt`:

- Move `proxyForRequest()`, `systemProxySpec()`, and `parseProxy()` out of `AppUpdater.kt` into top-level `proxyForRequest(context, sessionStore)` and `internal fun parseProxySpec(spec)`; keep the same logic (mode `off/system/custom`, scheme default `http://`, port default 80, `Proxy.NO_PROXY` fallback).
- In `AppUpdater.kt`, replace `proxyForRequest()` with `proxyForRequest(appContext, sessionStore)` in `openConnection` and remove the moved methods and unused imports.

`VoiceModelStore.kt`:

- `fileFor` resolves `File(rootDir, file.installedName)`; `isInstalled` checks `isFile && length() > 0`; `installedFiles` filters the whole catalog (`VOICE_PACKS + VOICE_VAD_FILE + VOICE_LID_FILE`); `installedBytes` sums actual lengths of installed files; `deleteAll` calls `rootDir.deleteRecursively()`; `cleanPartials` deletes every file under `rootDir` ending in `.part`.
- `ensure`: return `Result.success(Unit)` for an empty list. Check `usableSpace() >= 2 * totalCompressedBytes` before touching the network, else fail with `IOException("Not enough free space")`. Require HTTPS URLs unless the URL host is `127.0.0.1` (for tests). Open `HttpURLConnection` with the injected proxy, `userAgent`, timeouts, `instanceFollowRedirects = true`, `Accept: application/octet-stream`. Non-2xx fails. Wrap the response so progress counts compressed bytes read from the network (`FilterInputStream`), hash with `DigestInputStream` + SHA-256, decompress with `GZIPInputStream`, write to `<final>.part` (create parent dirs). Verify the lowercase hex digest equals `file.sha256`; on mismatch fail. Atomically move `.part` to `fileFor(file)` (`Files.move` with `ATOMIC_MOVE`, fallback to `REPLACE_EXISTING`). Delete `.part` on any exception or `CancellationException` (rethrow cancellation); call `currentCoroutineContext().ensureActive()` between reads. Invoke `onProgress(completedBytesSoFar + bytesReadThisFile, total)` throttled to every 64 KiB read and once at each file's end. Run on `Dispatchers.IO`.

- [ ] **Step 5: Run the tests and verify they pass**

Run the command from Step 3, then from `android/`: `.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug`.
Expected: all new tests pass and the debug build compiles.

- [ ] **Step 6: Commit**

```bash
git add android/app/src/main/kotlin/com/ytmrs/android/voice/VoiceModels.kt android/app/src/main/kotlin/com/ytmrs/android/voice/VoiceModelStore.kt android/app/src/main/kotlin/com/ytmrs/android/auth/ProxyConfig.kt android/app/src/main/kotlin/com/ytmrs/android/updater/AppUpdater.kt android/app/src/test/kotlin/com/ytmrs/android/VoiceModelsLogicTest.kt android/app/src/test/kotlin/com/ytmrs/android/VoiceModelStoreTest.kt android/app/src/test/kotlin/com/ytmrs/android/ProxyConfigTest.kt
git commit -m "Android voice search: add the TinyASR model catalog and verified downloads"
```

---

### Task 3: Microphone capture and voice-activity gate

**Files:**
- Create: `android/app/src/main/kotlin/com/ytmrs/android/voice/VoiceQueryCapture.kt`
- Test: `android/app/src/test/kotlin/com/ytmrs/android/VoiceActivityGateTest.kt`

**Interfaces:**
- Produces in `com.ytmrs.android.voice`:
  - `data class CapturedVoiceClip(val pcm: ByteArray, val sampleRate: Int, val heard: Boolean)`
  - `class VoiceCaptureUnavailableException(cause: Throwable? = null) : Exception(cause)`
  - `class VoiceActivityGate(speechThreshold: Float = 0.015f, speechMs: Int = 300, silenceMs: Int = 1_200)` with `val heard: Boolean` and `fun onFrame(level: Float, durationMs: Int): Boolean`
  - `object VoiceQueryCapture { suspend fun record(shouldStop: () -> Boolean, onLevel: (level: Float, hearing: Boolean) -> Unit): CapturedVoiceClip }`

- [ ] **Step 1: Write the failing gate tests**

Create `VoiceActivityGateTest.kt`:

```kotlin
package com.ytmrs.android

import com.ytmrs.android.voice.VoiceActivityGate
import org.junit.Assert.*
import org.junit.Test

class VoiceActivityGateTest {
    @Test fun silenceNeverStopsAndIsNotHeard() {
        val gate = VoiceActivityGate()
        repeat(400) { assertFalse(gate.onFrame(0.001f, 20)) }
        assertFalse(gate.heard)
    }

    @Test fun stopsAfterSpeechThenSilence() {
        val gate = VoiceActivityGate()
        repeat(15) { assertFalse(gate.onFrame(0.1f, 20)) }
        assertTrue(gate.heard)
        repeat(59) { assertFalse(gate.onFrame(0.001f, 20)) }
        assertTrue(gate.onFrame(0.001f, 20))
    }

    @Test fun shortBlipIsNotSpeechAndDoesNotStop() {
        val gate = VoiceActivityGate()
        repeat(5) { assertFalse(gate.onFrame(0.1f, 20)) }
        repeat(100) { assertFalse(gate.onFrame(0.001f, 20)) }
        assertFalse(gate.heard)
        repeat(10) { assertFalse(gate.onFrame(0.1f, 20)) }
        assertTrue(gate.heard)
        repeat(59) { assertFalse(gate.onFrame(0.001f, 20)) }
        assertTrue(gate.onFrame(0.001f, 20))
    }

    @Test fun timingUsesDurationNotFrameCount() {
        val gate = VoiceActivityGate()
        repeat(10) { assertFalse(gate.onFrame(0.1f, 30)) }
        assertTrue(gate.heard)
        repeat(39) { assertFalse(gate.onFrame(0.001f, 30)) }
        assertTrue(gate.onFrame(0.001f, 30))
    }

    @Test fun speechResetsTheSilenceCountdown() {
        val gate = VoiceActivityGate()
        repeat(15) { gate.onFrame(0.1f, 20) }
        repeat(40) { assertFalse(gate.onFrame(0.001f, 20)) }
        assertFalse(gate.onFrame(0.1f, 20))
        repeat(59) { assertFalse(gate.onFrame(0.001f, 20)) }
        assertTrue(gate.onFrame(0.001f, 20))
    }
}
```

- [ ] **Step 2: Run the tests and verify they fail**

Run (from `android/`): `.\gradlew.bat :app:testDebugUnitTest --tests "com.ytmrs.android.VoiceActivityGateTest"`
Expected: compile error, `Unresolved reference: VoiceActivityGate`.

- [ ] **Step 3: Implement `VoiceQueryCapture.kt`**

`VoiceActivityGate`: a voiced frame (`level >= speechThreshold`) adds `durationMs` to speech time and resets silence time; once speech time reaches `speechMs`, `heard` becomes true; silence frames add `durationMs` to silence time; return true only when `heard && silenceMs >= silenceMs`. While `heard` is false, silence never stops.

`VoiceQueryCapture.record`: `withContext(Dispatchers.IO)`. Try rates `16_000`, `44_100`, `48_000` in order, catching `VoiceCaptureUnavailableException` and trying the next. For a rate: `AudioRecord.getMinBufferSize(rate, CHANNEL_IN_MONO, ENCODING_PCM_16BIT)`; fail the attempt if `<= 0`; construct `AudioRecord(MediaRecorder.AudioSource.MIC, ...)` with buffer `maxOf(minBuffer, 8192)`; verify `STATE_INITIALIZED` and that `startRecording()` reaches `RECORDSTATE_RECORDING`. Read `ShortArray(1024)` chunks, check `coroutineContext.ensureActive()`, split samples into 20 ms frames (`frameSamples = rate / 50`), compute frame RMS as `sqrt(mean(sample^2)) / 32768f`, call `gate.onFrame(level, 20)` and `onLevel(level, gate.heard)`. Keep collecting up to `rate * 8` samples. Stop on gate return true, reaching 8 seconds, or `shouldStop()`. Convert collected samples to little-endian PCM16 bytes. Return `CapturedVoiceClip(bytes, rate, gate.heard)`. Release/stop the recorder in `finally`. If all rates fail, throw `VoiceCaptureUnavailableException(last)`.

- [ ] **Step 4: Run the tests and verify they pass**

Run the command from Step 2, then `.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug` from `android/`.
Expected: all 5 gate tests pass and the app compiles.

- [ ] **Step 5: Commit**

```bash
git add android/app/src/main/kotlin/com/ytmrs/android/voice/VoiceQueryCapture.kt android/app/src/test/kotlin/com/ytmrs/android/VoiceActivityGateTest.kt
git commit -m "Android voice search: add noise-gated microphone capture"
```

---

### Task 4: Voice search flow in `MainViewModel`

**Files:**
- Create: `android/app/src/main/kotlin/com/ytmrs/android/ui/VoiceQueryState.kt`
- Modify: `android/app/src/main/kotlin/com/ytmrs/android/voice/VoiceSearch.kt`
- Modify: `android/app/src/main/kotlin/com/ytmrs/android/auth/SessionStore.kt`
- Modify: `android/app/src/main/kotlin/com/ytmrs/android/core/YtmRepository.kt`
- Modify: `android/app/src/main/kotlin/com/ytmrs/android/ui/MainViewModel.kt`
- Modify: `android/app/src/test/kotlin/com/ytmrs/android/VoiceSearchLogicTest.kt`

**Interfaces:**
- Produces in `com.ytmrs.android.ui`:
  - `sealed interface VoiceDownloadTarget { data object DetectionSetup : VoiceDownloadTarget; data class LanguagePack(val languageCode: String, val languageLabel: String) : VoiceDownloadTarget }`
  - `sealed interface VoiceQueryState { data object Hidden; data class Download(val target: VoiceDownloadTarget, val totalBytes: Long, val downloadedBytes: Long? = null, val failed: Boolean = false); data class Listening(val level: Float, val hearing: Boolean); data class Transcribing(val languageLabel: String? = null) }`
- Produces in `com.ytmrs.android.voice`: `fun shouldUseOnDeviceVoiceSearch(onDeviceSetting: Boolean, systemRecognizerAvailable: Boolean): Boolean = onDeviceSetting || !systemRecognizerAvailable`
- Produces in `com.ytmrs.android.auth.SessionStore`: `fun getOnDeviceVoiceSearch(): Boolean`, `fun setOnDeviceVoiceSearch(enabled: Boolean)` (key `"on_device_voice_search"`, default false).
- Produces in `com.ytmrs.android.core.YtmRepository`:
  - `suspend fun preloadVoiceModel(packPath: String, vadPath: String)`
  - `suspend fun preloadVoiceLanguageId(lidPath: String, vadPath: String)`
  - `suspend fun detectVoiceLanguage(pcm: ByteArray, sampleRate: Int, lidPath: String, vadPath: String, candidates: List<String>): Result<VoiceLanguageGuess?>`
  - `suspend fun transcribeVoiceQuery(pcm: ByteArray, sampleRate: Int, packPath: String, vadPath: String, languageCode: String, beam: Int = 4): Result<String>`
  - `suspend fun releaseVoiceModels()`
- Produces on `MainViewModel`: `startVoiceSearch()`, `confirmVoiceDownload()`, `stopVoiceListening()`, `cancelVoiceQuery()`, `setOnDeviceVoiceSearch(enabled: Boolean)`, `deleteVoiceModels()`.
- `UiState` changes: add `systemVoiceSearchAvailable: Boolean = false`, `onDeviceVoiceSearch: Boolean = false`, `voiceModelsBytes: Long = 0L`, `voiceQuery: VoiceQueryState = VoiceQueryState.Hidden`. Leave the existing language picker state and helpers in place; Task 5 removes them together with their UI callers.

- [ ] **Step 1: Add the pure tests**

In `VoiceSearchLogicTest.kt`, keep the existing tests and add:

```kotlin
@Test fun onDeviceUsedWhenEnabledEvenWithSystemRecognizer() {
    assertTrue(shouldUseOnDeviceVoiceSearch(onDeviceSetting = true, systemRecognizerAvailable = true))
}

@Test fun onDeviceUsedWhenThereIsNoSystemRecognizer() {
    assertTrue(shouldUseOnDeviceVoiceSearch(onDeviceSetting = false, systemRecognizerAvailable = false))
}

@Test fun systemRecognizerStaysDefaultWhenAvailableAndSwitchOff() {
    assertFalse(shouldUseOnDeviceVoiceSearch(onDeviceSetting = false, systemRecognizerAvailable = true))
}
```

In `VoiceSearch.kt`, add `shouldUseOnDeviceVoiceSearch` above; keep the existing picker helpers for now (Task 5 removes them).

- [ ] **Step 2: Run the tests and verify they fail**

Run (from `android/`): `.\gradlew.bat :app:testDebugUnitTest --tests "com.ytmrs.android.VoiceSearchLogicTest"`
Expected: compile error, `Unresolved reference: shouldUseOnDeviceVoiceSearch`.

- [ ] **Step 3: Implement state, storage, repository wrappers, and the ViewModel flow**

`VoiceQueryState.kt`: define the two sealed interfaces from the Interfaces block.

`SessionStore.kt`: add the getter/setter and companion key.

`YtmRepository.kt`: add the five wrappers; call the generated functions fully qualified as `uniffi.ytm_android_ffi.preloadVoiceModel(...)`, `preloadVoiceLanguageId(...)`, `detectVoiceLanguage(pcm, sampleRate.toUInt(), lidPath, vadPath, candidates)`, `transcribeVoiceQuery(pcm, sampleRate.toUInt(), packPath, vadPath, languageCode, beam.toUInt())`, `releaseVoiceModels()`. Use `ioRun` for `detectVoiceLanguage` / `transcribeVoiceQuery`; preloads and release run under `withContext(Dispatchers.IO) { runCatching { ... } }` and never throw.

`MainViewModel.kt`:

- In `_ui` initial state add `systemVoiceSearchAvailable = isVoiceSearchAvailable(application)`, `onDeviceVoiceSearch = repository.sessionStore.getOnDeviceVoiceSearch()`, `voiceModelsBytes = 0L`; then at the top of `init` call `voiceStore.cleanPartials()` and update `voiceModelsBytes = voiceStore.installedBytes()`.
- Add fields: `private val voiceStore = VoiceModelStore(File(application.filesDir, "voice-models"), proxy = { proxyForRequest(application, repository.sessionStore) }, userAgent = "ytm-rs-android/${updater.currentVersion}")`, `private var voiceJob: Job? = null`, `private var voiceConfirm: CompletableDeferred<Boolean>? = null`, `private var voiceGeneration = 0`, `@Volatile private var voiceStopRequested = false`.
- `setOnDeviceVoiceSearch(enabled)`: persist and update `onDeviceVoiceSearch`.
- `deleteVoiceModels()`: `cancelVoiceQuery()`; launch `viewModelScope`: `withContext(Dispatchers.IO) { voiceStore.deleteAll() }`, `repository.releaseVoiceModels()`, update `voiceModelsBytes = voiceStore.installedBytes()`.
- `confirmVoiceDownload()`: `voiceConfirm?.complete(true)`.
- `stopVoiceListening()`: `voiceStopRequested = true`.
- `cancelVoiceQuery()`: `voiceGeneration++`; `voiceConfirm?.complete(false)`; `voiceConfirm = null`; `voiceJob?.cancel()`; `voiceJob = null`; `_ui.update { it.copy(voiceQuery = VoiceQueryState.Hidden) }`.
- Internal suspend `ensureVoiceFiles(generation, target, files)`: `val total = files.sumOf { it.compressedBytes }`; `var first = true`; loop: create `CompletableDeferred<Boolean>()` and assign it to `voiceConfirm`; if `first` set `_ui` `voiceQuery = VoiceQueryState.Download(target, totalBytes = total)` (confirm state: `downloadedBytes = null`, `failed = false`) — on later iterations leave the failed state showing; `if (!decision.await()) return false`; `first = false`; set `Download(target, total, downloadedBytes = 0)`; call `voiceStore.ensure(files) { done, _ -> if (generation == voiceGeneration) _ui.update { s -> if (s.voiceQuery is Download) s.copy(voiceQuery = Download(target, total, done)) else s } }`; on success refresh `voiceModelsBytes` and return true; on failure set `Download(target, total, downloadedBytes = total, failed = true)` and repeat the loop (the Retry button calls `confirmVoiceDownload()`). Return false if `generation != voiceGeneration`.
- `startVoiceSearch()`: if `voiceJob?.isActive == true` return; `dismissRecognize()`; `val generation = ++voiceGeneration`; `voiceStopRequested = false`; launch `voiceJob = viewModelScope.launch { ... }` with this flow:
  1. Resolve `pinned = voiceSpecForPreset(_ui.value.voiceSearchLanguage)` (null for Auto).
  2. Missing files: pinned → `missingFilesForPinnedLanguage(pinned, voiceStore::isInstalled)` with target `VoiceDownloadTarget.LanguagePack(pinned.languageCode, pinned.languageLabel)`; Auto → `missingFilesForDetectionSetup(voiceStore::isInstalled)` with target `DetectionSetup`. If non-empty and `!ensureVoiceFiles(generation, target, files)`, return. Re-read missing files if a pinned spec was present but VAD was already installed (the helper already covers it).
  3. Paths: `vad = voiceStore.fileFor(VOICE_VAD_FILE).absolutePath`, `lid = voiceStore.fileFor(VOICE_LID_FILE).absolutePath`, `pack = pinned?.let { voiceStore.fileFor(it.pack).absolutePath }`.
  4. Playback: local `var pausedTrackId: String? = null`; when capture is about to start, if `player.state.value.isPlaying && player.state.value.currentTrack != null`, record its id and call `player.pause()`. In `finally`: if `pausedTrackId != null && player.state.value.currentTrack?.id == pausedTrackId && !player.state.value.isPlaying`, call `player.play()`.
  5. Set state `Listening(0f, false)`; start `val preloadJob = launch(Dispatchers.IO) { if (pinned != null) repository.preloadVoiceModel(pack!!, vad) else repository.preloadVoiceLanguageId(lid, vad); Log.i("VoiceSearch", "preload done") }`; call `VoiceQueryCapture.record(shouldStop = { voiceStopRequested }, onLevel = { level, hearing -> ...update Listening only when generation matches... })`.
  6. After capture: `preloadJob.join()`; if `!clip.heard` show toast `R.string.voice_search_nothing_heard` and return.
  7. Determine language/pack:
     - Pinned: `code = pinned.languageCode`, `label = pinned.languageLabel`, `packFile = pinned.pack`.
     - Auto: set state `Transcribing(null)`; time and call `repository.detectVoiceLanguage(clip.pcm, clip.sampleRate, lid, vad, VOICE_AUTO_CANDIDATES)`; log `detect <ms>ms <code> <probability>`. On failure show toast `R.string.voice_search_failed`; on null show `voice_search_nothing_heard` and return. `spec = voiceSpecForLanguage(guess.languageCode) ?: return` with `voice_search_failed` toast. If `!voiceStore.isInstalled(spec.pack)`, call `ensureVoiceFiles(generation, VoiceDownloadTarget.LanguagePack(spec.languageCode, spec.languageLabel), missingFilesForLanguage(spec.languageCode, voiceStore::isInstalled))`; if false return. Set `code = spec.languageCode`, `label = spec.languageLabel`, `packFile = spec.pack`.
  8. Set state `Transcribing(label)`; time and call `repository.transcribeVoiceQuery(clip.pcm, clip.sampleRate, voiceStore.fileFor(packFile).absolutePath, vad, code, beam = 4)`; log `transcribe <ms>ms <chars> chars`. On failure show toast `e.localizedMessage ?: getString(R.string.voice_search_failed)`; on blank result show `voice_search_nothing_heard`.
  9. Success: update state `Hidden` (only if generation matches), apply the playback resume rule and clear `pausedTrackId` so the `finally` does not resume twice, then call `onSpokenQuery(text.trim())`.
  10. Catch `CancellationException` and rethrow; `VoiceCaptureUnavailableException` → toast `R.string.voice_search_mic_unavailable`; other exceptions → toast `localizedMessage ?: voice_search_failed`. The `finally` sets `voiceQuery = Hidden` when generation matches, clears `voiceConfirm`, and applies the playback resume rule if `pausedTrackId` is still set.
- Method interactions: `recognizeSong()` starts with `cancelVoiceQuery()`; in `popBack()`, add `if (cur.voiceQuery !is VoiceQueryState.Hidden) { cancelVoiceQuery(); return true }` before the existing `voiceLanguagePickerOpen` branch (Task 5 removes that branch); `onCleared()` cancels `voiceJob` too.
- Keep all state mutations from the flow guarded by `generation == voiceGeneration`; `cancelVoiceQuery()` hides the dialog synchronously so cancelled jobs cannot repaint it.

- [ ] **Step 4: Run the tests and verify they pass**

Run (from `android/`): `.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug`
Expected: all unit tests pass and the app compiles; the old picker still works until Task 5 replaces it.

- [ ] **Step 5: Commit**

```bash
git add android/app/src/main/kotlin/com/ytmrs/android/ui/VoiceQueryState.kt android/app/src/main/kotlin/com/ytmrs/android/voice/VoiceSearch.kt android/app/src/main/kotlin/com/ytmrs/android/auth/SessionStore.kt android/app/src/main/kotlin/com/ytmrs/android/core/YtmRepository.kt android/app/src/main/kotlin/com/ytmrs/android/ui/MainViewModel.kt android/app/src/test/kotlin/com/ytmrs/android/VoiceSearchLogicTest.kt
git commit -m "Android voice search: run TinyASR queries and downloads from the view model"
```

---

### Task 5: Dialogs, Activity wiring, Settings, strings, and docs

**Files:**
- Create: `android/app/src/main/kotlin/com/ytmrs/android/ui/components/VoiceQueryDialog.kt`
- Modify: `android/app/src/main/kotlin/com/ytmrs/android/MainActivity.kt`
- Modify: `android/app/src/main/kotlin/com/ytmrs/android/ui/components/SharedComponents.kt`
- Modify: `android/app/src/main/kotlin/com/ytmrs/android/ui/screens/SharedScreens.kt`
- Modify: `android/app/src/main/kotlin/com/ytmrs/android/ui/MainViewModel.kt`
- Modify: `android/app/src/main/kotlin/com/ytmrs/android/voice/VoiceSearch.kt`
- Modify: `android/app/src/test/kotlin/com/ytmrs/android/VoiceSearchLogicTest.kt`
- Modify: `android/app/src/main/res/values/strings.xml`
- Modify: `PRIVACY.md`, `README.md`, `PRODUCT.md`
- Create: `THIRD_PARTY_NOTICES.md`

**Interfaces:**
- Produces: `@Composable fun YtmVoiceQueryDialog(state: VoiceQueryState, accent: Color, onConfirm: () -> Unit, onStop: () -> Unit, onCancel: () -> Unit)`.

- [ ] **Step 1: Add the strings**

In `strings.xml` add (and remove `voice_search_language_pick_subtitle`):

```xml
<string name="voice_search_listening">Listening…</string>
<string name="voice_search_listening_line">Say a song, artist, or album</string>
<string name="voice_search_stop">Stop</string>
<string name="voice_search_transcribing">Transcribing…</string>
<string name="voice_search_transcribing_language">Transcribing in %1$s…</string>
<string name="voice_search_nothing_heard">Didn\'t catch that</string>
<string name="voice_search_failed">Voice search failed</string>
<string name="voice_search_permission_denied">Microphone permission is needed for voice search</string>
<string name="voice_search_mic_unavailable">This device can\'t record audio</string>
<string name="voice_search_download_setup_title">On-device voice search</string>
<string name="voice_search_download_setup_message">Download the language detection files (%1$s) to search by voice on this device?</string>
<string name="voice_search_download_pack_title">%1$s voice model</string>
<string name="voice_search_download_pack_message">Download the %1$s voice model (%2$s) to search in this language?</string>
<string name="voice_search_download_progress">Downloading… %1$s of %2$s</string>
<string name="voice_search_download_failed">Download failed. Check your connection.</string>
<string name="voice_search_download">Download</string>
<string name="voice_search_retry">Retry</string>
<string name="voice_search_cancel">Cancel</string>
<string name="voice_search_on_device_title">On-device voice search</string>
<string name="voice_search_on_device_subtitle">Recognizes speech on this device. Language models download when needed.</string>
<string name="voice_search_on_device_required">This device has no system speech recognizer, so voice search uses on-device recognition.</string>
<string name="voice_search_models_title">Downloaded voice models</string>
<string name="voice_search_models_size">%1$s used</string>
<string name="voice_search_models_delete">Delete</string>
<string name="voice_search_models_delete_title">Delete voice models?</string>
<string name="voice_search_models_delete_message">Voice search will need to download them again before it can work offline.</string>
```

- [ ] **Step 2: Create `VoiceQueryDialog.kt`**

Follow the panel styling of `YtmRecognizeSongDialog` (Dialog, dark rounded panel, border, accent icon). Handle:

- `Download`: title `voice_search_download_setup_title` for `DetectionSetup` or `voice_search_download_pack_title` with `languageLabel` for `LanguagePack`; when `downloadedBytes == null && !failed` show the confirm message (`voice_search_download_setup_message` or `voice_search_download_pack_message` with `Formatter.formatShortFileSize(context, totalBytes)`) and Download/Cancel buttons; when downloading show `voice_search_download_progress` with formatted downloaded/total sizes and `LinearProgressIndicator(progress = downloaded / total)` plus Cancel; when `failed` show `voice_search_download_failed` with Retry/Cancel. `onDismissRequest = onCancel`. Give the confirm/Retry button initial focus with a `FocusRequester` so TV OK works immediately.
- `Listening`: `voice_search_listening`, `voice_search_listening_line`, a level meter driven by `state.level` (mirror the recognize dialog), Stop → `onStop`, `onDismissRequest = onCancel`.
- `Transcribing`: `voice_search_transcribing` when `languageLabel == null`, else `voice_search_transcribing_language` with the label; Cancel → `onCancel`; `onDismissRequest = onCancel`.
- `Hidden`: render nothing (`return@Dialog` like the recognize dialog).

- [ ] **Step 3: Wire `MainActivity.kt`**

- Remove the `YtmVoiceSearchLanguageDialog` import/block and `onVoiceLanguageSelected`.
- Add `private enum class PendingRecordAction { RecognizeSong, VoiceSearch }` and `private var pendingRecordAction: PendingRecordAction? = null`.
- `recordAudioPermissionLauncher` callback: take and clear `pendingRecordAction`; if granted call `viewModel.recognizeSong()` for `RecognizeSong` or `viewModel.startVoiceSearch()` for `VoiceSearch`; if denied show `recognize_permission_denied` or `voice_search_permission_denied` respectively; do nothing for null.
- `requestRecognizeSong()`: if permission is granted call `viewModel.recognizeSong()`, else set `pendingRecordAction = RecognizeSong` and launch the permission request.
- `requestVoiceSearch()`: if `shouldUseOnDeviceVoiceSearch(viewModel.ui.value.onDeviceVoiceSearch, voiceAvailable)` is false, call `launchVoiceSearch(viewModel.ui.value.voiceSearchLanguage)` as before. Otherwise, if `RECORD_AUDIO` is granted call `viewModel.startVoiceSearch()`, else set `pendingRecordAction = VoiceSearch` and launch the permission request.
- `dispatchKeyEvent`: `KEYCODE_SEARCH` on key down always calls `requestVoiceSearch()` (remove the `if (voiceAvailable) ... else navigateTop(Search)` branch).
- `BackHandler(enabled = ... )`: replace `ui.voiceLanguagePickerOpen` with `ui.voiceQuery !is VoiceQueryState.Hidden` (keep all other conditions).
- In the overlay section replace the old picker block with:

```kotlin
if (ui.voiceQuery !is VoiceQueryState.Hidden) {
    YtmVoiceQueryDialog(
        state = ui.voiceQuery,
        accent = accent,
        onConfirm = viewModel::confirmVoiceDownload,
        onStop = viewModel::stopVoiceListening,
        onCancel = viewModel::cancelVoiceQuery,
    )
}
```

- [ ] **Step 4: Remove the picker dialog and its state/helpers**

- In `SharedComponents.kt`: delete `YtmVoiceSearchLanguageDialog` and `VoiceLanguagePickerRow`, and the imports only they used (`VoiceLanguageOption`, `initialVoiceLanguagePickerIndex`, `voiceLanguagePickerOptions`) if no other code in the file needs them.
- In `VoiceSearch.kt`: delete `voiceLanguagePickerOptions` and `initialVoiceLanguagePickerIndex`; keep `VOICE_LANGUAGE_PRESETS`, `voiceSearchIntent`, `resolveVoiceIntentConfig`, `firstSpokenQuery`, `isVoiceSearchAvailable`, and `shouldUseOnDeviceVoiceSearch`.
- In `VoiceSearchLogicTest.kt`: delete the tests for `voiceLanguagePickerOptions` and `initialVoiceLanguagePickerIndex`.
- In `MainViewModel.kt`: remove `UiState.voiceLanguagePickerOpen`, `showVoiceLanguagePicker()`, `dismissVoiceLanguagePicker()`, and the `voiceLanguagePickerOpen` branch in `popBack()`.

- [ ] **Step 5: Update `SharedScreens.kt` Settings › Language & region**

- Add `enabled: Boolean = true` to `SettingsToggleRow` and pass it to `Switch(enabled = enabled, ...)`.
- In `SettingsLanguagePage`, keep the voice language chips card as is. Add a new `SettingsCard`:
  - `SettingsToggleRow(title = stringResource(R.string.voice_search_on_device_title), subtitle = stringResource(if (ui.systemVoiceSearchAvailable) R.string.voice_search_on_device_subtitle else R.string.voice_search_on_device_required), checked = ui.onDeviceVoiceSearch || !ui.systemVoiceSearchAvailable, accent = accent, enabled = ui.systemVoiceSearchAvailable, onCheckedChange = vm::setOnDeviceVoiceSearch)`.
  - When `ui.voiceModelsBytes > 0`: a row showing `voice_search_models_title` with `Formatter.formatShortFileSize(LocalContext.current, ui.voiceModelsBytes)` and a Delete `TextButton`; clicking Delete opens a confirmation `AlertDialog` (`voice_search_models_delete_title`, `voice_search_models_delete_message`, Cancel / Delete) that calls `vm.deleteVoiceModels()` on confirm. Use `remember { mutableStateOf(false) }` for the confirmation state.

- [ ] **Step 6: Update docs and add notices**

- `PRIVACY.md`: add a bullet that Hugging Face (`huggingface.co`) is contacted only when on-device voice search downloads a model file (IP address and requested file are visible to it), that recognition runs on the device, and recordings are never sent.
- `README.md`: update the Voice search feature bullet (on-device TinyASR, automatic spoken-language detection, language can be pinned in Settings) and the Android privacy paragraph (microphone used for on-device voice search and Recognize song; voice models download from `huggingface.co` when needed; audio never leaves the device). Link `THIRD_PARTY_NOTICES.md` in the Notes section.
- `PRODUCT.md`: update the Listening capability line to mention on-device voice search, and the Privacy constraint (microphone used for on-device voice search and Recognize song; models download from `huggingface.co`; no audio uploaded).
- Create `THIRD_PARTY_NOTICES.md` with the TinyASR attribution (repository link, pinned commit `c2e03f26442ab2e4b9e14c3919a85eede2f86d84`, Apache License 2.0) and the verbatim Apache License 2.0 text from `https://raw.githubusercontent.com/dkaraush/tinyasr/c2e03f26442ab2e4b9e14c3919a85eede2f86d84/LICENSE`; note that the model files are from `https://huggingface.co/TelegramMessenger/TinyASR` under Apache-2.0.

- [ ] **Step 7: Verify build and tests**

Run (from repo root): `cargo clippy --locked --all-targets -- -D warnings` and `cargo test --locked`.
Run (repo root): `cargo clippy --locked --manifest-path crates/Cargo.toml --all-targets -- -D warnings` and `cargo test --locked --manifest-path crates/Cargo.toml`.
Run (from `android/`): `.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug`.
Expected: all pass.

- [ ] **Step 8: Commit**

```bash
git add android/app/src/main/kotlin/com/ytmrs/android/ui/components/VoiceQueryDialog.kt android/app/src/main/kotlin/com/ytmrs/android/MainActivity.kt android/app/src/main/kotlin/com/ytmrs/android/ui/components/SharedComponents.kt android/app/src/main/kotlin/com/ytmrs/android/ui/screens/SharedScreens.kt android/app/src/main/kotlin/com/ytmrs/android/ui/MainViewModel.kt android/app/src/main/kotlin/com/ytmrs/android/voice/VoiceSearch.kt android/app/src/test/kotlin/com/ytmrs/android/VoiceSearchLogicTest.kt android/app/src/main/res/values/strings.xml PRIVACY.md README.md PRODUCT.md THIRD_PARTY_NOTICES.md
git commit -m "Android voice search: add on-device dialogs, auto language detection, and settings"
```

---

### Task 6: Chromecast verification and tuning

**Files:** none unless measurements require changing constants (beam width, thread count, gate thresholds).

- [ ] **Step 1: Build and install the release APK**

From repo root: `.\android\build-rust.ps1 -Release`.
From `android/`: `.\gradlew.bat :app:assembleRelease`.
Install on the Chromecast (`adb devices -l`, serial `192.168.1.150:45359` here):
`adb install -r -d app\build\outputs\apk\release\app-release.apk`
`adb shell am start -n com.ytmrs.android/.MainActivity`

- [ ] **Step 2: First-run automatic language detection**

In Settings › Language & region, turn on On-device voice search. Clear logcat (`adb logcat -c`). Tap the mic. Expected: a download prompt for the ~5.8 MB language detection files, no language picker. Confirm, wait for the download, then say "daft punk". Expected: the Search screen shows results and "daft punk" is in recent searches; no system recognizer activity opens.

- [ ] **Step 3: TV Search key, missing pack, Auto switching, offline, delete, and overlap**

- Press the remote Search key (`adb shell input keyevent KEYCODE_SEARCH`): the same listening flow starts with no picker.
- Speak Japanese (or another language whose pack is not installed) and say a song title. Expected: a prompt naming that language with its download size; Cancel discards the clip and resumes playback; repeating and confirming downloads only that pack and transcribes the same clip. Record the detection result.
- Speak English then Vietnamese (installing the Vietnamese pack on prompt): after both packs are installed, Auto recognizes both without prompts. Record detection results for short song-title queries in each installed language.
- Offline recognition: if the device's network can be disconnected without dropping your adb connection (this Chromecast's adb runs over Wi-Fi, so do **not** run `svc wifi disable` or airplane mode blindly), run a query in an installed language and confirm it works. If the network cannot be cut safely, record that the recognition path makes no network calls and note it was not toggled because adb runs over Wi-Fi.
- Delete Downloaded voice models in Settings, confirm; verify size disappears. To exercise the download failure path without cutting adb, set Settings › Connections › Proxy to custom `http://127.0.0.1:9`, tap the mic, confirm the download prompt, and verify it shows the failure with Retry/Cancel; set Proxy back to Off, then re-download a model successfully.
- Start Recognize song, then tap the mic (or press Search): only voice search runs and the Recognize song dialog closes. Start voice listening, then start Recognize song: the voice dialog closes and song recognition runs.

- [ ] **Step 4: Measure timing and memory**

- Read `adb logcat -s VoiceSearch` for `preload`, `detect`, and `transcribe` milliseconds for 3-second and 6-second queries. Record cold (first query after install/restart) and warm numbers.
- During/after a query, record `adb shell dumpsys meminfo com.ytmrs.android` total PSS and the RSS shown; note it against the 2 GB Chromecast.
- If a 3-second query is not usable, try beam width 1 in the ViewModel (or make it a constant) and tune `set_threads`; rebuild, reinstall, re-measure, and report the numbers. Commit any tuning change with an area-first message.

- [ ] **Step 5: Report**

Write in the PR description what was tried on the Chromecast (release APK), the measured load/detect/transcribe times and memory, detection results for short queries, and any remaining issue. If a phone is available, check Auto in English and one other language plus a pinned language.
