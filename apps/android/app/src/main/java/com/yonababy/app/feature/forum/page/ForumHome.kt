package com.yonababy.app.feature.forum.page

import androidx.compose.ui.res.stringResource
import com.yonababy.app.R

import com.yonababy.app.feature.forum.presentation.ForumActions

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yonababy.app.feature.ads.model.forumNativeAfter
import com.yonababy.app.feature.ads.page.NativeAd
import com.yonababy.app.feature.forum.model.ForumCategory
import com.yonababy.app.feature.forum.model.matchingForumCategories
import com.yonababy.app.feature.forum.state.ForumTab
import com.yonababy.app.feature.forum.model.ForumTopic
import com.yonababy.app.feature.forum.state.ForumUi
import com.yonababy.app.feature.forum.model.forumAgoShort
import com.yonababy.app.feature.forum.model.forumFollowEmpty
import com.yonababy.app.feature.forum.model.forumFollowHint
import com.yonababy.app.feature.forum.model.forumLatestEmpty
import com.yonababy.app.feature.forum.model.forumLatestHint
import com.yonababy.app.feature.forum.model.forumPopularEmpty
import com.yonababy.app.ui.aboveKeyboard
import com.yonababy.app.ui.Border
import com.yonababy.app.ui.DeepFuchsia
import com.yonababy.app.ui.ErrorRed
import com.yonababy.app.ui.Fuchsia
import com.yonababy.app.ui.FuchsiaWash
import com.yonababy.app.ui.Page
import com.yonababy.app.ui.PrimaryButton
import com.yonababy.app.ui.SecondaryButton
import com.yonababy.app.ui.TextPrimary
import com.yonababy.app.ui.TextSecondary
import com.yonababy.app.ui.White
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import java.time.Instant

private val Cream = Page
private val Ink = TextPrimary
private val Muted = TextSecondary
private val Card = White

