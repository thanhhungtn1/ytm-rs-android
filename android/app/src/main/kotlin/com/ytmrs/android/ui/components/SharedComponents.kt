package com.ytmrs.android.ui.components

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import android.content.ContextWrapper
import android.view.SurfaceView
import android.view.TextureView
import android.view.WindowManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.ThumbDown
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.RemoveCircle
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.TextButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.Player
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.ytmrs.android.R
import com.ytmrs.android.media.MediaSourceMode
import com.ytmrs.android.media.PlaybackState
import com.ytmrs.android.media.RepeatMode
import com.ytmrs.android.ui.AppRoute
import com.ytmrs.android.ui.MainViewModel
import com.ytmrs.android.ui.RecognizeState
import com.ytmrs.android.ui.isCurrentSong
import com.ytmrs.android.core.compactCount
import com.ytmrs.android.core.formatUploadDate
import com.ytmrs.android.ui.theme.YtmTokens
import com.ytmrs.android.ui.theme.accentButtonColors
import com.ytmrs.android.ui.theme.accentContentColor
import com.ytmrs.android.ui.theme.accentSurface
import com.ytmrs.android.voice.VoiceLanguageOption
import com.ytmrs.android.voice.initialVoiceLanguagePickerIndex
import com.ytmrs.android.voice.voiceLanguagePickerOptions
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import uniffi.ytm_android_ffi.FfiCard
import uniffi.ytm_android_ffi.FfiChip
import uniffi.ytm_android_ffi.FfiPlaylistExport
import uniffi.ytm_android_ffi.FfiTrack
import kotlin.math.abs
import kotlin.math.sin

fun formatDurationSeconds(secs: UInt?): String {
    val total = secs?.toInt() ?: return ""
    val h = total / 3600
    val m = (total % 3600) / 60
    val s = total % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%d:%02d".format(m, s)
}

fun formatDurationMs(ms: Long): String {
    val totalSec = (ms.coerceAtLeast(0L) / 1000L).toInt()
    val h = totalSec / 3600
    val m = (totalSec % 3600) / 60
    val s = totalSec % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%d:%02d".format(m, s)
}

/** App launcher logo (same treatment as the TV rail icon) for phone/tablet chrome. */
@Composable
fun YtmAppLogo(size: Dp, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(size / 4f))
            .background(Color.Black),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(R.mipmap.ic_launcher_foreground),
            contentDescription = "Music",
            modifier = Modifier.fillMaxSize(),
        )
    }
}

/** Logo + "Music" brand shown in place of the old plain "YT Music" header text. */
@Composable
fun YtmAppBrandRow(modifier: Modifier = Modifier) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        YtmAppLogo(size = 32.dp)
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = "Music",
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            maxLines = 1,
        )
    }
}

/**
 * Seekable timeline for the sticky (mini/floating) now-playing bar. Keeps a thin
 * 3dp track and 10dp thumb so it fits compact bars, while the 48dp layout gives
 * a comfortable touch target and TalkBack's progress/setProgress semantics; the
 * elapsed/total time is announced as state.
 */
