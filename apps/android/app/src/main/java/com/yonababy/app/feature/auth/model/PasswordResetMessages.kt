package com.yonababy.app.feature.auth.model

import com.yonababy.core.watchface.localization.localized

val PASSWORD_RESET_ACCEPTED get() = localized("loc_passwordresetmessages_e_posta_adresin_kayitliysa_sifirlama_baglantisi_gonderilir")

fun passwordResetOutcome(errorCode: String): Pair<Int, String> = when (errorCode.trim().uppercase()) {
    "ERROR_INVALID_EMAIL", "ERROR_INVALID_RECIPIENT_EMAIL", "ERROR_MISSING_EMAIL" ->
        400 to localized("loc_passwordresetmessages_e_posta_adresi_gecersiz")
    "ERROR_USER_NOT_FOUND", "ERROR_USER_DISABLED" ->
        200 to PASSWORD_RESET_ACCEPTED
    "ERROR_TOO_MANY_REQUESTS" ->
        429 to localized("loc_passwordresetmessages_cok_fazla_deneme_yapildi_bir_sure_sonra_yeniden_dene")
    "ERROR_NETWORK_REQUEST_FAILED", "NETWORK" ->
        0 to localized("loc_networkcall_baglanti_kurulamadi")
    "ERROR_OPERATION_NOT_ALLOWED",
    "ERROR_INVALID_SENDER",
    "ERROR_INVALID_MESSAGE_PAYLOAD",
    "ERROR_UNAUTHORIZED_DOMAIN",
    "ERROR_INVALID_CONTINUE_URI",
    "ERROR_MISSING_CONTINUE_URI",
    "ERROR_APP_NOT_AUTHORIZED",
    "ERROR_INVALID_API_KEY",
    -> 503 to localized("loc_passwordresetmessages_parola_sifirlama_e_postasi_su_an_gonderilemiyor")
    else -> 400 to localized("loc_passwordresetmessages_parola_sifirlama_e_postasi_gonderilemedi")
}

fun emailVerificationOutcome(errorCode: String): Pair<Int, String> = when (errorCode.trim().uppercase()) {
    "ERROR_NETWORK_REQUEST_FAILED", "NETWORK" -> 0 to localized("loc_networkcall_baglanti_kurulamadi")
    "ERROR_TOO_MANY_REQUESTS" -> 429 to localized("loc_passwordresetmessages_cok_fazla_deneme_yapildi_bir_sure_sonra_yeniden_dene")
    "ERROR_OPERATION_NOT_ALLOWED",
    "ERROR_INVALID_SENDER",
    "ERROR_INVALID_MESSAGE_PAYLOAD",
    "ERROR_UNAUTHORIZED_DOMAIN",
    "ERROR_INVALID_CONTINUE_URI",
    "ERROR_MISSING_CONTINUE_URI",
    -> 503 to localized("loc_passwordresetmessages_dogrulama_e_postasi_su_an_gonderilemiyor")
    else -> 400 to localized("loc_credentialgateway_dogrulama_e_postasi_gonderilemedi")
}