@Composable
fun ForumHomePage(
    state: ForumUi,
    guest: Boolean,
    model: ForumActions,
    onBack: () -> Unit,
    onNotifications: () -> Unit,
    onLogin: () -> Unit,
    onRegister: () -> Unit,
) {
    val copyCommonRetry = stringResource(R.string.common_retry)
    val exploreTopics = stringResource(R.string.explore_topics)
    var searchOpen by rememberSaveable { mutableStateOf(false) }
    var raw by rememberSaveable { mutableStateOf(state.query) }

    LaunchedEffect(raw) {
        delay(300)
        model.setQuery(raw)
    }

    val own = if (guest || state.query.isNotBlank() || state.tab != ForumTab.Latest) {
        emptyList()
    } else {
        state.ownTopics.filter { ownTopic ->
            state.topics.none { it.id == ownTopic.id }
        }
    }

    val listState = rememberLazyListState()
    val scrollMemory = remember { mutableMapOf<ForumTab, Pair<Int, Int>>() }
    var noticeOpen by rememberSaveable { mutableStateOf(false) }
    val searching = state.query.trim().length >= 2
    LaunchedEffect(state.tab) {
        val saved = scrollMemory[state.tab] ?: return@LaunchedEffect
        listState.scrollToItem(saved.first, saved.second)
    }
    LaunchedEffect(state.tab, state.topicHasMore, state.topics.size) {
        if (state.tab == ForumTab.Categories) return@LaunchedEffect
        snapshotFlow {
            val info = listState.layoutInfo
            val last = info.visibleItemsInfo.lastOrNull()?.index ?: 0
            last >= info.totalItemsCount - 4 && info.totalItemsCount > 0
        }.distinctUntilChanged().collect { nearEnd ->
            if (nearEnd && state.topicHasMore) model.loadMore()
        }
    }
    val askLabel = stringResource(R.string.forum_ask_action)
    Box(Modifier.fillMaxSize().background(Cream)) {
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(0.dp)
    ) {

        item(key = "header") {
            CommunityHeader(
                unread = state.unreadNotices,
                onBack = onBack,
                onInfo = { noticeOpen = true },
                onNotifications = onNotifications,
                onSearch = { searchOpen = !searchOpen }
            )
        }

        if (searchOpen) {
            item {
                OutlinedTextField(
                    value = raw,
                    onValueChange = { raw = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .aboveKeyboard()
                        .padding(bottom = 8.dp),
                    singleLine = true,
                    label = { Text(stringResource(R.string.search_topics)) },
                    trailingIcon = {
                        if (raw.isNotEmpty()) {
                            IconButton(
                                onClick = { raw = "" }
                            ) {
                                Icon(
                                    Icons.Outlined.Close,
                                    contentDescription = stringResource(R.string.clear_search)
                                )
                            }
                        }
                    }
                )

                Text(
                    stringResource(R.string.title_text_searched_hidden_deleted_topics),
                    color = Muted,
                    fontSize = 12.sp,
                    lineHeight = 16.sp
                )
            }
        }

        item(key = "tabs") {
            ForumTabs(selected = state.tab) { tab ->
                scrollMemory[state.tab] = listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset
                model.selectTab(tab)
            }
        }

        if (state.error != null && state.topics.isEmpty() && state.tab != ForumTab.Categories) {
            item(key = "error") {
                Text(state.error, color = ErrorRed, fontSize = 16.sp, modifier = Modifier.padding(top = 8.dp))
                SecondaryButton(copyCommonRetry, onClick = model::loadHome)
            }
        }

        when (state.tab) {
            ForumTab.Latest -> forumTopics(
                topics = own + state.topics,
                loading = state.loading,
                error = state.error,
                searching = searching,
                withAds = true,
                empty = forumLatestEmpty,
                hint = forumLatestHint,
                onOpen = model::openTopic,
                onRetry = model::loadMore,
            )
            ForumTab.Categories -> item(key = "categories") {
                if (state.loading && state.categories.isEmpty()) {
                    repeat(4) { ForumSkeletonRow() }
                } else {
                    CategoryList(
                        categories = matchingForumCategories(state.categories, state.query),
                        onOpen = model::openCategory,
                    )
                }
            }
            ForumTab.Popular -> forumTopics(
                topics = state.topics,
                loading = state.loading,
                error = state.error,
                searching = searching,
                withAds = false,
                empty = forumPopularEmpty,
                hint = null,
                onOpen = model::openTopic,
                onRetry = model::loadMore,
            )
            ForumTab.Following -> if (guest) {
                item(key = "guest") {
                    Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(stringResource(R.string.account_needed_follow), color = Ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                        Text(stringResource(R.string.following_topic_opens_saved_account_reading), color = Muted, fontSize = 14.sp, lineHeight = 20.sp)
                        PrimaryButton(stringResource(R.string.common_sign_in), onClick = onLogin)
                        SecondaryButton(stringResource(R.string.create_account), onClick = onRegister)
                    }
                }
            } else {
                forumTopics(
                    topics = state.topics,
                    loading = state.loading,
                    error = state.error,
                    searching = searching,
                    withAds = false,
                    empty = forumFollowEmpty,
                    hint = forumFollowHint,
                    onOpen = model::openTopic,
                    onRetry = model::loadMore,
                    emptyAction = exploreTopics,
                    onEmpty = { model.selectTab(ForumTab.Latest) },
                )
            }
        }
        item(key = "end") { Spacer(Modifier.height(4.dp)) }
    }
    ExtendedFloatingActionButton(
        onClick = { model.requestCompose(guest) },
        expanded = listState.firstVisibleItemIndex == 0,
        icon = { Icon(Icons.Filled.Add, contentDescription = null) },
        text = { Text(askLabel) },
        modifier = Modifier
            .align(Alignment.BottomEnd)
            .padding(16.dp)
            .semantics { contentDescription = askLabel },
        containerColor = Fuchsia,
        contentColor = White,
    )
    if (noticeOpen) {
        AlertDialog(
            onDismissRequest = { noticeOpen = false },
            title = { Text(stringResource(R.string.forum_notice_details)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.forum_home_notice), color = Ink, fontSize = 14.sp, lineHeight = 20.sp)
                    state.notice?.takeIf { it.isNotBlank() }?.let {
                        Text(it, color = Muted, fontSize = 13.sp, lineHeight = 18.sp)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { noticeOpen = false }) { Text(stringResource(R.string.common_close)) }
            },
        )
    }
    }
}

