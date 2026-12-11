package com.yonababy.app.feature.forum.page

import androidx.compose.ui.res.stringResource
import com.yonababy.app.R

import com.yonababy.app.feature.forum.presentation.ForumActions
import com.yonababy.app.feature.forum.state.ForumPlace
import com.yonababy.app.feature.forum.state.ForumUi

import com.yonababy.app.ui.*

import androidx.activity.compose.BackHandler
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder

@Composable
fun ForumScreen(
    state: ForumUi,
    actions: ForumActions,
    guest: Boolean,
    onBack: () -> Unit,
    onRegister: () -> Unit,
    onLogin: () -> Unit,
    onNotifications: () -> Unit,
    onProfile: () -> Unit,
    onWatchReward: () -> Unit,
) {
    val leave = {
        if (!actions.back()) onBack()
    }
    BackHandler {
        if (state.reward != null) actions.cancelReward() else leave()
    }
    val pages = rememberSaveableStateHolder()
    val pageKey = when (state.place) {
        ForumPlace.Home -> "home"
        ForumPlace.Category -> "category:${state.categoryId}"
        ForumPlace.Topic -> "topic:${state.topic?.id}"
        ForumPlace.Compose -> "compose:${state.editingTopic}:${state.topic?.id}"
        ForumPlace.Nickname -> "nickname"
    }
    if (state.reward != null) {
        AlertDialog(
            onDismissRequest = actions::cancelReward,
            title = { Text(stringResource(R.string.short_ad)) },
            text = { Text(stringResource(R.string.can_watch_short_ad_complete_step)) },
            confirmButton = {
                TextButton(onClick = onWatchReward) { Text(stringResource(R.string.watch_ad_continue)) }
            },
            dismissButton = { TextButton(onClick = actions::cancelReward) { Text(stringResource(R.string.common_cancel)) } },
        )
    }
    if (state.accountPrompt) {
        AlertDialog(
            onDismissRequest = actions::dismissAccount,
            title = { Text(stringResource(R.string.account_needed)) },
            text = { Text(stringResource(R.string.reading_continues_guest_session_create_account)) },
            confirmButton = { TextButton(onClick = onRegister) { Text(stringResource(R.string.create_account)) } },
            dismissButton = { TextButton(onClick = onLogin) { Text(stringResource(R.string.common_sign_in)) } },
        )
    }
    if (state.confirmDeleteTopic) {
        AlertDialog(
            onDismissRequest = actions::cancelDelete,
            title = { Text(stringResource(R.string.delete_topic)) },
            text = { Text(stringResource(R.string.deleted_topic_no_longer_shown_community)) },
            confirmButton = { TextButton(onClick = actions::deleteTopic) { Text(stringResource(R.string.common_delete)) } },
            dismissButton = { TextButton(onClick = actions::cancelDelete) { Text(stringResource(R.string.common_cancel)) } },
        )
    }
    if (state.confirmDeleteReplyId != null) {
        AlertDialog(
            onDismissRequest = actions::cancelDelete,
            title = { Text(stringResource(R.string.delete_reply)) },
            text = { Text(stringResource(R.string.deleted_reply_no_longer_shown_topic)) },
            confirmButton = { TextButton(onClick = actions::deleteReply) { Text(stringResource(R.string.common_delete)) } },
            dismissButton = { TextButton(onClick = actions::cancelDelete) { Text(stringResource(R.string.common_cancel)) } },
        )
    }
    pages.SaveableStateProvider(pageKey) {
        when (state.place) {
            ForumPlace.Home -> ForumHomePage(state, guest, actions, onNotifications, onProfile, onLogin, onRegister)
            ForumPlace.Category -> ForumCategoryPage(state, guest, actions, leave)
            ForumPlace.Topic -> ForumTopicPage(state, guest, actions, leave)
            ForumPlace.Compose -> ForumComposePage(state, actions, leave)
            ForumPlace.Nickname -> ForumNicknamePage(state, actions, leave)
        }
    }
}
