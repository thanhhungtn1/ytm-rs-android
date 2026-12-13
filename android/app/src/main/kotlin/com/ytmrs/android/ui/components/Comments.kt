package com.ytmrs.android.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.ytmrs.android.media.PlaybackState
import com.ytmrs.android.ui.MainViewModel
import com.ytmrs.android.ui.UiState
import com.ytmrs.android.ui.theme.YtmTokens
import org.json.JSONArray
import org.json.JSONObject

/** One comment row (desktop `src/ui/comments.rs` `Comment`, top level + inline replies). */
data class CommentNodeUi(
    val id: String,
    val author: String,
    val avatarUrl: String,
    val published: String,
    val text: String,
    val likes: String,
    val liked: Boolean,
    val hearted: Boolean,
    val creator: Boolean,
    val replyCount: String,
    val likeAction: String?,
    val unlikeAction: String?,
    val replyParams: String?,
    val repliesToken: String?,
    val replies: List<CommentNodeUi> = emptyList(),
)

data class CommentsPageUi(
    val items: List<CommentNodeUi>,
    val nextToken: String?,
    val createParams: String?,
    val off: Boolean,
)

private fun JSONObject.str(key: String): String {
    if (!has(key) || isNull(key)) return ""
    val v = opt(key)
    return if (v is String) v else v.toString()
}

private fun JSONObject.obj(key: String): JSONObject? =
    if (!has(key) || isNull(key)) null else optJSONObject(key)

private fun JSONObject.arr(key: String): JSONArray? =
    if (!has(key) || isNull(key)) null else optJSONArray(key)

/** The first string keyed [key] anywhere under `v` (desktop `find_str`). */
private fun findStr(v: Any?, key: String): String? {
    when (v) {
        is JSONObject -> {
            if (v.has(key) && !v.isNull(key)) {
                val found = v.opt(key)
                if (found is String) return found
            }
            val keys = v.keys()
            while (keys.hasNext()) {
                findStr(v.opt(keys.next()), key)?.let { return it }
            }
        }
        is JSONArray -> for (i in 0 until v.length()) findStr(v.opt(i), key)?.let { return it }
    }
    return null
}

private fun continuationItems(root: JSONObject): List<JSONObject> {
    val out = mutableListOf<JSONObject>()
    val endpoints = root.arr("onResponseReceivedEndpoints") ?: return out
    for (i in 0 until endpoints.length()) {
        val ep = endpoints.optJSONObject(i) ?: continue
        for (k in listOf("reloadContinuationItemsCommand", "appendContinuationItemsAction")) {
            val items = ep.obj(k)?.arr("continuationItems") ?: continue
            for (j in 0 until items.length()) items.optJSONObject(j)?.let { out += it }
        }
    }
    return out
}

private fun tokenOf(cir: JSONObject): String? =
    cir.obj("continuationEndpoint")?.obj("continuationCommand")?.str("token")?.takeIf { it.isNotEmpty() }
        ?: cir.obj("button")?.obj("buttonRenderer")?.obj("command")?.obj("continuationCommand")?.str("token")?.takeIf { it.isNotEmpty() }

private fun comment(
    vm: JSONObject,
    mutsByKey: Map<String, JSONObject>,
    repliesToken: String?,
): CommentNodeUi? {
    if (!vm.has("commentKey") && vm.has("commentViewModel") && !vm.isNull("commentViewModel")) {
        return vm.obj("commentViewModel")?.let { comment(it, mutsByKey, repliesToken) }
    }
    fun byKey(keyObj: JSONObject?, key: String): JSONObject? {
        val keyStr = keyObj?.str(key)?.takeIf { it.isNotEmpty() } ?: return null
        return mutsByKey[keyStr]
    }
    val payload = byKey(vm, "commentKey") ?: return null
    val e = payload.obj("commentEntityPayload") ?: return null
    val state = byKey(vm, "toolbarStateKey")?.obj("engagementToolbarStateEntityPayload")
    val surface = byKey(vm, "toolbarSurfaceKey")?.obj("engagementToolbarSurfaceEntityPayload")
    fun action(k: String): String? = surface?.obj(k)?.obj("innertubeCommand")?.obj("performCommentActionEndpoint")?.str("action")?.takeIf { it.isNotEmpty() }
    val author = e.obj("author")
    val props = e.obj("properties")
    val toolbar = e.obj("toolbar")
    return CommentNodeUi(
        id = vm.str("commentId"),
        author = author?.str("displayName") ?: "",
        avatarUrl = author?.str("avatarThumbnailUrl") ?: "",
        published = props?.str("publishedTime") ?: "",
        text = props?.obj("content")?.str("content") ?: "",
        likes = toolbar?.str("likeCountNotliked") ?: "",
        liked = state?.str("likeState") == "TOOLBAR_LIKE_STATE_LIKED",
        hearted = state?.str("heartState") == "TOOLBAR_HEART_STATE_HEARTED",
        creator = author?.optBoolean("isCreator", false) ?: false,
        replyCount = toolbar?.str("replyCount") ?: "",
        likeAction = action("likeCommand"),
        unlikeAction = action("unlikeCommand"),
        replyParams = findStr(surface?.obj("replyCommand"), "createReplyParams"),
        repliesToken = repliesToken,
    )
}

