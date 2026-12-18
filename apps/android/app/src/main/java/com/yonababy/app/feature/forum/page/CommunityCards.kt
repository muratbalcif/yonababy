package com.yonababy.app.feature.forum.page

import android.content.Intent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yonababy.app.R
import com.yonababy.app.feature.forum.model.ForumTopic
import com.yonababy.app.feature.forum.model.forumAgoShort
import com.yonababy.app.feature.forum.model.forumFollowLabel
import com.yonababy.app.feature.forum.model.forumInitial
import com.yonababy.app.feature.forum.model.forumPreview
import com.yonababy.app.feature.forum.model.ownsForumPost
import com.yonababy.app.feature.forum.presentation.ForumActions
import com.yonababy.app.feature.forum.state.ForumUi
import com.yonababy.app.feature.home.page.homeSurface
import com.yonababy.core.designsystem.color.HomeBorder
import com.yonababy.core.designsystem.color.HomePrimary
import com.yonababy.core.designsystem.color.HomeText
import com.yonababy.core.designsystem.color.HomeTextSecondary
import com.yonababy.core.designsystem.theme.BodySmall
import com.yonababy.core.designsystem.theme.Caption
import com.yonababy.core.designsystem.theme.CardTitle
import com.yonababy.core.designsystem.theme.HomeLabel
import java.time.Instant

private val CardShape = RoundedCornerShape(24.dp)

