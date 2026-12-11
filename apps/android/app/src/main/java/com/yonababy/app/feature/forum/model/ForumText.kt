package com.yonababy.app.feature.forum.model

import com.yonababy.core.watchface.localization.localized

import com.yonababy.app.feature.forum.state.ForumTab
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val nicknamePattern = Regex("""^[\p{L}][\p{L}\p{N}]{2,23}$""")

fun forumTitleError(value: String): String? {
    val title = value.trim()
    if (title.isEmpty()) return localized("loc_forumtext_baslik_gerekli")
    if (title.length > 120) return localized("loc_forumtext_baslik_en_fazla_120_karakter_olabilir")
    return null
}

fun forumBodyError(value: String): String? {
    val body = value.trim()
    if (body.isEmpty()) return localized("loc_forumtext_metin_bos_birakilamaz")
    if (body.length > 4000) return localized("loc_forumtext_metin_en_fazla_4000_karakter_olabilir")
    return null
}

fun forumNicknameError(value: String): String? {
    val nickname = value.trim()
    if (!nicknamePattern.matches(nickname)) {
        return localized("loc_forumtext_rumuz_3_ile_24_karakter_olmali_ve_harf_ile_rakamdan_olusmalidir")
    }
    return null
}

fun forumNoteError(value: String): String? {
    if (value.trim().length > 280) return localized("loc_forumtext_not_en_fazla_280_karakter_olabilir")
    return null
}

val forumFollowEmpty get() = localized("loc_forumtext_henuz_takip_ettigin_bir_konu_yok")
val forumFollowHint get() = localized("loc_forumtext_ilgini_ceken_konulari_takip_ederek_son_gelismeleri_burada_gorebil")
val forumLatestEmpty get() = localized("loc_forumtext_henuz_bir_konu_yok")
val forumLatestHint get() = localized("loc_forumtext_ilk_sohbeti_sen_baslat")
val forumPopularEmpty get() = localized("loc_forumtext_su_anda_populer_bir_konu_bulunmuyor")
val forumCategoryEmpty get() = localized("loc_forumtext_bu_kategoride_henuz_konu_yok")
val forumLoadError get() = localized("loc_forumtext_bir_sorun_olustu")

fun forumFollowLabel(followed: Boolean) = if (followed) localized("profile_unfollow") else localized("loc_forumtext_takip_et")

fun forumPublicError(status: Int?, message: String?): String {
    if (status == null) {
        return localized("loc_networkcall_baglanti_kurulamadi")
    }
    val text = message?.trim().orEmpty()
    if (text.isEmpty()) {
        return forumLoadError
    }
    if (forumErrorField(text) != "form") {
        return text
    }
    if (text.contains("rumuz", ignoreCase = true) || text.contains("hesap", ignoreCase = true) || text.contains("artık yok")) {
        return text
    }
    return forumLoadError
}

fun forumAgo(iso: String, now: java.time.Instant): String {
    if (iso.isBlank()) {
        return ""
    }
    return try {
        val minutes = java.time.Duration.between(OffsetDateTime.parse(iso).toInstant(), now).toMinutes()
        when {
            minutes < 1 -> localized("loc_forumtext_az_once")
            minutes < 60 -> localized("loc_forumtext_dakika_once", minutes)
            minutes < 60 * 24 -> localized("loc_forumtext_saat_once", minutes / 60)
            minutes < 60 * 24 * 7 -> localized("loc_forumtext_gun_once", minutes / (60 * 24))
            else -> forumWhen(iso)
        }
    } catch (_: Exception) {
        ""
    }
}

fun forumAgoShort(iso: String, now: java.time.Instant): String {
    if (iso.isBlank()) return ""
    return try {
        val zone = ZoneId.systemDefault()
        val then = OffsetDateTime.parse(iso).atZoneSameInstant(zone)
        val current = now.atZone(zone)
        val minutes = java.time.Duration.between(then.toInstant(), now).toMinutes()
        when {
            minutes < 1 -> localized("loc_forumtext_simdi")
            minutes < 60 -> localized("loc_forumtext_dk", minutes)
            then.toLocalDate() == current.toLocalDate() -> localized("loc_forumtext_sa", minutes / 60)
            then.toLocalDate() == current.toLocalDate().minusDays(1) -> localized("loc_forumtext_dun")
            then.year == current.year -> DateTimeFormatter.ofPattern("d MMM", Locale("tr", "TR")).format(then)
            else -> DateTimeFormatter.ofPattern("d MMM yyyy", Locale("tr", "TR")).format(then)
        }
    } catch (_: Exception) {
        ""
    }
}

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
    "spam" -> localized("loc_forumtext_spam")
    "personal" -> localized("loc_forumtext_kisisel_bilgi")
    "insult" -> localized("loc_forumtext_hakaret")
    "health" -> localized("loc_forumtext_saglik_riski")
    "other" -> localized("loc_forumtext_diger")
    else -> code
}

val forumReasons = listOf("spam", "personal", "insult", "health", "other")

fun ownsForumPost(id: String, ownedIds: Set<String>): Boolean = id in ownedIds

fun <T> appendForumPage(current: List<T>, incoming: List<T>, idOf: (T) -> String): List<T> {
    val known = current.map(idOf).toSet()
    return current + incoming.filter { idOf(it) !in known }
}

fun matchingForumCategories(categories: List<ForumCategory>, query: String): List<ForumCategory> {
    val needle = query.trim()
    if (needle.isEmpty()) return categories
    return categories.filter { category ->
        category.name.contains(needle, ignoreCase = true) ||
            category.description?.contains(needle, ignoreCase = true) == true
    }
}

fun forumInitial(nickname: String): String {
    val trimmed = nickname.trim()
    if (trimmed.isEmpty()) return "•"
    return trimmed.first().toString().replaceFirstChar { it.titlecase(Locale.forLanguageTag("tr")) }
}

fun forumErrorField(message: String): String = when {
    message.contains("Başlık") -> "title"
    message.contains("Metin") || message.contains("yanıt") -> "body"
    message.contains("Kategori") || message.contains("kategori") -> "category"
    message.contains("Rumuz") || message.contains("rumuz") -> "nickname"
    message.contains("Not") -> "note"
    else -> "form"
}
