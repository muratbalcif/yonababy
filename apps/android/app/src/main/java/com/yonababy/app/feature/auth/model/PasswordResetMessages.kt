package com.yonababy.app.feature.auth.model

const val PASSWORD_RESET_ACCEPTED = "E-posta adresin kayıtlıysa sıfırlama bağlantısı gönderilir."

fun passwordResetOutcome(errorCode: String): Pair<Int, String> = when (errorCode.trim().uppercase()) {
    "ERROR_INVALID_EMAIL", "ERROR_INVALID_RECIPIENT_EMAIL", "ERROR_MISSING_EMAIL" ->
        400 to "E-posta adresi geçersiz."
    "ERROR_USER_NOT_FOUND", "ERROR_USER_DISABLED" ->
        200 to PASSWORD_RESET_ACCEPTED
    "ERROR_TOO_MANY_REQUESTS" ->
        429 to "Çok fazla deneme yapıldı. Bir süre sonra yeniden dene."
    "ERROR_NETWORK_REQUEST_FAILED", "NETWORK" ->
        0 to "Bağlantı kurulamadı."
    "ERROR_OPERATION_NOT_ALLOWED",
    "ERROR_INVALID_SENDER",
    "ERROR_INVALID_MESSAGE_PAYLOAD",
    "ERROR_UNAUTHORIZED_DOMAIN",
    "ERROR_INVALID_CONTINUE_URI",
    "ERROR_MISSING_CONTINUE_URI",
    "ERROR_APP_NOT_AUTHORIZED",
    "ERROR_INVALID_API_KEY",
    -> 503 to "Parola sıfırlama e-postası şu an gönderilemiyor."
    else -> 400 to "Parola sıfırlama e-postası gönderilemedi."
}

fun emailVerificationOutcome(errorCode: String): Pair<Int, String> = when (errorCode.trim().uppercase()) {
    "ERROR_NETWORK_REQUEST_FAILED", "NETWORK" -> 0 to "Bağlantı kurulamadı."
    "ERROR_TOO_MANY_REQUESTS" -> 429 to "Çok fazla deneme yapıldı. Bir süre sonra yeniden dene."
    "ERROR_OPERATION_NOT_ALLOWED",
    "ERROR_INVALID_SENDER",
    "ERROR_INVALID_MESSAGE_PAYLOAD",
    "ERROR_UNAUTHORIZED_DOMAIN",
    "ERROR_INVALID_CONTINUE_URI",
    "ERROR_MISSING_CONTINUE_URI",
    -> 503 to "Doğrulama e-postası şu an gönderilemiyor."
    else -> 400 to "Doğrulama e-postası gönderilemedi."
}
