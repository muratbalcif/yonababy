package com.yonababy.app.feature.notification.presentation

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yonababy.app.feature.notification.page.NotificationInboxScreen
import com.yonababy.app.feature.notification.page.NotificationTypeSwitches
import com.yonababy.app.feature.daily.viewmodel.DailyViewModel
import com.yonababy.app.feature.notification.viewmodel.NotificationViewModel
import com.yonababy.app.feature.settings.page.NotificationSettingsScreen
import com.yonababy.app.state.UiState

@Composable
fun NotificationSettingsRoute(
    state: UiState,
    onReminders: () -> Unit,
    onInbox: () -> Unit,
    onAllow: () -> Unit,
) {
    val model: NotificationViewModel = hiltViewModel()
    val daily: DailyViewModel = hiltViewModel()
    val noteState by model.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { model.open() }
    NotificationSettingsScreen(
        state,
        daily::saveDailyNotification,
        daily::saveDailyCategory,
        onReminders,
        onInbox,
        noteState.unreadCount,
        model::noticeAsked,
        model::markNoticeAsked,
        savingToken = noteState.savingToken,
        tokenNote = noteState.tokenNote,
        tokenError = noteState.error,
        onSaveToken = model::saveDeviceToken,
    ) { NotificationTypeSwitches(noteState, model, onAllow) }
}

@Composable
fun InboxRoute(onBack: () -> Unit, onSettings: () -> Unit, onOpen: (String) -> Boolean) {
    val model: NotificationViewModel = hiltViewModel()
    val state by model.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(Unit) { model.open() }
    LaunchedEffect(model) {
        model.effect.collect { effect ->
            when (effect) {
                is NotificationEffect.ShowMessage -> snackbar.showSnackbar(effect.message)
            }
        }
    }
    NotificationInboxScreen(state, model, onOpen, snackbar, onBack, onSettings)
}
