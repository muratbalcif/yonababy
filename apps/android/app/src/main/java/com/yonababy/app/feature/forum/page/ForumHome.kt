package com.yonababy.app.feature.forum.page

import androidx.compose.ui.res.stringResource
import com.yonababy.app.R

import com.yonababy.app.feature.forum.presentation.ForumActions

import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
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
import com.yonababy.app.feature.forum.model.forumAgo
import com.yonababy.app.feature.forum.model.forumFollowEmpty
import com.yonababy.app.feature.forum.model.forumFollowHint
import com.yonababy.app.feature.forum.model.forumLatestEmpty
import com.yonababy.app.feature.forum.model.forumLatestHint
import com.yonababy.app.feature.forum.model.forumPopularEmpty
import com.yonababy.app.feature.forum.model.forumPreview
import com.yonababy.app.ui.aboveKeyboard
import com.yonababy.app.ui.Border
import com.yonababy.app.ui.DeepFuchsia
import com.yonababy.app.ui.ErrorRed
import com.yonababy.app.ui.Fuchsia
import com.yonababy.app.ui.FuchsiaWash
import com.yonababy.app.ui.Page
import com.yonababy.app.ui.PrimaryButton
import com.yonababy.app.ui.QuietLink
import com.yonababy.app.ui.Sage
import com.yonababy.app.ui.SecondaryButton
import com.yonababy.app.ui.Spiritual
import com.yonababy.app.ui.TextPrimary
import com.yonababy.app.ui.TextSecondary
import com.yonababy.app.ui.White
import kotlinx.coroutines.delay
import java.time.Instant

private val Cream = Page
private val Ink = TextPrimary
private val Muted = TextSecondary
private val Clay = Fuchsia
private val Plum = Spiritual
private val Leaf = Sage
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
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize().background(Cream),
        contentPadding = PaddingValues(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(0.dp)
    ) {

        item {
            CommunityHeader(
                onBack = onBack,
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

        item {
            Text(
                stringResource(R.string.not_alone_journey_share_what_living),
                color = Muted,
                fontSize = 15.sp,
                lineHeight = 22.sp,
                modifier = Modifier.padding(
                    top = 8.dp,
                    bottom = 12.dp
                )
            )
        }

        item {
            state.nickname?.let {
                Text(
                    "Rumuzun: $it",
                    color = Ink,
                    fontSize = 14.sp
                )
            }

            if (!guest &&
                state.nickname.isNullOrBlank() &&
                !state.loading
            ) {
                QuietLink(
                    stringResource(R.string.choose_nickname),
                    onClick = {
                        model.requestNickname(false)
                    }
                )
            }
        }

        item {
            Notice(state.notice)
        }

        item {
            AskCard(
                enabled = !state.busy
            ) {
                model.requestCompose(guest)
            }
        }

        item {
            ForumTabs(
                selected = state.tab,
                onSelect = model::selectTab
            )
        }

        if (
            state.loading &&
            state.topics.isEmpty() &&
            state.categories.isEmpty()
        ) {
            item {
                CircularProgressIndicator(
                    color = Clay,
                    modifier = Modifier.padding(top = 24.dp)
                )
            }
        }

        state.error?.let {
            item {
                Text(
                    it,
                    color = ErrorRed,
                    fontSize = 16.sp,
                    modifier = Modifier.padding(top = 8.dp)
                )

                SecondaryButton(
                    copyCommonRetry,
                    onClick = model::loadHome
                )
            }
        }

        when (state.tab) {

            ForumTab.Latest -> {
                item {
                    TopicList(
                        topics = own + state.topics,
                        loading = state.loading,
                        hasMore = state.topicHasMore,
                        error = state.error,
                        emptyText = forumLatestEmpty,
                        emptyHint = forumLatestHint,
                        caption = "Son hareket zamanına göre. Sabitlenen konular üstte.",
                        onOpen = model::openTopic,
                        onMore = model::loadMore,
                        withAds = true,
                    )
                }
            }

            ForumTab.Categories -> {
                item {
                    CategoryList(
                        categories = matchingForumCategories(
                            state.categories,
                            state.query
                        ),
                        onOpen = model::openCategory
                    )
                }
            }

            ForumTab.Popular -> {
                item {
                    TopicList(
                        topics = state.topics,
                        loading = state.loading,
                        hasMore = state.topicHasMore,
                        error = state.error,
                        emptyText = forumPopularEmpty,
                        caption = "Sıra yanıt sayısı, sonra beğeni, sonra son harekettir. Sabitlenen konular üstte.",
                        onOpen = model::openTopic,
                        onMore = model::loadMore
                    )
                }
            }

            ForumTab.Following -> {

                if (guest) {

                    item {
                        Column(
                            modifier = Modifier.padding(top = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                stringResource(R.string.account_needed_follow),
                                color = Ink,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.SemiBold
                            )

                            Text(
                                stringResource(R.string.following_topic_opens_saved_account_reading),
                                color = Muted,
                                fontSize = 15.sp,
                                lineHeight = 22.sp
                            )

                            PrimaryButton(
                                stringResource(R.string.common_sign_in),
                                onClick = onLogin
                            )

                            SecondaryButton(
                                stringResource(R.string.create_account),
                                onClick = onRegister
                            )
                        }
                    }

                } else if (
                    !state.loading &&
                    state.error == null &&
                    state.topics.isEmpty()
                ) {

                    item {
                        Column(
                            modifier = Modifier.padding(top = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                forumFollowEmpty,
                                color = Ink,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.SemiBold
                            )

                            Text(
                                forumFollowHint,
                                color = Muted,
                                fontSize = 15.sp,
                                lineHeight = 22.sp
                            )

                            PrimaryButton(
                                stringResource(R.string.explore_topics),
                                onClick = {
                                    model.selectTab(ForumTab.Latest)
                                }
                            )
                        }
                    }

                } else {

                    item {
                        TopicList(
                            topics = state.topics,
                            loading = state.loading,
                            hasMore = state.topicHasMore,
                            error = state.error,
                            emptyText = forumFollowEmpty,
                            caption = "Takip edilen konular son harekete göre sıralanır.",
                            onOpen = model::openTopic,
                            onMore = model::loadMore
                        )
                    }
                }
            }
        }

        item {
            androidx.compose.foundation.layout.Spacer(
                modifier = Modifier.height(24.dp)
            )
        }
    }
}

@Composable
private fun CommunityHeader(onBack: () -> Unit, onNotifications: () -> Unit, onSearch: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        QuietLink(stringResource(R.string.common_back), onClick = onBack)
        Text(
            stringResource(R.string.community),
            color = Ink,
            fontSize = 22.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f).padding(start = 8.dp),
        )
        IconButton(onClick = onSearch) {
            Icon(Icons.Outlined.Search, contentDescription = stringResource(R.string.common_search))
        }
        IconButton(onClick = onNotifications) {
            Icon(Icons.Outlined.Notifications, contentDescription = stringResource(R.string.notifications))
        }
    }
}
@Composable
private fun TopicList(
    topics: List<ForumTopic>,
    loading: Boolean,
    hasMore: Boolean,
    error: String?,
    emptyText: String,
    caption: String,
    onOpen: (String) -> Unit,
    onMore: (() -> Unit)?,
    emptyHint: String? = null,
    withAds: Boolean = false,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {

        Text(
            caption,
            color = Muted,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            modifier = Modifier.padding(bottom = 4.dp)
        )

        if (!loading && error == null && topics.isEmpty()) {
            Text(emptyText, color = Muted, fontSize = 16.sp, lineHeight = 24.sp)
            emptyHint?.let { Text(it, color = Ink, fontSize = 16.sp, lineHeight = 24.sp) }
            return
        }

        topics.forEachIndexed { index, topic ->
            ForumTopicCard(
                topic = topic,
                onOpen = onOpen
            )
            if (withAds && forumNativeAfter(index)) {
                NativeAd("forum-$index")
            }
        }

        if (hasMore && onMore != null) {
            SecondaryButton(
                stringResource(R.string.see_more),
                enabled = !loading,
                onClick = onMore
            )
        }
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
private fun AskCard(enabled: Boolean, onCompose: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
        shape = RoundedCornerShape(20.dp),
        color = White,
        border = BorderStroke(1.dp, Border),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.there_question_mind), color = Ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Text(stringResource(R.string.ask_other_expectant_mothers_share_what), color = Muted, fontSize = 14.sp, lineHeight = 20.sp)
            PrimaryButton(stringResource(R.string.create_topic), enabled = enabled, onClick = onCompose)
        }
    }
}

