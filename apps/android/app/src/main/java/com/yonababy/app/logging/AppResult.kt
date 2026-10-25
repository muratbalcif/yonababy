package com.yonababy.app.logging

import com.yonababy.core.watchface.localization.localized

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
        AppErrorType.Network -> localized("loc_appresult_internet_baglantinizi_kontrol_edip_tekrar_deneyin")
        AppErrorType.Server -> if (status == 429) localized("loc_appresult_cok_fazla_islem_yaptiniz_lutfen_biraz_bekleyin") else localized("loc_appresult_bir_sorun_olustu_lutfen_biraz_sonra_tekrar_deneyin")
        AppErrorType.Parsing -> localized("loc_appresult_bir_sorun_olustu_lutfen_biraz_sonra_tekrar_deneyin")
        AppErrorType.Unauthorized -> localized("loc_appresult_oturumunuzun_suresi_doldu_lutfen_tekrar_giris_yapin")
        AppErrorType.Forbidden -> localized("loc_appresult_bu_islemi_gerceklestirme_yetkiniz_bulunmuyor")
        else -> localized("loc_appresult_bir_sorun_olustu_lutfen_biraz_sonra_tekrar_deneyin")
    }
    val technical = message.orEmpty().ifBlank { if (status == null) "Unknown API error" else "HTTP $status" }
    return AppError(type, user, technical, status)
}

fun newRequestId(): String {
    val token = java.util.UUID.randomUUID().toString().replace("-", "").take(6).uppercase()
    return "NUR-$token"
}
