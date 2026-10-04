package com.yonababy.app.feature.forum

import com.yonababy.app.feature.forum.model.ForumUi

import com.yonababy.app.ui.*

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yonababy.app.feature.forum.model.ForumTopic
import com.yonababy.app.feature.forum.model.forumPreview
import com.yonababy.app.feature.forum.model.forumWhen

@Composable
fun ForumHomePage(state: ForumUi, guest: Boolean, model: ForumViewModel, onBack: () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        ScreenToolbar("Topluluk", onBack, inset = false)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Gebeliği süren annelerin deneyim alanı. Rumuzun dışında adın görünmez.", color = MutedInk, fontSize = 15.sp, lineHeight = 22.sp)
        state.nickname?.let { Text("Rumuzun: $it", color = Ink, fontSize = 14.sp) }
        if (!guest && state.nickname.isNullOrBlank() && !state.loading) {
            QuietLink("Rumuz belirle", onClick = { model.requestNickname(false) })
        }
        Notice(state.notice)
        if (state.loading && state.categories.isEmpty()) {
            CircularProgressIndicator(color = Clay)
        }
        state.error?.let {
            Text(it, color = ErrorRed, fontSize = 16.sp)
            SecondaryButton("Tekrar dene", onClick = model::loadHome)
        }
        state.message?.let { Text(it, color = Ink, fontSize = 15.sp) }
        state.categories.forEach { category ->
            Surface(onClick = { model.openCategory(category) }, shape = RoundedCornerShape(20.dp), color = Color.White, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(category.name, color = Ink, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                    category.description?.let { Text(it, color = MutedInk, fontSize = 14.sp, lineHeight = 20.sp) }
                }
            }
        }
        Text("Son konular", color = Ink, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
        if (!guest && state.ownTopics.isNotEmpty()) {
            Text("Senin konuların", color = Ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            state.ownTopics.forEach { topic ->
                Surface(onClick = { model.openTopic(topic.id) }, shape = RoundedCornerShape(20.dp), color = Color.White, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(topic.title, color = Ink, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                        if (topic.status == "hidden") Text("Bu konu yayından alındı.", color = MutedInk, fontSize = 13.sp)
                    }
                }
            }
        }
        TopicList(state.topics, state.loading, state.topicHasMore, state.error, emptyText = "Henüz konu yok.", onOpen = model::openTopic, onMore = { model.loadTopics(reset = false) })
        PrimaryButton("Konu aç", enabled = !state.busy, onClick = { model.requestCompose(guest) })
        if (state.categories.isNotEmpty()) {
            QuietLink("Yenile", onClick = model::loadHome)
        }
        }
    }
}

@Composable
fun ForumCategoryPage(state: ForumUi, guest: Boolean, model: ForumViewModel) {
    Column(Modifier.fillMaxSize()) {
        ScreenToolbar(state.categoryName.ifBlank { "Kategori" }, model::back, inset = false)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Notice(state.notice)
        if (state.loading && state.topics.isEmpty()) {
            CircularProgressIndicator(color = Clay)
        }
        state.error?.let {
            Text(it, color = ErrorRed, fontSize = 16.sp)
            SecondaryButton("Tekrar dene", onClick = { model.loadTopics(reset = true) })
        }
        TopicList(
            state.topics,
            state.loading,
            state.topicHasMore,
            state.error,
            emptyText = "Bu kategoride henüz konu yok.",
            onOpen = model::openTopic,
            onMore = { model.loadTopics(reset = false) },
        )
        PrimaryButton("Bu kategoride konu aç", enabled = !state.busy, onClick = { model.requestCompose(guest) })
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
    onOpen: (String) -> Unit,
    onMore: () -> Unit,
) {
    if (!loading && error == null && topics.isEmpty()) {
        Text(emptyText, color = MutedInk, fontSize = 16.sp, lineHeight = 24.sp)
    }
    topics.forEach { topic ->
        Surface(onClick = { onOpen(topic.id) }, shape = RoundedCornerShape(20.dp), color = Color.White, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(topic.title, color = Ink, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                forumPreview(topic.body)?.let { Text(it, color = MutedInk, fontSize = 14.sp, lineHeight = 20.sp) }
                Text(topic.nickname, color = MutedInk, fontSize = 13.sp)
                Text(
                    "${topic.replyCount} yanıt · ${topic.likeCount} beğeni · ${forumWhen(topic.lastActivityAt.ifBlank { topic.createdAt })}",
                    color = MutedInk,
                    fontSize = 13.sp,
                )
            }
        }
    }
    if (hasMore) {
        SecondaryButton("Daha fazla", enabled = !loading, onClick = onMore)
    }
}

@Composable
internal fun Notice(text: String?) {
    if (!text.isNullOrBlank()) {
        Text(text, color = MutedInk, fontSize = 13.sp, lineHeight = 18.sp)
    }
}
