package com.yonababy.app.feature.forum.page

import androidx.compose.ui.res.stringResource
import com.yonababy.app.R

import com.yonababy.app.feature.forum.presentation.ForumActions

import com.yonababy.app.feature.forum.state.ForumUi

import com.yonababy.app.ui.*

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.VectorPainter
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yonababy.app.feature.forum.model.forumFollowLabel
import com.yonababy.app.feature.forum.model.forumReasons
import com.yonababy.app.feature.forum.model.forumReasonLabel
import com.yonababy.app.feature.forum.model.forumWhen
import com.yonababy.app.feature.forum.model.ownsForumPost

@Composable
fun ForumTopicPage(state: ForumUi, guest: Boolean, model: ForumActions, onBack: () -> Unit) {
    val copyTopicWasWithdrawn = stringResource(R.string.topic_was_withdrawn)
    val copyReport1 = stringResource(R.string.report)
    val copyNoRepliesYet4 = stringResource(R.string.no_replies_yet)
    val copyOtherReplies6 = stringResource(R.string.other_replies)
    val copySendReply7 = stringResource(R.string.send_reply)
    val topic = state.topic
    var reply by rememberSaveable { mutableStateOf("") }
    LaunchedEffect(state.replyStamp) {
        if (state.replyStamp > 0) reply = ""
    }
    if (state.report != null) {
        ReportDialog(state, model)
    }
    Column(
        Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenToolbar(topic?.title ?: "Konu", onBack, inset = false)
        if (state.loading && topic == null && !state.topicMissing) {
            CircularProgressIndicator(color = Clay)
        }
        if (state.topicMissing) {
            val missingTopic = stringResource(R.string.topic_no_longer_here)
            Text(state.error ?: missingTopic, color = MutedInk, fontSize = 16.sp, lineHeight = 24.sp)
        }
        state.error?.takeIf { !state.topicMissing }?.let { Text(it, color = ErrorRed, fontSize = 16.sp) }
        state.message?.let { Text(it, color = Ink, fontSize = 15.sp) }
        if (topic != null) {
            ForumPostCard {
                if (topic.categoryName.isNotBlank()) Text(topic.categoryName, color = MutedInk, fontSize = 14.sp)
                val marks = listOfNotNull(if (topic.pinned) "Sabit" else null, if (topic.resolved) "Çözüldü" else null)
                if (marks.isNotEmpty()) Text(marks.joinToString(" · "), color = Fuchsia, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Text("${topic.nickname} · ${forumWhen(topic.createdAt)}", color = MutedInk, fontSize = 14.sp)
                if (topic.status == "visible") {
                    TextButton(
                        onClick = { model.toggleFollow(guest) },
                        enabled = !state.followBusy,
                    ) {
                        Icon(
                            if (topic.followed) Icons.Filled.Star else Icons.Outlined.Star,
                            contentDescription = forumFollowLabel(topic.followed),
                        )
                        Text(forumFollowLabel(topic.followed))
                    }
                }
                if (topic.status == "hidden") {
                    Text(copyTopicWasWithdrawn, color = MutedInk, fontSize = 14.sp)
                }
                Text(topic.body.orEmpty(), color = Ink, fontSize = 16.sp, lineHeight = 24.sp)
                Notice(state.notice)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    QuietLink(
                        if (topic.liked) "Beğenildi ${topic.likeCount}" else "Beğen ${topic.likeCount}",
                        enabled = !state.liking.contains("topic:${topic.id}"),
                        onClick = { model.toggleLike(guest, "topic", topic.id) },
                    )
                    QuietLink(copyReport1, onClick = { model.requestReport(guest, "topic", topic.id) })
                }
                if (ownsForumPost(topic.id, state.ownTopicIds)) {
                    Icon(Icons.Default.Delete, contentDescription = "Yorumu Sil", modifier = Modifier.clickable{ model.startEditTopic(guest) })
                    Icon(Icons.Default.Clear, contentDescription = "Konuyu Sil", modifier = Modifier.clickable{
                        model.askDeleteTopic()
                    })
                }
                CommentTab(topic.replyCount)
                if (state.replies.isEmpty() && !state.replyHasMore) {
                    Text(copyNoRepliesYet4, color = MutedInk, fontSize = 15.sp, lineHeight = 22.sp)
                }
                state.replies.forEach { replyItem ->
                    ForumPostCard {
                        ForumReplyCard(replyItem, nested = false, state = state, guest = guest, model = model)
                    }
                }
                if (state.replyHasMore) {
                    SecondaryButton(copyOtherReplies6, enabled = !state.loading, onClick = model::loadMoreReplies)
                }
                if (state.replyMissing) {
                    Text(stringResource(R.string.forum_reply_missing), color = MutedInk, fontSize = 14.sp)
                }
                state.replyToNickname?.let { name ->
                    val target = state.replies.find { it.id == state.replyToId }
                        ?: state.threads.values.asSequence().flatMap { it.items.asSequence() }.find { it.id == state.replyToId }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.forum_replying_to, name), color = Fuchsia, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        TextButton(onClick = model::clearReplyTo) { Text(stringResource(R.string.common_cancel)) }
                    }
                    if (target?.parentReplyId != null) {
                        Text(stringResource(R.string.forum_mention, name), color = Fuchsia, fontSize = 14.sp)
                    }
                }
                OutlinedTextField(
                    value = reply,
                    onValueChange = { if (it.length <= 4000) reply = it },
                    modifier = Modifier.fillMaxWidth().aboveKeyboard(),
                    label = { Text(stringResource(R.string.forum_comment)) },
                    supportingText = { Text("${reply.length}/4000") },
                    minLines = 3,
                )
                state.fields.body?.let { Text(it, color = ErrorRed, fontSize = 14.sp) }
                if (state.busy) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CircularProgressIndicator(color = Fuchsia, modifier = Modifier.size(18.dp))
                        Text(stringResource(R.string.forum_sending), color = MutedInk, fontSize = 14.sp)
                    }
                }
                PrimaryButton(copySendReply7, enabled = !state.busy, onClick = { model.sendReply(guest, reply) })
            }
        }
    }
}

@Composable
private fun CommentTab(count: Int) {
    val label = if (count > 0) "Yorumlar · $count" else "Yorumlar"
    Text(
        label,
        color = Color.White,
        fontSize = 15.sp,
        fontWeight = FontWeight.SemiBold,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Fuchsia)
            .semantics {
                role = Role.Tab
                selected = true
                contentDescription = label
            }
            .padding(vertical = 12.dp),
    )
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
