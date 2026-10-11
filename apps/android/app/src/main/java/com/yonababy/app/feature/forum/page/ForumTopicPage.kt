package com.yonababy.app.feature.forum.page

import androidx.compose.ui.res.stringResource
import com.yonababy.app.R

import com.yonababy.app.feature.forum.presentation.ForumActions

import com.yonababy.app.feature.forum.state.ForumUi

import com.yonababy.app.ui.*

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.VectorPainter
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yonababy.app.feature.forum.model.forumFollowLabel
import com.yonababy.app.feature.forum.model.forumReasons
import com.yonababy.app.feature.forum.model.forumReasonLabel
import com.yonababy.app.feature.forum.model.forumWhen
import com.yonababy.app.feature.forum.model.ownsForumPost

@Composable
fun ForumTopicPage(state: ForumUi, guest: Boolean, model: ForumActions, onBack: () -> Unit) {
    val topic = state.topic
    val list = rememberLazyListState()
    var reply by rememberSaveable { mutableStateOf("") }
    var menu by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    val shareLabel = stringResource(R.string.forum_share)
    var highlight by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(state.replyStamp) {
        if (state.replyStamp > 0) reply = ""
    }
    LaunchedEffect(state.highlightReplyId, state.replies.map { it.id }) {
        val id = state.highlightReplyId ?: return@LaunchedEffect
        highlight = id
        val index = state.replies.indexOfFirst { it.id == id }
        if (index >= 0) list.animateScrollToItem(index + 1)
        delay(1600)
        if (highlight == id) highlight = null
    }
    if (state.report != null) {
        ReportDialog(state, model)
    }
    Column(Modifier.fillMaxSize().background(White)) {
        ScreenToolbar(stringResource(R.string.forum_discussion), onBack, inset = false) {
            if (topic != null) {
                IconButton(onClick = { menu = true }) {
                    Icon(Icons.Filled.MoreVert, contentDescription = stringResource(R.string.forum_menu), tint = Ink)
                }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    if (ownsForumPost(topic.id, state.ownTopicIds)) {
                        DropdownMenuItem(text = { Text(stringResource(R.string.common_edit)) }, onClick = { menu = false; model.startEditTopic(guest) })
                        DropdownMenuItem(text = { Text(stringResource(R.string.common_delete)) }, onClick = { menu = false; model.askDeleteTopic() })
                    } else {
                        DropdownMenuItem(text = { Text(stringResource(R.string.report)) }, onClick = { menu = false; model.requestReport(guest, "topic", topic.id) })
                    }
                }
            }
        }
        if (state.loading && topic == null && !state.topicMissing) {
            CircularProgressIndicator(color = Fuchsia, modifier = Modifier.padding(24.dp))
        }
        if (state.topicMissing) {
            Text(state.error ?: stringResource(R.string.topic_no_longer_here), color = MutedInk, fontSize = 16.sp, lineHeight = 24.sp, modifier = Modifier.padding(20.dp))
        }
        if (topic != null) {
            LazyColumn(
                state = list,
                modifier = Modifier.weight(1f),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item(key = "topic") {
                    TopicBody(topic, state, guest, model) {
                        val text = listOf(topic.title, topic.body.orEmpty()).filter { it.isNotBlank() }.joinToString("\n\n")
                        context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, text)
                        }, shareLabel))
                    }
                }
                item(key = "comments") {
                    Text(stringResource(R.string.forum_comments_count, topic.replyCount), color = Ink, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                }
                state.error?.takeIf { !state.topicMissing }?.let { message ->
                    item(key = "error") { Text(message, color = ErrorRed, fontSize = 15.sp) }
                }
                state.message?.let { message ->
                    item(key = "message") { Text(message, color = Ink, fontSize = 15.sp) }
                }
                if (state.replies.isEmpty() && !state.replyHasMore) {
                    item(key = "empty") { Text(stringResource(R.string.no_replies_yet), color = MutedInk, fontSize = 15.sp, lineHeight = 22.sp) }
                }
                items(state.replies, key = { it.id }) { replyItem ->
                    ForumPostCard {
                        ForumReplyCard(replyItem, nested = false, state = state, guest = guest, model = model, highlighted = highlight == replyItem.id, pulseId = highlight)
                    }
                }
                if (state.replyHasMore) {
                    item(key = "more") { SecondaryButton(stringResource(R.string.other_replies), enabled = !state.loading, onClick = model::loadMoreReplies) }
                }
                if (state.replyMissing) {
                    item(key = "missing") { Text(stringResource(R.string.forum_reply_missing), color = MutedInk, fontSize = 14.sp) }
                }
            }
            CommentComposer(reply, { reply = it }, state, guest, model)
        }
    }
}