@Composable
private fun CommunityHeader(
    unread: Int,
    onBack: () -> Unit,
    onInfo: () -> Unit,
    onNotifications: () -> Unit,
    onSearch: () -> Unit,
) {
    val unreadLabel = stringResource(R.string.home_unread, unread)
    Row(Modifier.fillMaxWidth().height(56.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.common_back), tint = Ink)
        }
        Text(
            stringResource(R.string.community),
            color = Ink,
            fontSize = 20.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        IconButton(onClick = onInfo) {
            Icon(Icons.Outlined.Info, contentDescription = stringResource(R.string.forum_notice_details), tint = Muted)
        }
        IconButton(onClick = onSearch) {
            Icon(Icons.Outlined.Search, contentDescription = stringResource(R.string.common_search), tint = Muted)
        }
        Box {
            IconButton(onClick = onNotifications) {
                Icon(Icons.Outlined.Notifications, contentDescription = stringResource(R.string.notifications), tint = Muted)
            }
            if (unread > 0) {
                Text(
                    if (unread > 9) "9+" else "$unread",
                    color = White,
                    fontSize = 8.sp,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 9.dp, end = 6.dp)
                        .clip(CircleShape)
                        .background(Fuchsia)
                        .padding(horizontal = 5.dp, vertical = 1.dp)
                        .semantics { contentDescription = unreadLabel },
                )
            }
        }
    }
}

