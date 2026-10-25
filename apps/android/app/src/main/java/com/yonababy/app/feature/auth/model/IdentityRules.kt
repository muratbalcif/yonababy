package com.yonababy.app.feature.auth.model

import com.yonababy.core.watchface.localization.localized

import com.yonababy.app.feature.profile.model.profileNameError

data class FieldErrors(
    val given: String? = null,
    val family: String? = null,
    val email: String? = null,
    val password: String? = null,
    val passwordAgain: String? = null,
)

fun credentialFieldErrors(email: String, password: String): FieldErrors = FieldErrors(
    email = emailFieldError(email),
    password = passwordFieldError(password),
)

fun registrationFieldErrors(
    given: String,
    family: String,
    email: String,
    password: String,
    again: String,
): FieldErrors {
    val credentials = credentialFieldErrors(email, password)
    val nameError = profileNameError(given, family)
    return credentials.copy(
        given = when {
            given.trim().isEmpty() -> localized("loc_appviewmodel_adini_yaz")
            nameError != null -> nameError
            else -> null
        },
        family = if (family.trim().isEmpty()) localized("loc_appviewmodel_soyadini_yaz") else null,
        passwordAgain = when {
            again.isEmpty() -> localized("loc_identityrules_parolayi_yeniden_yaz")
            password != again -> localized("loc_identityrules_parolalar_ayni_degil")
            else -> null
        },
    )
}

fun accountAction(role: String?, hasSession: Boolean): String =
    if (role == "guest" && hasSession) "upgrade" else "create"

fun authFailureMessage(status: Int?, serverMessage: String): String {
    if (status == null) {
        return localized("loc_identityrules_baglanti_kurulamadi_yeniden_dene")
    }
    if (status >= 500) {
        return localized("loc_identityrules_islem_tamamlanamadi_biraz_sonra_yeniden_dene")
    }
    val message = serverMessage.trim()
    if (status == 401 || status == 403) {
        return message.ifBlank { localized("loc_identityrules_kimlik_dogrulanamadi") }
    }
    return message.ifBlank { localized("loc_networkcall_islem_tamamlanamadi") }
}

fun closeFailureMessage(status: Int?, serverMessage: String): String {
    if (status == null) {
        return localized("loc_identityrules_baglanti_yok_gebelik_kaydi_acik_kaldi")
    }
    return serverMessage
}

fun shouldSendClose(confirmed: Boolean, pending: Boolean): Boolean = confirmed && !pending

fun passwordChangeError(current: String, next: String, again: String): String? {
    if (current.isEmpty()) {
        return localized("loc_identityrules_mevcut_parolayi_yaz")
    }
    val nextError = passwordFieldError(next)
    if (nextError != null) {
        return nextError
    }
    if (next != again) {
        return localized("loc_identityrules_yeni_parolalar_ayni_degil")
    }
    if (next == current) {
        return localized("loc_identityrules_yeni_parola_mevcut_paroladan_farkli_olmali")
    }
    return null
}

val googleUnconfigured get() = localized("loc_identityrules_google_girisi_yapilandirilmadi_sahte_giris_yapilmaz")

private fun emailFieldError(email: String): String? {
    val normalized = email.trim().lowercase()
    if (!Regex("""^[^\s@]+@[^\s@]+\.[^\s@]+$""").matches(normalized)) {
        return localized("loc_identityrules_gecerli_bir_e_posta_yaz")
    }
    return null
}

private fun passwordFieldError(password: String): String? {
    val strong = password.length in 12..128 &&
        password.any { it.isLetter() } &&
        password.any { it.isDigit() }
    if (!strong) {
        return localized("loc_identityrules_parola_en_az_12_karakter_olmali_ve_harf_ile_rakam_icermelidir")
    }
    return null
}
