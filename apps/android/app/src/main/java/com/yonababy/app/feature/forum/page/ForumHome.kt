package com.yonababy.app.feature.forum.page

import com.yonababy.app.feature.forum.viewmodel.ForumViewModel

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.runtime.mutableIntStateOf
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
import com.yonababy.app.feature.forum.model.ForumCategory
import com.yonababy.app.feature.forum.state.ForumTab
import com.yonababy.app.feature.forum.model.ForumTopic
import com.yonababy.app.feature.forum.state.ForumUi
import com.yonababy.app.feature.forum.model.forumFollowEmpty
import com.yonababy.app.feature.forum.model.forumFollowHint
import com.yonababy.app.feature.forum.model.forumWhen
import com.yonababy.app.ui.Clay
import com.yonababy.app.ui.ErrorRed
import com.yonababy.app.ui.Fuchsia
import com.yonababy.app.ui.Ink
import com.yonababy.app.ui.MutedInk
import com.yonababy.app.ui.PrimaryButton
import com.yonababy.app.ui.QuietLink
import com.yonababy.app.ui.SecondaryButton
import com.yonababy.app.ui.White
import kotlinx.coroutines.delay

@Composable
fun ForumHomePage(
    state: ForumUi,
    guest: Boolean,
    model: ForumViewModel,
    onBack: () -> Unit,
    onNotifications: () -> Unit,
    onLogin: () -> Unit,
    onRegister: () -> Unit,
) {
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

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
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
                        .padding(bottom = 8.dp),
                    singleLine = true,
                    label = { Text("Konu ara") },
                    trailingIcon = {
                        if (raw.isNotEmpty()) {
                            IconButton(
                                onClick = { raw = "" }
                            ) {
                                Icon(
                                    Icons.Outlined.Close,
                                    contentDescription = "Aramayı temizle"
                                )
                            }
                        }
                    }
                )

                Text(
                    "Başlık ve metinde aranır. Gizli ve silinmiş konular listelenmez.",
                    color = MutedInk,
                    fontSize = 12.sp,
                    lineHeight = 16.sp
                )
            }
        }

        item {
            Text(
                "Bu yolculukta yalnız değilsin. Deneyimlerini paylaş, birbirine destek ol.",
                color = MutedInk,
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
                    "Rumuz belirle",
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
                    "Tekrar dene",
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
                        emptyText = "Henüz konu yok.",
                        caption = "Son hareket zamanına göre. Sabitlenen konular üstte.",
                        onOpen = model::openTopic,
                        onMore = model::loadMore
                    )
                }
            }

            ForumTab.Categories -> {
                item {
                    CategoryList(
                        categories = forumCategories(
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
                        emptyText = "Karşılaştırılacak konu yok.",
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
                                "Takip için hesap gerekir.",
                                color = Ink,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.SemiBold
                            )

                            Text(
                                "Konu takibi kayıtlı hesapla açılır. Okuma misafir oturumuyla sürer.",
                                color = MutedInk,
                                fontSize = 15.sp,
                                lineHeight = 22.sp
                            )

                            PrimaryButton(
                                "Giriş yap",
                                onClick = onLogin
                            )

                            SecondaryButton(
                                "Hesap oluştur",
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
                                color = MutedInk,
                                fontSize = 15.sp,
                                lineHeight = 22.sp
                            )

                            PrimaryButton(
                                "Konuları keşfet",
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
            // Alt boşluk
            androidx.compose.foundation.layout.Spacer(
                modifier = Modifier.height(24.dp)
            )
        }
    }
}

@Composable
private fun CommunityHeader(onBack: () -> Unit, onNotifications: () -> Unit, onSearch: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        QuietLink("Geri", onClick = onBack)
        Text(
            "Topluluk",
            color = Ink,
            fontSize = 22.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f).padding(start = 8.dp),
        )
        IconButton(onClick = onSearch) {
            Icon(Icons.Outlined.Search, contentDescription = "Ara")
        }
        IconButton(onClick = onNotifications) {
            Icon(Icons.Outlined.Notifications, contentDescription = "Bildirimler")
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
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {

        Text(
            caption,
            color = MutedInk,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            modifier = Modifier.padding(bottom = 4.dp)
        )

        if (!loading && error == null && topics.isEmpty()) {
            Text(
                emptyText,
                color = MutedInk,
                fontSize = 16.sp,
                lineHeight = 24.sp
            )
            return
        }

        topics.forEach { topic ->
            ForumTopicCard(
                topic = topic,
                onOpen = onOpen
            )
        }

        if (hasMore && onMore != null) {
            SecondaryButton(
                "Daha fazla",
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
            "Açık kategori yok.",
            color = MutedInk,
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
                    Color(0xFFF0E8EC)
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
                        color = MutedInk,
                        fontSize = 13.sp
                    )

                    category.description
                        ?.takeIf { it.isNotBlank() }
                        ?.let {
                            Text(
                                it,
                                color = MutedInk,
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
        border = BorderStroke(1.dp, Color(0xFFE7DFE3)),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Aklında bir soru mu var?", color = Ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Text("Diğer anne adaylarına sor, deneyimlerini paylaş.", color = MutedInk, fontSize = 14.sp, lineHeight = 20.sp)
            PrimaryButton("Konu oluştur", enabled = enabled, onClick = onCompose)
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
                color = if (on) Fuchsia else White,
                border = if (on) null else BorderStroke(1.dp, Color(0xFFE7DFE3)),
                modifier = Modifier.weight(1f).heightIn(min = 40.dp).semantics {
                    role = Role.Tab
                    this.selected = on
                    contentDescription = label
                },
            ) {
                Box(Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                    Text(label, color = if (on) White else Ink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun TopicLazy(
    topics: List<ForumTopic>,
    loading: Boolean,
    hasMore: Boolean,
    error: String?,
    emptyText: String,
    caption: String,
    onOpen: (String) -> Unit,
    modifier: Modifier = Modifier,
    onMore: (() -> Unit)?,
) {
    var index by rememberSaveable { mutableIntStateOf(0) }
    var offset by rememberSaveable { mutableIntStateOf(0) }
    val listState = rememberLazyListState(index, offset)
    LaunchedEffect(listState.firstVisibleItemIndex, listState.firstVisibleItemScrollOffset) {
        index = listState.firstVisibleItemIndex
        offset = listState.firstVisibleItemScrollOffset
    }
    Column(modifier) {
    Text(caption, color = MutedInk, fontSize = 12.sp, lineHeight = 16.sp, modifier = Modifier.padding(bottom = 8.dp))
    if (!loading && error == null && topics.isEmpty()) {
        Text(emptyText, color = MutedInk, fontSize = 16.sp, lineHeight = 24.sp)
        return@Column
    }
    LazyColumn(state = listState, modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
        items(topics, key = { it.id }) { topic ->
            ForumTopicCard(topic, onOpen)
        }
        if (hasMore && onMore != null) {
            item(key = "more") {
                SecondaryButton("Daha fazla", enabled = !loading, onClick = onMore)
            }
        }
    }
    }
}

@Composable
internal fun ForumTopicCard(topic: ForumTopic, onOpen: (String) -> Unit) {
    Surface(onClick = { onOpen(topic.id) }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), color = White, border = BorderStroke(1.dp, Color(0xFFF0E8EC))) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(topic.categoryName, color = Fuchsia, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Text(topic.title, color = Ink, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, lineHeight = 22.sp)
            val marks = listOfNotNull(if (topic.pinned) "Sabit" else null, if (topic.resolved) "Çözüldü" else null)
            if (marks.isNotEmpty()) {
                Text(marks.joinToString(" · "), color = Fuchsia, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
            if (topic.status == "hidden") {
                Text("Bu konu yayından alındı.", color = MutedInk, fontSize = 13.sp)
            }
            Text(
                "${topic.nickname} · ${forumWhen(topic.lastActivityAt.ifBlank { topic.createdAt })} · ${topic.replyCount} yanıt",
                color = MutedInk,
                fontSize = 13.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun CategoryLazy(categories: List<ForumCategory>, onOpen: (ForumCategory) -> Unit, modifier: Modifier = Modifier) {
    if (categories.isEmpty()) {
        Text("Açık kategori yok.", color = MutedInk, fontSize = 16.sp, lineHeight = 24.sp, modifier = modifier)
        return
    }
    LazyColumn(modifier = modifier, verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
        items(categories, key = { it.id }) { category ->
            Surface(onClick = { onOpen(category) }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), color = White, border = BorderStroke(1.dp, Color(0xFFF0E8EC))) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(category.name, color = Ink, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                    Text("${category.topicCount} konu", color = MutedInk, fontSize = 13.sp)
                    category.description?.takeIf { it.isNotBlank() }?.let {
                        Text(it, color = MutedInk, fontSize = 14.sp, lineHeight = 20.sp, maxLines = 3, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

private fun forumCategories(categories: List<ForumCategory>, query: String): List<ForumCategory> {
    val needle = query.trim()
    if (needle.isEmpty()) return categories
    return categories.filter { category ->
        category.name.contains(needle, ignoreCase = true) || category.description?.contains(needle, ignoreCase = true) == true
    }
}
