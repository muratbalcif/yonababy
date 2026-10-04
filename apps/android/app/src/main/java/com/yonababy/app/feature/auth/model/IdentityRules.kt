package com.yonababy.app.feature.auth.model

data class FieldErrors(val email: String? = null, val password: String? = null)

fun credentialFieldErrors(email: String, password: String): FieldErrors = FieldErrors(
    email = emailFieldError(email),
    password = passwordFieldError(password),
)

fun accountAction(role: String?, hasSession: Boolean): String =
    if (role == "guest" && hasSession) "upgrade" else "create"

fun authFailureMessage(status: Int?, serverMessage: String): String {
    if (status == null) {
        return "Bağlantı kurulamadı. Yeniden dene."
    }
    if (status >= 500) {
        return "İşlem tamamlanamadı. Biraz sonra yeniden dene."
    }
    val message = serverMessage.trim()
    if (status == 401 || status == 403) {
        return message.ifBlank { "Kimlik doğrulanamadı." }
    }
    return message.ifBlank { "İşlem tamamlanamadı." }
}

fun closeFailureMessage(status: Int?, serverMessage: String): String {
    if (status == null) {
        return "Bağlantı yok. Gebelik kaydı açık kaldı."
    }
    return serverMessage
}

fun shouldSendClose(confirmed: Boolean, pending: Boolean): Boolean = confirmed && !pending

fun passwordChangeError(current: String, next: String, again: String): String? {
    if (current.isEmpty()) {
        return "Mevcut parolayı yaz."
    }
    val nextError = passwordFieldError(next)
    if (nextError != null) {
        return nextError
    }
    if (next != again) {
        return "Yeni parolalar aynı değil."
    }
    if (next == current) {
        return "Yeni parola mevcut paroladan farklı olmalı."
    }
    return null
}

const val googleUnconfigured = "Google girişi yapılandırılmadı. Sahte giriş yapılmaz."

private fun emailFieldError(email: String): String? {
    val normalized = email.trim().lowercase()
    if (!Regex("""^[^\s@]+@[^\s@]+\.[^\s@]+$""").matches(normalized)) {
        return "Geçerli bir e-posta yaz."
    }
    return null
}

private fun passwordFieldError(password: String): String? {
    val strong = password.length in 12..128 &&
        password.any { it.isLetter() } &&
        password.any { it.isDigit() }
    if (!strong) {
        return "Parola en az 12 karakter olmalı ve harf ile rakam içermelidir."
    }
    return null
}
