package com.yonababy.app.feature.forum.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yonababy.app.feature.forum.page.ForumScreen
import com.yonababy.app.feature.forum.viewmodel.ForumViewModel
import com.yonababy.app.navigation.LaunchInbox

@Composable
fun ForumRoute(
    guest: Boolean,
    userId: String,
    adsOn: Boolean,
    onBack: () -> Unit,
    onRegister: () -> Unit,
    onLogin: () -> Unit,
    onNotifications: () -> Unit,
    onProfile: () -> Unit,
    playReward: (onReward: () -> Unit, onDismiss: () -> Unit, onUnavailable: () -> Unit) -> Unit,
) {
    val model: ForumViewModel = hiltViewModel()
    val state by model.state.collectAsStateWithLifecycle()
    val tick by LaunchInbox.ticks.collectAsStateWithLifecycle()
    LaunchedEffect(adsOn) { model.setAdsEnabled(adsOn) }
    LaunchedEffect(guest, userId) { model.sync(guest, userId) }
    LaunchedEffect(tick, guest, userId) {
        val topicId = LaunchInbox.forumTopicId?.takeIf { it.isNotBlank() } ?: return@LaunchedEffect
        val replyId = LaunchInbox.forumReplyId?.takeIf { it.isNotBlank() }
        LaunchInbox.forumTopicId = null
        LaunchInbox.forumReplyId = null
        model.requestTopic(topicId, replyId)
    }
    ForumScreen(
        state = state,
        actions = model,
        guest = guest,
        onBack = onBack,
        onRegister = onRegister,
        onLogin = onLogin,
        onNotifications = onNotifications,
        onProfile = onProfile,
        onWatchReward = { playReward(model::completeReward, model::cancelReward, model::rewardFailed) },
    )
}
