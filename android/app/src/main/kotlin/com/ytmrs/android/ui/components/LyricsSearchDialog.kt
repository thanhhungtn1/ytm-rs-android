package com.ytmrs.android.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.ytmrs.android.ui.MainViewModel
import com.ytmrs.android.ui.theme.YtmTokens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import uniffi.ytm_android_ffi.FfiLyricsSourceResult
import uniffi.ytm_android_ffi.FfiTrack

/** A lyrics file larger than this is refused before parsing (the core caps it too). */
private const val MAX_IMPORT_BYTES = 512 * 1024

private fun formatDurationInput(secs: UInt?): String {
    val s = secs?.toLong() ?: return ""
    return "%d:%02d".format(s / 60, s % 60)
}

/**
 * Search lyrics with the listener's own metadata, pick a source, or import a local
 * `.lrc`/text file (desktop #794). Picking or importing saves that source as this song's
 * custom lyrics. The dialog goes away when the song changes under it.
 */
@Composable
fun LyricsSearchDialog(
    vm: MainViewModel,
    track: FfiTrack,
    accent: Color,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val openedFor = remember { track.id }
    LaunchedEffect(track.id) {
        if (track.id != openedFor) onDismiss()
    }

    var title by remember(track.id) { mutableStateOf(track.title) }
    var artist by remember(track.id) {
        mutableStateOf(track.artistsDetail.firstOrNull()?.name ?: track.artists)
    }
    var album by remember(track.id) { mutableStateOf(track.album ?: "") }
    var durationText by remember(track.id) { mutableStateOf(formatDurationInput(track.durationSecs)) }
    var searching by remember { mutableStateOf(false) }
    var searched by remember { mutableStateOf(false) }
    var results by remember { mutableStateOf<List<FfiLyricsSourceResult>>(emptyList()) }
    var savingKey by remember { mutableStateOf<String?>(null) }

    fun save(source: FfiLyricsSourceResult) {
        savingKey = source.providerKey
        vm.player.saveCustomLyrics(source) { res ->
            savingKey = null
            res.fold(
                onSuccess = {
                    vm.showToast("Lyrics saved for this song")
                    onDismiss()
                },
                onFailure = { err -> vm.showToast(err.localizedMessage ?: "Couldn't save those lyrics") },
            )
        }
    }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val text = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        val bytes = input.readBytes()
                        if (bytes.size > MAX_IMPORT_BYTES) null else bytes.toString(Charsets.UTF_8)
                    }
                }.getOrNull()
            }
            if (text == null) {
                vm.showToast("That file is too large or couldn't be read")
                return@launch
            }
            vm.player.importCustomLyrics(text) { res ->
                res.fold(
                    onSuccess = {
                        vm.showToast("Lyrics imported for this song")
                        onDismiss()
                    },
                    onFailure = { err -> vm.showToast(err.localizedMessage ?: "No lyrics found in that file") },
                )
            }
        }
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
            Text(
                text = "Search lyrics",
                style = MaterialTheme.typography.titleMedium,
                color = YtmTokens.Text,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "Wrong lyrics, or none? Search with corrected details, pick a source, or import a .lrc file.",
                style = MaterialTheme.typography.bodySmall,
                color = YtmTokens.TextDim,
            )
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = artist,
                    onValueChange = { artist = it },
                    label = { Text("Artist") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = album,
                        onValueChange = { album = it },
                        label = { Text("Album (optional)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = durationText,
                        onValueChange = { durationText = it },
                        label = { Text("Length m:ss") },
                        singleLine = true,
                        modifier = Modifier.width(130.dp),
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Button(
                    onClick = {
                        val durationTextTrimmed = durationText.trim()
                        val parsed = if (durationTextTrimmed.isEmpty()) null else vm.repository.parseLyricsDuration(durationTextTrimmed)
                        if (durationTextTrimmed.isNotEmpty() && parsed == null) {
                            vm.showToast("Length doesn't look like m:ss")
                            return@Button
                        }
                        searching = true
                        searched = false
                        results = emptyList()
                        vm.player.searchLyricsManually(
                            title = title,
                            artist = artist,
                            album = album.takeIf { it.isNotBlank() },
                            durationSecs = parsed ?: track.durationSecs,
                        ) { res ->
                            searching = false
                            searched = true
                            res.fold(
                                onSuccess = { results = it },
                                onFailure = { err -> vm.showToast(err.localizedMessage ?: "Search failed") },
                            )
                        }
                    },
                    enabled = !searching && savingKey == null,
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = YtmTokens.Text),
                ) {
                    Text(if (searching) "Searching…" else "Search")
                }
                OutlinedButton(
                    onClick = { importLauncher.launch(arrayOf("text/*", "application/octet-stream")) },
                    enabled = savingKey == null,
                ) {
                    Text("Import .lrc file", color = YtmTokens.Text)
                }
                Spacer(modifier = Modifier.weight(1f))
                TextButton(onClick = onDismiss) {
                    Text("Cancel", color = YtmTokens.TextDim)
                }
            }
            if (searching) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(modifier = Modifier.height(18.dp).width(18.dp), color = accent)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("Asking every lyrics source…", style = MaterialTheme.typography.bodySmall, color = YtmTokens.TextDim)
                }
            } else if (searched && results.isEmpty()) {
                Text(
                    text = "No lyrics found for that search.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = YtmTokens.TextDim,
                )
            } else if (results.isNotEmpty()) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 300.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    items(results, key = { it.providerKey }) { source ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.White.copy(alpha = 0.05f))
                                .clickable(enabled = savingKey == null) { save(source) }
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                        ) {
                            Text(
                                text = "${source.sourceName} · ${source.syncKind} · ${source.lines.size} lines" +
                                    if (savingKey == source.providerKey) " · saving…" else "",
                                style = MaterialTheme.typography.bodyMedium,
                                color = YtmTokens.Text,
                                fontWeight = FontWeight.SemiBold,
                            )
                            if (source.preview.isNotBlank()) {
                                Text(
                                    text = source.preview,
                                    style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
                                    color = YtmTokens.TextDim,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
        }
    }
}
