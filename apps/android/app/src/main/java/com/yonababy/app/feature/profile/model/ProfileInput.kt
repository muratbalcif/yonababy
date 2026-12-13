package com.yonababy.app.feature.profile.model

import com.yonababy.core.watchface.localization.localized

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
        return localized("loc_profileinput_ad_gecersiz_karakter_iceriyor")
    }
    if (joinProfileName(given, family).length > 80) {
        return localized("loc_profileinput_ad_ve_soyad_birlikte_en_fazla_80_karakter_olabilir")
    }
    return null
}

fun profileMonogram(name: String): String {
    val letter = name.trim().firstOrNull { it.isLetter() } ?: return "•"
    return letter.toString().uppercase(Locale.forLanguageTag("tr"))
}

fun showsSignOut(role: String?): Boolean = !role.isNullOrBlank() && role != "guest"

fun emailVerificationLabel(verified: Boolean?): String? = when (verified) {
    true -> localized("loc_profileinput_e_posta_dogrulandi")
    false -> localized("loc_profileinput_e_posta_dogrulama_adimi_bu_surumde_yok_adres_degistirilmez")
    null -> null
}

fun deletionStatusLabel(status: String): String = when (status) {
    "pending" -> localized("deletion_status_pending")
    "in_progress" -> localized("deletion_status_in_progress")
    "completed" -> localized("deletion_status_completed")
    "rejected" -> localized("deletion_status_rejected")
    "cancelled" -> localized("deletion_status_cancelled")
    else -> status
}

fun canRequestDeletion(status: String?): Boolean = status == null || status == "rejected" || status == "cancelled"

fun displayNameError(value: String): String? {
    val name = value.trim()
    if (name.length > 80) {
        return localized("loc_profileinput_gorunen_ad_en_fazla_80_karakter_olabilir")
    }
    if (name.any { it.code < 32 }) {
        return localized("loc_profileinput_gorunen_ad_gecersiz_karakter_iceriyor")
    }
    return null
}

fun pregnancyDateError(value: String): String? {
    return try {
        val parsed = LocalDate.parse(value)
        if (parsed.toString() == value) null else localized("loc_birthdate_bu_tarih_gecerli_degil")
    } catch (_: DateTimeParseException) {
        localized("loc_birthdate_bu_tarih_gecerli_degil")
    }
}
