package com.yonababy.app.feature.notification.model

fun nextNoticeStep(runtimePermission: Boolean, enabled: Boolean, asked: Boolean): String = when {
    enabled -> "ready"
    !runtimePermission -> "settings"
    !asked -> "ask"
    else -> "settings"
}

fun showNoticeOffer(choice: String?, notificationsEnabled: Boolean): Boolean =
    !notificationsEnabled && choice != "skip" && choice != "allow" && choice != "asked"
