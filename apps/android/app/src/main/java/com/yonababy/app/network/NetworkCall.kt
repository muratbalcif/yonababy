package com.yonababy.app.network

import com.google.gson.JsonSyntaxException
import com.yonababy.app.api.ApiException
import com.yonababy.app.api.parseErrorMessage
import retrofit2.HttpException
import java.io.IOException

suspend fun <T> networkCall(block: suspend () -> T): T = try {
    block()
} catch (error: HttpException) {
    val body = error.response()?.errorBody()?.string().orEmpty()
    throw ApiException(error.code(), parseErrorMessage(body, "İşlem tamamlanamadı."))
} catch (_: IOException) {
    throw ApiException(null, "Bağlantı kurulamadı.")
} catch (_: JsonSyntaxException) {
    throw ApiException(null, "İşlem tamamlanamadı.")
}
