package com.yonababy.app.feature.profile.page

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yonababy.app.R
import com.yonababy.app.feature.forum.model.ForumReply
import com.yonababy.app.feature.forum.model.ForumTopic
import com.yonababy.app.feature.profile.state.ProfileCommunityTab
import com.yonababy.app.feature.profile.state.ProfileCommunityUi
import com.yonababy.app.ui.Border
import com.yonababy.app.ui.Fuchsia
import com.yonababy.app.ui.FuchsiaWash
import com.yonababy.app.ui.TextPrimary
import com.yonababy.app.ui.TextSecondary
import com.yonababy.app.ui.White

private val card = RoundedCornerShape(22.dp)

@Composable
fun ProfileCommunitySection(
    state: ProfileCommunityUi,
    onSelect: (ProfileCommunityTab) -> Unit,
    onRetry: () -> Unit,
    onOpenTopic: (String, String?) -> Unit,
    onUnfollow: (String) -> Unit,
    onLoadMore: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(R.string.profile_community_title), color = TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
        if (state.guest) {
            Text(stringResource(R.string.profile_community_guest), color = TextSecondary, fontSize = 14.sp, lineHeight = 20.sp)
            return
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatCard(stringResource(R.string.profile_stat_topics), state.topicCount, state.ready, false, Modifier.weight(1f)) { onSelect(ProfileCommunityTab.Topics) }
            StatCard(stringResource(R.string.profile_stat_comments), state.replyCount, state.ready, false, Modifier.weight(1f)) { onSelect(ProfileCommunityTab.Comments) }
            StatCard(stringResource(R.string.profile_stat_replies), state.unreadReplyCount, state.ready, state.unreadReplyCount > 0, Modifier.weight(1f)) { onSelect(ProfileCommunityTab.Replies) }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            TabChip(stringResource(R.string.profile_tab_replies), state.tab == ProfileCommunityTab.Replies, Modifier.weight(1f)) { onSelect(ProfileCommunityTab.Replies) }
            TabChip(stringResource(R.string.profile_tab_topics), state.tab == ProfileCommunityTab.Topics, Modifier.weight(1f)) { onSelect(ProfileCommunityTab.Topics) }
            TabChip(stringResource(R.string.profile_tab_comments), state.tab == ProfileCommunityTab.Comments, Modifier.weight(1f)) { onSelect(ProfileCommunityTab.Comments) }
            TabChip(stringResource(R.string.profile_tab_following), state.tab == ProfileCommunityTab.Following, Modifier.weight(1f)) { onSelect(ProfileCommunityTab.Following) }
        }
        when {
            state.loading -> Text(stringResource(R.string.common_loading), color = TextSecondary, fontSize = 14.sp)
            state.error != null && currentEmpty(state) -> {
                Text(state.error, color = TextSecondary, fontSize = 14.sp, lineHeight = 20.sp)
                TextButton(onClick = onRetry) { Text(stringResource(R.string.common_retry), color = Fuchsia) }
            }
            else -> ActivityList(state, onOpenTopic, onUnfollow, onLoadMore)
        }
    }
}

@Composable
private fun ActivityList(
    state: ProfileCommunityUi,
    onOpenTopic: (String, String?) -> Unit,
    onUnfollow: (String) -> Unit,
    onLoadMore: () -> Unit,
) {
    val empty = currentEmpty(state)
    if (empty && state.error == null) {
        Text(stringResource(emptyText(state.tab)), color = TextSecondary, fontSize = 14.sp, lineHeight = 20.sp)
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        when (state.tab) {
            ProfileCommunityTab.Replies -> state.replies.forEach { row ->
                ReplyRow(row) { onOpenTopic(row.topicId, row.id) }
            }
            ProfileCommunityTab.Topics -> state.topics.forEach { row ->
                TopicRow(row) { onOpenTopic(row.id, null) }
            }
            ProfileCommunityTab.Comments -> state.comments.forEach { row ->
                CommentRow(row) { onOpenTopic(row.topicId, row.id) }
            }
            ProfileCommunityTab.Following -> state.following.forEach { row ->
                FollowRow(row, { onOpenTopic(row.id, null) }, { onUnfollow(row.id) })
            }
        }
        state.error?.let { Text(it, color = TextSecondary, fontSize = 14.sp) }
        if (state.hasMore) {
            TextButton(onClick = onLoadMore, enabled = !state.loadingMore) {
                Text(if (state.loadingMore) stringResource(R.string.common_loading) else stringResource(R.string.profile_load_more), color = Fuchsia)
            }
        }
    }
}

