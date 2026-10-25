package com.yonababy.app.network

import com.yonababy.core.watchface.localization.localized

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
    val parsed = parseError(body, localized("loc_networkcall_islem_tamamlanamadi"))
    throw ApiException(error.code(), parsed.first, parsed.second)
} catch (_: SocketTimeoutException) {
    throw ApiException(null, localized("loc_networkcall_sunucu_yanit_vermedi_lutfen_tekrar_deneyin"))
} catch (_: IOException) {
    throw ApiException(null, localized("loc_networkcall_baglanti_kurulamadi"))
} catch (_: JsonSyntaxException) {
    CrashSignals.parse()
    throw ApiException(null, localized("loc_networkcall_islem_tamamlanamadi"))
} catch (cancelled: CancellationException) {
    throw cancelled
} catch (_: ClassCastException) {
    // A malformed/incorrectly typed response must not terminate the app.
    CrashSignals.parse()
    throw ApiException(null, localized("loc_networkcall_sunucudan_beklenmeyen_yanit_alindi_lutfen_tekrar_deneyin"))
}

suspend fun messageOutcome(block: suspend () -> MessageWire): Pair<Int, String> = try {
    val body = block()
    200 to (body.message?.ifBlank { null } ?: localized("loc_networkcall_islem_tamamlanamadi"))
} catch (error: HttpException) {
    error.code() to parseErrorMessage(error.response()?.errorBody()?.string().orEmpty(), localized("loc_networkcall_islem_tamamlanamadi"))
} catch (_: SocketTimeoutException) {
    0 to localized("loc_networkcall_sunucu_yanit_vermedi_lutfen_tekrar_deneyin")
} catch (_: IOException) {
    0 to localized("loc_networkcall_baglanti_kurulamadi")
} catch (_: JsonSyntaxException) {
    CrashSignals.parse()
    0 to localized("loc_networkcall_islem_tamamlanamadi")
}
