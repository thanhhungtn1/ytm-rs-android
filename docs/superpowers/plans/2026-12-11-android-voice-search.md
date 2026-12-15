# Android Voice Search Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Let people search by voice in the Android app:
- a mic button on phone, car box and TV;
- the TV remote's SEARCH key;
- "play X on YT Music" from Assistant and Android Auto.

**Architecture:**
- In-app voice input uses the system recognizer via `RecognizerIntent`, so the app needs no `RECORD_AUDIO` permission. The spoken text goes into the existing `MainViewModel.submitSearch`.
- Play-from-search requests reach the app two ways:
  - **through the activity** (`MEDIA_PLAY_FROM_SEARCH` intent): handled by `PlayerController.playTracks`;
  - **through the media session** (`MediaItem.requestMetadata.searchQuery`): handled in `PlaybackService`. The service hands the queue to `PlayerController` when the app is alive. When it isn't, the service keeps a small queue of its own.

**Tech Stack:** Kotlin, Jetpack Compose, Media3 1.5.1 (`MediaLibraryService`), `android.speech.RecognizerIntent`, JUnit 4.

**Spec:** [voice_search_research.md](file:///C:/Users/thanh/.gemini/antigravity/brain/b399298b-e6a8-44b5-b2df-2dbec8cf49dd/voice_search_research.md)

## Global Constraints

- `minSdk = 26`, `compileSdk`/`targetSdk = 35`. Add no new Gradle dependencies.
- Text people see is American English. **New strings go into `android/app/src/main/res/values/strings.xml` and are read with `stringResource(R.string.x)` or `getString(R.string.x)`.** This is the Android equivalent of the project's "no English strings in code" rule. Existing hard-coded strings are left alone.
- One pull request per change, at most two open at a time. The PR boundaries below are fixed: **PR A = Task 1, PR B = Task 2, PR C = Tasks 3 and 4.**
- PR titles and commit messages put the area first, e.g. "Android search: a mic button searches by voice". Do not name other apps or clients.
- Before each PR, all of these must pass:
  - `cargo clippy --locked --all-targets -- -D warnings`
  - `cargo test --locked`
  - `.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug`, run from `android/`
- Then run the app and write down what you tried, using the PR template.
- Unit tests for new pure logic go in `android/app/src/test/kotlin/com/ytmrs/android/VoiceSearchLogicTest.kt`. The package and JUnit style follow `PlaybackAndLyricsLogicTest.kt`.

## Review Focus

1. **The device has no speech recognizer** (aftermarket car units, AOSP TV boxes, emulators without Google Play). No mic button is shown. Pressing SEARCH opens the Search screen. Nothing crashes. *Covered in Task 1 step 6 and Task 2 step 3.*
2. **The person cancels, or the recognizer returns nothing.** No navigation happens, the search query is unchanged, and no search runs. *Tested by `firstSpokenQuery_*` in Task 1.*
3. **A spoken query finds no songs.** A "No results" toast appears, and whatever is playing keeps playing. *Covered in Task 3 step 6 and Task 4 step 7.*
4. **An empty play-from-search query** ("play music on YT Music"). The current queue resumes, or Home quick picks start. It is never an error. *Covered in Task 3 step 6 and Task 4 step 6.*
5. **The app is opened after voice playback started with no activity running.** The playing song continues without restarting, the queue shows the voice results, and Next works. *Covered in Task 4 step 8.*

---

### Task 1: Mic button in the search bars (PR A)

**Files:**
- Create: `android/app/src/main/kotlin/com/ytmrs/android/voice/VoiceSearch.kt`
- Create: `android/app/src/test/kotlin/com/ytmrs/android/VoiceSearchLogicTest.kt`
- Modify: `android/app/src/main/AndroidManifest.xml` (`<queries>`)
- Modify: `android/app/src/main/res/values/strings.xml`
- Modify: `android/app/src/main/kotlin/com/ytmrs/android/MainActivity.kt` (launcher, availability check)
- Modify: `android/app/src/main/kotlin/com/ytmrs/android/ui/MainViewModel.kt` (`onSpokenQuery`)
- Modify: `android/app/src/main/kotlin/com/ytmrs/android/ui/components/SharedComponents.kt:391-466` (`YtmSearchPill`)
- Modify: `android/app/src/main/kotlin/com/ytmrs/android/ui/screens/SharedScreens.kt:79-132, 417-466` (`SharedRouteContent`, `SearchScreenBody`)
- Modify: `android/app/src/main/kotlin/com/ytmrs/android/ui/phone/PhoneApp.kt:109-182`, `ui/car/CarBoxApp.kt:107-281`, `ui/tv/TvApp.kt:148-153, 581, 730-793`

**Interfaces:**
- Produces (in `VoiceSearch.kt`, package `com.ytmrs.android.voice`):
  - `fun firstSpokenQuery(results: List<String>?): String?`
  - `fun voiceSearchIntent(prompt: String): Intent`
  - `fun isVoiceSearchAvailable(context: Context): Boolean`
- Produces: `MainViewModel.onSpokenQuery(text: String)`
- Produces: the Compose parameter `onRequestVoiceSearch: (() -> Unit)?`. It is threaded through `PhoneApp`, `CarBoxApp`, `TvApp`, `SharedRouteContent`, `SearchScreenBody`, `TvSearchBody` and `YtmSearchPill`. `null` means "no recognizer, so hide the mic".

- [ ] **Step 1: Write the failing tests**

```kotlin
class VoiceSearchLogicTest {
    @Test fun firstSpokenQuery_nullOrEmpty_isNull() {
        assertNull(firstSpokenQuery(null))
        assertNull(firstSpokenQuery(emptyList()))
    }
    @Test fun firstSpokenQuery_skipsBlankAndTrims() {
        assertEquals("daft punk", firstSpokenQuery(listOf("  ", " daft punk ")))
    }
    @Test fun firstSpokenQuery_takesFirstNonBlank() {
        assertEquals("a", firstSpokenQuery(listOf("a", "b")))
    }
}
```

- [ ] **Step 2: Run the tests and check that they fail**

Run, from `android/`: `.\gradlew.bat :app:testDebugUnitTest --tests "com.ytmrs.android.VoiceSearchLogicTest"`
Expected: compilation fails with `Unresolved reference: firstSpokenQuery`.

- [ ] **Step 3: Implement `VoiceSearch.kt`**

- `firstSpokenQuery`: returns the first non-blank entry, trimmed, or `null`.
- `voiceSearchIntent`: action `RecognizerIntent.ACTION_RECOGNIZE_SPEECH`, with these extras:
  - `EXTRA_LANGUAGE_MODEL = LANGUAGE_MODEL_FREE_FORM`
  - `EXTRA_PROMPT = prompt`
  - `EXTRA_MAX_RESULTS = 1`
  - no `EXTRA_LANGUAGE`, so the device locale is used
- `isVoiceSearchAvailable`: `SpeechRecognizer.isRecognitionAvailable(context) || voiceSearchIntent("").resolveActivity(context.packageManager) != null`.

- [ ] **Step 4: Run the tests and check that they pass**

Run the same command. Expected: 3 tests PASS.

- [ ] **Step 5: Add the manifest entry and strings**

In `AndroidManifest.xml`, add as a direct child of `<manifest>`:

```xml
<queries>
    <intent><action android:name="android.speech.RecognitionService" /></intent>
    <intent><action android:name="android.speech.action.RECOGNIZE_SPEECH" /></intent>
</queries>
```

In `strings.xml`:

```xml
<string name="voice_search_label">Search by voice</string>
<string name="voice_search_prompt">Say a song, artist, or album</string>
<string name="voice_search_unavailable">Voice search isn\'t available on this device</string>
```

- [ ] **Step 6: Wire `MainActivity` and `MainViewModel`**

- `MainViewModel.onSpokenQuery(text)`: call `navigateTop(AppRoute.Search)` only if `ui.currentRoute != AppRoute.Search`, then call `submitSearch(text)`.
- `MainActivity`:
  - Add `private val voiceLauncher = registerForActivityResult(StartActivityForResult())`, following the `loginLauncher` pattern. On `RESULT_OK`, run `firstSpokenQuery(data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS))?.let(viewModel::onSpokenQuery)`. Any other result does nothing.
  - Add `private fun launchVoiceSearch()`. It calls `voiceLauncher.launch(voiceSearchIntent(getString(R.string.voice_search_prompt)))` inside a `try`. On `ActivityNotFoundException`, it calls `viewModel.showToast(getString(R.string.voice_search_unavailable))`.
  - In `onCreate`, compute `val voiceAvailable = isVoiceSearchAvailable(this)` once. Pass `onRequestVoiceSearch = if (voiceAvailable) ::launchVoiceSearch else null` to all three shells.

- [ ] **Step 7: Add the mic to the search bars**

- `YtmSearchPill`: add a new parameter `onRequestVoiceSearch: (() -> Unit)? = null`, placed before `modifier`. When `query.isEmpty() && onRequestVoiceSearch != null`, show an `IconButton` in the trailing slot where Clear goes today. Match Clear's sizes (32.dp button, 18.dp icon) and use `Icons.Rounded.Mic`, `contentDescription = stringResource(R.string.voice_search_label)`, and tint `YtmTokens.TextDim`.
- `TvSearchBody`: when `ui.searchQuery.isEmpty() && onRequestVoiceSearch != null`, show `TvActionPill(stringResource(R.string.voice_search_label), Icons.Rounded.Mic, accent) { onRequestVoiceSearch() }` in the same trailing slot as "Go".
- Thread the parameter through: `PhoneApp` → `SharedRouteContent` → `SearchScreenBody` → `YtmSearchPill`; `CarBoxApp` → its own pill (line 232) and `SharedRouteContent` (line 281); `TvApp` → `TvSearchBody`.

- [ ] **Step 8: Verify**

Run the Global Constraints checks. Expected: all pass.

Manual checks:
- On a Google Play emulator or phone: tap the mic, say "daft punk". The Search screen shows results, and "daft punk" is first in Recent searches.
- Cancel the recognizer: nothing changes.
- On a TV emulator: the mic pill is focusable with the D-pad and behaves the same way.
- On an AOSP emulator image without Google Play: no mic is shown.

- [ ] **Step 9: Commit**

```bash
git add android/app/src/main android/app/src/test/kotlin/com/ytmrs/android/VoiceSearchLogicTest.kt
git commit -m "Android search: a mic button searches by voice on phone, car and TV"
```

---

### Task 2: TV remote SEARCH key and system search intent (PR B)

**Files:**
- Create: `android/app/src/main/res/xml/searchable.xml`
- Modify: `android/app/src/main/AndroidManifest.xml` (MainActivity filter + meta-data)
- Modify: `android/app/src/main/res/values/strings.xml`
- Modify: `android/app/src/main/kotlin/com/ytmrs/android/MainActivity.kt:177-202` (`dispatchKeyEvent`), plus a new `onNewIntent`

**Interfaces:**
- Consumes: `launchVoiceSearch()`, `isVoiceSearchAvailable`, and `MainViewModel.onSpokenQuery`, all from Task 1.
- Produces: `MainActivity.handleIncomingIntent(intent: Intent?)`, called from `onCreate` (only when `savedInstanceState == null`) and from `onNewIntent`. Task 3 adds a branch to it.

- [ ] **Step 1: Add the manifest entries and `searchable.xml`**

Add to `.MainActivity`:
- the filter `<intent-filter><action android:name="android.intent.action.SEARCH" /></intent-filter>`
- `<meta-data android:name="android.app.searchable" android:resource="@xml/searchable" />`

In `searchable.xml`, set `android:label="@string/app_name"`, `android:hint="@string/search_hint"` and `android:voiceSearchMode="showVoiceSearchButton|launchRecognizer"`.

New string: `<string name="search_hint">Search songs, albums, artists</string>`.

- [ ] **Step 2: Handle the incoming intent**

`handleIncomingIntent`: when `intent?.action == Intent.ACTION_SEARCH`, call `firstSpokenQuery(listOfNotNull(intent.getStringExtra(SearchManager.QUERY)))?.let(viewModel::onSpokenQuery)`.

`override fun onNewIntent(intent: Intent)`: call `super`, then `setIntent(intent)`, then `handleIncomingIntent(intent)`. `singleTop` sends repeat launches here.

- [ ] **Step 3: Handle the SEARCH key**

In `dispatchKeyEvent`, add a case for `KeyEvent.KEYCODE_SEARCH`. On `isDown`:
- if voice is available, call `launchVoiceSearch()`;
- otherwise call `viewModel.navigateTop(AppRoute.Search)`.

Return `true` either way. Keep `voiceAvailable` in a field set in `onCreate` so the key handler can read it.

- [ ] **Step 4: Verify**

Run the Global Constraints checks. Expected: all pass.

Manual checks, on a TV emulator:
- `adb shell input keyevent KEYCODE_SEARCH` opens the recognizer. On a device without one, it opens the Search screen.
- `adb shell am start -a android.intent.action.SEARCH -n com.ytmrs.android/.MainActivity -e query "lofi"` shows results for "lofi". Test both while the app is running and after force-stopping it.

- [ ] **Step 5: Commit**

```bash
git add android/app/src/main
git commit -m "Android TV: the remote's search key and system search open voice search"
```

---

### Task 3: Play-from-search through the activity (PR C, part 1)

**Files:**
- Modify: `android/app/src/main/kotlin/com/ytmrs/android/voice/VoiceSearch.kt`
- Modify: `android/app/src/test/kotlin/com/ytmrs/android/VoiceSearchLogicTest.kt`
- Modify: `android/app/src/main/AndroidManifest.xml`
- Modify: `android/app/src/main/res/values/strings.xml`
- Modify: `android/app/src/main/kotlin/com/ytmrs/android/MainActivity.kt` (`handleIncomingIntent`)
- Modify: `android/app/src/main/kotlin/com/ytmrs/android/ui/MainViewModel.kt` (`playFromVoice`)
- Modify: `android/app/src/main/kotlin/com/ytmrs/android/media/PlaybackService.kt:194-200` (use `homeQuickPicks`)

**Interfaces:**
- Produces, in `VoiceSearch.kt`:
  - `const val VOICE_QUEUE_MAX = 20`
  - `fun pickVoiceQueue(results: FfiSearchResults, max: Int = VOICE_QUEUE_MAX): List<FfiTrack>`
  - `fun homeQuickPicks(home: FfiHomeFeed, max: Int = 25): List<FfiTrack>`. This moves the existing body from `PlaybackService` lines 196-198 unchanged.
- Produces: `MainViewModel.playFromVoice(query: String)`
- Consumes: `handleIncomingIntent` from Task 2.

- [ ] **Step 1: Write the failing tests**

Add a helper: `track(id: String) = FfiTrack(id, "t$id", "a", null, null, null, null, null, false, false, false, false, null)`. Add `results(songs, videos) = FfiSearchResults(songs, videos, emptyList(), emptyList(), emptyList())`.

```kotlin
@Test fun pickVoiceQueue_songsBeforeVideos() =
    assertEquals(listOf("s1", "s2", "v1"),
        pickVoiceQueue(results(listOf(track("s1"), track("s2")), listOf(track("v1")))).map { it.id })
@Test fun pickVoiceQueue_dropsBlankAndDuplicateIds() =
    assertEquals(listOf("s1", "v1"),
        pickVoiceQueue(results(listOf(track("s1"), track("")), listOf(track("s1"), track("v1")))).map { it.id })
@Test fun pickVoiceQueue_capsAtMax() =
    assertEquals(20, pickVoiceQueue(results((1..30).map { track("s$it") }, emptyList())).size)
@Test fun pickVoiceQueue_emptyResults_isEmpty() =
    assertTrue(pickVoiceQueue(results(emptyList(), emptyList())).isEmpty())
```

- [ ] **Step 2: Run the tests and check that they fail**

Run: `.\gradlew.bat :app:testDebugUnitTest --tests "com.ytmrs.android.VoiceSearchLogicTest"`
Expected: `Unresolved reference: pickVoiceQueue`.

- [ ] **Step 3: Implement `pickVoiceQueue` and move `homeQuickPicks`**

- `pickVoiceQueue`: songs, then videos, minus blank ids, `distinctBy { it.id }`, `take(max)`.
- Move `homeQuickPicks` into `VoiceSearch.kt`. Replace the inline code in `PlaybackService`'s `HOME_ID` branch with `home?.let { homeQuickPicks(it) }.orEmpty()`, keeping the existing `.map { it.toBrowseMediaItem() }`.

- [ ] **Step 4: Run the tests and check that they pass**

Expected: 7 tests PASS (3 from Task 1 and 4 new).

- [ ] **Step 5: Add the manifest filter and string**

Add to `.MainActivity`:

```xml
<intent-filter>
    <action android:name="android.media.action.MEDIA_PLAY_FROM_SEARCH" />
    <category android:name="android.intent.category.DEFAULT" />
</intent-filter>
```

New string: `<string name="voice_search_no_results">No results for \u201C%1$s\u201D</string>`.

- [ ] **Step 6: Implement `playFromVoice` and the intent branch**

`handleIncomingIntent`: when `action == MediaStore.INTENT_ACTION_MEDIA_PLAY_FROM_SEARCH`, call `viewModel.playFromVoice(intent.getStringExtra(SearchManager.QUERY).orEmpty())`.

`MainViewModel.playFromVoice(query)`:
- **Blank query, and `playback.value.queue` is not empty:** `player.play()`.
- **Blank query, and the queue is empty:** use `ui.homeFeed`, or else the result of `repository.fetchHome()`. Then call `player.playTracks(homeQuickPicks(feed), 0)`.
- **Otherwise:** run `repository.searchAll(query.trim())`, then `pickVoiceQueue`.
  - If the queue is empty, call `showToast(getApplication<Application>().getString(R.string.voice_search_no_results, query.trim()))` and leave playback alone.
  - If it isn't, call `player.playTracks(queue, 0)`. Do not change the current route.
- A search failure shows the same toast as `submitSearch`'s failure path.

- [ ] **Step 7: Verify**

Run the Global Constraints checks. Expected: all pass.

Manual checks:
- `adb shell am start -a android.media.action.MEDIA_PLAY_FROM_SEARCH -e query "daft punk"`: the first result plays, and the queue holds up to 20 tracks.
- `-e query "zzqqxxnotasong"`: the toast appears and playback continues.
- `-e query ""` with a queue: playback resumes.
- `-e query ""` after force-stopping the app: Home quick picks start.

- [ ] **Step 8: Commit**

```bash
git add android/app/src android/app/src/test/kotlin/com/ytmrs/android/VoiceSearchLogicTest.kt
git commit -m "Android: \"play X\" from the voice assistant searches and starts playback"
```

---

### Task 4: Play-from-search and search results through the media session (PR C, part 2)

**Files:**
- Modify: `android/app/src/main/kotlin/com/ytmrs/android/voice/VoiceSearch.kt` (`HeadlessQueue`)
- Modify: `android/app/src/test/kotlin/com/ytmrs/android/VoiceSearchLogicTest.kt`
- Modify: `android/app/src/main/kotlin/com/ytmrs/android/media/PlaybackService.kt:61-272, 409-423`
- Modify: `android/app/src/main/kotlin/com/ytmrs/android/media/PlayerController.kt:132-135, 205-219, 590-713`

**Interfaces:**
- Produces, in `VoiceSearch.kt`: `class HeadlessQueue(val tracks: List<FfiTrack>, startIndex: Int)` with:
  - `var index: Int` (private set)
  - `val current: FfiTrack?`
  - `fun moveNext(): FfiTrack?` (no wrap: `null` at the end, and `index` stays put)
  - `fun movePrevious(): FfiTrack?` (`null` at 0)
- Produces: `PlaybackService.TransportBridge.onAdoptQueue(tracks: List<FfiTrack>, index: Int)`
- Produces: the companion member `@Volatile var headlessQueue: HeadlessQueue?` (private set), plus `fun takeHeadlessQueue(): HeadlessQueue?`, which returns the queue and clears it.
- Produces: `PlayerController.adoptExternalQueue(tracks: List<FfiTrack>, index: Int)`
- Consumes: `pickVoiceQueue`, `homeQuickPicks` and `VOICE_QUEUE_MAX` from Task 3.

- [ ] **Step 1: Write the failing tests**

```kotlin
@Test fun headlessQueue_clampsStartIndex() {
    assertEquals("b", HeadlessQueue(listOf(track("a"), track("b")), 5).current?.id)
    assertNull(HeadlessQueue(emptyList(), 0).current)
}
@Test fun headlessQueue_moveNext_stopsAtEnd() {
    val q = HeadlessQueue(listOf(track("a"), track("b")), 0)
    assertEquals("b", q.moveNext()?.id)
    assertNull(q.moveNext()); assertEquals("b", q.current?.id)
}
@Test fun headlessQueue_movePrevious_stopsAtStart() {
    val q = HeadlessQueue(listOf(track("a"), track("b")), 0)
    assertNull(q.movePrevious()); assertEquals("a", q.current?.id)
}
```

- [ ] **Step 2: Run the tests and check that they fail**

Expected: `Unresolved reference: HeadlessQueue`.

- [ ] **Step 3: Implement `HeadlessQueue` and run the tests**

Expected: 10 tests PASS.

- [ ] **Step 4: Split `PlayerController.startTrackAt` and add `adoptExternalQueue`**

- Extract lines 591-662 into `private fun beginTrack(track: FfiTrack, initialMode: MediaSourceMode)`. It covers the generation bump, the job cancels, the state reset and `artLyricsJob`.
- `startTrackAt` keeps its behavior: compute `initialMode`, call `beginTrack`, then launch `playJob` as it does today.
- `adoptExternalQueue(tracks, index)`:
  - Set `queue` and `currentIndex` (index clamped), and set `error = null`.
  - Call `beginTrack(track, MediaSourceMode.Song)`.
  - Then overwrite `isBuffering`, `isPlaying` and `durationMs` from the connected `controller` (`playbackState == STATE_BUFFERING`, `isPlaying`, `duration` when > 0). This is needed because no state-change event fires for a song that is already playing.
  - It must not call `setMediaItem`.
- In `transportBridge`, add `override fun onAdoptQueue(tracks: List<FfiTrack>, index: Int) = adoptExternalQueue(tracks, index)`.
- In `init`, inside the controller-connected `onSuccess` and after `addListener`, add `PlaybackService.takeHeadlessQueue()?.let { adoptExternalQueue(it.tracks, it.index) }`.

- [ ] **Step 5: Add a playable-item resolver to `PlaybackService`**

Extract the body of the `onAddMediaItems` map (lines 220-236) into `private suspend fun resolvePlayable(item: MediaItem): MediaItem`. `onAddMediaItems` then calls it, with no change in behavior.

- [ ] **Step 6: Handle play-from-search in `onSetMediaItems`**

In `LibraryCallback`, override `onSetMediaItems(mediaSession, controller, mediaItems, startIndex, startPositionMs): ListenableFuture<MediaItemsWithStartPosition>`.

A search request is exactly one item with `mediaId.isBlank()` and `requestMetadata.searchQuery != null`. Anything else goes to `super`.

For a search request, in `serviceScope`:
- **Build the queue:** if the trimmed query is blank, use `repository.fetchHome().getOrNull()?.let { homeQuickPicks(it) }.orEmpty()`. Otherwise use `repository.searchAll(query).getOrNull()?.let { pickVoiceQueue(it) }.orEmpty()`.
- **Empty queue:** fail the future with `IllegalStateException("no results")`. Current playback is untouched.
- **Otherwise:**
  - Run `resolvePlayable(tracks[0].toBrowseMediaItem())`.
  - Then on the main thread (`mainHandler.post`): if `transportBridge` is non-null, call `transportBridge.onAdoptQueue(tracks, 0)` and set `headlessQueue = null`. If it is null, set `headlessQueue = HeadlessQueue(tracks, 0)`.
  - Complete the future with `MediaItemsWithStartPosition(listOf(item), 0, 0L)`.

- [ ] **Step 7: Make headless next, previous and end-of-track work**

- `dispatchSkipNext` / `dispatchSkipPrevious`: when `transportBridge == null && headlessQueue != null`, call `headlessQueue.moveNext()` (or `movePrevious()`). If that returns a track, call `playHeadless(track)`.
- `private fun playHeadless(track: FfiTrack)`:
  - Run `resolvePlayable(track.toBrowseMediaItem())` in `serviceScope`.
  - Then on main: `player?.setMediaItem(item); player?.prepare(); player?.play()`.
  - If resolving fails, skip to the next track once.
- In `onCreate`, add a `Player.Listener` to `exoPlayer`. When `onPlaybackStateChanged(STATE_ENDED)` fires with `transportBridge == null && headlessQueue != null`, call `dispatchSkipNext()`.

- [ ] **Step 8: Add Android Auto search results**

- Add a field `private var lastSearch: Pair<String, List<FfiTrack>>? = null`.
- `onSearch(session, browser, query, params)`:
  - Launch `pickVoiceQueue(repository.searchAll(query), max = 50)` in `serviceScope`.
  - Store the result in `lastSearch`.
  - Call `session.notifySearchResultChanged(browser, query, list.size, params)`.
  - Return `Futures.immediateFuture(LibraryResult.ofVoid(params))`.
- `onGetSearchResult(session, browser, query, page, pageSize, params)`:
  - Use `lastSearch` if its query matches. Otherwise search again in the same way.
  - Return `LibraryResult.ofItemList(list.drop(page * pageSize).take(pageSize).map { it.toBrowseMediaItem() }, params)`.

- [ ] **Step 9: Verify**

Run the Global Constraints checks. Expected: all pass.

Manual checks:
- **Desktop Head Unit (Android Auto):**
  - "Play daft punk on YT Music" starts the first result. Next goes to result 2.
  - The search screen lists results, and tapping one plays it.
- **Media controller test app** (`android-media-controller` sample), with the app force-stopped:
  - Use `playFromSearch("daft punk")`. The song plays, and Next and end-of-track move through the voice queue.
  - Then open the app. The same song keeps playing without a restart, Now Playing shows it, the queue shows the results, and Next works.
  - Use `playFromSearch("")`. Home quick picks play.

- [ ] **Step 10: Commit**

```bash
git add android/app/src
git commit -m "Android Auto: voice requests and in-car search find and play songs"
```