@Composable
fun YtmSeekTimelineStrip(
    positionMsFlow: kotlinx.coroutines.flow.StateFlow<Long>,
    durationMs: Long,
    accent: Color,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val positionMs by positionMsFlow.collectAsStateWithLifecycle()
    val dur = durationMs.coerceAtLeast(1L)
    var scrubFraction by remember { mutableStateOf<Float?>(null) }
    val liveFraction = (positionMs.toFloat() / dur.toFloat()).coerceIn(0f, 1f)
    val fraction = scrubFraction ?: liveFraction
    val surface = accentSurface(accent)
    val shownMs = (fraction * dur).toLong()
    val scrubbing = scrubFraction != null
    var widthPx by remember { mutableFloatStateOf(1f) }
    fun fractionAt(x: Float): Float =
        if (widthPx > 0f) (x / widthPx).coerceIn(0f, 1f) else 0f
    fun commit(fractionToSeek: Float) {
        scrubFraction = null
        onSeek((fractionToSeek.coerceIn(0f, 1f) * dur).toLong())
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .onSizeChanged { widthPx = it.width.toFloat() }
            .semantics {
                progressBarRangeInfo = ProgressBarRangeInfo(fraction, 0f..1f)
                setProgress { target ->
                    commit(target)
                    true
                }
                stateDescription = "${formatDurationMs(shownMs)} of ${formatDurationMs(durationMs.coerceAtLeast(0L))}"
            }
            .pointerInput(dur) {
                detectTapGestures { offset -> commit(fractionAt(offset.x)) }
            }
            .pointerInput(dur) {
                detectHorizontalDragGestures(
                    onDragStart = { offset -> scrubFraction = fractionAt(offset.x) },
                    onDragEnd = { scrubFraction?.let { commit(it) } },
                    onDragCancel = { scrubFraction = null },
                ) { change, _ ->
                    change.consume()
                    scrubFraction = fractionAt(change.position.x)
                }
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        Canvas(modifier = Modifier.fillMaxWidth().height(18.dp)) {
            val centerY = size.height / 2f
            val trackHeight = 3.dp.toPx()
            val trackRadius = trackHeight / 2f
            val thumbRadius = (if (scrubbing) 6.dp else 5.dp).toPx()
            val usableWidth = (size.width - thumbRadius * 2f).coerceAtLeast(0f)
            val thumbX = thumbRadius + usableWidth * fraction
            drawRoundRect(
                color = Color.White.copy(alpha = 0.18f),
                topLeft = Offset(0f, centerY - trackRadius),
                size = Size(size.width, trackHeight),
                cornerRadius = CornerRadius(trackRadius, trackRadius),
            )
            drawRoundRect(
                color = surface.container,
                topLeft = Offset(0f, centerY - trackRadius),
                size = Size(thumbX, trackHeight),
                cornerRadius = CornerRadius(trackRadius, trackRadius),
            )
            drawCircle(
                color = surface.container,
                radius = thumbRadius,
                center = Offset(thumbX, centerY),
            )
        }
    }
}

/** Side-menu body used as the bring-up drawer inside full-screen Now Playing (non-TV). */
@Composable
fun YtmSideMenuContent(
    current: AppRoute,
    accent: Color,
    accountLabel: String,
    onNavigate: (AppRoute) -> Unit,
    modifier: Modifier = Modifier,
) {
    val items = listOf(
        Triple(AppRoute.Home, "Home", Icons.Rounded.Home),
        Triple(AppRoute.Explore, "Explore", Icons.Rounded.Explore),
        Triple(AppRoute.Library, "Library", Icons.Rounded.LibraryMusic),
        Triple(AppRoute.Search, "Search", Icons.Rounded.Search),
        Triple(AppRoute.Settings, accountLabel, Icons.Rounded.Settings),
    )
    Column(
        modifier = modifier
            .width(248.dp)
            .fillMaxSize()
            .background(Color(0xFF17131F))
            .selectableGroup()
            .padding(horizontal = 12.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        YtmAppBrandRow(modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp))
        Spacer(modifier = Modifier.height(8.dp))
        items.forEach { (route, label, icon) ->
            val selected = current == route
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clip(YtmTokens.CardShape)
                    .background(if (selected) Color.White.copy(alpha = 0.12f) else Color.Transparent)
                    .selectable(selected = selected, role = Role.Tab) { onNavigate(route) }
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (selected) {
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .height(22.dp)
                            .clip(CircleShape)
                            .background(accent),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) YtmTokens.Text else YtmTokens.TextDim,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleMedium.copy(
                        color = if (selected) YtmTokens.Text else YtmTokens.TextDim,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
fun YtmMediaCard(
    card: FfiCard,
    cardWidth: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = if (card.isRound) CircleShape else YtmTokens.CardShape
    Column(
        modifier = modifier
            .width(cardWidth)
            .clip(YtmTokens.CardShape)
            .clickable(onClick = onClick)
            .padding(4.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(shape)
                .background(YtmTokens.GlassPanel),
        ) {
            AsyncImage(
                model = card.thumbUrl,
                contentDescription = card.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            if (card.explicit) {
                ExplicitBadge(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(6.dp),
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = card.title,
            style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (card.subtitle.isNotBlank()) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = card.subtitle,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * A track's credited artists as tappable names (desktop #944): linked ones open the
 * artist, unlinked ones go to [onArtistClick] with a null id so the caller can resolve
 * them from the song's own credits. Separators stay plain text.
 */
@Composable
private fun ArtistCreditText(
    track: FfiTrack,
    onArtistClick: (String, String?) -> Unit,
) {
    val annotated = remember(track.artistsDetail) {
        buildAnnotatedString {
            track.artistsDetail.forEachIndexed { idx, link ->
                if (idx > 0) append(", ")
                val tag = pushStringAnnotation(tag = "artist", annotation = idx.toString())
                withStyle(
                    SpanStyle(
                        color = if (link.id != null) YtmTokens.Text else YtmTokens.TextDim,
                        textDecoration = if (link.id != null) androidx.compose.ui.text.style.TextDecoration.Underline else null,
                    ),
                ) {
                    append(link.name)
                }
                pop(tag)
            }
        }
    }
    var layout by remember { mutableStateOf<androidx.compose.ui.text.TextLayoutResult?>(null) }
    Text(
        text = annotated,
        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        onTextLayout = { layout = it },
        modifier = Modifier.pointerInput(annotated) {
            detectTapGestures { offset ->
                val result = layout ?: return@detectTapGestures
                val position = result.getOffsetForPosition(offset)
                annotated.getStringAnnotations(tag = "artist", start = position, end = position).firstOrNull()?.let { hit ->
                    val link = track.artistsDetail.getOrNull(hit.item.toIntOrNull() ?: -1) ?: return@detectTapGestures
                    onArtistClick(link.name, link.id)
                }
            }
        },
    )
}

/**
 * A description with Wikipedia's closing credit as its own line of working links
 * (desktop #811): "From Wikipedia" opens the article, the license name the license.
 * Long bodies start cut to eight lines behind a More/Less toggle.
 */
@Composable
fun NewPlaylistDialog(
    accent: Color,
    onDismiss: () -> Unit,
    onCreate: (String) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(YtmTokens.PanelShape)
                .background(Color(0xF515121A))
                .border(1.dp, YtmTokens.GlassBorder, YtmTokens.PanelShape)
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "New playlist",
                style = MaterialTheme.typography.titleMedium,
                color = YtmTokens.Text,
                fontWeight = FontWeight.Bold,
            )
            androidx.compose.material3.OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(
                horizontalArrangement = Arrangement.End,
                modifier = Modifier.fillMaxWidth(),
            ) {
                androidx.compose.material3.TextButton(onClick = onDismiss) {
                    Text("Cancel", color = YtmTokens.TextDim)
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = { onCreate(name) },
                    enabled = name.isNotBlank(),
                    colors = accentButtonColors(accent),
                ) {
                    Text("Create")
                }
            }
        }
    }
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun WikiCreditText(
    text: String,
    modifier: Modifier = Modifier,
    bodyStyle: androidx.compose.ui.text.TextStyle = MaterialTheme.typography.bodyMedium,
) {
    val (body, credit) = remember(text) { com.ytmrs.android.core.splitCredit(text) }
    val context = LocalContext.current
    var expanded by remember(text) { mutableStateOf(false) }
    val long = body.length > 600
    Column(modifier = modifier) {
        androidx.compose.foundation.text.selection.SelectionContainer {
            Text(
                text = body,
                style = bodyStyle.copy(color = YtmTokens.TextDim),
                maxLines = if (expanded || !long) Int.MAX_VALUE else 8,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (long) {
            Text(
                text = if (expanded) "Less" else "More",
                style = MaterialTheme.typography.labelMedium.copy(color = YtmTokens.Text),
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 6.dp, vertical = 4.dp),
            )
        }
        if (credit.isNotEmpty()) {
            androidx.compose.foundation.layout.FlowRow(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(top = 6.dp),
            ) {
                for (part in credit.filter { it.words.isNotEmpty() }) {
                    val url = part.url
                    Text(
                        text = part.words,
                        style = MaterialTheme.typography.bodySmall.copy(color = YtmTokens.TextDim),
                        textDecoration = if (url != null) androidx.compose.ui.text.style.TextDecoration.Underline else null,
                        modifier = if (url != null) {
                            Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable {
                                    runCatching {
                                        context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url)))
                                    }
                                }
                                .padding(horizontal = 2.dp, vertical = 2.dp)
                        } else {
                            Modifier.padding(horizontal = 2.dp, vertical = 2.dp)
                        },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun YtmTrackRow(
    track: FfiTrack,
    isPlayingThis: Boolean,
    accent: Color,
    rowColor: Color = Color.Transparent,
    minHeight: Dp = 60.dp,
    indexNumber: Int? = null,
    onClick: () -> Unit,
    onMoreClick: () -> Unit,
    modifier: Modifier = Modifier,
    /** Tapping a credited artist: (name, linked profile id or null when unlinked). */
    onArtistClick: ((String, String?) -> Unit)? = null,
    downloaded: Boolean = false,
    rating: uniffi.ytm_android_ffi.FfiSongRating? = null,
    dimDisliked: Boolean = false,
) {
    val bg by animateColorAsState(
        targetValue = if (isPlayingThis) accent.copy(alpha = 0.16f) else rowColor,
        animationSpec = tween(180),
        label = "rowBg",
    )
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(YtmTokens.CardShape)
            .background(bg)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onMoreClick,
            )
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (indexNumber != null) {
            Box(
                modifier = Modifier.width(28.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (isPlayingThis) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(18.dp),
                    )
                } else {
                    Text(
                        text = indexNumber.toString(),
                        style = MaterialTheme.typography.labelMedium.copy(color = YtmTokens.TextDim),
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
        }

        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(YtmTokens.ThumbShape)
                .background(YtmTokens.GlassPanel),
            contentAlignment = Alignment.Center,
        ) {
            AsyncImage(
                model = track.thumbUrl,
                contentDescription = track.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            if (isPlayingThis && indexNumber == null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.48f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 15.sp,
                        color = if (isPlayingThis) accent else if (dimDisliked && rating == uniffi.ytm_android_ffi.FfiSongRating.DISLIKE) YtmTokens.TextFaint else YtmTokens.Text,
                        fontWeight = if (isPlayingThis) FontWeight.SemiBold else FontWeight.Medium,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (track.explicit) {
                    Spacer(modifier = Modifier.width(6.dp))
                    ExplicitBadge()
                }
            }
            if (track.artists.isNotBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                if (onArtistClick != null && track.artistsDetail.isNotEmpty()) {
                    ArtistCreditText(
                        track = track,
                        onArtistClick = onArtistClick,
                    )
                } else {
                    Text(
                        text = track.artists,
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        if (downloaded) {
            Icon(
                Icons.Rounded.Download,
                contentDescription = "Downloaded",
                tint = YtmTokens.TextFaint,
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
        }
        if (rating != null && rating != uniffi.ytm_android_ffi.FfiSongRating.INDIFFERENT) {
            Icon(
                if (rating == uniffi.ytm_android_ffi.FfiSongRating.LIKE) Icons.Rounded.Favorite else Icons.Rounded.ThumbDown,
                contentDescription = if (rating == uniffi.ytm_android_ffi.FfiSongRating.LIKE) "Liked" else "Disliked",
                tint = if (rating == uniffi.ytm_android_ffi.FfiSongRating.LIKE) accent else YtmTokens.TextFaint,
                modifier = Modifier.size(15.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
        }
        val durText = formatDurationSeconds(track.durationSecs)
        if (durText.isNotEmpty()) {
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = durText,
                style = MaterialTheme.typography.labelMedium,
            )
        }

        IconButton(
            onClick = onMoreClick,
            modifier = Modifier.size(44.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.MoreVert,
                contentDescription = "Track options",
                tint = YtmTokens.TextDim,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
fun ExplicitBadge(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(3.dp))
            .background(YtmTokens.TextDim.copy(alpha = 0.24f))
            .padding(horizontal = 4.dp, vertical = 1.dp),
    ) {
        Text(
            text = "E",
            style = MaterialTheme.typography.labelMedium.copy(
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = YtmTokens.Text,
            ),
        )
    }
}

@Composable
fun YtmMoodChipsRow(
    chips: List<FfiChip>,
    accent: Color,
    onChipClick: (FfiChip) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (chips.isEmpty()) return
    LazyRow(
        modifier = modifier.fillMaxWidth().selectableGroup(),
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(chips) { chip ->
            val bg = if (chip.selected) YtmTokens.Text else YtmTokens.GlassBar
            val fg = if (chip.selected) YtmTokens.Bg else YtmTokens.Text
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(18.dp))
                    .background(bg)
                    .border(
                        1.dp,
                        if (chip.selected) accent else YtmTokens.GlassBorder,
                        RoundedCornerShape(18.dp),
                    )
                    .selectable(selected = chip.selected, role = Role.Tab) { onChipClick(chip) }
                    .padding(horizontal = 14.dp, vertical = 8.dp),
            ) {
                Text(
                    text = chip.title,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = fg,
                        fontWeight = FontWeight.Medium,
                    ),
                )
            }
        }
    }
}

class SearchBarBoundsHolder {
    var boundsInRoot: Rect = Rect.Zero
}

val LocalSearchBarBounds = staticCompositionLocalOf<SearchBarBoundsHolder?> { null }

@Composable
fun YtmSearchPill(
    query: String,
    onQueryChange: (String) -> Unit,
    onSubmit: () -> Unit,
    accent: Color,
    placeholder: String = "Search songs, albums, artists...",
    onFocusChanged: ((Boolean) -> Unit)? = null,
    onRequestVoiceSearch: (() -> Unit)? = null,
    onRequestRecognizeSong: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val boundsHolder = LocalSearchBarBounds.current
    val doSubmit = {
        focusManager.clearFocus(force = true)
        keyboard?.hide()
        onSubmit()
    }

    DisposableEffect(boundsHolder) {
        onDispose { boundsHolder?.boundsInRoot = Rect.Zero }
    }

    Row(
        modifier = modifier
            .onGloballyPositioned { boundsHolder?.boundsInRoot = it.boundsInRoot() }
            .height(52.dp)
            .clip(YtmTokens.SearchPillShape)
            .background(YtmTokens.GlassBar)
            .border(1.dp, YtmTokens.GlassBorder, YtmTokens.SearchPillShape)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Rounded.Search,
            contentDescription = "Search",
            tint = YtmTokens.TextDim,
            modifier = Modifier
                .size(20.dp)
                .clickable(enabled = query.isNotBlank(), onClick = doSubmit),
        )
        Spacer(modifier = Modifier.width(10.dp))
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (query.isEmpty()) {
                Text(
                    text = placeholder,
                    style = MaterialTheme.typography.bodyMedium.copy(color = YtmTokens.TextFaint),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = YtmTokens.Text),
                cursorBrush = SolidColor(accent),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(
                    onSearch = { doSubmit() },
                    onDone = { doSubmit() },
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { onFocusChanged?.invoke(it.isFocused) },
            )
        }
        if (query.isNotEmpty()) {
            IconButton(
                onClick = { onQueryChange("") },
                modifier = Modifier.size(40.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Clear",
                    tint = YtmTokens.TextDim,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        if (onRequestRecognizeSong != null) {
            IconButton(
                onClick = {
                    focusManager.clearFocus(force = true)
                    keyboard?.hide()
                    onRequestRecognizeSong()
                },
                modifier = Modifier.size(40.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Headphones,
                    contentDescription = stringResource(R.string.recognize_song_label),
                    tint = YtmTokens.TextDim,
                    modifier = Modifier.size(21.dp),
                )
            }
        }
        if (onRequestVoiceSearch != null) {
            // The mic is the primary voice entry point — on the car head unit it's
            // used while driving — so it gets a full 48dp accent-filled target
            // with a large icon instead of a small dim glyph in the pill.
            Spacer(modifier = Modifier.width(4.dp))
            IconButton(
                onClick = {
                    focusManager.clearFocus(force = true)
                    keyboard?.hide()
                    onRequestVoiceSearch()
                },
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(accentSurface(accent).container),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Mic,
                    contentDescription = stringResource(R.string.voice_search_label),
                    tint = accentContentColor(accent),
                    modifier = Modifier.size(24.dp),
                )
            }
        }
    }
}

/**
 * One Moods & genres group (desktop `mood_grid`): its heading, then its categories as
 * buttons in as many columns as fit, each with its own colour stripe down the left edge.
 */
@Composable
fun MoodGroupSection(
    group: uniffi.ytm_android_ffi.FfiMoodGroup,
    onMoodClick: (uniffi.ytm_android_ffi.FfiMood) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = group.title,
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
        Spacer(modifier = Modifier.height(10.dp))
        androidx.compose.foundation.layout.BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
        ) {
            val cols = when {
                maxWidth >= 560.dp -> 4
                maxWidth >= 420.dp -> 3
                else -> 2
            }
            val gap = 10.dp
            val buttonWidth = (maxWidth - gap * (cols - 1)) / cols
            Column(verticalArrangement = Arrangement.spacedBy(gap)) {
                group.moods.chunked(cols).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                        row.forEach { mood ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .width(buttonWidth)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color.White.copy(alpha = 0.06f))
                                    .clickable { onMoodClick(mood) },
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(6.dp)
                                        .fillMaxHeight()
                                        .background(Color(mood.colorArgb.toLong())),
                                )
                                Text(
                                    text = mood.title,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = YtmTokens.Text,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(start = 12.dp, end = 8.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun YtmTrackActionSheet(
    track: FfiTrack,
    accent: Color,
    onDismiss: () -> Unit,
    onPlayNow: () -> Unit,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    onStartRadio: () -> Unit,
    onOpenAlbum: ((String, String) -> Unit)? = null,
    onOpenArtist: ((String, String) -> Unit)? = null,
    vm: com.ytmrs.android.ui.MainViewModel? = null,
    playlistId: String? = null,
    setId: String? = null,
    beforeSetId: String? = null,
    afterSetId: String? = null,
) {
    var showAddToPlaylist by remember(track.id) { mutableStateOf(false) }
    var showCredits by remember(track.id) { mutableStateOf(false) }
    var songSaved by remember(track.id) { mutableStateOf<Boolean?>(null) }
    var speedPinned by remember(track.id) { mutableStateOf<Boolean?>(null) }
    var downloadState by remember(track.id) { mutableStateOf<String?>(null) }
    val sheetContext = LocalContext.current
    LaunchedEffect(track.id, vm) {
        if (vm == null) return@LaunchedEffect
        vm.repository.fetchSongSaved(track.id).onSuccess { saved -> songSaved = saved }
        vm.repository.fetchSpeedDialPinned("song", track.id).onSuccess { pinned -> speedPinned = pinned }
        val store = vm.player.downloadsStore()
        downloadState = when {
            store.isCompleted(track.id) -> "done"
            store.contains(track.id) -> "pending"
            else -> null
        }
    }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF1A1622),
        contentColor = YtmTokens.Text,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AsyncImage(
                    model = track.thumbUrl,
                    contentDescription = track.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(52.dp)
                        .clip(YtmTokens.ThumbShape)
                        .background(YtmTokens.GlassBar),
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = track.artists,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            // Primary action stays pinned above the grouped sections.
            SheetActionRow(
                Icons.Rounded.PlayArrow,
                "Play now",
                accentContentColor(accent),
                container = accentSurface(accent).container,
            ) {
                onPlayNow(); onDismiss()
            }

            SheetSection("Playback") {
                SheetActionRow(Icons.Rounded.PlaylistPlay, "Play next", YtmTokens.Text) {
                    onPlayNext(); onDismiss()
                }
                SheetActionRow(Icons.Rounded.PlaylistAdd, "Add to queue", YtmTokens.Text) {
                    onAddToQueue(); onDismiss()
                }
                SheetActionRow(Icons.Rounded.Radio, "Start radio", YtmTokens.Text) {
                    onStartRadio(); onDismiss()
                }
            }

            val albumId = track.albumId
            val albumName = track.album
            val artistId = track.artistId
            val openAlbum = onOpenAlbum
            val albumTarget = if (!albumId.isNullOrBlank() && !albumName.isNullOrBlank()) albumId to albumName else null
            val openArtist = onOpenArtist
            val artistTarget = if (!artistId.isNullOrBlank()) artistId to track.artists else null
            if ((albumTarget != null && openAlbum != null) || (artistTarget != null && openArtist != null)) {
                SheetSection("Go to") {
                    if (albumTarget != null && openAlbum != null) {
                        SheetActionRow(Icons.Rounded.Album, "Go to album", YtmTokens.Text) {
                            openAlbum(albumTarget.first, albumTarget.second); onDismiss()
                        }
                    }
                    if (artistTarget != null && openArtist != null) {
                        SheetActionRow(Icons.Rounded.Person, "Go to artist", YtmTokens.Text) {
                            openArtist(artistTarget.first, artistTarget.second); onDismiss()
                        }
                    }
                }
            }

            if (vm != null) {
                SheetSection("Library") {
                    SheetActionRow(Icons.Rounded.PlaylistAdd, "Add to playlist", YtmTokens.Text) {
                        showAddToPlaylist = true
                    }
                    if (songSaved != null) {
                        SheetActionRow(
                            if (songSaved == true) Icons.Rounded.CheckCircle else Icons.Rounded.AddCircle,
                            if (songSaved == true) "Saved to library" else "Save to library",
                            YtmTokens.Text,
                        ) {
                            vm.saveSongToggle(track, songSaved != true) { saved -> songSaved = saved }
                        }
                    }
                    if (speedPinned != null) {
                        SheetActionRow(
                            Icons.Rounded.PushPin,
                            if (speedPinned == true) "Unpin from Speed dial" else "Pin to Speed dial",
                            YtmTokens.Text,
                        ) {
                            val nowPinned = speedPinned != true
                            vm.setSpeedDial("song", track.id, nowPinned)
                            speedPinned = nowPinned
                        }
                    }
                    SheetActionRow(
                        Icons.Rounded.Download,
                        when (downloadState) {
                            "done" -> "Remove download"
                            "pending" -> "Downloading… (tap to cancel)"
                            else -> "Download"
                        },
                        YtmTokens.Text,
                    ) {
                        if (downloadState != null) {
                            vm.player.setTrackDownloaded(track, downloaded = false)
                            downloadState = null
                        } else if (vm.player.setTrackDownloaded(track, downloaded = true)) {
                            downloadState = "pending"
                        } else {
                            vm.showToast("Downloads are off on mobile data — turn it on in Settings › Advanced › Downloads")
                        }
                    }
                    val sheetUi by vm.ui.collectAsStateWithLifecycle()
                    val isHidden = track.id in sheetUi.hiddenSongs
                    SheetActionRow(
                        if (isHidden) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                        if (isHidden) "Unhide song" else "Hide song",
                        YtmTokens.Text,
                    ) {
                        vm.toggleHideSong(track)
                        onDismiss()
                    }
                }

                SheetSection("Share & info") {
                    SheetActionRow(Icons.Rounded.Info, "Song credits", YtmTokens.Text) {
                        showCredits = true
                    }
                    SheetActionRow(Icons.Rounded.Share, "Share", YtmTokens.Text) {
                        val link = vm.songLink(track.id)
                        runCatching {
                            sheetContext.startActivity(
                                Intent.createChooser(
                                    Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, link)
                                    },
                                    "Share",
                                ),
                            )
                        }
                        onDismiss()
                    }
                }

                if (playlistId != null && playlistId != "uploads" && setId != null) {
                    SheetSection("In this playlist") {
                        SheetActionRow(Icons.Rounded.KeyboardArrowUp, "Move up", YtmTokens.Text) {
                            vm.moveTrackInPlaylist(playlistId, setId, beforeSetId)
                            onDismiss()
                        }
                        SheetActionRow(Icons.Rounded.KeyboardArrowDown, "Move down", YtmTokens.Text) {
                            vm.moveTrackInPlaylist(playlistId, setId, afterSetId)
                            onDismiss()
                        }
                        SheetActionRow(Icons.Rounded.RemoveCircle, "Remove from this playlist", Color(0xFFFF6B6B)) {
                            vm.removeFromPlaylistAction(playlistId, track, setId)
                            onDismiss()
                        }
                    }
                }
                if (playlistId == "uploads") {
                    SheetSection("Danger zone") {
                        SheetActionRow(Icons.Rounded.Delete, "Delete upload", Color(0xFFFF6B6B)) {
                            vm.deleteUpload(track)
                            onDismiss()
                        }
                    }
                }
            }
        }
    }
    if (vm != null && showAddToPlaylist) {
        AddToPlaylistSheet(
            vm = vm,
            track = track,
            onDismiss = { showAddToPlaylist = false },
        )
    }
    if (vm != null && showCredits) {
        SongCreditsDialog(
            vm = vm,
            track = track,
            onDismiss = { showCredits = false },
        )
    }
}

/**
 * Add this song to playlists, desktop-style: check as many as wanted, then Done applies
 * (adds the newly checked, removes the newly unchecked) (#894). A new playlist can be
 * made from the top row.
 */
@Composable
fun AddToPlaylistSheet(
    vm: com.ytmrs.android.ui.MainViewModel,
    track: FfiTrack,
    onDismiss: () -> Unit,
) {
    val uiState by vm.ui.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var checked by remember(track.id) { mutableStateOf<Set<String>?>(null) }
    var initialChecked by remember(track.id) { mutableStateOf<Set<String>>(emptySet()) }
    var applying by remember { mutableStateOf(false) }
    LaunchedEffect(track.id) {
        vm.loadLibrary()
        vm.repository.fetchPlaylistsWith(track.id).onSuccess { ids ->
            checked = ids.toSet()
            initialChecked = ids.toSet()
        }
    }
    val playlists = uiState.library?.playlists.orEmpty()
    var showNewPlaylist by remember { mutableStateOf(false) }
    if (showNewPlaylist) {
        NewPlaylistDialog(
            accent = YtmTokens.AccentDefault,
            onDismiss = { showNewPlaylist = false },
            onCreate = { name ->
                showNewPlaylist = false
                vm.createPlaylistWithSong(name, track.id)
                onDismiss()
            },
        )
    }
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(YtmTokens.PanelShape)
                .background(Color(0xF515121A))
                .border(1.dp, YtmTokens.GlassBorder, YtmTokens.PanelShape)
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("Add to playlist", style = MaterialTheme.typography.titleMedium, color = YtmTokens.Text, fontWeight = FontWeight.Bold)
            Text(track.title, style = MaterialTheme.typography.bodySmall, color = YtmTokens.TextDim, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (!uiState.account.signedIn) {
                Text("Sign in to use playlists.", style = MaterialTheme.typography.bodyMedium, color = YtmTokens.TextDim)
            } else if (checked == null) {
                // (loading row below)
            }
            if (uiState.account.signedIn) {
                OutlinedButton(onClick = { showNewPlaylist = true }) {
                    Icon(Icons.Rounded.Add, null, tint = YtmTokens.Text, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("New playlist", color = YtmTokens.Text)
                }
            }
            if (!uiState.account.signedIn) {
                // signed-out note above already explains
            } else if (checked == null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), color = YtmTokens.TextDim)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("Loading your playlists…", style = MaterialTheme.typography.bodySmall, color = YtmTokens.TextDim)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    items(playlists, key = { it.targetId }) { card ->
                        val isChecked = card.targetId in checked.orEmpty()
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(YtmTokens.CardShape)
                                .background(Color.White.copy(alpha = 0.05f))
                                .clickable {
                                    val now = checked.orEmpty()
                                    checked = if (isChecked) now - card.targetId else now + card.targetId
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                        ) {
                            Checkbox(checked = isChecked, onCheckedChange = { on ->
                                val now = checked.orEmpty()
                                checked = if (on) now + card.targetId else now - card.targetId
                            })
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(card.title, style = MaterialTheme.typography.bodyLarge, color = YtmTokens.Text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onDismiss) { Text("Cancel", color = YtmTokens.TextDim) }
                Button(
                    enabled = uiState.account.signedIn && checked != null && !applying,
                    onClick = {
                        val nowChecked = checked ?: return@Button
                        applying = true
                        scope.launch {
                            // Apply on Done (desktop #894): add the newly checked,
                            // remove the newly unchecked (resolving each set id).
                            for (playlistId in nowChecked - initialChecked) {
                                vm.repository.addToPlaylist(playlistId, listOf(track.id), "skip")
                            }
                            for (playlistId in initialChecked - nowChecked) {
                                vm.repository.fetchCollection(playlistId, isAlbum = false).onSuccess { col ->
                                    val idx = col.tracks.indexOfFirst { it.id == track.id }
                                    if (idx >= 0) {
                                        vm.repository.removeFromPlaylist(
                                            playlistId,
                                            listOf(track.id),
                                            listOf(col.setIds.getOrNull(idx)),
                                        )
                                    }
                                }
                            }
                            vm.showToast("Playlists updated")
                            vm.loadLibrary()
                            onDismiss()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = YtmTokens.Text, contentColor = Color.Black),
                ) {
                    Text(if (applying) "Applying…" else "Done")
                }
            }
        }
    }
}

/** A song's credits ("View song credits"), as YouTube Music lists them. */
@Composable
fun SongCreditsDialog(
    vm: com.ytmrs.android.ui.MainViewModel,
    track: FfiTrack,
    onDismiss: () -> Unit,
) {
    val uiState by vm.ui.collectAsStateWithLifecycle()
    val playback by vm.player.state.collectAsStateWithLifecycle()
    var credits by remember(track.id) { mutableStateOf<List<uniffi.ytm_android_ffi.FfiCredit>?>(null) }
    var failed by remember(track.id) { mutableStateOf(false) }
    var uploadDate by remember(track.id) { mutableStateOf<Long?>(null) }
    var plays by remember(track.id) { mutableStateOf<ULong?>(null) }
    LaunchedEffect(track.id) {
        vm.repository.fetchSongCredits(track.id).fold(
            onSuccess = { credits = it },
            onFailure = { failed = true },
        )
    }
    LaunchedEffect(track.id) {
        vm.repository.fetchUploadDate(track.id).onSuccess { uploadDate = it }
        vm.repository.fetchSongPlays(track).onSuccess { plays = it }
    }
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(YtmTokens.PanelShape)
                .background(Color(0xF515121A))
                .border(1.dp, YtmTokens.GlassBorder, YtmTokens.PanelShape)
                .padding(18.dp)
                .heightIn(max = 420.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("Song credits", style = MaterialTheme.typography.titleMedium, color = YtmTokens.Text, fontWeight = FontWeight.Bold)
            Text(
                "${track.title} — ${track.artists}",
                style = MaterialTheme.typography.bodySmall, color = YtmTokens.TextDim, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            if (track.id == playback.currentTrack?.id) {
                playback.audioFormatLabel?.let { fmt ->
                    Column {
                        Text("Audio", style = MaterialTheme.typography.labelMedium, color = YtmTokens.TextFaint)
                        Text(fmt, style = MaterialTheme.typography.bodyLarge, color = YtmTokens.Text)
                    }
                }
                playback.activeSourceName?.let { srcName ->
                    if (playback.audioFormatLabel?.contains(srcName) != true) {
                        Column {
                            Text("Source", style = MaterialTheme.typography.labelMedium, color = YtmTokens.TextFaint)
                            Text(srcName, style = MaterialTheme.typography.bodyLarge, color = YtmTokens.Text)
                        }
                    }
                }
                playback.publicLikeCount?.let { likes ->
                    Column {
                        Text("Likes", style = MaterialTheme.typography.labelMedium, color = YtmTokens.TextFaint)
                        Text(
                            "${compactCount(likes, uiState.contentLanguage)} likes",
                            style = MaterialTheme.typography.bodyLarge,
                            color = YtmTokens.Text,
                        )
                    }
                }
            }
            plays?.let { count ->
                Column {
                    Text("Plays", style = MaterialTheme.typography.labelMedium, color = YtmTokens.TextFaint)
                    Text(
                        "${compactCount(count, uiState.contentLanguage)} plays",
                        style = MaterialTheme.typography.bodyLarge,
                        color = YtmTokens.Text,
                    )
                }
            }
            uploadDate?.let { day ->
                Column {
                    Text("Upload date", style = MaterialTheme.typography.labelMedium, color = YtmTokens.TextFaint)
                    Text(
                        formatUploadDate(day),
                        style = MaterialTheme.typography.bodyLarge,
                        color = YtmTokens.Text,
                    )
                }
            }
            when {
                credits == null && !failed -> Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), color = YtmTokens.TextDim)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("Loading credits…", style = MaterialTheme.typography.bodySmall, color = YtmTokens.TextDim)
                }
                failed -> Text("Couldn't load the credits.", style = MaterialTheme.typography.bodyMedium, color = YtmTokens.TextDim)
                credits.isNullOrEmpty() -> Text("No credits listed for this song.", style = MaterialTheme.typography.bodyMedium, color = YtmTokens.TextDim)
                else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(credits.orEmpty(), key = { it.role }) { credit ->
                        Column {
                            Text(credit.role, style = MaterialTheme.typography.labelMedium, color = YtmTokens.TextFaint)
                            Text(credit.names.joinToString(", "), style = MaterialTheme.typography.bodyLarge, color = YtmTokens.Text)
                        }
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                TextButton(onClick = onDismiss) { Text("Close", color = YtmTokens.TextDim) }
            }
        }
    }
}

/** Sleep timer choices (desktop `player-sleep-*`): off, minutes, or end of song. */
@Composable
fun SleepTimerDialog(
    vm: com.ytmrs.android.ui.MainViewModel,
    playback: com.ytmrs.android.media.PlaybackState,
    accent: Color,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(YtmTokens.PanelShape)
                .background(Color(0xF515121A))
                .border(1.dp, YtmTokens.GlassBorder, YtmTokens.PanelShape)
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text("Sleep timer", style = MaterialTheme.typography.titleMedium, color = YtmTokens.Text, fontWeight = FontWeight.Bold)
            val remainingMins = remember(playback.sleepTimerEndsAtMs) {
                if (playback.sleepTimerEndsAtMs > 0) ((playback.sleepTimerEndsAtMs - System.currentTimeMillis() + 59_999) / 60_000).toInt() else 0
            }
            val options = listOf(
                "Off" to { vm.player.clearSleepTimer() },
                "End of song" to { vm.player.setSleepAtSongEnd(true) },
                "5 minutes" to { vm.player.setSleepTimerMinutes(5) },
                "15 minutes" to { vm.player.setSleepTimerMinutes(15) },
                "30 minutes" to { vm.player.setSleepTimerMinutes(30) },
                "45 minutes" to { vm.player.setSleepTimerMinutes(45) },
                "60 minutes" to { vm.player.setSleepTimerMinutes(60) },
            )
            for ((label, action) in options) {
                val selected = when (label) {
                    "Off" -> playback.sleepTimerEndsAtMs == 0L && !playback.sleepAtSongEnd
                    "End of song" -> playback.sleepAtSongEnd
                    else -> playback.sleepTimerEndsAtMs > 0L && remainingMins == label.substringBefore(' ').toIntOrNull()
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(YtmTokens.CardShape)
                        .background(if (selected) accent.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.05f))
                        .clickable { action(); onDismiss() }
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                ) {
                    Text(label, style = MaterialTheme.typography.bodyLarge, color = YtmTokens.Text)
                    if (selected) {
                        Spacer(modifier = Modifier.weight(1f))
                        Icon(Icons.Rounded.Check, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

/** Playback speed, pitch and transpose (desktop Settings › Speed and effects). */
@Composable
fun SpeedEffectsDialog(
    vm: com.ytmrs.android.ui.MainViewModel,
    ui: com.ytmrs.android.ui.UiState,
    accent: Color,
    onDismiss: () -> Unit,
) {
    val playback by vm.player.state.collectAsStateWithLifecycle()
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(YtmTokens.PanelShape)
                .background(Color(0xF515121A))
                .border(1.dp, YtmTokens.GlassBorder, YtmTokens.PanelShape)
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("Speed and effects", style = MaterialTheme.typography.titleMedium, color = YtmTokens.Text, fontWeight = FontWeight.Bold)
            Text("Speed", style = MaterialTheme.typography.labelMedium, color = YtmTokens.TextFaint)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf(50, 75, 90, 100, 110, 125, 150, 175, 200), key = { it }) { pct ->
                    val selected = ui.speedPercent == pct
                    val surface = accentSurface(accent)
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (selected) surface.container else Color.White.copy(alpha = 0.08f))
                            .clickable { vm.setSpeedPercent(pct) }
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                    ) {
                        Text("${pct / 100.0}×", style = MaterialTheme.typography.labelLarge, color = if (selected) surface.content else YtmTokens.Text)
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Keep the pitch", style = MaterialTheme.typography.bodyLarge, color = YtmTokens.Text)
                    Text("Off, the pitch follows the speed like a record", style = MaterialTheme.typography.bodySmall, color = YtmTokens.TextDim)
                }
                androidx.compose.material3.Switch(checked = ui.keepPitch, onCheckedChange = vm::setKeepPitch)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Transpose", style = MaterialTheme.typography.bodyLarge, color = YtmTokens.Text)
                    Text("${ui.transposeSemitones} semitones", style = MaterialTheme.typography.bodySmall, color = YtmTokens.TextDim)
                }
                OutlinedButton(onClick = { vm.setTransposeSemitones(ui.transposeSemitones - 1) }) { Text("−") }
                Spacer(modifier = Modifier.width(8.dp))
                OutlinedButton(onClick = { vm.setTransposeSemitones(ui.transposeSemitones + 1) }) { Text("+") }
            }
            if (playback.currentTrack != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Remember for this song", style = MaterialTheme.typography.bodyLarge, color = YtmTokens.Text)
                        Text("Save speed, pitch, EQ, and reverb for this track", style = MaterialTheme.typography.bodySmall, color = YtmTokens.TextDim)
                    }
                    androidx.compose.material3.Switch(
                        checked = playback.isSoundRemembered,
                        onCheckedChange = vm::setRememberSoundForCurrentTrack,
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                TextButton(onClick = onDismiss) { Text("Close", color = YtmTokens.TextDim) }
            }
        }
    }
}

/**
 * Now Playing artwork: the usual rounded cover, or as a spinning record (desktop
 * "Spinning Record" preset) — the cover clipped to a disc, darkened to 60% brightness,
 * turning once per [spinSecs] (the desktop default is 60). The angle advances only
 * while playing and freezes under
 * Reduce motion, mirroring `KawarpBackdrop`'s frame loop; it is read in the draw
 * phase so rotating the layer doesn't recompose the image. It is not keyed by the
 * track, so a new song's disc starts where the last one's stopped, as on desktop.
 */
@Composable
fun NowPlayingCover(
    url: String?,
    contentDescription: String?,
    spinning: Boolean,
    isPlaying: Boolean,
    reduceMotion: Boolean,
    spinSecs: Int = 60,
    modifier: Modifier = Modifier,
) {
    if (!spinning) {
        AsyncImage(
            model = url,
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = modifier
                .clip(YtmTokens.CoverShape)
                .background(YtmTokens.GlassPanel),
        )
        return
    }
    var angle by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(isPlaying, reduceMotion, spinSecs) {
        if (!isPlaying || reduceMotion) return@LaunchedEffect
        val secs = spinSecs.coerceAtLeast(4).toFloat()
        var lastNs = 0L
        while (true) {
            withFrameNanos { ns ->
                if (lastNs != 0L) {
                    val dt = ((ns - lastNs) / 1_000_000_000f).coerceIn(0f, 0.1f)
                    angle = (angle + dt * 360f / secs) % 360f
                }
                lastNs = ns
            }
        }
    }
    val context = LocalContext.current
    BoxWithConstraints(
        modifier = modifier
            .shadow(24.dp, CircleShape, clip = false)
            .clip(CircleShape)
            .background(YtmTokens.GlassPanel),
    ) {
        val px = with(LocalDensity.current) { maxWidth.roundToPx() }.coerceAtLeast(1)
        val request = remember(url, px) {
            ImageRequest.Builder(context)
                .data(url)
                .size(px)
                .crossfade(false)
                .build()
        }
        AsyncImage(
            model = request,
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { rotationZ = angle },
        )
        // Desktop tints the disc texture to its 0.6 brightness; a black wash is the same read.
        Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.4f)))
    }
}

/** An animated cover clip (Apple Music canvas) looping muted over the artwork. */
@Composable
fun CanvasCover(
    clipUrl: String,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val exoPlayer = remember(clipUrl) {
        androidx.media3.exoplayer.ExoPlayer.Builder(context).build().apply {
            setMediaItem(androidx.media3.common.MediaItem.fromUri(clipUrl))
            repeatMode = androidx.media3.common.Player.REPEAT_MODE_ONE
            volume = 0f
            prepare()
            play()
        }
    }
    DisposableEffect(exoPlayer) {
        onDispose {
            runCatching { exoPlayer.stop(); exoPlayer.release() }
        }
    }
    // No media3-ui PlayerView in this build: a TextureView surface, like YtmVideoSurface.
    var textureView by remember { mutableStateOf<android.view.TextureView?>(null) }
    DisposableEffect(exoPlayer, textureView) {
        val tv = textureView
        if (tv != null) exoPlayer.setVideoTextureView(tv)
        onDispose { exoPlayer.clearVideoTextureView(tv) }
    }
    androidx.compose.ui.viewinterop.AndroidView(
        factory = { ctx ->
            android.view.TextureView(ctx).also { tv -> textureView = tv }
        },
        modifier = modifier,
    )
}

@Composable
private fun SheetSection(title: String, content: @Composable () -> Unit) {
    Spacer(modifier = Modifier.height(14.dp))
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium.copy(
                color = YtmTokens.TextFaint,
                fontWeight = FontWeight.SemiBold,
            ),
        )
        Spacer(modifier = Modifier.width(10.dp))
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(YtmTokens.GlassBorder),
        )
    }
    content()
}

@Composable
private fun SheetActionRow(
    icon: ImageVector,
    label: String,
    tint: Color,
    container: Color? = null,
    onClick: () -> Unit,
) {
    val shape = YtmTokens.CardShape
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 1.dp)
            .clip(shape)
            .then(
                if (container != null) {
                    Modifier
                        .background(container)
                        .border(1.dp, YtmTokens.GlassBorder, shape)
                } else {
                    Modifier
                },
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
        Spacer(modifier = Modifier.width(14.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge.copy(color = tint),
        )
    }
}

@Composable
fun YtmLoadingCenter(accent: Color, modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = accent)
    }
}

@Composable
fun YtmErrorRetry(
    message: String,
    accent: Color,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyLarge.copy(color = YtmTokens.TextDim),
        )
        Spacer(modifier = Modifier.height(14.dp))
        Button(
            onClick = onRetry,
            colors = accentButtonColors(accent),
        ) {
            Text("Retry")
        }
    }
}

@Composable
fun KeepScreenOnEffect(enabled: Boolean) {
    val context = LocalContext.current
    DisposableEffect(context, enabled) {
        val window = context.findActivity()?.window
        if (enabled) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            if (enabled) {
                window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/**
 * Song / Video segmented glass pill matching the desktop Now Playing switcher.
 */
@Composable
fun YtmSourceTogglePill(
    mode: MediaSourceMode,
    loading: Boolean,
    accent: Color,
    onSelect: (MediaSourceMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(YtmTokens.GlassBar)
            .border(1.dp, YtmTokens.GlassBorder, RoundedCornerShape(999.dp))
            .selectableGroup()
            .padding(3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        val surface = accentSurface(accent)
        listOf(
            Triple(MediaSourceMode.Song, "Song", Icons.Rounded.MusicNote),
            Triple(MediaSourceMode.Video, "Video", Icons.Rounded.Videocam),
        ).forEach { (itemMode, label, icon) ->
            val selected = mode == itemMode
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (selected) surface.container else Color.Transparent)
                    .selectable(
                        selected = selected,
                        enabled = !loading,
                        role = Role.Tab,
                    ) { onSelect(itemMode) }
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) surface.content else YtmTokens.TextDim,
                    modifier = Modifier.size(15.dp),
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = if (selected) surface.content else YtmTokens.TextDim,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
        if (loading) {
            Spacer(Modifier.width(4.dp))
            CircularProgressIndicator(
                color = accent,
                strokeWidth = 2.dp,
                modifier = Modifier
                    .padding(end = 6.dp)
                    .size(14.dp),
            )
        }
    }
}

/**
 * Formats the current or preferred video resolution label (`Auto (1080p)`, `2160p (4K)`, etc.).
 */
fun formatVideoQualityLabel(preferredQuality: Int, currentHeight: Int): String = when {
    preferredQuality <= 0 && currentHeight > 0 -> "Auto (${currentHeight}p)"
    preferredQuality <= 0 -> "Auto"
    preferredQuality >= 2160 -> "2160p (4K)"
    preferredQuality >= 1440 -> "1440p (2K)"
    else -> "${preferredQuality}p"
}

/**
 * Modal video quality selector listing Auto (up to 1080p) and all detected stream resolutions.
 */
@Composable
fun YtmVideoQualityDialog(
    selectedQuality: Int,
    currentHeight: Int,
    availableHeights: List<Int>,
    accent: Color,
    onSelect: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val heights = (availableHeights.ifEmpty { listOf(1080, 720, 480, 360) })
        .filter { it > 0 }
        .distinct()
        .sortedDescending()

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(YtmTokens.PanelShape)
                .background(Color(0xF515121A))
                .border(1.dp, YtmTokens.GlassBorder, YtmTokens.PanelShape)
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = "Video Quality",
                style = MaterialTheme.typography.titleMedium,
                color = YtmTokens.Text,
                fontWeight = FontWeight.Bold,
            )
            if (currentHeight > 0) {
                Text(
                    text = "Playing at ${currentHeight}p",
                    style = MaterialTheme.typography.bodySmall,
                    color = YtmTokens.TextDim,
                )
            }
            Spacer(Modifier.height(4.dp))

            val autoSelected = selectedQuality <= 0
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(YtmTokens.CardShape)
                    .background(if (autoSelected) accent.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.05f))
                    .clickable {
                        onSelect(0)
                        onDismiss()
                    }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = if (currentHeight > 0) "Auto (up to 1080p • ${currentHeight}p)" else "Auto (up to 1080p)",
                    style = MaterialTheme.typography.bodyMedium,
                    color = YtmTokens.Text,
                    fontWeight = if (autoSelected) FontWeight.SemiBold else FontWeight.Normal,
                )
                if (autoSelected) {
                    Icon(Icons.Rounded.Check, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                }
            }

            heights.forEach { h ->
                val sel = selectedQuality == h
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(YtmTokens.CardShape)
                        .background(if (sel) accent.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.05f))
                        .clickable {
                            onSelect(h)
                            onDismiss()
                        }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = formatVideoQualityLabel(h, h),
                        style = MaterialTheme.typography.bodyMedium,
                        color = YtmTokens.Text,
                        fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Normal,
                    )
                    if (sel) {
                        Icon(Icons.Rounded.Check, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

internal fun sanitizeVideoAspectRatio(aspectRatio: Float): Float =
    if (aspectRatio.isFinite() && aspectRatio > 0f) aspectRatio.coerceIn(0.4f, 3.0f) else 16f / 9f

internal fun computeContainedVideoSize(
    maxWidth: Float,
    maxHeight: Float,
    videoAspectRatio: Float,
): Pair<Float, Float> {
    if (maxWidth <= 0f || maxHeight <= 0f) return 0f to 0f
    val ratio = sanitizeVideoAspectRatio(videoAspectRatio)
    val boxRatio = maxWidth / maxHeight
    return if (boxRatio > ratio) {
        (maxHeight * ratio).coerceAtMost(maxWidth) to maxHeight
    } else {
        maxWidth to (maxWidth / ratio).coerceAtMost(maxHeight)
    }
}

/**
 * Hardware-accelerated video surface bound to ExoPlayer's `SurfaceView` (zero-copy overlay,
 * ideal for fullscreen) or `TextureView` (clipped safely inside rounded/animated containers).
 */
@Composable
fun YtmVideoSurface(
    player: Player?,
    aspectRatio: Float,
    modifier: Modifier = Modifier,
    cornerShape: Shape = YtmTokens.CoverShape,
    isFullscreen: Boolean = false,
    useSurfaceView: Boolean = isFullscreen,
    qualityLabel: String? = null,
    onClickQuality: (() -> Unit)? = null,
    onToggleFullscreen: (() -> Unit)? = null,
) {
    var surfaceViewRef by remember { mutableStateOf<SurfaceView?>(null) }
    var textureViewRef by remember { mutableStateOf<TextureView?>(null) }

    DisposableEffect(player, useSurfaceView, surfaceViewRef, textureViewRef) {
        val sv = surfaceViewRef
        val tv = textureViewRef
        if (player != null) {
            if (useSurfaceView && sv != null) {
                player.setVideoSurfaceView(sv)
            } else if (!useSurfaceView && tv != null) {
                player.setVideoTextureView(tv)
            }
        }
        onDispose {
            if (player != null) {
                if (useSurfaceView && sv != null) {
                    player.clearVideoSurfaceView(sv)
                } else if (!useSurfaceView && tv != null) {
                    player.clearVideoTextureView(tv)
                }
            }
        }
    }

    BoxWithConstraints(
        modifier = modifier.clipToBounds(),
        contentAlignment = Alignment.Center,
    ) {
        val safeRatio = sanitizeVideoAspectRatio(aspectRatio)
        val maxW = maxWidth.value
        val maxH = if (constraints.hasBoundedHeight) maxHeight.value else maxW / safeRatio
        val (fitW, fitH) = computeContainedVideoSize(maxW, maxH, safeRatio)

        Box(
            modifier = Modifier
                .size(fitW.dp, fitH.dp)
                .clip(cornerShape)
                .clipToBounds()
                .background(Color.Black),
            contentAlignment = Alignment.Center,
        ) {
            if (useSurfaceView) {
                AndroidView(
                    factory = { ctx ->
                        SurfaceView(ctx).also { sv -> surfaceViewRef = sv }
                    },
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                AndroidView(
                    factory = { ctx ->
                        TextureView(ctx).also { tv -> textureViewRef = tv }
                    },
                    modifier = Modifier.fillMaxSize(),
                )
            }
            if (qualityLabel != null && onClickQuality != null) {
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(10.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color(0xA6000000))
                        .border(1.dp, YtmTokens.GlassBorder, RoundedCornerShape(999.dp))
                        .clickable(onClick = onClickQuality)
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.HighQuality,
                        contentDescription = "Video quality",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = qualityLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                        ),
                    )
                }
            }
            if (onToggleFullscreen != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp)
                        .clip(CircleShape)
                        .background(Color(0xA6000000))
                        .border(1.dp, YtmTokens.GlassBorder, CircleShape)
                        .clickable(onClick = onToggleFullscreen)
                        .padding(8.dp),
                ) {
                    Icon(
                        imageVector = if (isFullscreen) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
                        contentDescription = if (isFullscreen) "Exit fullscreen" else "Fullscreen video",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

internal fun shouldStackFullscreenTopHud(widthDp: Float): Boolean = widthDp < 600f

/**
 * Full-screen video player overlay with tap-to-toggle transport HUD, Quality selector, and Song/Video switcher.
 */
@Composable
fun YtmFullscreenVideoOverlay(
    vm: MainViewModel,
    playback: PlaybackState,
    accent: Color,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    KeepScreenOnEffect(enabled = true)
    val pipContext = LocalContext.current
    var showHud by remember { mutableStateOf(true) }
    var showQualityDialog by remember { mutableStateOf(false) }
    val track = playback.currentTrack
    val qualityLabel = formatVideoQualityLabel(playback.preferredVideoQuality, playback.currentVideoHeight)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .pointerInput(Unit) {
                detectTapGestures { showHud = !showHud }
            }
            .pointerInput(Unit) {
                detectVerticalDragGestures { change, _ -> change.consume() }
            },
        contentAlignment = Alignment.Center,
    ) {
        val stackTopHud = shouldStackFullscreenTopHud(maxWidth.value)

        YtmVideoSurface(
            player = vm.player.getVideoPlayer(),
            aspectRatio = playback.videoAspectRatio,
            cornerShape = RoundedCornerShape(0.dp),
            isFullscreen = true,
            modifier = Modifier.fillMaxSize(),
        )

        if (showHud) {
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .background(Color(0x99000000))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) {}
                    .windowInsetsPadding(
                        WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
                    )
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            ) {
                if (stackTopHud) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FullscreenTrackTitle(
                            title = track?.title.orEmpty(),
                            artists = track?.artists.orEmpty(),
                            modifier = Modifier.weight(1f),
                        )
                        if (track != null) {
                            FullscreenLikeButton(
                                liked = track.liked,
                                accent = accent,
                                onClick = vm.player::toggleCurrentLike,
                            )
                        }
                        IconButton(onClick = {
                            (pipContext as? com.ytmrs.android.MainActivity)?.enterVideoPip()
                        }) {
                            Icon(
                                imageVector = Icons.Rounded.PictureInPictureAlt,
                                contentDescription = "Picture in picture",
                                tint = Color.White,
                            )
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(
                                imageVector = Icons.Rounded.FullscreenExit,
                                contentDescription = "Exit fullscreen",
                                tint = Color.White,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FullscreenQualityChip(
                            label = qualityLabel,
                            onClick = { showQualityDialog = true },
                        )
                        if (playback.canSwitchSource) {
                            YtmSourceTogglePill(
                                mode = playback.sourceMode,
                                loading = playback.videoSwitching,
                                accent = accent,
                                onSelect = { mode ->
                                    vm.player.setSourceMode(mode)
                                    if (mode == MediaSourceMode.Song) onDismiss()
                                },
                            )
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FullscreenTrackTitle(
                            title = track?.title.orEmpty(),
                            artists = track?.artists.orEmpty(),
                            modifier = Modifier.weight(1f),
                        )
                        if (track != null) {
                            FullscreenLikeButton(
                                liked = track.liked,
                                accent = accent,
                                onClick = vm.player::toggleCurrentLike,
                            )
                        }
                        FullscreenQualityChip(
                            label = qualityLabel,
                            onClick = { showQualityDialog = true },
                        )
                        if (playback.canSwitchSource) {
                            YtmSourceTogglePill(
                                mode = playback.sourceMode,
                                loading = playback.videoSwitching,
                                accent = accent,
                                onSelect = { mode ->
                                    vm.player.setSourceMode(mode)
                                    if (mode == MediaSourceMode.Song) onDismiss()
                                },
                            )
                        }
                        IconButton(onClick = {
                            (pipContext as? com.ytmrs.android.MainActivity)?.enterVideoPip()
                        }) {
                            Icon(
                                imageVector = Icons.Rounded.PictureInPictureAlt,
                                contentDescription = "Picture in picture",
                                tint = Color.White,
                            )
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(
                                imageVector = Icons.Rounded.FullscreenExit,
                                contentDescription = "Exit fullscreen",
                                tint = Color.White,
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(Color(0xAA000000))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) {}
                    .windowInsetsPadding(
                        WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal),
                    )
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                FullscreenProgressBar(
                    vm = vm,
                    playback = playback,
                    accent = accent,
                )
            }
        }

        if (showQualityDialog) {
            YtmVideoQualityDialog(
                selectedQuality = playback.preferredVideoQuality,
                currentHeight = playback.currentVideoHeight,
                availableHeights = playback.availableVideoHeights,
                accent = accent,
                onSelect = vm.player::setVideoQuality,
                onDismiss = { showQualityDialog = false },
            )
        }
    }
}

@Composable
private fun FullscreenTrackTitle(
    title: String,
    artists: String,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = artists,
            style = MaterialTheme.typography.bodySmall,
            color = Color.White.copy(alpha = 0.72f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun FullscreenLikeButton(
    liked: Boolean,
    accent: Color,
    onClick: () -> Unit,
) {
    IconButton(onClick = onClick, modifier = Modifier.size(40.dp)) {
        Icon(
            imageVector = if (liked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
            contentDescription = "Like",
            tint = if (liked) accent else Color.White.copy(alpha = 0.78f),
            modifier = Modifier.size(22.dp),
        )
    }
}

@Composable
private fun FullscreenQualityChip(
    label: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(YtmTokens.GlassBar)
            .border(1.dp, YtmTokens.GlassBorder, RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(Icons.Rounded.HighQuality, contentDescription = "Quality", tint = Color.White, modifier = Modifier.size(16.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(color = Color.White, fontWeight = FontWeight.SemiBold),
            maxLines = 1,
            softWrap = false,
        )
    }
}

@Composable
fun ScopedKaraokeLyricsView(
    vm: MainViewModel,
    playback: PlaybackState,
    accent: Color,
    isTvMode: Boolean,
    modifier: Modifier = Modifier,
    allowManualLyrics: Boolean = true,
) {
    // The player publishes a position tick every ~33ms. Collecting it raw here
    // recomposes this whole screen (and the lyrics tree) at ~30fps even though
    // KaraokeLyricsView already quantizes its own clock on TV. Quantize the
    // flow itself so no frame above the list is scheduled for an unchanged step.
    val positionFlow = remember(isTvMode, vm) {
        if (isTvMode) {
            vm.positionMs
                .map { (it / TV_POSITION_STEP_MS) * TV_POSITION_STEP_MS }
                .distinctUntilChanged()
        } else {
            vm.positionMs
        }
    }
    val rawPositionMs by positionFlow.collectAsStateWithLifecycle(initialValue = 0L)
    // The lyrics are on screen: don't wait out the rapid-skip settle delay (#954).
    LaunchedEffect(playback.currentTrack?.id) {
        vm.player.ensureLyricsNow()
    }
    val uiState by vm.ui.collectAsStateWithLifecycle()
    var showLyricsSearch by remember { mutableStateOf(false) }
    val track = playback.currentTrack
    KaraokeLyricsView(
        lyrics = playback.lyrics,
        loading = playback.lyricsLoading,
        positionMs = playback.lyricsPositionFor(rawPositionMs),
        accent = accent,
        isTvMode = isTvMode,
        onSeekMs = vm.player::seekTo,
        modifier = modifier,
        fontFamily = com.ytmrs.android.ui.theme.lyricsFontFamily(uiState.lyricsFont),
        timingOffsetMs = uiState.lyricsOffsetMs,
        wordTrimMs = uiState.lyricsWordTrimMs,
        lineTrimMs = uiState.lyricsLineTrimMs,
        textSizePercent = uiState.lyricsTextSizePercent,
        lineWeight = uiState.lyricsLineWeight,
        showRomanization = uiState.lyricsRomanization,
        romanizedOnly = uiState.lyricsRomanizedOnly,
        showTranslation = uiState.lyricsTranslation,
        translationSizePercent = uiState.lyricsTranslationSizePercent,
        onSelectSource = if (allowManualLyrics) vm.player::selectLyricsSource else null,
        onSearchLyricsClick = if (allowManualLyrics && track != null) ({ showLyricsSearch = true }) else null,
        onResetLyricsClick = if (allowManualLyrics && track != null) ({
            vm.player.clearCustomLyrics { res ->
                res.fold(
                    onSuccess = { vm.showToast("Automatic lyrics restored") },
                    onFailure = { err -> vm.showToast(err.localizedMessage ?: "Couldn't reset lyrics") },
                )
            }
        }) else null,
    )
    if (showLyricsSearch && track != null) {
        LyricsSearchDialog(
            vm = vm,
            track = track,
            accent = accent,
            onDismiss = { showLyricsSearch = false },
        )
    }
}

/**
 * Follow state for the Up Next lists (Phone pager, TV panel, Car panel).
 *
 * The list opens on the playing song instead of the top of the queue, and the
 * playing song stays in view as playback advances. A hand scroll through the
 * queue (touch or wheel) stops the following until [jumpToCurrent] is tapped, so
 * browsing or removing songs is not yanked away on the next track change;
 * re-entering Up Next resumes it. This mirrors the desktop queue, which
 * re-centers on the current song whenever it changes.
 */
class UpNextListController internal constructor(
    val listState: LazyListState,
) {
    /** Whether the list still follows the playing song (see the class note). */
    var followingCurrent by mutableStateOf(true)
        private set

    /** The playing index [currentVisible] is reported for; set by the remember hook. */
    internal var trackedCurrentIndex by mutableIntStateOf(-1)

    internal var hasPositioned by mutableStateOf(false)
        private set

    internal var jumpRequest by mutableIntStateOf(0)
        private set

    /** Whether the playing song is on screen right now. */
    val currentVisible: Boolean by derivedStateOf {
        isUpNextIndexVisible(
            visibleIndices = listState.layoutInfo.visibleItemsInfo.map { it.index },
            currentIndex = trackedCurrentIndex,
        )
    }

    /**
     * Attach to the list with `Modifier.nestedScroll(...)`: any hand scroll marks
     * the queue as being browsed, so the following stops (see [followingCurrent]).
     * The TV list does not attach it — D-pad navigation should keep following.
     */
    val userScrollConnection = object : NestedScrollConnection {
        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
            if (source == NestedScrollSource.UserInput && available.y != 0f) {
                followingCurrent = false
            }
            return Offset.Zero
        }
    }

    /** Resume following and scroll back to the playing song. */
    fun jumpToCurrent() {
        followingCurrent = true
        jumpRequest++
    }

    internal fun onUserDragStart() {
        followingCurrent = false
    }

    internal fun resetFollowing() {
        followingCurrent = true
        hasPositioned = false
    }

    internal fun markPositioned() {
        hasPositioned = true
    }
}

/**
 * Owns the [LazyListState] for an Up Next list and keeps it on the playing song
 * (see [UpNextListController]). `visible` is whether Up Next is the page or
 * panel on screen: becoming visible re-centers on the playing song, so a list
 * composed off-screen (the Phone pager pre-composes its pages) still lands on
 * the song playing when the listener actually gets there.
 */
@Composable
fun rememberUpNextListController(
    currentIndex: Int,
    currentTrackId: String?,
    queueSize: Int,
    visible: Boolean,
): UpNextListController {
    // Start on the playing song rather than the top of the queue, so the first
    // frame is already in place; the effect below corrects for anything that
    // moved while this list was composed off-screen.
    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = upNextInitialIndex(currentIndex, queueSize),
    )
    val controller = remember(listState) { UpNextListController(listState) }
    SideEffect { controller.trackedCurrentIndex = currentIndex }

    // Re-entering Up Next re-centers on the playing song and resumes following,
    // even if the list was scrolled away from it last time.
    LaunchedEffect(visible) {
        if (visible) controller.resetFollowing()
    }

    // A hand drag through the queue stops the following. Programmatic scrolls
    // and TV D-pad focus scrolling emit no drag interaction, so the TV list
    // keeps following the playing song.
    LaunchedEffect(listState.interactionSource) {
        listState.interactionSource.interactions.collect { interaction ->
            if (interaction is DragInteraction.Start) controller.onUserDragStart()
        }
    }

    LaunchedEffect(
        visible,
        currentIndex,
        currentTrackId,
        queueSize,
        controller.followingCurrent,
        controller.hasPositioned,
        controller.jumpRequest,
    ) {
        if (!visible || !controller.followingCurrent) return@LaunchedEffect
        if (currentIndex !in 0 until queueSize) return@LaunchedEffect
        val visibleIndices = listState.layoutInfo.visibleItemsInfo.map { it.index }
        if (controller.hasPositioned && isUpNextIndexVisible(visibleIndices, currentIndex)) {
            return@LaunchedEffect
        }
        // First placement and long jumps land instantly; following playback to
        // the next song animates the short hop instead of jumping rows.
        val animate = controller.hasPositioned && upNextShouldAnimateScroll(
            currentIndex = currentIndex,
            firstVisibleIndex = listState.firstVisibleItemIndex,
            visibleItemCount = visibleIndices.size,
        )
        if (animate) {
            listState.animateScrollToItem(currentIndex)
        } else {
            listState.scrollToItem(currentIndex)
        }
        // A jump to an item that was not laid out yet is estimated from the
        // measured items and can land a few rows short of it, and repeating
        // scrollToItem only repeats the same estimate. Instead correct with
        // an exact pixel scroll: the laid-out target's offset says precisely
        // how far it is from the top of the viewport (bounded loops: near
        // the end of the queue the target can never become first, as the
        // scroll position clamps at the last screenful).
        for (attempt in 0 until 4) {
            if (listState.firstVisibleItemIndex == currentIndex) break
            val infos = listState.layoutInfo.visibleItemsInfo
            val firstInfo = infos.firstOrNull() ?: break
            val topOffset = firstInfo.offset + listState.firstVisibleItemScrollOffset
            val targetInfo = infos.firstOrNull { it.index == currentIndex }
            val deltaPx = if (targetInfo != null) {
                targetInfo.offset - topOffset
            } else {
                // Overshot (target above the viewport) or not laid out yet:
                // estimate from the laid-out items' average step.
                val lastInfo = infos.last()
                val step = if (infos.size > 1 && lastInfo.index > firstInfo.index) {
                    (lastInfo.offset - firstInfo.offset) / (lastInfo.index - firstInfo.index)
                } else {
                    lastInfo.size
                }
                (currentIndex - firstInfo.index) * step - listState.firstVisibleItemScrollOffset
            }
            if (deltaPx == 0) break
            val consumed = if (animate) {
                listState.animateScrollBy(deltaPx.toFloat())
            } else {
                listState.scrollBy(deltaPx.toFloat())
            }
            if (kotlin.math.abs(consumed) < 1f) break
        }
        controller.markPositioned()
    }
    return controller
}

internal fun upNextInitialIndex(currentIndex: Int, queueSize: Int): Int =
    if (queueSize <= 0) 0 else currentIndex.coerceIn(0, queueSize - 1)

internal fun isUpNextIndexVisible(visibleIndices: List<Int>, currentIndex: Int): Boolean =
    currentIndex >= 0 && visibleIndices.contains(currentIndex)

internal fun upNextShouldAnimateScroll(
    currentIndex: Int,
    firstVisibleIndex: Int,
    visibleItemCount: Int,
): Boolean {
    if (currentIndex < 0 || visibleItemCount <= 0) return false
    return abs(currentIndex - firstVisibleIndex) <= visibleItemCount
}

/**
 * "Jump to current" pill for a scrolled-away Up Next list (Phone and Car, where
 * the listener browses by touch). Mirrors the lyrics "Sync lyrics" pill.
 */
@Composable
fun UpNextJumpToCurrentButton(
    visible: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(180)),
        exit = fadeOut(tween(180)),
        modifier = modifier,
    ) {
        Text(
            text = "Jump to current",
            style = MaterialTheme.typography.labelMedium.copy(
                color = YtmTokens.Text,
                fontWeight = FontWeight.SemiBold,
            ),
            modifier = Modifier
                .clip(RoundedCornerShape(20.dp))
                .background(YtmTokens.GlassPanel)
                .border(1.dp, accent.copy(alpha = 0.6f), RoundedCornerShape(20.dp))
                .clickable(onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 8.dp),
        )
    }
}

/**
 * Hand a rendered playlist export (desktop #882) to the user's apps: the share sheet
 * where one exists, the clipboard where it doesn't (e.g. a TV with no handler).
 */
fun sharePlaylistExport(context: Context, export: FfiPlaylistExport) {
    val fileName = "${export.title}.${export.extension}"
    val mime = if (export.extension == "csv") "text/csv" else "application/json"
    shareTextExport(
        context = context,
        fileName = fileName,
        mime = mime,
        chooserTitle = "Export playlist",
        contents = export.contents,
    )
}

fun shareTextExport(
    context: Context,
    fileName: String,
    mime: String,
    chooserTitle: String,
    contents: String,
) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = mime
        putExtra(Intent.EXTRA_SUBJECT, fileName)
        putExtra(Intent.EXTRA_TEXT, contents)
    }
    // A TV may "resolve" ACTION_SEND only to its framework stub, which just says there
    // is no app for this: that is no handler. The clipboard still hands the export over.
    @Suppress("DEPRECATION")
    val handlers = context.packageManager.queryIntentActivities(send, 0)
        .filter { it.activityInfo.packageName != "com.android.tv.frameworkpackagestubs" }
    val shared = handlers.isNotEmpty() && runCatching {
        context.startActivity(Intent.createChooser(send, chooserTitle).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        })
    }.isSuccess
    if (!shared) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText(fileName, contents))
        Toast.makeText(context, "Export copied to clipboard", Toast.LENGTH_LONG).show()
    }
}

/** Pick a playlist export's format (desktop #882): CSV for a spreadsheet, JSON for data. */
@Composable
fun YtmExportDialog(
    title: String,
    onSelect: (csv: Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(YtmTokens.PanelShape)
                .background(Color(0xF515121A))
                .border(1.dp, YtmTokens.GlassBorder, YtmTokens.PanelShape)
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = "Export playlist",
                style = MaterialTheme.typography.titleMedium,
                color = YtmTokens.Text,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = title,
                style = MaterialTheme.typography.bodySmall,
                color = YtmTokens.TextDim,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(4.dp))
            for ((label, csv) in listOf("Export as CSV" to true, "Export as JSON" to false)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(YtmTokens.CardShape)
                        .background(Color.White.copy(alpha = 0.05f))
                        .clickable { onSelect(csv) }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodyMedium,
                        color = YtmTokens.Text,
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(YtmTokens.CardShape)
                    .clickable { onDismiss() }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Cancel",
                    style = MaterialTheme.typography.bodyMedium,
                    color = YtmTokens.TextDim,
                )
            }
        }
    }
}

/** TV karaoke clock granularity: 50ms keeps the highlight smooth without a 30fps tree. */
private const val TV_POSITION_STEP_MS = 50L

@Composable
private fun FullscreenProgressBar(
    vm: MainViewModel,
    playback: PlaybackState,
    accent: Color,
) {
    val positionMs by vm.positionMs.collectAsStateWithLifecycle()
    val dur = playback.durationMs.coerceAtLeast(1L).toFloat()
    Slider(
        value = (positionMs.toFloat() / dur).coerceIn(0f, 1f),
        onValueChange = { frac -> vm.player.seekTo((frac * dur).toLong()) },
        colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent),
        modifier = Modifier.fillMaxWidth(),
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = formatDurationMs(positionMs),
            style = MaterialTheme.typography.labelMedium,
            color = Color.White.copy(alpha = 0.85f),
            maxLines = 1,
        )
        Text(
            text = formatDurationMs(playback.durationMs),
            style = MaterialTheme.typography.labelMedium,
            color = Color.White.copy(alpha = 0.85f),
            maxLines = 1,
        )
    }
    Spacer(modifier = Modifier.height(6.dp))
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 520.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = vm.player::toggleShuffle, modifier = Modifier.size(38.dp)) {
            Icon(
                imageVector = Icons.Rounded.Shuffle,
                contentDescription = "Shuffle",
                tint = if (playback.shuffle) accent else Color.White.copy(alpha = 0.72f),
                modifier = Modifier.size(20.dp),
            )
        }
        IconButton(onClick = vm.player::skipPrevious, modifier = Modifier.size(42.dp)) {
            Icon(
                imageVector = Icons.Rounded.SkipPrevious,
                contentDescription = "Previous",
                tint = Color.White,
                modifier = Modifier.size(28.dp),
            )
        }
        IconButton(onClick = { vm.player.seekBy(-10_000L) }, modifier = Modifier.size(40.dp)) {
            Icon(
                imageVector = Icons.Rounded.Replay10,
                contentDescription = "Rewind 10 seconds",
                tint = Color.White,
                modifier = Modifier.size(24.dp),
            )
        }
        IconButton(
            onClick = vm.player::togglePlayPause,
            modifier = Modifier
                .size(50.dp)
                .clip(CircleShape)
                .background(Color.White),
        ) {
            Icon(
                imageVector = if (playback.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = "Play/Pause",
                tint = Color.Black,
                modifier = Modifier.size(30.dp),
            )
        }
        IconButton(onClick = { vm.player.seekBy(10_000L) }, modifier = Modifier.size(40.dp)) {
            Icon(
                imageVector = Icons.Rounded.Forward10,
                contentDescription = "Forward 10 seconds",
                tint = Color.White,
                modifier = Modifier.size(24.dp),
            )
        }
        IconButton(onClick = vm.player::skipNext, modifier = Modifier.size(42.dp)) {
            Icon(
                imageVector = Icons.Rounded.SkipNext,
                contentDescription = "Next",
                tint = Color.White,
                modifier = Modifier.size(28.dp),
            )
        }
        IconButton(onClick = vm.player::cycleRepeatMode, modifier = Modifier.size(38.dp)) {
            val icon = if (playback.repeatMode == RepeatMode.One) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat
            Icon(
                imageVector = icon,
                contentDescription = "Repeat",
                tint = if (playback.repeatMode != RepeatMode.Off) accent else Color.White.copy(alpha = 0.72f),
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

/**
 * Shown when the mic is tapped, before the system recognizer opens: the user
 * picks the language they are about to speak in. English and Vietnamese are
 * the first two rows (see [voiceLanguagePickerOptions]); the saved language
 * starts focused, so on TV pressing OK straight away speaks in it.
 */
@Composable
fun YtmVoiceSearchLanguageDialog(
    accent: Color,
    selectedLanguageTag: String?,
    onDismiss: () -> Unit,
    onSelect: (String?) -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        val autoLabel = stringResource(R.string.voice_search_language_auto)
        val options = remember(autoLabel) { voiceLanguagePickerOptions(autoLabel) }
        val initialIndex = remember(options, selectedLanguageTag) {
            initialVoiceLanguagePickerIndex(options, selectedLanguageTag)
        }
        val initialFocusRequester = remember { FocusRequester() }
        LaunchedEffect(initialIndex) { initialFocusRequester.requestFocus() }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp)
                .clip(YtmTokens.PanelShape)
                .background(Color(0xF515121A))
                .border(1.dp, YtmTokens.GlassBorder, YtmTokens.PanelShape)
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Mic, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.voice_search_language_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = YtmTokens.Text,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = stringResource(R.string.voice_search_language_pick_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = YtmTokens.TextDim,
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(34.dp)) {
                    Icon(
                        Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.recognize_cancel),
                        tint = YtmTokens.TextDim,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                options.forEachIndexed { index, option ->
                    VoiceLanguagePickerRow(
                        option = option,
                        accent = accent,
                        selected = option.tag == selectedLanguageTag?.trim()?.takeIf { it.isNotEmpty() },
                        focusRequester = if (index == initialIndex) initialFocusRequester else null,
                    ) { onSelect(option.tag) }
                }
            }
        }
    }
}

