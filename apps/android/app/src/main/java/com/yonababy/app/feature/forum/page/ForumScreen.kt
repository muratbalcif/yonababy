package com.yonababy.app.feature.forum.page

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
            title = { Text("Kısa bir reklam") },
            text = { Text("Bu işlemi tamamlamak için kısa bir reklam izleyebilirsiniz.") },
            confirmButton = {
                TextButton(onClick = onWatchReward) { Text("Reklamı İzle ve Devam Et") }
            },
            dismissButton = { TextButton(onClick = actions::cancelReward) { Text("Vazgeç") } },
        )
    }
    if (state.accountPrompt) {
        AlertDialog(
            onDismissRequest = actions::dismissAccount,
            title = { Text("Hesap gerekli") },
            text = { Text("Okuma misafir oturumuyla sürer. Yazmak, beğenmek, şikâyet ve konu takibi için hesabını oluştur veya giriş yap.") },
            confirmButton = { TextButton(onClick = onRegister) { Text("Hesap oluştur") } },
            dismissButton = { TextButton(onClick = onLogin) { Text("Giriş yap") } },
        )
    }
    if (state.confirmDeleteTopic) {
        AlertDialog(
            onDismissRequest = actions::cancelDelete,
            title = { Text("Bu konu silinsin mi?") },
            text = { Text("Silinen konu toplulukta görünmez.") },
            confirmButton = { TextButton(onClick = actions::deleteTopic) { Text("Sil") } },
            dismissButton = { TextButton(onClick = actions::cancelDelete) { Text("Vazgeç") } },
        )
    }
    if (state.confirmDeleteReplyId != null) {
        AlertDialog(
            onDismissRequest = actions::cancelDelete,
            title = { Text("Bu yanıt silinsin mi?") },
            text = { Text("Silinen yanıt konuda görünmez.") },
            confirmButton = { TextButton(onClick = actions::deleteReply) { Text("Sil") } },
            dismissButton = { TextButton(onClick = actions::cancelDelete) { Text("Vazgeç") } },
        )
    }
    pages.SaveableStateProvider(pageKey) {
        when (state.place) {
            ForumPlace.Home -> ForumHomePage(state, guest, actions, leave, onNotifications, onLogin, onRegister)
            ForumPlace.Category -> ForumCategoryPage(state, guest, actions, leave)
            ForumPlace.Topic -> ForumTopicPage(state, guest, actions, leave)
            ForumPlace.Compose -> ForumComposePage(state, actions, leave)
            ForumPlace.Nickname -> ForumNicknamePage(state, actions, leave)
        }
    }
}
