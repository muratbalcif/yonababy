package com.yonababy.app.feature.forum.page

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.yonababy.app.R
import com.yonababy.app.feature.ads.model.forumBannerAfter
import com.yonababy.app.feature.ads.page.BannerAd
import com.yonababy.app.feature.ads.page.LocalAdsSettings
import com.yonababy.app.feature.forum.model.ForumTopic
import com.yonababy.app.feature.forum.model.forumFollowEmpty
import com.yonababy.app.feature.forum.model.forumFollowHint
import com.yonababy.app.feature.forum.model.forumLatestEmpty
import com.yonababy.app.feature.forum.model.forumLatestHint
import com.yonababy.app.feature.forum.model.forumPopularEmpty
import com.yonababy.app.feature.forum.model.matchingForumCategories
import com.yonababy.app.feature.forum.presentation.ForumActions
import com.yonababy.app.feature.forum.state.ForumTab
import com.yonababy.app.feature.forum.state.ForumUi
import com.yonababy.app.feature.home.page.HomeHeader
import com.yonababy.app.ui.ErrorRed
import com.yonababy.app.ui.PrimaryButton
import com.yonababy.app.ui.SecondaryButton
import com.yonababy.core.designsystem.color.HomeBackground
import com.yonababy.core.designsystem.color.HomeText
import com.yonababy.core.designsystem.color.HomeTextSecondary
import com.yonababy.core.designsystem.theme.BodySmall
import com.yonababy.core.designsystem.theme.CardTitle
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ForumHomePage(
    state: ForumUi,
    guest: Boolean,
    model: ForumActions,
    onNotifications: () -> Unit,
    onProfile: () -> Unit,
    onLogin: () -> Unit,
    onRegister: () -> Unit,
) {
    val adsSettings = LocalAdsSettings.current
    val exploreTopics = stringResource(R.string.explore_topics)
    val exploreCategories = stringResource(R.string.forum_explore_categories)
    var raw by rememberSaveable { mutableStateOf(state.query) }
    LaunchedEffect(raw) {
        delay(300)
        model.setQuery(raw)
    }
    val own = if (guest || state.query.isNotBlank() || state.tab != ForumTab.Latest) {
        emptyList()
    } else {
        state.ownTopics.filter { ownTopic -> state.topics.none { it.id == ownTopic.id } }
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
    Box(Modifier.fillMaxSize().background(HomeBackground)) {
        PullToRefreshBox(
            isRefreshing = state.refreshing,
            onRefresh = model::loadHome,
            modifier = Modifier.fillMaxSize(),
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 112.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item(key = "header") {
                    HomeHeader(unread = state.unreadNotices, onNotifications = onNotifications, onProfile = onProfile)
                }
                item(key = "intro") { CommunityIntroduction { noticeOpen = true } }
                item(key = "search") { CommunitySearchBar(raw) { raw = it } }
                item(key = "tabs") {
                    CommunityFilterTabs(state.tab) { tab ->
                        scrollMemory[state.tab] = listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset
                        model.selectTab(tab)
                    }
                }
                if (state.query.isBlank()) {
                    item(key = "prompts") { ForumPromptSection(state) { model.requestPrompt(guest, it) } }
                } else {
                    item(key = "search-note") {
                        Text(stringResource(R.string.title_text_searched_hidden_deleted_topics), style = BodySmall, color = HomeTextSecondary)
                    }
                }
                if (state.error != null && state.topics.isEmpty() && state.tab != ForumTab.Categories) {
                    item(key = "error") {
                        Text(state.error, style = BodySmall, color = ErrorRed)
                        SecondaryButton(stringResource(R.string.common_retry), onClick = model::loadHome)
                    }
                }
                when (state.tab) {
                    ForumTab.Latest -> forumTopics(own + state.topics, state, guest, model, searching, true, adsSettings.forumBannerEvery, forumLatestEmpty, forumLatestHint, exploreCategories) { model.selectTab(ForumTab.Categories) }
                    ForumTab.Categories -> item(key = "categories") {
                        if (state.loading && state.categories.isEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) { repeat(4) { CommunitySkeletonCard() } }
                        } else {
                            CommunityCategoryGrid(matchingForumCategories(state.categories, state.query), model::openCategory)
                        }
                    }
                    ForumTab.Popular -> forumTopics(state.topics, state, guest, model, searching, false, 0, forumPopularEmpty, null, exploreCategories) { model.selectTab(ForumTab.Categories) }
                    ForumTab.Following -> if (guest) {
                        item(key = "guest") {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(stringResource(R.string.account_needed_follow), style = CardTitle, color = HomeText)
                                Text(stringResource(R.string.following_topic_opens_saved_account_reading), style = BodySmall, color = HomeTextSecondary)
                                PrimaryButton(stringResource(R.string.common_sign_in), onClick = onLogin)
                                SecondaryButton(stringResource(R.string.create_account), onClick = onRegister)
                            }
                        }
                    } else {
                        forumTopics(state.topics, state, guest, model, searching, false, 0, forumFollowEmpty, forumFollowHint, exploreTopics) { model.selectTab(ForumTab.Latest) }
                    }
                }
                val visibleCount = when (state.tab) {
                    ForumTab.Latest -> own.size + state.topics.size
                    ForumTab.Popular, ForumTab.Following -> state.topics.size
                    ForumTab.Categories -> 0
                }
                if (visibleCount in 1..2 && !searching && state.tab != ForumTab.Categories) {
                    item(key = "gathering") {
                        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { CommunityGathering() }
                    }
                }
            }
        }
        AskQuestionFab(
            expanded = listState.firstVisibleItemIndex == 0,
            onClick = { model.requestCompose(guest) },
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
        )
    }
    if (noticeOpen) {
        AlertDialog(
            onDismissRequest = { noticeOpen = false },
            title = { Text(stringResource(R.string.forum_notice_details)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.forum_home_notice), style = BodySmall, color = HomeText)
                    state.notice?.takeIf { it.isNotBlank() }?.let { Text(it, style = BodySmall, color = HomeTextSecondary) }
                }
            },
            confirmButton = { TextButton(onClick = { noticeOpen = false }) { Text(stringResource(R.string.common_close)) } },
        )
    }
}

private fun LazyListScope.forumTopics(
    topics: List<ForumTopic>,
    state: ForumUi,
    guest: Boolean,
    model: ForumActions,
    searching: Boolean,
    withAds: Boolean,
    bannerEvery: Int,
    empty: String,
    hint: String?,
    emptyAction: String,
    onEmpty: () -> Unit,
) {
    if (state.loading && topics.isEmpty() && state.error == null) {
        items(4, key = { "sk-$it" }) { CommunitySkeletonCard() }
        return
    }
    if (!state.loading && state.error == null && topics.isEmpty()) {
        item(key = "empty") {
            CommunityEmptyState(
                searching = searching,
                title = empty,
                hint = hint,
                action = emptyAction,
                onAction = onEmpty,
                onAsk = { model.requestCompose(guest) },
            )
        }
        return
    }
    itemsIndexed(topics, key = { _, topic -> topic.id }) { index, topic ->
        ForumFeedCard(topic, state, guest, model)
        if (withAds && forumBannerAfter(index, bannerEvery)) BannerAd()
    }
    if (state.error != null && topics.isNotEmpty()) {
        item(key = "page-error") {
            Text(state.error, style = BodySmall, color = ErrorRed)
            SecondaryButton(stringResource(R.string.common_retry), onClick = model::loadMore)
        }
    }
}
