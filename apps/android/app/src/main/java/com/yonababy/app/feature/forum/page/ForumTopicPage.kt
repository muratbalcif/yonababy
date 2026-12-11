package com.yonababy.app.feature.forum.page

import com.yonababy.core.watchface.localization.localized

import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.yonababy.app.R
import com.yonababy.core.designsystem.theme.HeroTitle
import com.yonababy.core.designsystem.theme.SectionTitle
import com.yonababy.core.designsystem.theme.BodyLarge
import com.yonababy.core.designsystem.theme.Body
import com.yonababy.core.designsystem.theme.BodySmall
import com.yonababy.core.designsystem.theme.ButtonLabel
import com.yonababy.core.designsystem.theme.BadgeLabel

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
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.FavoriteBorder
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
    Column(Modifier.fillMaxSize().background(com.yonababy.core.designsystem.color.HomeBackground)) {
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
            Text(state.error ?: stringResource(R.string.topic_no_longer_here), style = BodyLarge, color = MutedInk, modifier = Modifier.padding(20.dp))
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
                    Text(stringResource(R.string.forum_comments_count, topic.replyCount), style = SectionTitle, color = Ink)
                }
                state.error?.takeIf { !state.topicMissing }?.let { message ->
                    item(key = "error") { Text(message, style = Body, color = ErrorRed) }
                }
                state.message?.let { message ->
                    item(key = "message") { Text(message, style = Body, color = Ink) }
                }
                if (state.replies.isEmpty() && !state.replyHasMore) {
                    item(key = "empty") { Text(stringResource(R.string.no_replies_yet), style = Body, color = MutedInk) }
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
                    item(key = "missing") { Text(stringResource(R.string.forum_reply_missing), style = BodySmall, color = MutedInk) }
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
            val theme = communityCategoryTheme(topic.categoryName)
            Row(
                Modifier.clip(RoundedCornerShape(16.dp)).background(theme.wash).padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(painterResource(theme.icon), contentDescription = null, tint = theme.accent, modifier = Modifier.size(16.dp))
                Text(topic.categoryName, style = BadgeLabel, color = theme.accent, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Text(topic.title, style = HeroTitle, color = Ink)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ForumAvatar(topic.nickname, 40.dp)
            Column(Modifier.weight(1f)) {
                Text(
                    if (topic.editorial) localized("loc_hospitalbaglibrary_", topic.nickname, stringResource(R.string.forum_editorial)) else topic.nickname,
                    style = ButtonLabel,
                    color = Ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(forumWhen(topic.createdAt), style = BodySmall, color = MutedInk, maxLines = 1)
            }
            if (topic.status == "visible") {
                TextButton(onClick = { model.toggleFollow(guest) }, enabled = !state.followBusy) {
                    Icon(if (topic.followed) Icons.Filled.Star else Icons.Outlined.Star, contentDescription = forumFollowLabel(topic.followed), tint = Fuchsia)
                    Text(forumFollowLabel(topic.followed), color = Fuchsia, maxLines = 1)
                }
            }
        }
        if (topic.status == "hidden") Text(stringResource(R.string.topic_was_withdrawn), style = BodySmall, color = MutedInk)
        topic.body?.takeIf { it.isNotBlank() }?.let { Text(it, style = BodyLarge, color = Ink) }
        state.notice?.takeIf { it.isNotBlank() }?.let {
            Text(it, style = BodySmall, color = MutedInk, modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(FuchsiaWash).padding(12.dp))
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(
                onClick = { model.toggleLike(guest, "topic", topic.id) },
                enabled = !state.liking.contains("topic:${topic.id}"),
            ) {
                Icon(if (topic.liked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder, contentDescription = stringResource(if (topic.liked) R.string.forum_liked else R.string.forum_like), tint = Fuchsia)
                Text(stringResource(R.string.forum_like_short, topic.likeCount), color = Fuchsia, maxLines = 1)
            }
            Text(stringResource(R.string.forum_comments_count, topic.replyCount), style = BodySmall, color = MutedInk, maxLines = 1)
            QuietLink(stringResource(R.string.forum_share), onClick = onShare)
        }
    }
}

@Composable
private fun CommentComposer(reply: String, onReply: (String) -> Unit, state: ForumUi, guest: Boolean, model: ForumActions) {
    Column(Modifier.imePadding().background(White).padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        state.replyToNickname?.let { name ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.forum_replying_line, name), style = ButtonLabel, color = Fuchsia, maxLines = 2, modifier = Modifier.weight(1f))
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
        state.fields.body?.let { Text(it, style = BodySmall, color = ErrorRed) }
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
    error?.let { Text(it, style = BodySmall, color = ErrorRed) }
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
                    supportingText = { Text(stringResource(R.string.loc_forumtopicpage_280, note.length)) },
                )
                state.fields.note?.let { Text(it, style = BodySmall, color = ErrorRed) }
                state.error?.let { Text(it, style = BodySmall, color = ErrorRed) }
            }
        },
        confirmButton = { TextButton(onClick = { model.submitReport(reason, note) }, enabled = !state.busy) { Text(stringResource(R.string.common_send)) } },
        dismissButton = { TextButton(onClick = model::dismissReport) { Text(stringResource(R.string.common_cancel)) } },
    )
}
