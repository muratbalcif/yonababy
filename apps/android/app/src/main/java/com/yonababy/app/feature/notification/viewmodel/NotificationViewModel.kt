package com.yonababy.app.feature.notification.viewmodel

import android.content.Context
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.qualifiers.ApplicationContext
import com.yonababy.app.api.ApiException
import com.yonababy.app.feature.notification.model.InboxNote
import com.yonababy.app.feature.notification.model.choiceAfterOpeningOsSettings
import com.yonababy.app.feature.notification.model.registerPushToken
import com.yonababy.app.session.SessionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class NotificationCenterState(
    val items: List<InboxNote> = emptyList(),
    val unreadOnly: Boolean = false,
    val types: Map<String, Boolean> = emptyMap(),
    val loading: Boolean = false,
    val error: String? = null,
    val unreadCount: Int = 0,
    val savingToken: Boolean = false,
    val tokenNote: String? = null,
)

@HiltViewModel
class NotificationViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val session: SessionRepository,
) : ViewModel() {
    private val stateFlow = MutableStateFlow(NotificationCenterState())
    val state: StateFlow<NotificationCenterState> = stateFlow

    fun open() {
        viewModelScope.launch { refresh() }
    }

    fun showUnread(unread: Boolean) {
        stateFlow.update { it.copy(unreadOnly = unread) }
        viewModelScope.launch { refresh() }
    }

    fun markRead(id: String, onOpen: (String) -> Boolean) {
        val item = stateFlow.value.items.find { it.id == id } ?: return
        viewModelScope.launch {
            if (!onOpen(item.deepLink)) {
                return@launch
            }
            acknowledge(id)
        }
    }

    fun acknowledge(id: String) {
        viewModelScope.launch {
            try {
                session.readNotification(id)
                refreshUnread()
                stateFlow.update { current ->
                    current.copy(items = current.items.map { if (it.id == id) it.copy(isRead = true) else it })
                }
            } catch (_: ApiException) {
            }
        }
    }

    fun markAll() {
        viewModelScope.launch {
            try {
                session.readAllNotifications()
                refreshUnread()
                refresh()
            } catch (error: ApiException) {
                stateFlow.update { it.copy(error = error.message) }
            }
        }
    }

    fun noticeAsked(): Boolean {
        val choice = session.noticeChoice()
        return choice == "asked" || choice == "allow"
    }

    fun markNoticeAsked() {
        session.saveNoticeChoice(choiceAfterOpeningOsSettings(session.noticeChoice()))
    }

    fun setType(type: String, enabled: Boolean) {
        viewModelScope.launch {
            try {
                val types = if (type == "push") {
                    session.saveNotificationTypes(enabled, null)
                } else {
                    session.saveNotificationTypes(null, mapOf(type to enabled))
                }
                val register = type == "push" && enabled && NotificationManagerCompat.from(appContext).areNotificationsEnabled()
                if (register) {
                    session.saveNoticeChoice("allow")
                }
                stateFlow.update { it.copy(types = it.types + types + (type to enabled), error = null) }
                if (register) {
                    registerPushToken(viewModelScope, session) { message ->
                        stateFlow.update { it.copy(error = message) }
                    }
                }
            } catch (error: ApiException) {
                stateFlow.update { it.copy(error = error.message) }
            }
        }
    }

    fun saveDeviceToken() {
        stateFlow.update { it.copy(savingToken = true, error = null, tokenNote = null) }
        registerPushToken(
            viewModelScope,
            session,
            onSaved = {
                stateFlow.update { it.copy(savingToken = false, error = null, tokenNote = "Cihaz kaydedildi.") }
            },
            onError = { message ->
                stateFlow.update { it.copy(savingToken = false, tokenNote = null, error = message) }
            },
        )
    }

    fun refreshUnread() {
        viewModelScope.launch {
            try {
                val count = session.unreadNotificationCount()
                stateFlow.update { it.copy(unreadCount = count) }
            } catch (_: ApiException) {
            }
        }
    }

    private suspend fun refresh() {
        stateFlow.update { it.copy(loading = true, error = null) }
        try {
            val items = session.notifications(stateFlow.value.unreadOnly)
            val types = session.notificationTypes()
            stateFlow.update { it.copy(items = items, types = types, loading = false) }
        } catch (error: ApiException) {
            stateFlow.update { it.copy(loading = false, error = error.message) }
        }
    }
}
