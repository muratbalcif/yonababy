package com.yonababy.app.feature.profile.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yonababy.app.feature.profile.page.ProfileHubScreen
import com.yonababy.app.feature.profile.viewmodel.ProfileCommunityViewModel
import com.yonababy.app.navigation.LaunchInbox
import com.yonababy.app.state.UiState

@Composable
fun ProfileHomeRoute(
    state: UiState,
    onEdit: () -> Unit,
    onPregnancy: () -> Unit,
    onSettings: () -> Unit,
    onCouple: () -> Unit,
    onRegister: () -> Unit,
    onLogin: () -> Unit,
    onSupport: () -> Unit,
    onSignOut: () -> Unit,
    onStory: () -> Unit,
    onJournal: () -> Unit,
    onFavorites: () -> Unit,
    onBabyName: () -> Unit,
    onNotifications: () -> Unit,
    onPrivacy: () -> Unit,
    onDeletion: () -> Unit,
    onOpenForum: () -> Unit,
    onHospitalBag: () -> Unit,
    onPrenatal: () -> Unit = {},
) {
    val model: ProfileCommunityViewModel = hiltViewModel()
    val community by model.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.role, state.userId) {
        val tab = LaunchInbox.communityTab
        LaunchInbox.communityTab = null
        model.open(state.role == "guest", state.userId, tab)
    }
    ProfileHubScreen(
        state = state,
        onEdit = onEdit,
        onPregnancy = onPregnancy,
        onSettings = onSettings,
        onCouple = onCouple,
        onRegister = onRegister,
        onLogin = onLogin,
        onSupport = onSupport,
        onSignOut = onSignOut,
        onStory = onStory,
        community = community,
        onCommunity = { tab -> model.select(tab) },
        onCommunityRetry = model::retry,
        onOpenTopic = { topicId, replyId ->
            LaunchInbox.forumTopicId = topicId
            LaunchInbox.forumReplyId = replyId
            LaunchInbox.publish()
            onOpenForum()
        },
        onUnfollow = model::unfollow,
        onLoadMore = model::loadMore,
        onJournal = onJournal,
        onFavorites = onFavorites,
        onBabyName = onBabyName,
        onNotifications = onNotifications,
        onPrivacy = onPrivacy,
        onDeletion = onDeletion,
        onHospitalBag = onHospitalBag,
    )
}
