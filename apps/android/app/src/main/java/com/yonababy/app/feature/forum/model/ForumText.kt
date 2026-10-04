package com.yonababy.app.feature.forum.model

import com.yonababy.app.feature.forum.state.ForumTab
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val nicknamePattern = Regex("""^[\p{L}][\p{L}\p{N}]{2,23}$""")

fun forumTitleError(value: String): String? {
    val title = value.trim()
    if (title.isEmpty()) return "Başlık gerekli."
    if (title.length > 120) return "Başlık en fazla 120 karakter olabilir."
    return null
}

fun forumBodyError(value: String): String? {
    val body = value.trim()
    if (body.isEmpty()) return "Metin boş bırakılamaz."
    if (body.length > 4000) return "Metin en fazla 4000 karakter olabilir."
    return null
}

fun forumNicknameError(value: String): String? {
    val nickname = value.trim()
    if (!nicknamePattern.matches(nickname)) {
        return "Rumuz 3 ile 24 karakter olmalı ve harf ile rakamdan oluşmalıdır."
    }
    return null
}

fun forumNoteError(value: String): String? {
    if (value.trim().length > 280) return "Not en fazla 280 karakter olabilir."
    return null
}

const val forumFollowEmpty = "Henüz takip ettiğin bir konu yok."
const val forumFollowHint = "İlgini çeken konuları takip ederek son gelişmeleri burada görebilirsin."

fun forumFollowLabel(followed: Boolean) = if (followed) "Takipten çık" else "Takip et"

fun forumShouldLoad(tab: ForumTab, loadedForQuery: Boolean, guest: Boolean): Boolean {
    if (tab == ForumTab.Categories) return false
    if (tab == ForumTab.Following && guest) return false
    return !loadedForQuery
}

fun forumPreview(body: String?): String? {
    val text = body?.trim()?.replace(Regex("\\s+"), " ").orEmpty()
    if (text.isEmpty()) return null
    if (text.length <= 140) return text
    return text.take(139).trimEnd() + "…"
}

fun forumWhen(iso: String): String {
    if (iso.isBlank()) return ""
    return try {
        val parsed = OffsetDateTime.parse(iso)
        DateTimeFormatter.ofPattern("d MMM yyyy HH:mm", Locale("tr", "TR"))
            .format(parsed.atZoneSameInstant(ZoneId.systemDefault()))
    } catch (_: Exception) {
        iso.take(16).replace('T', ' ')
    }
}

fun forumReasonLabel(code: String): String = when (code) {
    "spam" -> "Spam"
    "personal" -> "Kişisel bilgi"
    "insult" -> "Hakaret"
    "health" -> "Sağlık riski"
    "other" -> "Diğer"
    else -> code
}

val forumReasons = listOf("spam", "personal", "insult", "health", "other")

fun ownsForumPost(id: String, ownedIds: Set<String>): Boolean = id in ownedIds

fun <T> appendForumPage(current: List<T>, incoming: List<T>, idOf: (T) -> String): List<T> {
    val known = current.map(idOf).toSet()
    return current + incoming.filter { idOf(it) !in known }
}

fun forumErrorField(message: String): String = when {
    message.contains("Başlık") -> "title"
    message.contains("Metin") || message.contains("yanıt") -> "body"
    message.contains("Kategori") || message.contains("kategori") -> "category"
    message.contains("Rumuz") || message.contains("rumuz") -> "nickname"
    message.contains("Not") -> "note"
    else -> "form"
}
