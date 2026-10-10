package com.yonababy.app.feature.forum.page

import androidx.compose.ui.res.stringResource
import com.yonababy.app.R

import com.yonababy.app.feature.forum.presentation.ForumActions

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import com.yonababy.app.feature.forum.state.ForumUi

import com.yonababy.app.ui.*

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardColors
import androidx.compose.material3.CardDefaults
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
import com.yonababy.app.feature.forum.model.forumCategoryEmpty
import com.yonababy.core.designsystem.color.Fuchsia
import com.yonababy.core.designsystem.color.FuchsiaWash


@Composable
fun ForumCategoryPage(state: ForumUi, guest: Boolean, model: ForumActions, onBack: () -> Unit) {
    val copyCommonRetry = stringResource(R.string.common_retry)
    Column(Modifier.fillMaxSize()) {
        ScreenToolbar(state.categoryName.ifBlank { "Kategori" }, onBack, inset = false)
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Notice(state.notice)
            if (state.loading && state.topics.isEmpty()) {
                CircularProgressIndicator(color = Clay)
            }
            state.error?.let {
                Text(it, color = ErrorRed, fontSize = 16.sp)
                SecondaryButton(copyCommonRetry, onClick = { model.loadTopics(reset = true) })
            }
            TopicList(
                state.topics,
                state.loading,
                state.topicHasMore,
                state.error,
                emptyText = forumCategoryEmpty,
                onOpen = model::openTopic,
                onMore = { model.loadTopics(reset = false) },
            )
            PrimaryButton(
                stringResource(R.string.start_topic_category),
                enabled = !state.busy,
                onClick = { model.requestCompose(guest) })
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
        ForumTopicCard(topic, onOpen)
    }
    if (hasMore) {
        SecondaryButton(stringResource(R.string.see_more), enabled = !loading, onClick = onMore)
    }
}

@Composable
internal fun Notice(text: String?) {
    if (!text.isNullOrBlank()) {
        Text(text, color = MutedInk, fontSize = 13.sp, lineHeight = 18.sp)
    }
}
