package com.yonababy.app.network

import com.google.gson.JsonSyntaxException
import kotlinx.coroutines.CancellationException
import com.yonababy.app.api.ApiException
import com.yonababy.app.api.MessageWire
import com.yonababy.app.api.parseError
import com.yonababy.app.api.parseErrorMessage
import com.yonababy.app.logging.CrashSignals
import retrofit2.HttpException
import java.io.IOException
import java.net.SocketTimeoutException

suspend fun <T> networkCall(block: suspend () -> T): T = try {
    block()
} catch (error: HttpException) {
    val body = error.response()?.errorBody()?.string().orEmpty()
    val parsed = parseError(body, "İşlem tamamlanamadı.")
    throw ApiException(error.code(), parsed.first, parsed.second)
} catch (_: SocketTimeoutException) {
    throw ApiException(null, "Sunucu yanıt vermedi. Lütfen tekrar deneyin.")
} catch (_: IOException) {
    throw ApiException(null, "Bağlantı kurulamadı.")
} catch (_: JsonSyntaxException) {
    CrashSignals.parse()
    throw ApiException(null, "İşlem tamamlanamadı.")
} catch (cancelled: CancellationException) {
    throw cancelled
} catch (_: ClassCastException) {
    // A malformed/incorrectly typed response must not terminate the app.
    CrashSignals.parse()
    throw ApiException(null, "Sunucudan beklenmeyen yanıt alındı. Lütfen tekrar deneyin.")
}

suspend fun messageOutcome(block: suspend () -> MessageWire): Pair<Int, String> = try {
    val body = block()
    200 to (body.message?.ifBlank { null } ?: "İşlem tamamlanamadı.")
} catch (error: HttpException) {
    error.code() to parseErrorMessage(error.response()?.errorBody()?.string().orEmpty(), "İşlem tamamlanamadı.")
} catch (_: SocketTimeoutException) {
    0 to "Sunucu yanıt vermedi. Lütfen tekrar deneyin."
} catch (_: IOException) {
    0 to "Bağlantı kurulamadı."
} catch (_: JsonSyntaxException) {
    CrashSignals.parse()
    0 to "İşlem tamamlanamadı."
}