@Composable
private fun ForumTabs(selected: ForumTab, onSelect: (ForumTab) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(
            ForumTab.Latest to "Son",
            ForumTab.Categories to "Kategori",
            ForumTab.Popular to "Popüler",
            ForumTab.Following to "Takip",
        ).forEach { (tab, label) ->
            val on = selected == tab
            Surface(
                onClick = { onSelect(tab) },
                shape = RoundedCornerShape(18.dp),
                color = if (on) FuchsiaWash else Card,
                border = BorderStroke(1.dp, if (on) Fuchsia else Border),
                modifier = Modifier.weight(1f).heightIn(min = 40.dp).semantics {
                    role = Role.Tab
                    this.selected = on
                    contentDescription = label
                },
            ) {
                Box(Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                    Text(label, color = if (on) DeepFuchsia else TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                }
            }
        }
    }
}

@Composable
internal fun ForumTopicCard(topic: ForumTopic, onOpen: (String) -> Unit) {
    val preview = forumPreview(topic.preview ?: topic.body)
    val whenLabel = forumAgo(topic.lastActivityAt.ifBlank { topic.createdAt }, Instant.now())
    Surface(
        onClick = { onOpen(topic.id) },
        modifier = Modifier.fillMaxWidth().semantics { contentDescription = topic.title },
        shape = RoundedCornerShape(18.dp),
        color = Card,
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(topic.nickname, color = Plum, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Text(
                listOf(topic.categoryName, whenLabel).filter { it.isNotBlank() }.joinToString(" · "),
                color = Muted,
                fontSize = 13.sp,
            )
            Text(topic.title, color = Ink, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, lineHeight = 22.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            val marks = listOfNotNull(if (topic.pinned) "Sabit" else null, if (topic.resolved) "Çözüldü" else null)
            if (marks.isNotEmpty()) {
                Text(marks.joinToString(" · "), color = Clay, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
            if (topic.status == "hidden") {
                Text(stringResource(R.string.topic_was_withdrawn), color = Muted, fontSize = 13.sp)
            }
            preview?.let {
                Text(it, color = Muted, fontSize = 15.sp, lineHeight = 22.sp, maxLines = 4, overflow = TextOverflow.Ellipsis)
            }
            Text("${topic.replyCount} cevap    ${topic.likeCount} beğeni", color = Leaf, fontSize = 13.sp)
        }
    }
}

