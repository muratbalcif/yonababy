package com.yonababy.app.feature.forum.page

import com.yonababy.app.feature.forum.viewmodel.ForumViewModel

import com.yonababy.app.feature.forum.state.ForumPlace

import com.yonababy.app.ui.*

import androidx.activity.compose.BackHandler
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue

@Composable
fun ForumScreen(
    model: ForumViewModel,
    guest: Boolean,
    userId: String,
    onBack: () -> Unit,
    onRegister: () -> Unit,
    onLogin: () -> Unit,
    onNotifications: () -> Unit,
) {
    val state by model.state.collectAsState()
    LaunchedEffect(guest, userId) { model.sync(guest, userId) }
    BackHandler {
        if (!model.back()) onBack()
    }
    if (state.accountPrompt) {
        AlertDialog(
            onDismissRequest = model::dismissAccount,
            title = { Text("Hesap gerekli") },
            text = { Text("Okuma misafir oturumuyla sürer. Yazmak, beğenmek, şikâyet ve konu takibi için hesabını oluştur veya giriş yap.") },
            confirmButton = { TextButton(onClick = onRegister) { Text("Hesap oluştur") } },
            dismissButton = { TextButton(onClick = onLogin) { Text("Giriş yap") } },
        )
    }
    if (state.confirmDeleteTopic) {
        AlertDialog(
            onDismissRequest = model::cancelDelete,
            title = { Text("Bu konu silinsin mi?") },
            text = { Text("Silinen konu toplulukta görünmez.") },
            confirmButton = { TextButton(onClick = model::deleteTopic) { Text("Sil") } },
            dismissButton = { TextButton(onClick = model::cancelDelete) { Text("Vazgeç") } },
        )
    }
    if (state.confirmDeleteReplyId != null) {
        AlertDialog(
            onDismissRequest = model::cancelDelete,
            title = { Text("Bu yanıt silinsin mi?") },
            text = { Text("Silinen yanıt konuda görünmez.") },
            confirmButton = { TextButton(onClick = model::deleteReply) { Text("Sil") } },
            dismissButton = { TextButton(onClick = model::cancelDelete) { Text("Vazgeç") } },
        )
    }
    when (state.place) {
        ForumPlace.Home -> ForumHomePage(state, guest, model, onBack, onNotifications, onLogin, onRegister)
        ForumPlace.Category -> ForumCategoryPage(state, guest, model)
        ForumPlace.Topic -> ForumTopicPage(state, guest, model)
        ForumPlace.Compose -> ForumComposePage(state, model)
        ForumPlace.Nickname -> ForumNicknamePage(state, model)
    }
}
