package com.yonababy.app.feature.notification.presentation

sealed interface NotificationEffect {
    data class ShowMessage(val message: String) : NotificationEffect
}
