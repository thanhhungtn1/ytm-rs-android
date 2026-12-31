package com.ytmrs.android.ui.components

import android.text.format.Formatter
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.ytmrs.android.R
import com.ytmrs.android.ui.VoiceDialogFocus
import com.ytmrs.android.ui.VoiceDownloadFailure
import com.ytmrs.android.ui.VoiceDownloadTarget
import com.ytmrs.android.ui.VoiceQueryState
import com.ytmrs.android.ui.voiceDialogFocus
import com.ytmrs.android.ui.theme.YtmTokens
import com.ytmrs.android.ui.theme.accentButtonColors
import kotlin.math.abs
import kotlin.math.sin

/** Shows model downloads, listening, and transcribing for on-device voice search. */
@Composable
fun YtmVoiceQueryDialog(
    state: VoiceQueryState,
    accent: Color,
    onConfirm: () -> Unit,
    onStop: () -> Unit,
    onCancel: () -> Unit,
) {
    if (state is VoiceQueryState.Hidden) return
    val context = LocalContext.current
    val shortSize = { bytes: Long -> Formatter.formatShortFileSize(context, bytes) }
    val downloading = state as? VoiceQueryState.Download
    val listening = state as? VoiceQueryState.Listening
    val transcribing = state as? VoiceQueryState.Transcribing
    val failed = downloading?.failure != null
    val confirmState = downloading != null && downloading.downloadedBytes == null && !failed
    val title = when {
        downloading != null -> when (val target = downloading.target) {
            is VoiceDownloadTarget.DetectionSetup ->
                stringResource(R.string.voice_search_download_setup_title)
            is VoiceDownloadTarget.LanguagePack ->
                stringResource(R.string.voice_search_download_pack_title, target.languageLabel)
        }
        listening != null -> stringResource(R.string.voice_search_listening)
        transcribing != null -> when (transcribing.languageLabel) {
            null -> stringResource(R.string.voice_search_transcribing)
            else -> stringResource(R.string.voice_search_transcribing_language, transcribing.languageLabel)
        }
        else -> ""
    }
    val line = when {
        downloading != null && downloading.failure == VoiceDownloadFailure.Space ->
            stringResource(R.string.voice_search_download_no_space, shortSize(downloading.totalBytes * 2))
        downloading != null && failed -> stringResource(R.string.voice_search_download_failed)
        downloading != null && confirmState -> when (val target = downloading.target) {
            is VoiceDownloadTarget.DetectionSetup ->
                stringResource(R.string.voice_search_download_setup_message, shortSize(downloading.totalBytes))
            is VoiceDownloadTarget.LanguagePack ->
                stringResource(
                    R.string.voice_search_download_pack_message,
                    target.languageLabel,
                    shortSize(downloading.totalBytes),
                )
        }
        downloading != null -> {
            val downloaded = downloading.downloadedBytes ?: 0L
            stringResource(
                R.string.voice_search_download_progress,
                shortSize(downloaded),
                shortSize(downloading.totalBytes),
            )
        }
        listening != null -> stringResource(R.string.voice_search_listening_line)
        else -> ""
    }

    Dialog(onDismissRequest = onCancel) {
        val primaryFocus = remember { FocusRequester() }
        val focusPhase = voiceDialogFocus(state)
        val wantsPrimaryFocus = focusPhase == VoiceDialogFocus.Confirm ||
            focusPhase == VoiceDialogFocus.Retry ||
            focusPhase == VoiceDialogFocus.Listening
        LaunchedEffect(focusPhase) {
            if (wantsPrimaryFocus) runCatching { primaryFocus.requestFocus() }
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
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center,
                ) {
                    when {
                        transcribing != null -> CircularProgressIndicator(
                            color = accent,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(20.dp),
                        )
                        failed -> Icon(
                            Icons.Rounded.Close,
                            contentDescription = null,
                            tint = YtmTokens.TextDim,
                            modifier = Modifier.size(20.dp),
                        )
                        else -> Icon(
                            Icons.Rounded.Mic,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(20.dp),
                        )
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
                    if (line.isNotBlank()) {
                        Text(
                            text = line,
                            style = MaterialTheme.typography.bodySmall,
                            color = YtmTokens.TextDim,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                IconButton(onClick = onCancel, modifier = Modifier.size(34.dp)) {
                    Icon(
                        Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.voice_search_cancel),
                        tint = YtmTokens.TextDim,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            if (listening != null) {
                val phase by rememberInfiniteTransition(label = "voice-search").animateFloat(
                    initialValue = 0f,
                    targetValue = (Math.PI * 2).toFloat(),
                    animationSpec = infiniteRepeatable(tween(durationMillis = 1300, easing = LinearEasing)),
                    label = "voice-search-phase",
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(24.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    repeat(24) { i ->
                        val wave = 0.35f + 0.65f * abs(sin(phase + i * 0.6f))
                        val barHeight = 3f + 20f * listening.level * if (listening.hearing) wave else 0f
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(barHeight.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(if (listening.hearing) accent else YtmTokens.GlassBorder),
                        )
                    }
                }
            }

            if (downloading != null && downloading.downloadedBytes != null && !failed) {
                val fraction = if (downloading.totalBytes > 0) {
                    (downloading.downloadedBytes.toFloat() / downloading.totalBytes).coerceIn(0f, 1f)
                } else {
                    0f
                }
                LinearProgressIndicator(
                    progress = { fraction },
                    color = accent,
                    trackColor = Color.White.copy(alpha = 0.12f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp)),
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val neutral = ButtonDefaults.buttonColors(
                    containerColor = Color.White.copy(alpha = 0.08f),
                    contentColor = YtmTokens.Text,
                )
                when {
                    confirmState -> {
                        Button(
                            onClick = onConfirm,
                            colors = accentButtonColors(accent),
                            modifier = Modifier.focusRequester(primaryFocus),
                        ) {
                            Text(stringResource(R.string.voice_search_download))
                        }
                        Button(onClick = onCancel, colors = neutral) {
                            Text(stringResource(R.string.voice_search_cancel))
                        }
                    }
                    failed -> {
                        Button(
                            onClick = onConfirm,
                            colors = accentButtonColors(accent),
                            modifier = Modifier.focusRequester(primaryFocus),
                        ) {
                            Text(stringResource(R.string.voice_search_retry))
                        }
                        Button(onClick = onCancel, colors = neutral) {
                            Text(stringResource(R.string.voice_search_cancel))
                        }
                    }
                    downloading != null -> {
                        Button(onClick = onCancel, colors = neutral) {
                            Text(stringResource(R.string.voice_search_cancel))
                        }
                    }
                    listening != null -> {
                        Button(
                            onClick = onStop,
                            colors = accentButtonColors(accent),
                            modifier = Modifier.focusRequester(primaryFocus),
                        ) {
                            Text(stringResource(R.string.voice_search_stop))
                        }
                        Button(onClick = onCancel, colors = neutral) {
                            Text(stringResource(R.string.voice_search_cancel))
                        }
                    }
                    transcribing != null -> {
                        Button(onClick = onCancel, colors = neutral) {
                            Text(stringResource(R.string.voice_search_cancel))
                        }
                    }
                }
            }
        }
    }
}
