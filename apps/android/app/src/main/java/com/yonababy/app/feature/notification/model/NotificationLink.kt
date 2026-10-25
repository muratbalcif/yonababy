package com.yonababy.app.feature.notification.model

import com.yonababy.core.watchface.localization.localized

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

enum class NoticeDay {
    Today,
    Yesterday,
    Earlier,
}

data class InboxNote(
    val id: String,
    val title: String,
    val body: String,
    val deepLink: String,
    val isRead: Boolean,
    val createdAt: String,
    val type: String = "",
)

fun noticeOpensLink(deepLink: String): Boolean =
    deepLink.isNotBlank() && parseNotificationLink(deepLink) != null

fun noticeKindLabel(type: String): String = when (type) {
    "DAILY_CONTENT" -> localized("loc_inboxboard_gunluk")
    "WEEKLY_PREGNANCY" -> localized("loc_screenchrome_gebelik")
    "SPIRITUAL" -> localized("loc_topleveldestination_manevi")
    "CARE" -> localized("loc_settingsscreens_bakim")
    "FORUM_REPLY", "FORUM_MENTION", "FORUM_FOLLOWING", "FORUM_LIKE" -> localized("loc_inboxboard_forum")
    "SUBSCRIPTION" -> localized("loc_inboxboard_abonelik")
    "SYSTEM" -> localized("loc_spiritpages_sistem")
    "SECURITY" -> localized("loc_inboxboard_guvenlik")
    "ACCOUNT" -> localized("loc_inboxboard_hesap")
    "SPOUSE_INVITE_REMINDER" -> localized("loc_notificationlink_es")
    else -> localized("loc_yonababymessagingservice_bildirim")
}

fun noticeClock(iso: String): String {
    val parsed = runCatching { Instant.parse(iso) }.getOrNull() ?: return ""
    val local = parsed.atZone(ZoneId.of("Europe/Istanbul"))
    return DateTimeFormatter.ofPattern("d MMM HH:mm", Locale.forLanguageTag("tr")).format(local)
}

fun noticeDay(iso: String, now: Instant = Instant.now(), zone: ZoneId = ZoneId.of("Europe/Istanbul")): NoticeDay {
    val parsed = runCatching { Instant.parse(iso) }.getOrNull() ?: return NoticeDay.Earlier
    val day = parsed.atZone(zone).toLocalDate()
    val today = now.atZone(zone).toLocalDate()
    return when (day) {
        today -> NoticeDay.Today
        today.minusDays(1) -> NoticeDay.Yesterday
        else -> NoticeDay.Earlier
    }
}

fun noticeDayLabel(day: NoticeDay): String = when (day) {
    NoticeDay.Today -> localized("common_today")
    NoticeDay.Yesterday -> localized("loc_notificationlink_dun")
    NoticeDay.Earlier -> localized("loc_notificationlink_daha_once")
}

fun inboxMatchesType(type: String, filter: String?): Boolean {
    if (filter.isNullOrBlank()) {
        return true
    }
    if (filter == "FORUM") {
        return type.startsWith("FORUM_")
    }
    return type == filter
}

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
    data object Couple : NotificationTarget
}

fun parseNotificationLink(value: String): NotificationTarget? {
    when (value) {
        "nur://home" -> return NotificationTarget.Home
        "nur://notifications" -> return NotificationTarget.Inbox
        "nur://subscription" -> return NotificationTarget.Subscription
        "nur://profile" -> return NotificationTarget.Profile
        "nur://profile/security" -> return NotificationTarget.Security
        "nur://couple" -> return NotificationTarget.Couple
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

val inboxDeletedMessage get() = localized("loc_notificationlink_bildirim_silindi")

val inboxDeleteFailed get() = localized("loc_notificationlink_bildirim_silinemedi")

fun inboxClearPrompt(count: Int): String = localized("loc_notificationlink_bildirim_silinecek", count)

fun inboxRemovedIds(requested: Collection<String>, hiddenAfter: Set<String>): List<String> =
    requested.filter { it.isNotBlank() && it in hiddenAfter }