@Composable
private fun StatCard(label: String, count: Int, ready: Boolean, marked: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier
            .shadow(2.dp, card, ambientColor = Color.Black.copy(alpha = 0.05f), spotColor = Color.Black.copy(alpha = 0.08f))
            .clip(card)
            .background(White)
            .border(1.dp, Border, card)
            .clickable(onClick = onClick)
            .heightIn(min = 72.dp)
            .padding(12.dp)
            .semantics { role = Role.Button },
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(if (ready) count.toString() else "–", color = TextPrimary, fontSize = 22.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        Text(label, color = TextSecondary, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
        if (marked) Text(stringResource(R.string.profile_unread_mark), color = Fuchsia, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

@Composable
private fun TabChip(label: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Text(
        label,
        color = if (selected) White else Fuchsia,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (selected) Fuchsia else FuchsiaWash)
            .clickable(onClick = onClick)
            .heightIn(min = 44.dp)
            .padding(horizontal = 8.dp, vertical = 10.dp)
            .semantics { role = Role.Tab },
    )
}

@Composable
private fun ReplyRow(row: ForumReply, onClick: () -> Unit) {
    ActivityCard(onClick) {
        Text(row.nickname, color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(row.topicTitle.orEmpty(), color = TextSecondary, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(preview(row), color = TextPrimary, fontSize = 14.sp, lineHeight = 20.sp, maxLines = 3, overflow = TextOverflow.Ellipsis)
        Meta(activityDate(row.createdAt), if (row.read) null else stringResource(R.string.profile_unread_mark))
    }
}

@Composable
private fun TopicRow(row: ForumTopic, onClick: () -> Unit) {
    ActivityCard(onClick) {
        Text(row.title, color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Text(row.categoryName, color = TextSecondary, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Meta(
            stringResource(R.string.profile_topic_meta, row.replyCount, activityDate(row.lastActivityAt)),
            if (row.unread) stringResource(R.string.profile_unread_mark) else null,
        )
    }
}

@Composable
private fun CommentRow(row: ForumReply, onClick: () -> Unit) {
    ActivityCard(onClick) {
        Text(preview(row), color = TextPrimary, fontSize = 14.sp, lineHeight = 20.sp, maxLines = 3, overflow = TextOverflow.Ellipsis)
        Text(row.topicTitle.orEmpty(), color = TextSecondary, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Meta(stringResource(R.string.profile_comment_meta, row.replyCount, activityDate(row.createdAt)), null)
    }
}

@Composable
private fun FollowRow(row: ForumTopic, onClick: () -> Unit, onUnfollow: () -> Unit) {
    ActivityCard(onClick) {
        Text(row.title, color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Meta(activityDate(row.lastActivityAt), if (row.unread) stringResource(R.string.profile_unread_mark) else null)
        TextButton(onClick = onUnfollow) { Text(stringResource(R.string.profile_unfollow), color = Fuchsia) }
    }
}

@Composable
private fun ActivityCard(onClick: () -> Unit, content: @Composable () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .shadow(2.dp, card, ambientColor = Color.Black.copy(alpha = 0.05f), spotColor = Color.Black.copy(alpha = 0.08f))
            .clip(card)
            .background(White)
            .border(1.dp, Border, card)
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) { content() }
}

@Composable
private fun Meta(text: String, mark: String?) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(text, color = TextSecondary, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        if (mark != null) {
            Text(mark, color = Fuchsia, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.size(width = 72.dp, height = 16.dp))
        }
    }
}

private fun currentEmpty(state: ProfileCommunityUi) = when (state.tab) {
    ProfileCommunityTab.Replies -> state.replies.isEmpty()
    ProfileCommunityTab.Topics -> state.topics.isEmpty()
    ProfileCommunityTab.Comments -> state.comments.isEmpty()
    ProfileCommunityTab.Following -> state.following.isEmpty()
}

private fun emptyText(tab: ProfileCommunityTab) = when (tab) {
    ProfileCommunityTab.Replies -> R.string.profile_empty_replies
    ProfileCommunityTab.Topics -> R.string.profile_empty_topics
    ProfileCommunityTab.Comments -> R.string.profile_empty_comments
    ProfileCommunityTab.Following -> R.string.profile_empty_following
}

@Composable
private fun preview(row: ForumReply): String = when (row.status) {
    "deleted" -> stringResource(R.string.profile_deleted_content)
    "hidden" -> row.body.ifBlank { stringResource(R.string.profile_hidden_content) }
    else -> row.body
}

private fun activityDate(value: String): String = value.take(10)