private fun nodes(
    items: List<JSONObject>,
    mutsByKey: Map<String, JSONObject>,
    depth: Int,
    out: MutableList<CommentNodeUi>,
    nextToken: MutableStateNextToken,
) {
    for (item in items) {
        val thread = item.obj("commentThreadRenderer")
        val more = item.obj("continuationItemRenderer")
        if (thread != null) {
            val subsArr = thread.obj("replies")?.obj("commentRepliesRenderer")?.arr("subThreads")
            val subs = buildList {
                if (subsArr != null) for (i in 0 until subsArr.length()) subsArr.optJSONObject(i)?.let { add(it) }
            }
            val token = if (depth == 0) subs.firstNotNullOfOrNull { tokenOf(it.obj("continuationItemRenderer") ?: return@firstNotNullOfOrNull null) } else null
            val threadVm = thread.obj("commentViewModel")?.obj("commentViewModel") ?: thread.obj("commentViewModel")
            val main = threadVm?.let { comment(it, mutsByKey, token) }
            val inlineReplies = mutableListOf<CommentNodeUi>()
            if (depth == 0 && subs.isNotEmpty()) {
                // One level of replies comes inline (desktop depth+nested subThreads).
                val subNodes = mutableListOf<CommentNodeUi>()
                nodes(subs, mutsByKey, 1, subNodes, nextToken)
                inlineReplies += subNodes
            }
            if (main != null) out += main.copy(replies = inlineReplies)
        } else if (item.has("commentViewModel") && !item.isNull("commentViewModel")) {
            item.obj("commentViewModel")?.let { vm -> comment(vm, mutsByKey, null)?.let { out += it } }
        } else if (more != null) {
            val token = tokenOf(more)
            if (token != null && nextToken.value == null) nextToken.value = token
        }
    }
}

private class MutableStateNextToken(var value: String? = null)

/**
 * Parse one comments page (desktop `comments.rs`): continuation items resolved through
 * the entity-batch mutations, top-level threads with one inline reply level.
 */
fun parseCommentsPage(json: String): CommentsPageUi {
    val root = runCatching { JSONObject(json) }.getOrNull()
        ?: return CommentsPageUi(emptyList(), null, null, off = false)
    if (root.optBoolean("commentsOff", false)) {
        return CommentsPageUi(emptyList(), null, null, off = true)
    }
    val mutsByKey = mutableMapOf<String, JSONObject>()
    val muts = root.obj("frameworkUpdates")?.obj("entityBatchUpdate")?.arr("mutations")
    if (muts != null) {
        for (i in 0 until muts.length()) {
            val m = muts.optJSONObject(i) ?: continue
            val key = m.str("entityKey")
            val payload = m.obj("payload")
            if (key.isNotEmpty() && payload != null) mutsByKey[key] = payload
        }
    }
    val nextToken = MutableStateNextToken()
    val items = mutableListOf<CommentNodeUi>()
    nodes(continuationItems(root), mutsByKey, 0, items, nextToken)
    return CommentsPageUi(
        items = items,
        nextToken = nextToken.value,
        createParams = findStr(root, "createCommentParams"),
        off = false,
    )
}

/**
 * The Comments tab (desktop `ui/comments.rs`, top level + one inline reply level):
 * like/reply/post through the core's raw-JSON comment actions, reloads after posting.
 */
