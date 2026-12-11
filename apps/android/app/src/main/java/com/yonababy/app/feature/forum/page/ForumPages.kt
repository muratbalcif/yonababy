package com.yonababy.app.feature.forum.page

import com.yonababy.core.watchface.localization.localized

import androidx.compose.ui.res.stringResource
import com.yonababy.app.R
import com.yonababy.core.designsystem.theme.BodyLarge
import com.yonababy.core.designsystem.theme.BodySmall

import com.yonababy.app.feature.forum.presentation.ForumActions

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import com.yonababy.app.feature.forum.state.ForumUi

import com.yonababy.app.ui.*

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardColors
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yonababy.app.feature.forum.model.forumCategoryEmpty
import com.yonababy.core.designsystem.color.HomeBackground


@Composable
fun ForumCategoryPage(state: ForumUi, guest: Boolean, model: ForumActions, onBack: () -> Unit) {
    val copyCommonRetry = stringResource(R.string.common_retry)
    Column(Modifier.fillMaxSize().background(HomeBackground)) {
        ScreenToolbar(state.categoryName.ifBlank { localized("category") }, onBack, inset = false)
        LazyColumn(
            Modifier.weight(1f).padding(horizontal = 16.dp),
            contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { Notice(state.notice) }
            if (state.loading && state.topics.isEmpty()) {
                items(3, key = { "sk-$it" }) { CommunitySkeletonCard() }
            }
            state.error?.let { message ->
                item {
                    Text(message, style = BodyLarge, color = ErrorRed)
                    SecondaryButton(copyCommonRetry, onClick = { model.loadTopics(reset = true) })
                }
            }
            if (!state.loading && state.error == null && state.topics.isEmpty()) {
                item { Text(forumCategoryEmpty, style = BodyLarge, color = MutedInk) }
            }
            items(state.topics, key = { it.id }) { topic ->
                ForumFeedCard(topic, state, guest, model)
            }
            if (state.topicHasMore) {
                item {
                    SecondaryButton(
                        stringResource(R.string.see_more),
                        enabled = !state.loading,
                        onClick = { model.loadTopics(reset = false) },
                    )
                }
            }
            item {
                PrimaryButton(
                    stringResource(R.string.start_topic_category),
                    enabled = !state.busy,
                    onClick = { model.requestCompose(guest) },
                )
            }
        }
    }
}

@Composable
internal fun Notice(text: String?) {
    if (!text.isNullOrBlank()) {
        Text(text, style = BodySmall, color = MutedInk)
    }
}
