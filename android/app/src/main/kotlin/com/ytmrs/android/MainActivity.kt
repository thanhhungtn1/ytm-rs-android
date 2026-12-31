package com.ytmrs.android

import android.Manifest
import android.app.Activity
import android.app.SearchManager
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import android.speech.RecognizerIntent
import android.view.KeyEvent
import androidx.core.content.ContextCompat
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ytmrs.android.auth.WebViewLoginActivity
import com.ytmrs.android.ui.AppRoute
import com.ytmrs.android.ui.DeviceFormFactor
import com.ytmrs.android.ui.MainViewModel
import com.ytmrs.android.ui.RecognizeState
import com.ytmrs.android.ui.VoiceQueryState
import com.ytmrs.android.ui.car.CarBoxApp
import com.ytmrs.android.ui.components.LocalSearchBarBounds
import com.ytmrs.android.ui.components.SearchBarBoundsHolder
import com.ytmrs.android.ui.components.YtmFullscreenVideoOverlay
import com.ytmrs.android.ui.components.YtmRecognizeSongDialog
import com.ytmrs.android.ui.components.YtmVoiceQueryDialog
import com.ytmrs.android.ui.phone.PhoneApp
import com.ytmrs.android.ui.rememberDeviceDisplayProfile
import com.ytmrs.android.ui.theme.KawarpBackdrop
import com.ytmrs.android.ui.theme.YtmTheme
import com.ytmrs.android.ui.theme.YtmTokens
import com.ytmrs.android.ui.tv.TvApp
import com.ytmrs.android.voice.firstSpokenQuery
import com.ytmrs.android.voice.isVoiceSearchAvailable
import com.ytmrs.android.voice.shouldUseOnDeviceVoiceSearch
import com.ytmrs.android.voice.voiceSearchIntent

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()

    private val loginLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val cookie = result.data?.getStringExtra(WebViewLoginActivity.EXTRA_COOKIE).orEmpty()
            if (cookie.isNotBlank()) {
                viewModel.onSignedInCookie(cookie)
            }
        }
    }

    private val voiceLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            firstSpokenQuery(result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS))
                ?.let(viewModel::onSpokenQuery)
        }
    }

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { }

    private val recordAudioPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        val action = pendingRecordAction
        pendingRecordAction = null
        if (granted) {
            when (action) {
                PendingRecordAction.RecognizeSong -> viewModel.recognizeSong()
                PendingRecordAction.VoiceSearch -> viewModel.startVoiceSearch()
                null -> Unit
            }
        } else {
            when (action) {
                PendingRecordAction.RecognizeSong -> viewModel.showToast(getString(R.string.recognize_permission_denied))
                PendingRecordAction.VoiceSearch -> viewModel.showToast(getString(R.string.voice_search_permission_denied))
                null -> Unit
            }
        }
    }

    private enum class PendingRecordAction { RecognizeSong, VoiceSearch }

    private var pendingRecordAction: PendingRecordAction? = null

    private var voiceAvailable = false

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    /** Tapping the mic or the TV Search key starts voice search with the saved engine. */
    private fun requestVoiceSearch() {
        val useOnDevice = shouldUseOnDeviceVoiceSearch(
            viewModel.ui.value.onDeviceVoiceSearch,
            voiceAvailable,
        )
        if (!useOnDevice) {
            launchVoiceSearch(viewModel.ui.value.voiceSearchLanguage)
            return
        }
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            viewModel.startVoiceSearch()
        } else {
            pendingRecordAction = PendingRecordAction.VoiceSearch
            recordAudioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    private fun launchVoiceSearch(languageTag: String?) {
        try {
            val intent = voiceSearchIntent(
                prompt = getString(R.string.voice_search_prompt),
                languageTag = languageTag,
            )
            voiceLauncher.launch(intent)
        } catch (_: ActivityNotFoundException) {
            viewModel.showToast(getString(R.string.voice_search_unavailable))
        }
    }

    private fun requestRecognizeSong() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            viewModel.recognizeSong()
        } else {
            pendingRecordAction = PendingRecordAction.RecognizeSong
            recordAudioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent?.action == Intent.ACTION_SEARCH) {
            firstSpokenQuery(listOfNotNull(intent.getStringExtra(SearchManager.QUERY)))
                ?.let(viewModel::onSpokenQuery)
        } else if (intent?.action == Intent.ACTION_VIEW) {
            intent.dataString?.let(viewModel::openLink)
        }
    }

    /** Picture-in-picture for a playing music video (the player's PiP button, and
     *  leaving the app while a fullscreen video plays). */
    fun enterVideoPip() {
        val playback = viewModel.playback.value
        if (!playback.isShowingVideo) return
        val ratio = playback.videoAspectRatio.takeIf { it > 0f } ?: (16f / 9f)
        val params = android.app.PictureInPictureParams.Builder()
            .setAspectRatio(android.util.Rational((ratio * 1000).toInt().coerceAtLeast(1), 1000))
            .build()
        runCatching { enterPictureInPictureMode(params) }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        val playback = viewModel.playback.value
        if (playback.isShowingVideo && playback.isPlaying && viewModel.ui.value.videoFullscreen) {
            enterVideoPip()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        voiceAvailable = isVoiceSearchAvailable(this)
        val onRequestVoiceSearch: () -> Unit = ::requestVoiceSearch
        val onRequestRecognizeSong: () -> Unit = ::requestRecognizeSong
        // A rotation re-creates the activity with the same intent; the search already ran.
        if (savedInstanceState == null) {
            handleIncomingIntent(intent)
            requestNotificationPermissionIfNeeded()
        }

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
        )

        setContent {
            val ui by viewModel.ui.collectAsStateWithLifecycle()
            val playback by viewModel.playback.collectAsStateWithLifecycle()
            val profile = rememberDeviceDisplayProfile()
            val isTv = profile.formFactor == DeviceFormFactor.Tv

            val targetAccent = viewModel.accentColor()
            val accent by animateColorAsState(
                targetValue = targetAccent,
                // A full-tree accent tween is too expensive on TV; snap instead.
                animationSpec = tween(durationMillis = if (ui.reduceMotion || isTv) 0 else 450),
                label = "ytm_accent",
            )

            LaunchedEffect(playback.isShowingVideo, ui.videoFullscreen) {
                if (!playback.isShowingVideo && ui.videoFullscreen) {
                    viewModel.setVideoFullscreen(false)
                }
            }

            BackHandler(
                enabled = ui.videoFullscreen || ui.nowPlayingOpen || ui.canGoBack || ui.voiceQuery !is VoiceQueryState.Hidden || ui.actionTrack != null,
            ) {
                viewModel.popBack()
            }

            val launchWebViewSignIn = {
                loginLauncher.launch(Intent(this@MainActivity, WebViewLoginActivity::class.java))
            }
            val searchBarBounds = remember { SearchBarBoundsHolder() }
            val focusManager = LocalFocusManager.current
            val keyboard = LocalSoftwareKeyboardController.current

            LaunchedEffect(ui.currentRoute) {
                if (ui.currentRoute != AppRoute.Search && ui.searchFocused) {
                    focusManager.clearFocus(force = true)
                    keyboard?.hide()
                }
            }

            val dismissSearchOnOutsideTap = if (ui.searchFocused) {
                Modifier.pointerInput(searchBarBounds) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        if (searchBarBounds.boundsInRoot.contains(down.position)) return@awaitEachGesture
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Final)
                            if (event.changes.none { it.pressed }) {
                                focusManager.clearFocus(force = true)
                                keyboard?.hide()
                                break
                            }
                        }
                    }
                }
            } else {
                Modifier
            }

            CompositionLocalProvider(LocalSearchBarBounds provides searchBarBounds) {
                YtmTheme(accent = accent, appFont = ui.appFont) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(YtmTokens.Bg)
                            .then(dismissSearchOnOutsideTap),
                    ) {
                    KawarpBackdrop(
                        art = if (ui.ambientLight) playback.art else null,
                        isPlaying = playback.isPlaying && !playback.isShowingVideo,
                        dim = if (ui.nowPlayingOpen) 0.85f else 0.48f,
                        reduceMotion = ui.reduceMotion || !ui.ambientLight,
                        animate = !isTv && ui.ambientLight,
                        modifier = Modifier.fillMaxSize(),
                    )

                    when (profile.formFactor) {
                        DeviceFormFactor.Phone -> PhoneApp(
                            vm = viewModel,
                            ui = ui,
                            playback = playback,
                            accent = accent,
                            onRequestSignIn = launchWebViewSignIn,
                            onRequestVoiceSearch = onRequestVoiceSearch,
                            onRequestRecognizeSong = onRequestRecognizeSong,
                        )
                        DeviceFormFactor.CarBox -> CarBoxApp(
                            vm = viewModel,
                            ui = ui,
                            playback = playback,
                            profile = profile,
                            accent = accent,
                            onRequestSignIn = launchWebViewSignIn,
                            onRequestVoiceSearch = onRequestVoiceSearch,
                            onRequestRecognizeSong = onRequestRecognizeSong,
                        )
                        DeviceFormFactor.Tv -> TvApp(
                            vm = viewModel,
                            ui = ui,
                            playback = playback,
                            accent = accent,
                            onRequestWebViewSignIn = launchWebViewSignIn,
                            onRequestVoiceSearch = onRequestVoiceSearch,
                            onRequestRecognizeSong = onRequestRecognizeSong,
                        )
                    }

                    if (ui.voiceQuery !is VoiceQueryState.Hidden) {
                        YtmVoiceQueryDialog(
                            state = ui.voiceQuery,
                            accent = accent,
                            onConfirm = viewModel::confirmVoiceDownload,
                            onStop = viewModel::stopVoiceListening,
                            onCancel = viewModel::cancelVoiceQuery,
                        )
                    }

                    if (ui.recognize !is RecognizeState.Hidden) {
                        YtmRecognizeSongDialog(
                            state = ui.recognize,
                            playback = playback,
                            accent = accent,
                            onDismiss = viewModel::dismissRecognize,
                            onPlay = { track ->
                                viewModel.player.playTracks(listOf(track), 0)
                                viewModel.dismissRecognize()
                            },
                            onQueue = { track ->
                                viewModel.player.addToQueue(track)
                                viewModel.dismissRecognize()
                            },
                            onSearch = { query ->
                                viewModel.dismissRecognize()
                                viewModel.navigateTop(AppRoute.Search)
                                viewModel.submitSearch(query)
                            },
                        )
                    }

                    if (ui.videoFullscreen && playback.isShowingVideo && profile.formFactor != DeviceFormFactor.Tv) {
                        YtmFullscreenVideoOverlay(
                            vm = viewModel,
                            playback = playback,
                            accent = accent,
                            onDismiss = { viewModel.setVideoFullscreen(false) },
                        )
                    }

                    AnimatedVisibility(
                        visible = ui.toastMessage != null,
                        enter = fadeIn(tween(180)),
                        exit = fadeOut(tween(180)),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .safeDrawingPadding()
                            .padding(top = 12.dp),
                    ) {
                        ui.toastMessage?.let { msg ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(Color(0xE816121C))
                                    .border(1.dp, accent.copy(alpha = 0.5f), RoundedCornerShape(999.dp))
                                    .padding(horizontal = 18.dp, vertical = 10.dp),
                            ) {
                                Text(
                                    text = msg,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = YtmTokens.Text,
                                )
                                ui.toastActionLabel?.let { label ->
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            color = accent,
                                            fontWeight = FontWeight.SemiBold,
                                        ),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(999.dp))
                                            .clickable { viewModel.triggerToastAction() }
                                            .padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
            }
        }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        val isDown = event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0
        when (event.keyCode) {
            KeyEvent.KEYCODE_SEARCH -> {
                if (isDown) requestVoiceSearch()
                return true
            }
            KeyEvent.KEYCODE_MEDIA_NEXT -> {
                if (isDown) viewModel.player.skipNext()
                return true
            }
            KeyEvent.KEYCODE_MEDIA_PREVIOUS -> {
                if (isDown) viewModel.player.skipPrevious()
                return true
            }
            KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> {
                if (isDown) viewModel.player.togglePlayPause()
                return true
            }
            KeyEvent.KEYCODE_MEDIA_PLAY -> {
                if (isDown) viewModel.player.play()
                return true
            }
            KeyEvent.KEYCODE_MEDIA_PAUSE -> {
                if (isDown) viewModel.player.pause()
                return true
            }
        }
        return super.dispatchKeyEvent(event)
    }
}