@Composable
internal fun ForumFeedCard(topic: ForumTopic, state: ForumUi, guest: Boolean, model: ForumActions) {
    val context = LocalContext.current
    val shareLabel = stringResource(R.string.forum_share)
    val owned = ownsForumPost(topic.id, state.ownTopicIds)
    ForumTopicCard(
        topic = topic,
        liking = state.liking.contains("topic:${topic.id}"),
        owned = owned,
        onOpen = { model.openTopic(topic.id) },
        onLike = { model.toggleLike(guest, "topic", topic.id) },
        onComment = { model.openTopic(topic.id) },
        onShare = {
            val text = listOf(topic.title, topic.preview ?: topic.body.orEmpty()).filter { it.isNotBlank() }.joinToString("\n\n")
            context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, text)
            }, shareLabel))
        },
        onFollow = { model.toggleListedFollow(guest, topic.id) },
        onReport = { model.requestReport(guest, "topic", topic.id) },
        onEdit = if (owned && !topic.body.isNullOrBlank()) {{ model.startEditListed(topic) }} else null,
        onDelete = if (owned) {{ model.askDeleteListed(topic.id) }} else null,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ForumTopicCard(
    topic: ForumTopic,
    liking: Boolean,
    owned: Boolean,
    onOpen: () -> Unit,
    onLike: () -> Unit,
    onComment: () -> Unit,
    onShare: () -> Unit,
    onFollow: () -> Unit,
    onReport: () -> Unit,
    onEdit: (() -> Unit)?,
    onDelete: (() -> Unit)?,
) {
    val theme = communityCategoryTheme(topic.categoryName)
    val whenLabel = forumAgoShort(topic.lastActivityAt.ifBlank { topic.createdAt }, Instant.now())
    val preview = topic.preview?.takeIf { it.isNotBlank() } ?: forumPreview(topic.body)
    val showArt = LocalDensity.current.fontScale < 1.3f && LocalConfiguration.current.screenWidthDp >= 340
    var menu by remember(topic.id) { mutableStateOf(false) }
    val meta = stringResource(R.string.forum_topic_meta, topic.replyCount, topic.likeCount)
    Column(
        Modifier
            .fillMaxWidth()
            .homeSurface(CardShape, elevation = 8.dp)
            .clickable(onClick = onOpen)
            .padding(16.dp)
            .semantics { contentDescription = "${topic.title}. $meta" },
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(theme.wash)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(painterResource(theme.icon), contentDescription = null, tint = theme.accent, modifier = Modifier.size(14.dp))
                Text(topic.categoryName, style = HomeLabel, color = theme.accent, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (topic.pinned) Text(stringResource(R.string.forum_pinned), style = Caption, color = HomePrimary, maxLines = 1)
            Text(whenLabel, style = Caption, color = HomeTextSecondary, maxLines = 1)
            IconButton(onClick = { menu = true }, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Outlined.MoreVert, contentDescription = stringResource(R.string.forum_menu), tint = HomeTextSecondary)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(topic.title, style = CardTitle.copy(fontSize = 17.sp, fontWeight = FontWeight.SemiBold), color = HomeText, maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (topic.status == "hidden") {
                    Text(stringResource(R.string.topic_was_withdrawn), style = Caption, color = HomeTextSecondary, maxLines = 1)
                } else if (!preview.isNullOrBlank()) {
                    Text(preview, style = BodySmall, color = HomeTextSecondary, maxLines = 3, overflow = TextOverflow.Ellipsis)
                }
            }
            if (showArt) CommunityIllustration(theme.art, Modifier.size(72.dp).clip(RoundedCornerShape(16.dp)).background(theme.wash))
        }
        HorizontalDivider(color = HomeBorder, thickness = 1.dp)
        Row(verticalAlignment = Alignment.CenterVertically) {
            ForumAvatar(topic.nickname, 32.dp)
            Text(
                nicknameLabel(topic),
                style = HomeLabel,
                color = HomeText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(start = 8.dp),
            )
            if (topic.editorial) {
                Text(stringResource(R.string.forum_editorial), style = Caption, color = HomePrimary, modifier = Modifier.padding(end = 4.dp))
            }
            CountButton(
                painter = painterResource(R.drawable.ic_community_chat),
                count = topic.replyCount,
                label = stringResource(R.string.forum_comment_short, topic.replyCount),
                tint = HomeTextSecondary,
                onClick = onComment,
            )
            LikeButton(topic.liked, topic.likeCount, liking, onLike)
        }
    }
    if (menu) {
        ModalBottomSheet(onDismissRequest = { menu = false }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
            CommunityOption(stringResource(R.string.forum_share)) { menu = false; onShare() }
            if (topic.status == "visible") {
                CommunityOption(forumFollowLabel(topic.followed)) { menu = false; onFollow() }
            }
            if (!owned) CommunityOption(stringResource(R.string.report)) { menu = false; onReport() }
            onEdit?.let { edit -> CommunityOption(stringResource(R.string.common_edit)) { menu = false; edit() } }
            onDelete?.let { remove -> CommunityOption(stringResource(R.string.common_delete)) { menu = false; remove() } }
            Box(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun CommunityOption(label: String, onClick: () -> Unit) {
    Text(
        label,
        style = CardTitle,
        color = HomeText,
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 24.dp, vertical = 14.dp),
    )
}

@Composable
private fun CountButton(painter: Painter, count: Int, label: String, tint: androidx.compose.ui.graphics.Color, onClick: () -> Unit) {
    Row(
        Modifier.heightIn(min = 48.dp).clickable(onClick = onClick).padding(horizontal = 6.dp).semantics { contentDescription = label },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(painter, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
        Text(count.toString(), style = Caption, color = tint, maxLines = 1)
    }
}

@Composable
private fun LikeButton(liked: Boolean, count: Int, busy: Boolean, onClick: () -> Unit) {
    val scale by animateFloatAsState(if (liked) 1.12f else 1f, tween(180), label = "like")
    val label = stringResource(R.string.forum_like_short, count)
    val tint = if (liked) HomePrimary else HomeTextSecondary
    Row(
        Modifier.heightIn(min = 48.dp).clickable(enabled = !busy, onClick = onClick).padding(horizontal = 6.dp).semantics { contentDescription = label },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(
            if (liked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(18.dp).graphicsLayer { scaleX = scale; scaleY = scale },
        )
        Text(count.toString(), style = Caption, color = tint, maxLines = 1)
    }
}

@Composable
private fun nicknameLabel(topic: ForumTopic): String {
    val name = topic.nickname.trim()
    if (name.isEmpty()) return ""
    return if (name.startsWith("@")) name else "@$name"
}

@Composable
internal fun ForumAvatar(nickname: String, size: Dp) {
    val (wash, ink) = communityAvatarColors(nickname)
    Box(Modifier.size(size).clip(CircleShape).background(wash), contentAlignment = Alignment.Center) {
        Text(forumInitial(nickname), style = if (size < 36.dp) HomeLabel else CardTitle, color = ink, maxLines = 1)
    }
}

@Composable
internal fun CommunitySkeletonCard() {
    Column(Modifier.fillMaxWidth().homeSurface(CardShape).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(Modifier.fillMaxWidth(0.42f).height(22.dp).clip(RoundedCornerShape(12.dp)).background(HomeBorder))
        Box(Modifier.fillMaxWidth(0.78f).height(16.dp).clip(RoundedCornerShape(8.dp)).background(HomeBorder))
        Box(Modifier.fillMaxWidth(0.56f).height(12.dp).clip(RoundedCornerShape(8.dp)).background(HomeBorder))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.size(32.dp).clip(CircleShape).background(HomeBorder))
            Box(Modifier.fillMaxWidth(0.28f).height(12.dp).clip(RoundedCornerShape(8.dp)).background(HomeBorder))
        }
    }
}
