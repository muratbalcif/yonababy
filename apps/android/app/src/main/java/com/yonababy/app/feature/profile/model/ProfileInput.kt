package com.yonababy.app.feature.profile.model

import java.time.LocalDate
import java.time.format.DateTimeParseException
import java.util.Locale

fun splitProfileName(displayName: String?): Pair<String, String> {
    val name = displayName?.trim().orEmpty()
    if (name.isEmpty()) {
        return "" to ""
    }
    val space = name.lastIndexOf(' ')
    if (space <= 0) {
        return name to ""
    }
    return name.substring(0, space) to name.substring(space + 1)
}

fun joinProfileName(given: String, family: String): String =
    listOf(given.trim(), family.trim()).filter { it.isNotEmpty() }.joinToString(" ")

fun profileNameError(given: String, family: String): String? {
    if (given.any { it.code < 32 } || family.any { it.code < 32 }) {
        return "Ad geçersiz karakter içeriyor."
    }
    if (joinProfileName(given, family).length > 80) {
        return "Ad ve soyad birlikte en fazla 80 karakter olabilir."
    }
    return null
}

fun profileMonogram(name: String): String {
    val letter = name.trim().firstOrNull { it.isLetter() } ?: return "•"
    return letter.toString().uppercase(Locale.forLanguageTag("tr"))
}

fun showsSignOut(role: String?): Boolean = !role.isNullOrBlank() && role != "guest"

fun emailVerificationLabel(verified: Boolean?): String? = when (verified) {
    true -> "E-posta doğrulandı."
    false -> "E-posta doğrulama adımı bu sürümde yok. Adres değiştirilmez."
    null -> null
}

fun displayNameError(value: String): String? {
    val name = value.trim()
    if (name.length > 80) {
        return "Görünen ad en fazla 80 karakter olabilir."
    }
    if (name.any { it.code < 32 }) {
        return "Görünen ad geçersiz karakter içeriyor."
    }
    return null
}

fun pregnancyDateError(value: String): String? {
    return try {
        val parsed = LocalDate.parse(value)
        if (parsed.toString() == value) null else "Bu tarih geçerli değil."
    } catch (_: DateTimeParseException) {
        "Bu tarih geçerli değil."
    }
}