@Composable
private fun TopicBody(topic: com.yonababy.app.feature.forum.model.ForumTopic, state: ForumUi, guest: Boolean, model: ForumActions, onShare: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (topic.categoryName.isNotBlank()) {
            Text(
                topic.categoryName,
                color = Fuchsia,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.clip(RoundedCornerShape(12.dp)).background(FuchsiaWash).padding(horizontal = 10.dp, vertical = 6.dp),
            )
        }
        Text(topic.title, color = Ink, fontSize = 28.sp, fontWeight = FontWeight.SemiBold, lineHeight = 34.sp)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ForumAvatar(topic.nickname, 40.dp)
            Column(Modifier.weight(1f)) {
                Text(topic.nickname, color = Ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(forumWhen(topic.createdAt), color = MutedInk, fontSize = 13.sp, maxLines = 1)
            }
            if (topic.status == "visible") {
                TextButton(onClick = { model.toggleFollow(guest) }, enabled = !state.followBusy) {
                    Icon(if (topic.followed) Icons.Filled.Star else Icons.Outlined.Star, contentDescription = forumFollowLabel(topic.followed), tint = Fuchsia)
                    Text(forumFollowLabel(topic.followed), color = Fuchsia, maxLines = 1)
                }
            }
        }
        if (topic.status == "hidden") Text(stringResource(R.string.topic_was_withdrawn), color = MutedInk, fontSize = 14.sp)
        topic.body?.takeIf { it.isNotBlank() }?.let { Text(it, color = Ink, fontSize = 16.sp, lineHeight = 24.sp) }
        state.notice?.takeIf { it.isNotBlank() }?.let {
            Text(it, color = MutedInk, fontSize = 13.sp, lineHeight = 18.sp, modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(FuchsiaWash).padding(12.dp))
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            QuietLink(
                if (topic.liked) "${stringResource(R.string.forum_liked)} ${topic.likeCount}" else "${stringResource(R.string.forum_like)} ${topic.likeCount}",
                enabled = !state.liking.contains("topic:${topic.id}"),
                onClick = { model.toggleLike(guest, "topic", topic.id) },
            )
            Text(stringResource(R.string.forum_comments_count, topic.replyCount), color = MutedInk, fontSize = 14.sp, maxLines = 1)
            QuietLink(stringResource(R.string.forum_share), onClick = onShare)
        }
    }
}

@Composable
private fun CommentComposer(reply: String, onReply: (String) -> Unit, state: ForumUi, guest: Boolean, model: ForumActions) {
    Column(Modifier.imePadding().background(White).padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        state.replyToNickname?.let { name ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.forum_replying_line, name), color = Fuchsia, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, modifier = Modifier.weight(1f))
                TextButton(onClick = model::clearReplyTo) { Text(stringResource(R.string.common_cancel)) }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = reply,
                onValueChange = { if (it.length <= 4000) onReply(it) },
                modifier = Modifier.weight(1f),
                placeholder = { Text(stringResource(R.string.forum_write_comment)) },
                minLines = 1,
                maxLines = 4,
            )
            TextButton(onClick = { model.sendReply(guest, reply) }, enabled = !state.busy && reply.isNotBlank()) {
                Text(if (state.busy) stringResource(R.string.forum_sending) else stringResource(R.string.common_send), color = Fuchsia, maxLines = 1)
            }
        }
        state.fields.body?.let { Text(it, color = ErrorRed, fontSize = 13.sp) }
    }
}

@Composable
private fun ForumPostCard(content: @Composable () -> Unit) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color.White,
        border = BorderStroke(1.dp, Border),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { content() }
    }
}

@Composable
internal fun ReplyEditor(initial: String, error: String?, busy: Boolean, onSave: (String) -> Unit, onCancel: () -> Unit) {
    var text by rememberSaveable(initial) { mutableStateOf(initial) }
    OutlinedTextField(value = text, onValueChange = { if (it.length <= 4000) text = it }, modifier = Modifier.fillMaxWidth().aboveKeyboard(), minLines = 3)
    error?.let { Text(it, color = ErrorRed, fontSize = 14.sp) }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TextButton(onClick = { onSave(text) }, enabled = !busy) { Text(stringResource(R.string.common_save)) }
        TextButton(onClick = onCancel) { Text(stringResource(R.string.common_cancel)) }
    }
}

@Composable
private fun ReportDialog(state: ForumUi, model: ForumActions) {
    var reason by rememberSaveable { mutableStateOf("spam") }
    var note by rememberSaveable { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = model::dismissReport,
        title = { Text(stringResource(R.string.report)) },
        text = {
            Column(
                Modifier.imePadding().heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                forumReasons.forEach { code ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = reason == code, onClick = { reason = code })
                        Text(forumReasonLabel(code), color = Ink)
                    }
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { if (it.length <= 280) note = it },
                    modifier = Modifier.fillMaxWidth().aboveKeyboard(),
                    label = { Text(stringResource(R.string.note_optional)) },
                    supportingText = { Text("${note.length}/280") },
                )
                state.fields.note?.let { Text(it, color = ErrorRed, fontSize = 14.sp) }
                state.error?.let { Text(it, color = ErrorRed, fontSize = 14.sp) }
            }
        },
        confirmButton = { TextButton(onClick = { model.submitReport(reason, note) }, enabled = !state.busy) { Text(stringResource(R.string.common_send)) } },
        dismissButton = { TextButton(onClick = model::dismissReport) { Text(stringResource(R.string.common_cancel)) } },
    )
}
