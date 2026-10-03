package com.yonababy.app.api

import com.yonababy.app.journal.JournalEntry
import com.yonababy.app.journal.JournalPage
import com.yonababy.app.journal.parseJournalEntry
import com.yonababy.app.journal.parseJournalPage
import com.yonababy.app.spirit.SpiritCatalog
import com.yonababy.app.week.ContentPreferences
import com.yonababy.app.week.PregnancySnapshot
import com.yonababy.app.week.WeekPayload
import org.json.JSONObject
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

    fun login(email: String, password: String): AuthSession =
        parseAuth(post("/api/v1/auth/login", credentials(email, password)))

    fun register(email: String, password: String): AuthSession =
        parseAuth(post("/api/v1/auth/register", credentials(email, password)))

    fun upgradeGuest(accessToken: String, email: String, password: String): AuthSession {
        val body = """{"method":"password","email":${org.json.JSONObject.quote(email.trim().lowercase())},"password":${org.json.JSONObject.quote(password)}}"""
        return parseAuth(post("/api/v1/auth/upgrade-guest", body, accessToken))
    }

    fun passwordReset(email: String): Pair<Int, String> {
        val body = """{"email":${org.json.JSONObject.quote(email.trim().lowercase())}}"""
        return postAllowingError("/api/v1/auth/password-reset/request", body)
    }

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

    fun closePregnancy(accessToken: String) {
        post("/api/v1/pregnancy/close", "{}", accessToken)
    }

    fun preferences(accessToken: String): ContentPreferences = parsePreferences(get("/api/v1/preferences", accessToken).body)

    fun savePreferences(accessToken: String, preferences: ContentPreferences): ContentPreferences {
        val body = """{"growth":${preferences.growth},"spirit":${preferences.spirit},"care":${preferences.care},"journal":${preferences.journal}}"""
        return parsePreferences(patch("/api/v1/preferences", body, accessToken))
    }

    fun updateProfile(accessToken: String, displayName: String): UserGlance {
        val body = """{"displayName":${org.json.JSONObject.quote(displayName)}}"""
        return parseUser(patch("/api/v1/users/me", body, accessToken))
    }

    fun requestDeletion(accessToken: String): DeletionGlance {
        val request = Request.Builder()
            .url(baseUrl.trimEnd('/') + "/api/v1/me")
            .header("authorization", "Bearer $accessToken")
            .delete()
            .build()
        val json = JSONObject(execute(request).body)
        return DeletionGlance(json.optString("status"), json.optString("requestedAt"))
    }

    fun cancelDeletion(accessToken: String): DeletionGlance {
        val json = JSONObject(post("/api/v1/account-deletion-requests/me/cancel", "{}", accessToken))
        return DeletionGlance(json.optString("status"), json.optString("requestedAt"))
    }

    fun savePregnancy(accessToken: String, kind: String, date: String): PregnancySnapshot {
        val body = """{"kind":${org.json.JSONObject.quote(kind)},"date":${org.json.JSONObject.quote(date)}}"""
        return parsePregnancy(post("/api/v1/pregnancy", body, accessToken))
    }

    fun daily(accessToken: String): com.yonababy.app.daily.DailyPage =
        parseDailyPage(get("/api/v1/daily", accessToken).body)

    fun dailyNotice(accessToken: String): com.yonababy.app.daily.DailyPage =
        parseDailyPage(get("/api/v1/daily/notification", accessToken).body)

    fun dailyById(accessToken: String, id: String): com.yonababy.app.daily.DailyItem? =
        parseDailyDetail(get("/api/v1/daily/$id", accessToken).body)

    fun dailyNotification(accessToken: String): com.yonababy.app.daily.DailyNotificationPref =
        parseDailyNotification(get("/api/v1/notifications/preferences", accessToken).body)

    fun dailyCategories(accessToken: String): Map<String, Boolean> =
        parseDailyCategories(get("/api/v1/daily/categories", accessToken).body)

    fun saveDailyCategories(accessToken: String, categories: Map<String, Boolean>): Map<String, Boolean> {
        val body = org.json.JSONObject().put("categories", org.json.JSONObject(categories)).toString()
        return parseDailyCategories(patch("/api/v1/daily/categories", body, accessToken))
    }

    fun saveDailyNotification(accessToken: String, enabled: Boolean, time: String?): com.yonababy.app.daily.DailyNotificationPref {
        val clock = if (time == null) "null" else org.json.JSONObject.quote(time)
        return parseDailyNotification(patch("/api/v1/notifications/preferences", """{"enabled":$enabled,"time":$clock}""", accessToken))
    }

    fun journal(accessToken: String, page: Int): JournalPage =
        parseJournalPage(get("/api/v1/journal?page=$page&limit=20", accessToken).body)

    fun createJournal(accessToken: String, body: String): JournalEntry =
        parseJournalEntry(post("/api/v1/journal", body, accessToken))

    fun updateJournal(accessToken: String, id: String, body: String): JournalEntry =
        parseJournalEntry(patch("/api/v1/journal/$id", body, accessToken))

    fun deleteJournal(accessToken: String, id: String) {
        delete("/api/v1/journal/$id", accessToken)
    }

    fun spiritCatalog(accessToken: String): SpiritCatalog =
        parseSpiritCatalog(get("/api/v1/content", accessToken).body)

    fun spiritFavorites(accessToken: String): List<com.yonababy.app.spirit.SpiritItem> =
        parseSpiritItems(get("/api/v1/content/favorites", accessToken).body)

    fun spiritHistory(accessToken: String): List<com.yonababy.app.spirit.SpiritItem> =
        parseSpiritItems(get("/api/v1/content/history", accessToken).body)

    fun addSpiritFavorite(accessToken: String, id: String) {
        post("/api/v1/content/$id/favorite", "{}", accessToken)
    }

    fun removeSpiritFavorite(accessToken: String, id: String) {
        delete("/api/v1/content/$id/favorite", accessToken)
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

    private fun delete(path: String, accessToken: String): String {
        val request = Request.Builder()
            .url(baseUrl.trimEnd('/') + path)
            .header("authorization", "Bearer $accessToken")
            .delete()
            .build()
        return execute(request).body
    }

    private fun patch(path: String, json: String, accessToken: String): String {
        val request = Request.Builder()
            .url(baseUrl.trimEnd('/') + path)
            .header("authorization", "Bearer $accessToken")
            .patch(json.toRequestBody(JSON))
            .build()
        return execute(request).body
    }

    private fun postAllowingError(path: String, json: String): Pair<Int, String> {
        val request = Request.Builder()
            .url(baseUrl.trimEnd('/') + path)
            .post(json.toRequestBody(JSON))
            .build()
        val response = try {
            client.newCall(request).execute()
        } catch (_: IOException) {
            return 0 to "Bağlantı kurulamadı."
        }
        response.use {
            val body = it.body?.string().orEmpty()
            return it.code to parseErrorMessage(body, "İşlem tamamlanamadı.")
        }
    }

    private fun credentials(email: String, password: String): String =
        """{"email":${JSONObject.quote(email.trim().lowercase())},"password":${JSONObject.quote(password)}}"""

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
