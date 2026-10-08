package com.yonababy.app.feature.forum.page

import com.yonababy.app.feature.ads.AdsRuntime
import com.yonababy.app.feature.forum.viewmodel.ForumViewModel

import com.yonababy.app.feature.forum.state.ForumPlace

import com.yonababy.app.ui.*

import androidx.activity.compose.BackHandler
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.platform.LocalContext
import android.app.Activity

@Composable
fun ForumScreen(
    model: ForumViewModel,
    guest: Boolean,
    userId: String,
    onBack: () -> Unit,
    onRegister: () -> Unit,
    onLogin: () -> Unit,
    onNotifications: () -> Unit,
    adsOn: Boolean,
) {
    val state by model.state.collectAsStateWithLifecycle()
    val activity = LocalContext.current as? Activity
    LaunchedEffect(adsOn) { model.setAdsEnabled(adsOn) }
    LaunchedEffect(guest, userId) { model.sync(guest, userId) }
    val leave = {
        if (!model.back()) onBack()
    }
    BackHandler {
        if (state.reward != null) model.cancelReward() else leave()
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
            onDismissRequest = model::cancelReward,
            title = { Text("Kısa bir reklam") },
            text = { Text("Bu işlemi tamamlamak için kısa bir reklam izleyebilirsiniz.") },
            confirmButton = {
                TextButton(onClick = {
                    AdsRuntime.current?.showRewarded(activity, model::completeReward, model::cancelReward, model::rewardFailed)
                        ?: model.rewardFailed()
                }) { Text("Reklamı İzle ve Devam Et") }
            },
            dismissButton = { TextButton(onClick = model::cancelReward) { Text("Vazgeç") } },
        )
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
    pages.SaveableStateProvider(pageKey) {
        when (state.place) {
            ForumPlace.Home -> ForumHomePage(state, guest, model, leave, onNotifications, onLogin, onRegister)
            ForumPlace.Category -> ForumCategoryPage(state, guest, model, leave)
            ForumPlace.Topic -> ForumTopicPage(state, guest, model, leave)
            ForumPlace.Compose -> ForumComposePage(state, model, leave)
            ForumPlace.Nickname -> ForumNicknamePage(state, model, leave)
        }
    }
}