private fun LazyListScope.forumTopics(
    topics: List<ForumTopic>,
    loading: Boolean,
    error: String?,
    searching: Boolean,
    withAds: Boolean,
    empty: String,
    hint: String?,
    onOpen: (String) -> Unit,
    onRetry: () -> Unit,
    emptyAction: String? = null,
    onEmpty: (() -> Unit)? = null,
) {
    if (loading && topics.isEmpty()) {
        items(4, key = { "sk-$it" }) { ForumSkeletonRow() }
        return
    }
    if (!loading && error == null && topics.isEmpty()) {
        item(key = "empty") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    if (searching) stringResource(R.string.forum_no_results) else empty,
                    color = Ink,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                if (!searching) hint?.let { Text(it, color = Muted, fontSize = 14.sp, lineHeight = 20.sp) }
                if (!searching && emptyAction != null && onEmpty != null) {
                    PrimaryButton(emptyAction, onClick = onEmpty)
                }
            }
        }
        return
    }
    itemsIndexed(topics, key = { _, topic -> topic.id }) { index, topic ->
        ForumTopicCard(topic, onOpen)
        if (withAds && forumNativeAfter(index)) NativeAd("forum-$index")
    }
    if (error != null && topics.isNotEmpty()) {
        item(key = "page-error") {
            Text(error, color = ErrorRed, fontSize = 14.sp)
            SecondaryButton(stringResource(R.string.common_retry), onClick = onRetry)
        }
    }
}
@Composable
private fun ForumSkeletonRow() {
    Column(Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
        Box(Modifier.fillMaxWidth(0.42f).height(10.dp).clip(RoundedCornerShape(4.dp)).background(Border))
        Spacer(Modifier.height(8.dp))
        Box(Modifier.fillMaxWidth(0.86f).height(14.dp).clip(RoundedCornerShape(4.dp)).background(Border))
        Spacer(Modifier.height(8.dp))
        Box(Modifier.fillMaxWidth(0.5f).height(10.dp).clip(RoundedCornerShape(4.dp)).background(Border))
    }
}
@Composable
private fun CategoryList(
    categories: List<ForumCategory>,
    onOpen: (ForumCategory) -> Unit,
) {
    if (categories.isEmpty()) {
        Text(
            stringResource(R.string.there_no_open_category),
            color = Muted,
            fontSize = 16.sp,
            lineHeight = 24.sp
        )
        return
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        categories.forEach { category ->

            Surface(
                onClick = {
                    onOpen(category)
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = White,
                border = BorderStroke(
                    1.dp,
                    Border
                )
            ) {
                Column(
                    Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        category.name,
                        color = Ink,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold
                    )

                    Text(
                        "${category.topicCount} konu",
                        color = Muted,
                        fontSize = 13.sp
                    )

                    category.description
                        ?.takeIf { it.isNotBlank() }
                        ?.let {
                            Text(
                                it,
                                color = Muted,
                                fontSize = 14.sp,
                                lineHeight = 20.sp,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                }
            }
        }
    }
}
@Composable
private fun ForumTabs(selected: ForumTab, onSelect: (ForumTab) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(bottom = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf(
            ForumTab.Latest to stringResource(R.string.forum_tab_latest),
            ForumTab.Categories to stringResource(R.string.forum_tab_categories),
            ForumTab.Popular to stringResource(R.string.forum_tab_popular),
            ForumTab.Following to stringResource(R.string.forum_tab_following),
        ).forEach { (tab, label) ->
            val on = selected == tab
            Surface(
                onClick = { onSelect(tab) },
                shape = RoundedCornerShape(18.dp),
                color = if (on) FuchsiaWash else Card,
                border = BorderStroke(1.dp, if (on) Fuchsia else Border),
                modifier = Modifier.weight(1f).height(36.dp).semantics {
                    role = Role.Tab
                    this.selected = on
                    contentDescription = label
                },
            ) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(label, color = if (on) DeepFuchsia else TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                }
            }
        }
    }
}

@Composable
internal fun ForumTopicCard(topic: ForumTopic, onOpen: (String) -> Unit) {
    val whenLabel = forumAgoShort(topic.lastActivityAt.ifBlank { topic.createdAt }, Instant.now())
    val meta = stringResource(R.string.forum_topic_meta, topic.replyCount, topic.likeCount)
    val handle = topic.nickname.trim().let { name ->
        when {
            name.isEmpty() -> ""
            name.startsWith("@") -> name
            else -> "@$name"
        }
    }
    Column(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable { onOpen(topic.id) }
            .padding(top = 8.dp)
            .semantics { contentDescription = "${topic.title}. $meta" }
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (topic.unread) {
                Box(Modifier.padding(end = 6.dp).size(6.dp).clip(CircleShape).background(Fuchsia))
            }
            Text(
                topic.categoryName,
                color = Fuchsia,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (topic.pinned) {
                Text(stringResource(R.string.forum_pinned), color = Fuchsia, fontSize = 11.sp, modifier = Modifier.padding(horizontal = 6.dp))
            }
            Text(whenLabel, color = Muted, fontSize = 12.sp, maxLines = 1)
        }
        Text(
            topic.title,
            color = Ink,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            lineHeight = 18.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 2.dp),
        )
        if (topic.status == "hidden") {
            Text(stringResource(R.string.topic_was_withdrawn), color = Muted, fontSize = 12.sp, maxLines = 1, modifier = Modifier.padding(top = 2.dp))
        }
        Row(Modifier.padding(top = 2.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                handle,
                color = Muted,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Text(meta, color = Muted, fontSize = 12.sp, maxLines = 1)
        }
        HorizontalDivider(color = Border, thickness = 1.dp)
    }
}

