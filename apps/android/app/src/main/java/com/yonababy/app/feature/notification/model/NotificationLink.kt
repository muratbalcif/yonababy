package com.yonababy.app.feature.notification.model

data class InboxNote(
    val id: String,
    val title: String,
    val body: String,
    val deepLink: String,
    val isRead: Boolean,
    val createdAt: String,
)

sealed interface NotificationTarget {
    data object Home : NotificationTarget
    data class Daily(val id: String) : NotificationTarget
    data class Week(val week: Int) : NotificationTarget
    data class Spirit(val id: String) : NotificationTarget
    data class Care(val id: String) : NotificationTarget
    data class Forum(val id: String, val replyId: String? = null) : NotificationTarget
    data object Inbox : NotificationTarget
    data object Subscription : NotificationTarget
    data object Profile : NotificationTarget
    data object Security : NotificationTarget
}

fun parseNotificationLink(value: String): NotificationTarget? {
    when (value) {
        "nur://home" -> return NotificationTarget.Home
        "nur://notifications" -> return NotificationTarget.Inbox
        "nur://subscription" -> return NotificationTarget.Subscription
        "nur://profile" -> return NotificationTarget.Profile
        "nur://profile/security" -> return NotificationTarget.Security
    }
    Regex("^nur://daily-content/([^/]+)$").matchEntire(value)?.let { return NotificationTarget.Daily(it.groupValues[1]) }
    Regex("^nur://pregnancy/week/(\\d+)$").matchEntire(value)?.let {
        val week = it.groupValues[1].toIntOrNull() ?: return null
        return if (week in 0..41) NotificationTarget.Week(week) else null
    }
    Regex("^nur://spiritual/([^/]+)$").matchEntire(value)?.let { return NotificationTarget.Spirit(it.groupValues[1]) }
    Regex("^nur://care/([^/]+)$").matchEntire(value)?.let { return NotificationTarget.Care(it.groupValues[1]) }
    Regex("^nur://forum/topic/([^/]+)/reply/([^/]+)$").matchEntire(value)?.let {
        return NotificationTarget.Forum(it.groupValues[1], it.groupValues[2])
    }
    Regex("^nur://forum/topic/([^/]+)$").matchEntire(value)?.let { return NotificationTarget.Forum(it.groupValues[1]) }
    return null
}

fun guestCanOpen(target: NotificationTarget): Boolean = target !is NotificationTarget.Security
