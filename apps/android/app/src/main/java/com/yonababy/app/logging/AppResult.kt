package com.yonababy.app.logging

import com.yonababy.app.api.ApiException
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.net.ssl.SSLException

sealed interface AppResult<out T> {
    data class Success<T>(val data: T) : AppResult<T>
    data class Error(val error: AppError) : AppResult<Nothing>
}

enum class AppErrorType {
    Network,
    Unauthorized,
    Forbidden,
    NotFound,
    Validation,
    Server,
    Parsing,
    Unknown,
}

data class AppError(
    val type: AppErrorType,
    val userMessage: String,
    val technicalMessage: String,
    val status: Int? = null,
)

fun httpErrorType(status: Int): AppErrorType = when (status) {
    401 -> AppErrorType.Unauthorized
    403 -> AppErrorType.Forbidden
    404 -> AppErrorType.NotFound
    400, 409, 422 -> AppErrorType.Validation
    in 500..599 -> AppErrorType.Server
    429 -> AppErrorType.Server
    else -> AppErrorType.Unknown
}

fun transportKind(error: IOException): String = when (error) {
    is SocketTimeoutException -> "TIMEOUT"
    is UnknownHostException -> "DNS"
    is SSLException -> "SSL"
    else -> "CONNECTION"
}

fun ApiException.toAppError(): AppError {
    val status = this.status
    val type = when {
        status == null && message?.contains("Bağlantı", ignoreCase = true) == true -> AppErrorType.Network
        status == null -> AppErrorType.Parsing
        else -> httpErrorType(status)
    }
    val user = when (type) {
        AppErrorType.Network -> "İnternet bağlantınızı kontrol edip tekrar deneyin."
        AppErrorType.Server -> if (status == 429) "Çok fazla işlem yaptınız. Lütfen biraz bekleyin." else "Bir sorun oluştu. Lütfen biraz sonra tekrar deneyin."
        AppErrorType.Parsing -> "Bir sorun oluştu. Lütfen biraz sonra tekrar deneyin."
        AppErrorType.Unauthorized -> "Oturumunuzun süresi doldu. Lütfen tekrar giriş yapın."
        AppErrorType.Forbidden -> "Bu işlemi gerçekleştirme yetkiniz bulunmuyor."
        else -> "Bir sorun oluştu. Lütfen biraz sonra tekrar deneyin."
    }
    val technical = message.orEmpty().ifBlank { if (status == null) "Unknown API error" else "HTTP $status" }
    return AppError(type, user, technical, status)
}

fun newRequestId(): String {
    val token = java.util.UUID.randomUUID().toString().replace("-", "").take(6).uppercase()
    return "NUR-$token"
}