@Composable
fun CommentsTab(
    vm: MainViewModel,
    ui: UiState,
    playback: PlaybackState,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    val track = playback.currentTrack
    LaunchedEffect(track?.id) {
        track?.id?.let { vm.loadComments(it) }
    }
    var draft by remember(track?.id) { mutableStateOf("") }
    Column(modifier = modifier) {
        when {
            track == null -> Unit
            ui.commentsLoading && ui.commentsItems.isEmpty() -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = accent)
                }
            }
            ui.commentsOff -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        "Comments are turned off for this song",
                        style = MaterialTheme.typography.bodyLarge,
                        color = YtmTokens.TextDim,
                    )
                }
            }
            ui.commentsError != null && ui.commentsItems.isEmpty() -> {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        ui.commentsError ?: "Couldn't load comments",
                        style = MaterialTheme.typography.bodyLarge,
                        color = YtmTokens.TextDim,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                    TextButton(onClick = { vm.refreshComments(track.id) }) {
                        Text("Try again", color = accent)
                    }
                }
            }
            else -> {
                if (ui.account.signedIn && ui.commentsCreateParams != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    ) {
                        OutlinedTextField(
                            value = draft,
                            onValueChange = { draft = it },
                            placeholder = { Text("Add a comment…") },
                            modifier = Modifier.weight(1f),
                            maxLines = 3,
                        )
                        TextButton(
                            enabled = draft.isNotBlank(),
                            onClick = {
                                val body = JSONObject()
                                    .put("createCommentParams", ui.commentsCreateParams)
                                    .put("commentText", draft.trim())
                                    .toString()
                                vm.actOnComment("comment/create_comment", body, thenReloadVideoId = track.id)
                                draft = ""
                            },
                        ) {
                            Text("Post", color = accent)
                        }
                    }
                }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    items(ui.commentsItems, key = { it.id.ifEmpty { it.author + it.text.hashCode() } }) { node ->
                        CommentRow(vm = vm, ui = ui, node = node, accent = accent, depth = 0, trackId = track?.id)
                    }
                    if (ui.commentsNextToken != null) {
                        item {
                            TextButton(
                                onClick = { vm.loadMoreComments() },
                                enabled = !ui.commentsLoading,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(if (ui.commentsLoading) "Loading…" else "Load more comments", color = accent)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CommentRow(
    vm: MainViewModel,
    ui: UiState,
    node: CommentNodeUi,
    accent: Color,
    depth: Int,
    trackId: String?,
) {
    var replyOpen by remember(node.id) { mutableStateOf(false) }
    var replyDraft by remember(node.id) { mutableStateOf("") }
    Column(modifier = Modifier.padding(start = (depth * 28).dp)) {
        Row {
            if (node.avatarUrl.isNotBlank()) {
                AsyncImage(
                    model = node.avatarUrl,
                    contentDescription = node.author,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size((if (depth == 0) 38 else 30).dp)
                        .clip(CircleShape)
                        .background(YtmTokens.GlassPanel),
                )
                Spacer(Modifier.width(10.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        node.author,
                        style = MaterialTheme.typography.labelLarge,
                        color = YtmTokens.Text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (node.creator) {
                        Spacer(Modifier.width(6.dp))
                        Text(
                            "Creator",
                            style = MaterialTheme.typography.labelSmall,
                            color = YtmTokens.TextFaint,
                        )
                    }
                    if (node.published.isNotBlank()) {
                        Spacer(Modifier.width(8.dp))
                        Text(
                            node.published,
                            style = MaterialTheme.typography.labelSmall,
                            color = YtmTokens.TextFaint,
                        )
                    }
                    if (node.hearted) {
                        Spacer(Modifier.width(6.dp))
                        Text(
                            "♥",
                            style = MaterialTheme.typography.labelMedium,
                            color = accent,
                        )
                    }
                }
                if (node.text.isNotBlank()) {
                    Text(
                        node.text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = YtmTokens.Text,
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val action = if (node.liked) node.unlikeAction else node.likeAction
                    IconButton(
                        onClick = {
                            if (action != null) {
                                val body = JSONObject().put("actions", JSONArray().put(action)).toString()
                                vm.actOnComment("comment/perform_comment_action", body, thenReloadVideoId = trackId)
                            }
                        },
                        enabled = action != null,
                        modifier = Modifier.size(32.dp),
                    ) {
                        Icon(
                            if (node.liked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = "Like",
                            tint = if (node.liked) accent else YtmTokens.TextDim,
                            modifier = Modifier.size(17.dp),
                        )
                    }
                    if (node.likes.isNotBlank()) {
                        Text(
                            node.likes,
                            style = MaterialTheme.typography.labelMedium,
                            color = YtmTokens.TextDim,
                        )
                    }
                    if (ui.account.signedIn && node.replyParams != null) {
                        TextButton(onClick = { replyOpen = !replyOpen }) {
                            Text("Reply", color = YtmTokens.TextDim)
                        }
                    }
                    if (node.replyCount.isNotBlank() && node.replyCount != "0") {
                        Text(
                            "${node.replyCount} replies",
                            style = MaterialTheme.typography.labelMedium,
                            color = YtmTokens.TextFaint,
                        )
                    }
                }
                if (replyOpen && node.replyParams != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = replyDraft,
                            onValueChange = { replyDraft = it },
                            placeholder = { Text("Reply…") },
                            modifier = Modifier.weight(1f),
                            maxLines = 3,
                        )
                        TextButton(
                            enabled = replyDraft.isNotBlank(),
                            onClick = {
                                val body = JSONObject()
                                    .put("createReplyParams", node.replyParams)
                                    .put("commentText", replyDraft.trim())
                                    .toString()
                                vm.actOnComment("comment/create_comment_reply", body, thenReloadVideoId = trackId)
                                replyOpen = false
                                replyDraft = ""
                            },
                        ) {
                            Text("Post", color = accent)
                        }
                    }
                }
                for (reply in node.replies) {
                    CommentRow(vm = vm, ui = ui, node = reply, accent = accent, depth = depth + 1, trackId = trackId)
                }
                val token = node.repliesToken
                if (token != null) {
                    TextButton(onClick = { vm.loadCommentReplies(node.id, token) }) {
                        Text("View replies", color = accent)
                    }
                }
            }
        }
    }
}
