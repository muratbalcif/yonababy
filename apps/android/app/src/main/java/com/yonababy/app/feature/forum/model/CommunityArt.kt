package com.yonababy.app.feature.forum.model

import java.util.Locale

/** Kategori adı ve açıklamasından seçilen ortak dekorasyon. Veritabanına kategori yazmaz. */
enum class CommunityArt {
    Weeks,
    Symptoms,
    Nutrition,
    Birth,
    Baby,
    Spirit,
    Chat,
}

fun communityArt(name: String, description: String? = null): CommunityArt {
    val text = foldCommunity("$name ${description.orEmpty()}")
    return when {
        containsAny(text, "hafta", "trimester", "gelisim") -> CommunityArt.Weeks
        containsAny(text, "belirti", "agri", "bulanti", "uyku", "yorgun") -> CommunityArt.Symptoms
        containsAny(text, "beslen", "vitamin", "gida", "gunluk yasam") -> CommunityArt.Nutrition
        containsAny(text, "dogum", "hazirlik", "canta") -> CommunityArt.Birth
        containsAny(text, "bakim") -> CommunityArt.Baby
        containsAny(text, "manevi", "dua", "duygu") -> CommunityArt.Spirit
        else -> CommunityArt.Chat
    }
}

private fun containsAny(text: String, vararg tokens: String): Boolean = tokens.any { token -> text.contains(token) }

private fun foldCommunity(value: String): String {
    val lower = value.lowercase(Locale.forLanguageTag("tr")).replace("\u0307", "")
    val builder = StringBuilder(lower.length)
    for (ch in lower) {
        builder.append(
            when (ch) {
                'ı', 'i' -> 'i'
                'ş' -> 's'
                'ğ' -> 'g'
                'ü' -> 'u'
                'ö' -> 'o'
                'ç' -> 'c'
                else -> ch
            },
        )
    }
    return builder.toString()
}
