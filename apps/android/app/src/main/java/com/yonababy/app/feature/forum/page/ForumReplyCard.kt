package com.yonababy.app.feature.forum.page


import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.yonababy.app.R
import com.yonababy.app.feature.forum.model.ForumReply
import com.yonababy.app.feature.forum.model.forumInitial
import com.yonababy.app.feature.forum.model.forumWhen
import com.yonababy.app.feature.forum.model.ownsForumPost
import com.yonababy.app.feature.forum.presentation.ForumActions
import com.yonababy.app.feature.forum.state.ForumThread
import com.yonababy.app.feature.forum.state.ForumUi
import com.yonababy.app.ui.Fuchsia
import com.yonababy.app.ui.FuchsiaWash
import com.yonababy.app.ui.Ink
import com.yonababy.app.ui.MutedInk
import com.yonababy.app.ui.QuietLink
import com.yonababy.app.ui.SecondaryButton
import com.yonababy.core.designsystem.theme.BadgeLabel
import com.yonababy.core.designsystem.theme.Body
import com.yonababy.core.designsystem.theme.BodySmall
import com.yonababy.core.designsystem.theme.Caption
import com.yonababy.core.designsystem.theme.CardTitle

@Composable
internal fun ForumReplyCard(
    reply: ForumReply,
    nested: Boolean,
    state: ForumUi,
    guest: Boolean,
    model: ForumActions,
    highlighted: Boolean = false,
    pulseId: String? = null,
) {
    val deleted = reply.status == "deleted"
    val mine = ownsForumPost(reply.id, state.ownReplyIds)
    val thread = if (nested) null else state.threads[reply.id]
    Column(
        Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (highlighted) FuchsiaWash else androidx.compose.ui.graphics.Color.Transparent)
            .padding(if (highlighted) 8.dp else 0.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
            ForumAvatar(reply.nickname, if (nested) 28.dp else 40.dp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                val editorial = if (reply.editorial) " · ${stringResource(R.string.forum_editorial)}" else ""
                Text(stringResource(R.string.loc_forumreplycard_, reply.nickname, editorial, forumWhen(reply.createdAt)), style = Caption, color = MutedInk)
                if (deleted) {
                    Text(stringResource(R.string.forum_reply_deleted), style = BodySmall, color = MutedInk)
                } else {
                    if (reply.status == "hidden") {
                        Text(stringResource(R.string.reply_was_withdrawn), style = BodySmall, color = MutedInk)
                    }
                    reply.targetNickname?.let { name ->
                        Text(stringResource(R.string.forum_mention, name), style = BadgeLabel, color = Fuchsia)
                    }
                    if (state.editingReplyId == reply.id) {
                        ReplyEditor(reply.body, state.fields.body, state.busy, onSave = { model.saveReply(reply.id, it) }, onCancel = model::cancelEditReply)
                    } else {
                        Text(reply.body, style = Body, color = Ink)
                        ReplyActions(reply, mine, state, guest, model)
                    }
                }
            }
        }
        if (!nested && reply.replyCount > 0) {
            val label = if (thread?.open == true) {
                stringResource(R.string.forum_hide_replies)
            } else {
                "${stringResource(R.string.forum_show_replies)} · ${reply.replyCount}"
            }
            QuietLink(label, enabled = thread?.loading != true, onClick = { model.toggleThread(reply.id) })
        }
        if (!nested && thread?.open == true) {
            if (thread.loading && thread.items.isEmpty()) {
                CircularProgressIndicator(color = Fuchsia, modifier = Modifier.size(22.dp))
            }
            Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.width(2.dp).fillMaxHeight().background(Fuchsia))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    thread.items.forEach { child ->
                        ForumReplyCard(child, nested = true, state = state, guest = guest, model = model, highlighted = pulseId == child.id, pulseId = pulseId)
                    }
                    if (thread.hasMore) {
                        SecondaryButton(stringResource(R.string.other_replies), enabled = !thread.loading, onClick = { model.loadMoreThread(reply.id) })
                    }
                }
            }
        }
    }
}

@Composable
private fun ReplyActions(reply: ForumReply, mine: Boolean, state: ForumUi, guest: Boolean, model: ForumActions) {
    var menu by rememberSaveable { mutableStateOf(false) }
    val likeLabel = if (reply.liked) stringResource(R.string.forum_liked) else stringResource(R.string.forum_like)
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
        QuietLink(
            "$likeLabel ${reply.likeCount}",
            enabled = !state.liking.contains("reply:${reply.id}"),
            onClick = { model.toggleLike(guest, "reply", reply.id) },
        )
        QuietLink(stringResource(R.string.forum_reply), onClick = { model.replyTo(reply.id, reply.nickname) })
        Box {
            IconButton(onClick = { menu = true }) {
                Icon(Icons.Filled.MoreVert, contentDescription = stringResource(R.string.forum_menu), tint = MutedInk)
            }
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                if (mine) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.common_edit)) },
                        onClick = {
                            menu = false
                            model.startEditReply(reply.id)
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.common_delete)) },
                        onClick = {
                            menu = false
                            model.askDeleteReply(reply.id)
                        },
                    )
                } else {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.report)) },
                        onClick = {
                            menu = false
                            model.requestReport(guest, "reply", reply.id)
                        },
                    )
                }
            }
        }
    }
}

@Composable
internal fun ForumAvatar(nickname: String, size: Dp) {
    Box(Modifier.size(size).clip(CircleShape).background(FuchsiaWash), contentAlignment = Alignment.Center) {
        Text(forumInitial(nickname), style = if (size < 36.dp) BadgeLabel else CardTitle, color = Fuchsia)
    }
}
