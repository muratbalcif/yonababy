package com.yonababy.app.feature.notification.state

import com.yonababy.app.feature.notification.model.InboxNote

data class NotificationCenterState(
    val items: List<InboxNote> = emptyList(),
    val unreadOnly: Boolean = false,
    val typeFilter: String? = null,
    val types: Map<String, Boolean> = emptyMap(),
    val loading: Boolean = false,
    val error: String? = null,
    val unreadCount: Int = 0,
    val detailId: String? = null,
    val savingToken: Boolean = false,
    val tokenNote: String? = null,
)
