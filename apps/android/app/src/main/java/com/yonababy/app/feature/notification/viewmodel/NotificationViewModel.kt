package com.yonababy.app.feature.notification.viewmodel

import com.yonababy.core.watchface.localization.localized

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yonababy.app.api.ApiException
import com.yonababy.app.feature.notification.model.InboxNote
import com.yonababy.app.feature.notification.model.inboxDeleteFailed
import com.yonababy.app.feature.notification.model.inboxDeletedMessage
import com.yonababy.app.feature.notification.model.inboxRemovedIds
import com.yonababy.app.feature.notification.model.noticeOpensLink
import com.yonababy.app.feature.notification.model.choiceAfterOpeningOsSettings
import com.yonababy.app.feature.notification.model.registerPushToken
import com.yonababy.app.feature.notification.domain.DeviceNotifications
import com.yonababy.app.feature.notification.domain.repository.NotificationRepository
import com.yonababy.app.feature.notification.presentation.NotificationEffect
import com.yonababy.app.feature.notification.state.NotificationCenterState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class NotificationViewModel @Inject constructor(
    private val notices: NotificationRepository,
    private val deviceNotifications: DeviceNotifications,
) : ViewModel(), com.yonababy.app.feature.notification.presentation.NotificationActions {
    private val stateFlow = MutableStateFlow(NotificationCenterState())
    val state: StateFlow<NotificationCenterState> = stateFlow
    private val effects = MutableSharedFlow<NotificationEffect>(extraBufferCapacity = 1)
    val effect: SharedFlow<NotificationEffect> = effects.asSharedFlow()

    override fun open() {
        viewModelScope.launch { refresh() }
    }

    override fun showType(filter: String?) {
        stateFlow.update { it.copy(typeFilter = filter) }
    }

    override fun showUnread(unread: Boolean) {
        stateFlow.update { it.copy(unreadOnly = unread) }
        viewModelScope.launch { refresh() }
    }

    override fun openItem(id: String, onOpen: (String) -> Boolean) {
        val item = stateFlow.value.items.find { it.id == id } ?: return
        if (noticeOpensLink(item.deepLink)) {
            onOpen(item.deepLink)
        } else {
            stateFlow.update { it.copy(detailId = id) }
        }
        if (!item.isRead) {
            acknowledge(id)
        }
    }

    override fun closeDetail() {
        stateFlow.update { it.copy(detailId = null) }
    }

    private val deletingIds = mutableSetOf<String>()
    private var clearing = false

    override fun dismiss(id: String) {
        if (id.isBlank() || !deletingIds.add(id)) {
            return
        }
        try {
            removeHidden(listOf(id))
        } finally {
            deletingIds.remove(id)
        }
    }

    override fun dismissShown(ids: List<String>) {
        if (clearing || ids.isEmpty()) {
            return
        }
        clearing = true
        try {
            removeHidden(ids)
        } finally {
            clearing = false
        }
    }

    private fun removeHidden(ids: List<String>) {
        val present = ids.distinct().filter { id -> stateFlow.value.items.any { it.id == id } }
        if (present.isEmpty()) {
            return
        }
        try {
            notices.hideNotices(present)
        } catch (error: Exception) {
            stateFlow.update { it.copy(error = error.message ?: inboxDeleteFailed) }
            return
        }
        val removed = inboxRemovedIds(present, notices.hiddenNoticeIds())
        if (removed.size != present.size) {
            stateFlow.update { it.copy(error = inboxDeleteFailed) }
            return
        }
        val unread = stateFlow.value.items.filter { it.id in removed && !it.isRead }.map { it.id }
        stateFlow.update { current ->
            current.copy(
                items = current.items.filterNot { it.id in removed },
                detailId = current.detailId?.takeIf { it !in removed },
                error = null,
            )
        }
        val message = if (removed.size == 1) inboxDeletedMessage else localized("loc_notificationviewmodel_bildirim_silindi", removed.size)
        effects.tryEmit(NotificationEffect.ShowMessage(message))
        unread.forEach { acknowledge(it) }
    }

    fun acknowledge(id: String) {
        viewModelScope.launch {
            try {
                notices.readNotification(id)
                refreshUnread()
                stateFlow.update { current ->
                    current.copy(items = current.items.map { if (it.id == id) it.copy(isRead = true) else it })
                }
            } catch (_: ApiException) {
            }
        }
    }

    override fun markAll() {
        viewModelScope.launch {
            try {
                notices.readAllNotifications()
                refreshUnread()
                refresh()
            } catch (error: ApiException) {
                stateFlow.update { it.copy(error = error.message) }
            }
        }
    }

    override fun noticeAsked(): Boolean {
        val choice = notices.noticeChoice()
        return choice == "asked" || choice == "allow"
    }

    override fun markNoticeAsked() {
        notices.saveNoticeChoice(choiceAfterOpeningOsSettings(notices.noticeChoice()))
    }

    override fun setType(type: String, enabled: Boolean) {
        viewModelScope.launch {
            try {
                val types = if (type == "push") {
                    notices.saveNotificationTypes(enabled, null)
                } else {
                    notices.saveNotificationTypes(null, mapOf(type to enabled))
                }
                val register = type == "push" && enabled && deviceNotifications.enabled()
                if (register) {
                    notices.saveNoticeChoice("allow")
                }
                stateFlow.update { it.copy(types = it.types + types + (type to enabled), error = null) }
                if (register) {
                    registerPushToken(viewModelScope, notices::registerStoredPushToken) { message ->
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
            notices::registerStoredPushToken,
            onSaved = {
                stateFlow.update { it.copy(savingToken = false, error = null, tokenNote = localized("loc_notificationviewmodel_cihaz_kaydedildi")) }
            },
            onError = { message ->
                stateFlow.update { it.copy(savingToken = false, tokenNote = null, error = message) }
            },
        )
    }

    fun refreshUnread() {
        viewModelScope.launch {
            try {
                val count = notices.unreadNotificationCount()
                stateFlow.update { it.copy(unreadCount = count) }
            } catch (_: ApiException) {
            }
        }
    }

    private suspend fun refresh() {
        stateFlow.update { it.copy(loading = true, error = null, items = emptyList(), detailId = null) }
        try {
            val hidden = notices.hiddenNoticeIds()
            val items = notices.notifications(stateFlow.value.unreadOnly).filter { it.id !in hidden }
            val types = notices.notificationTypes()
            stateFlow.update { current ->
                current.copy(
                    items = items,
                    types = types,
                    loading = false,
                    detailId = current.detailId?.takeIf { id -> items.any { it.id == id } },
                )
            }
        } catch (error: ApiException) {
            stateFlow.update { it.copy(loading = false, error = error.message) }
        }
    }
}