@Composable
private fun VoiceLanguagePickerRow(
    option: VoiceLanguageOption,
    accent: Color,
    selected: Boolean,
    focusRequester: FocusRequester?,
    onClick: () -> Unit,
) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(999.dp)
    val surface = accentSurface(accent)
    val focusModifier = if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(shape)
            .background(
                when {
                    focused -> surface.container
                    selected -> accent.copy(alpha = 0.26f)
                    else -> Color.White.copy(alpha = 0.08f)
                },
            )
            .border(
                width = if (focused) 2.5.dp else 1.dp,
                color = if (focused || selected) accent else YtmTokens.GlassBorder,
                shape = shape,
            )
            .then(focusModifier)
            .onFocusChanged { focused = it.isFocused }
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = option.label,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyLarge,
            color = if (focused) surface.content else YtmTokens.Text,
            fontWeight = if (selected || focused) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (selected) {
            Icon(
                Icons.Rounded.Check,
                contentDescription = null,
                tint = if (focused) surface.content else accent,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

/**
 * The "recognize song" card: it listens, says it is asking Shazam, then shows the song with
 * Play and Add to queue. The microphone is captured by the view model, so this only draws
 * [state].
 */
@Composable
fun YtmRecognizeSongDialog(
    state: RecognizeState,
    playback: PlaybackState,
    accent: Color,
    onDismiss: () -> Unit,
    onPlay: (FfiTrack) -> Unit,
    onQueue: (FfiTrack) -> Unit,
    onSearch: (String) -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        val phase by rememberInfiniteTransition(label = "recognize").animateFloat(
            initialValue = 0f,
            targetValue = (Math.PI * 2).toFloat(),
            animationSpec = infiniteRepeatable(tween(durationMillis = 1300, easing = LinearEasing)),
            label = "recognize-phase",
        )
        val found = state as? RecognizeState.Found
        val track = found?.track
        val busy = state is RecognizeState.Listening || state is RecognizeState.Identifying
        val failed = state is RecognizeState.Failed || state is RecognizeState.NoMatch
        val title = when (state) {
            is RecognizeState.Found -> state.track.title
            is RecognizeState.Unsure -> state.title
            is RecognizeState.Listening -> stringResource(if (state.hearing) R.string.recognize_listening else R.string.recognize_waiting)
            RecognizeState.Identifying -> stringResource(R.string.recognize_identifying)
            RecognizeState.NothingHeard -> stringResource(R.string.recognize_nothing_heard)
            RecognizeState.NoMatch -> stringResource(R.string.recognize_no_match)
            is RecognizeState.Failed -> stringResource(R.string.recognize_failed)
            RecognizeState.Hidden -> return@Dialog
        }
        val line = when (state) {
            is RecognizeState.Found -> state.track.artists
            is RecognizeState.Unsure -> listOf(state.artist, stringResource(R.string.recognize_unsure_line)).filter { it.isNotBlank() }.joinToString(" · ")
            is RecognizeState.Listening -> stringResource(if (state.hearing) R.string.recognize_listening_line else R.string.recognize_waiting_line)
            RecognizeState.Identifying -> stringResource(R.string.recognize_identifying_line)
            RecognizeState.NothingHeard -> stringResource(R.string.recognize_nothing_heard_line)
            RecognizeState.NoMatch -> stringResource(R.string.recognize_no_match_line)
            is RecognizeState.Failed -> state.message
            RecognizeState.Hidden -> ""
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp)
                .clip(YtmTokens.PanelShape)
                .background(Color(0xF515121A))
                .border(1.dp, YtmTokens.GlassBorder, YtmTokens.PanelShape)
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (track != null && track.thumbUrl != null) {
                    AsyncImage(
                        model = track.thumbUrl,
                        contentDescription = track.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(54.dp)
                            .clip(YtmTokens.CoverShape)
                            .background(YtmTokens.GlassBar),
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(accent.copy(alpha = if (busy) 0.22f else 0.12f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (state is RecognizeState.Identifying) {
                            CircularProgressIndicator(color = accent, strokeWidth = 2.dp, modifier = Modifier.size(24.dp))
                        } else {
                            Icon(
                                imageVector = if (failed) Icons.Rounded.Close else Icons.Rounded.Headphones,
                                contentDescription = null,
                                tint = if (failed) YtmTokens.TextDim else accent,
                                modifier = Modifier.size(26.dp),
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = YtmTokens.Text,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = line,
                        style = MaterialTheme.typography.bodySmall,
                        color = YtmTokens.TextDim,
                        maxLines = if (track != null) 2 else 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = stringResource(if (busy) R.string.recognize_cancel else R.string.recognize_dismiss), tint = YtmTokens.TextDim, modifier = Modifier.size(18.dp))
                }
            }

            if (state is RecognizeState.Listening) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(24.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    repeat(24) { i ->
                        val wave = 0.35f + 0.65f * abs(sin(phase + i * 0.6f))
                        val height = 3f + 20f * state.level * if (state.hearing) wave else 0f
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(height.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(if (state.hearing) accent else YtmTokens.GlassBorder),
                        )
                    }
                }
            }

            when (state) {
                is RecognizeState.Found -> {
                    val current = state.isCurrentSong(playback)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (!current) {
                            Button(
                                onClick = { onPlay(state.track) },
                                colors = accentButtonColors(accent),
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(stringResource(R.string.recognize_play))
                            }
                        }
                        Button(
                            onClick = { onQueue(state.track) },
                            colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.08f), contentColor = YtmTokens.Text),
                        ) {
                            Icon(Icons.Rounded.PlaylistAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(stringResource(R.string.recognize_queue))
                        }
                        Button(
                            onClick = { onSearch("${state.track.title} ${state.track.artists}".trim()) },
                            colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.08f), contentColor = YtmTokens.Text),
                        ) {
                            Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                    }
                }
                is RecognizeState.Unsure -> {
                    Button(
                        onClick = { onSearch("${state.title} ${state.artist}".trim()) },
                        colors = accentButtonColors(accent),
                    ) {
                        Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.recognize_search))
                    }
                }
                else -> {
                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.08f), contentColor = YtmTokens.Text),
                    ) {
                        Text(stringResource(if (busy) R.string.recognize_cancel else R.string.recognize_dismiss))
                    }
                }
            }
        }
    }
}
