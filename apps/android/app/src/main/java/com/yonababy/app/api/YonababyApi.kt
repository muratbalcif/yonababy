package com.yonababy.app.api

import com.yonababy.app.week.PregnancySnapshot
import com.yonababy.app.week.WeekPayload
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.TimeUnit

class YonababyApi(
    private val baseUrl: String,
    private val client: OkHttpClient = OkHttpClient.Builder()
        .callTimeout(20, TimeUnit.SECONDS)
        .build(),
) {
    fun guest(): AuthSession = parseAuth(post("/api/v1/auth/guest", "{}"))

    fun refresh(refreshToken: String): AuthSession {
        val body = """{"refreshToken":${org.json.JSONObject.quote(refreshToken)}}"""
        return parseAuth(post("/api/v1/auth/refresh", body))
    }

    fun logout(refreshToken: String) {
        val body = """{"refreshToken":${org.json.JSONObject.quote(refreshToken)}}"""
        post("/api/v1/auth/logout", body, acceptNoContent = true)
    }

    fun me(accessToken: String): UserGlance = parseUser(get("/api/v1/me", accessToken).body)

    fun pregnancy(accessToken: String): PregnancySnapshot? {
        val response = get("/api/v1/pregnancy", accessToken)
        if (response.code == 204 || response.body.isBlank()) {
            return null
        }
        return parsePregnancy(response.body)
    }

    fun savePregnancy(accessToken: String, kind: String, date: String): PregnancySnapshot {
        val body = """{"kind":${org.json.JSONObject.quote(kind)},"date":${org.json.JSONObject.quote(date)}}"""
        return parsePregnancy(post("/api/v1/pregnancy", body, accessToken))
    }

    fun week(accessToken: String, week: Int): WeekPayload {
        val response = get("/api/v1/pregnancy/weeks/$week", accessToken)
        if (response.code == 204) {
            return WeekPayload(week, null, "unknown", null, null)
        }
        return parseWeek(response.body, week)
    }

    private fun get(path: String, accessToken: String): HttpResult {
        val request = Request.Builder()
            .url(baseUrl.trimEnd('/') + path)
            .header("authorization", "Bearer $accessToken")
            .get()
            .build()
        return execute(request)
    }

    private fun post(
        path: String,
        json: String,
        accessToken: String? = null,
        acceptNoContent: Boolean = false,
    ): String {
        val builder = Request.Builder()
            .url(baseUrl.trimEnd('/') + path)
            .post(json.toRequestBody(JSON))
        if (accessToken != null) {
            builder.header("authorization", "Bearer $accessToken")
        }
        val result = execute(builder.build())
        if (acceptNoContent && (result.code == 204 || result.body.isBlank())) {
            return ""
        }
        return result.body
    }

    private fun execute(request: Request): HttpResult {
        val response = try {
            client.newCall(request).execute()
        } catch (_: IOException) {
            throw ApiException(null, "Bağlantı kurulamadı.")
        }
        response.use {
            val body = it.body?.string().orEmpty()
            if (it.code == 204) {
                return HttpResult(204, "")
            }
            if (!it.isSuccessful) {
                throw ApiException(it.code, parseErrorMessage(body, "İşlem tamamlanamadı."))
            }
            return HttpResult(it.code, body)
        }
    }

    private data class HttpResult(val code: Int, val body: String)

    private companion object {
        val JSON = "application/json".toMediaType()
    }
}
