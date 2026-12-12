package com.yonababy.app.feature.profile.page

import com.yonababy.core.watchface.localization.localized

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yonababy.app.R
import com.yonababy.app.feature.forum.model.ForumReply
import com.yonababy.app.feature.forum.model.ForumTopic
import com.yonababy.app.feature.pregnancy.model.formatIsoDateTr
import com.yonababy.app.feature.profile.state.ProfileCommunityTab
import com.yonababy.app.feature.profile.state.ProfileCommunityUi
import com.yonababy.app.ui.Border
import com.yonababy.app.ui.Fuchsia
import com.yonababy.app.ui.FuchsiaWash
import com.yonababy.app.ui.TextPrimary
import com.yonababy.app.ui.TextSecondary
import com.yonababy.app.ui.White
import com.yonababy.core.designsystem.theme.SectionTitle
import com.yonababy.core.designsystem.theme.BodySmall
import com.yonababy.core.designsystem.theme.ButtonLabel
import com.yonababy.core.designsystem.theme.Caption
import com.yonababy.core.designsystem.theme.BadgeLabel
import com.yonababy.core.designsystem.theme.StatValue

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
        Text(stringResource(R.string.profile_community_title), style = SectionTitle, color = TextPrimary)
        if (state.guest) {
            Text(stringResource(R.string.profile_community_guest), style = BodySmall, color = TextSecondary)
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
            state.loading -> Text(stringResource(R.string.common_loading), style = BodySmall, color = TextSecondary)
            state.error != null && currentEmpty(state) -> {
                Text(state.error, style = BodySmall, color = TextSecondary)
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
        Text(stringResource(emptyText(state.tab)), style = BodySmall, color = TextSecondary)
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
        state.error?.let { Text(it, style = BodySmall, color = TextSecondary) }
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
        Text(if (ready) count.toString() else localized("loc_profilecommunity_"), style = StatValue, color = TextPrimary, maxLines = 1)
        Text(label, style = Caption, color = TextSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
        if (marked) Text(stringResource(R.string.profile_unread_mark), style = BadgeLabel, color = Fuchsia, maxLines = 1)
    }
}

@Composable
private fun TabChip(label: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Text(
        label, style = BadgeLabel,
        color = if (selected) White else Fuchsia,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        textAlign = TextAlign.Center,
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (selected) Fuchsia else FuchsiaWash)
            .clickable(onClick = onClick)
            .heightIn(min = 44.dp)
            .wrapContentHeight()
            .padding(horizontal = 4.dp, vertical = 10.dp)
            .semantics { role = Role.Tab },
    )
}

@Composable
private fun ReplyRow(row: ForumReply, onClick: () -> Unit) {
    ActivityCard(onClick) {
        Text(row.nickname, style = ButtonLabel, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(row.topicTitle.orEmpty(), style = BodySmall, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(preview(row), style = BodySmall, color = TextPrimary, maxLines = 3, overflow = TextOverflow.Ellipsis)
        Meta(activityDate(row.createdAt), if (row.read) null else stringResource(R.string.profile_unread_mark))
    }
}

@Composable
private fun TopicRow(row: ForumTopic, onClick: () -> Unit) {
    ActivityCard(onClick) {
        Text(row.title, style = ButtonLabel, color = TextPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Text(row.categoryName, style = BodySmall, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Meta(
            stringResource(R.string.profile_topic_meta, row.replyCount, activityDate(row.lastActivityAt)),
            if (row.unread) stringResource(R.string.profile_unread_mark) else null,
        )
    }
}

@Composable
private fun CommentRow(row: ForumReply, onClick: () -> Unit) {
    ActivityCard(onClick) {
        Text(preview(row), style = BodySmall, color = TextPrimary, maxLines = 3, overflow = TextOverflow.Ellipsis)
        Text(row.topicTitle.orEmpty(), style = BodySmall, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Meta(stringResource(R.string.profile_comment_meta, row.replyCount, activityDate(row.createdAt)), null)
    }
}

@Composable
private fun FollowRow(row: ForumTopic, onClick: () -> Unit, onUnfollow: () -> Unit) {
    ActivityCard(onClick) {
        Text(row.title, style = ButtonLabel, color = TextPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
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
        Text(text, style = Caption, color = TextSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        if (mark != null) {
            Text(mark, style = BadgeLabel, color = Fuchsia)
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

private fun activityDate(value: String): String = formatIsoDateTr(value.take(10))
