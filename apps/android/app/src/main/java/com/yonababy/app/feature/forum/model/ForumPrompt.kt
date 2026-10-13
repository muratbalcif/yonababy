package com.yonababy.app.feature.forum.model

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

data class ForumPrompt(
    val id: String,
    val categoryId: String,
    val categoryName: String,
    val question: String,
    val description: String?,
    val sortOrder: Int,
)

data class ForumPromptBoard(
    val day: String,
    val daily: ForumPrompt?,
    val items: List<ForumPrompt>,
)

fun istanbulForumDay(now: Instant = Instant.now()): String {
    return DateTimeFormatter.ISO_LOCAL_DATE.format(now.atZone(ZoneId.of("Europe/Istanbul")))
}

fun forumPromptsNeedFetch(cachedDay: String?, today: String): Boolean = cachedDay != today

fun forumPromptsOffline(cached: ForumPromptBoard?, today: String): ForumPromptBoard? {
    if (cached == null) return null
    return if (cached.day == today) cached else cached.copy(daily = null)
}
