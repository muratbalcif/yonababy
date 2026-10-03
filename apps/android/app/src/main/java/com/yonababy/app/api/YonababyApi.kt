package com.yonababy.app.api

import com.yonababy.app.couple.CoupleInviteResult
import com.yonababy.app.couple.CouplePreview
import com.yonababy.app.couple.CoupleSpace
import com.yonababy.app.couple.CoupleStatus
import com.yonababy.app.couple.parseCoupleInvite
import com.yonababy.app.couple.parseCouplePreview
import com.yonababy.app.couple.parseCoupleSpace
import com.yonababy.app.couple.parseCoupleStatus
import com.yonababy.app.reminder.ReminderPlan
import com.yonababy.app.reminder.parseReminder
import com.yonababy.app.reminder.parseReminderList
import com.yonababy.app.forum.ForumCatalog
import com.yonababy.app.forum.ForumLikeResult
import com.yonababy.app.forum.ForumReply
import com.yonababy.app.forum.ForumReplyPage
import com.yonababy.app.forum.ForumSelf
import com.yonababy.app.forum.ForumTopic
import com.yonababy.app.forum.ForumTopicDetail
import com.yonababy.app.forum.ForumTopicPage
import com.yonababy.app.forum.parseForumCatalog
import com.yonababy.app.forum.parseForumLike
import com.yonababy.app.forum.parseForumReply
import com.yonababy.app.forum.parseForumReplyPage
import com.yonababy.app.forum.parseForumSelf
import com.yonababy.app.forum.parseForumTopic
import com.yonababy.app.forum.parseForumTopicDetail
import com.yonababy.app.forum.parseForumTopicPage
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

    fun changePassword(accessToken: String, currentPassword: String, password: String): AuthSession {
        val body = org.json.JSONObject()
            .put("currentPassword", currentPassword)
            .put("password", password)
            .toString()
        return parseAuth(post("/api/v1/auth/password", body, accessToken))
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

    fun reminders(accessToken: String): List<ReminderPlan> =
        parseReminderList(get("/api/v1/reminders", accessToken).body)

    fun createReminder(accessToken: String, body: String): ReminderPlan =
        parseReminder(org.json.JSONObject(post("/api/v1/reminders", body, accessToken)))

    fun updateReminder(accessToken: String, id: String, body: String): ReminderPlan =
        parseReminder(org.json.JSONObject(patch("/api/v1/reminders/$id", body, accessToken)))

    fun deleteReminder(accessToken: String, id: String) {
        delete("/api/v1/reminders/$id", accessToken)
    }

    fun coupleStatus(accessToken: String): CoupleStatus =
        parseCoupleStatus(get("/api/v1/couple-sharing", accessToken).body)

    fun coupleInvite(accessToken: String, email: String, message: String): CoupleInviteResult {
        val body = JSONObject().put("email", email).put("message", message).toString()
        return parseCoupleInvite(post("/api/v1/couple-sharing/invitations", body, accessToken))
    }

    fun couplePreview(accessToken: String, token: String): CouplePreview {
        val body = JSONObject().put("token", token).toString()
        return parseCouplePreview(post("/api/v1/couple-sharing/invitations/preview", body, accessToken))
    }

    fun coupleAccept(accessToken: String, id: String, token: String) {
        val body = JSONObject().put("token", token).put("confirm", true).toString()
        post("/api/v1/couple-sharing/invitations/$id/accept", body, accessToken)
    }

    fun coupleDecline(accessToken: String, id: String, token: String) {
        val body = JSONObject().put("token", token).toString()
        post("/api/v1/couple-sharing/invitations/$id/decline", body, accessToken)
    }

    fun coupleRevoke(accessToken: String, id: String) {
        post("/api/v1/couple-sharing/invitations/$id/revoke", "{}", accessToken)
    }

    fun coupleEnd(accessToken: String) {
        post("/api/v1/couple-sharing/end", "{}", accessToken)
    }

    fun coupleLeave(accessToken: String) {
        post("/api/v1/couple-sharing/leave", "{}", accessToken)
    }

    fun coupleSpace(accessToken: String): CoupleSpace =
        parseCoupleSpace(get("/api/v1/couple-sharing/space", accessToken).body)

    fun coupleMemory(accessToken: String, body: String) {
        post("/api/v1/couple-sharing/memories", body, accessToken)
    }

    fun coupleDeleteMemory(accessToken: String, id: String) {
        delete("/api/v1/couple-sharing/memories/$id", accessToken)
    }

    fun coupleReminder(accessToken: String, body: String) {
        post("/api/v1/couple-sharing/reminders", body, accessToken)
    }

    fun forumCategories(accessToken: String): ForumCatalog =
        parseForumCatalog(get("/api/v1/forum/categories", accessToken).body)

    fun forumTopics(accessToken: String, categoryId: String?, page: Int): ForumTopicPage {
        val category = if (categoryId.isNullOrBlank()) "" else "&categoryId=$categoryId"
        return parseForumTopicPage(get("/api/v1/forum/topics?page=$page&limit=20$category", accessToken).body)
    }

    fun forumTopic(accessToken: String, id: String): ForumTopicDetail =
        parseForumTopicDetail(get("/api/v1/forum/topics/$id", accessToken).body)

    fun forumReplies(accessToken: String, topicId: String, page: Int): ForumReplyPage =
        parseForumReplyPage(get("/api/v1/forum/topics/$topicId/replies?page=$page&limit=20", accessToken).body)

    fun createForumTopic(accessToken: String, categoryId: String, title: String, body: String): ForumTopic {
        val payload = JSONObject().put("categoryId", categoryId).put("title", title).put("body", body).toString()
        return parseForumTopic(JSONObject(post("/api/v1/forum/topics", payload, accessToken)))
    }

    fun updateForumTopic(accessToken: String, id: String, title: String, body: String): ForumTopic {
        val payload = JSONObject().put("title", title).put("body", body).toString()
        return parseForumTopic(JSONObject(patch("/api/v1/forum/topics/$id", payload, accessToken)))
    }

    fun deleteForumTopic(accessToken: String, id: String) {
        delete("/api/v1/forum/topics/$id", accessToken)
    }

    fun createForumReply(accessToken: String, topicId: String, body: String): ForumReply {
        val payload = JSONObject().put("body", body).toString()
        return parseForumReply(JSONObject(post("/api/v1/forum/topics/$topicId/replies", payload, accessToken)))
    }

    fun updateForumReply(accessToken: String, id: String, body: String): ForumReply {
        val payload = JSONObject().put("body", body).toString()
        return parseForumReply(JSONObject(patch("/api/v1/forum/replies/$id", payload, accessToken)))
    }

    fun deleteForumReply(accessToken: String, id: String) {
        delete("/api/v1/forum/replies/$id", accessToken)
    }

    fun likeForum(accessToken: String, targetType: String, targetId: String): ForumLikeResult {
        val payload = JSONObject().put("targetType", targetType).put("targetId", targetId).toString()
        return parseForumLike(post("/api/v1/forum/likes", payload, accessToken))
    }

    fun unlikeForum(accessToken: String, targetType: String, targetId: String): ForumLikeResult {
        val payload = JSONObject().put("targetType", targetType).put("targetId", targetId).toString()
        return parseForumLike(deleteJson("/api/v1/forum/likes", payload, accessToken))
    }

    fun reportForum(accessToken: String, targetType: String, targetId: String, reason: String, note: String) {
        val payload = JSONObject().put("targetType", targetType).put("targetId", targetId).put("reason", reason)
        if (note.isNotBlank()) payload.put("note", note)
        post("/api/v1/forum/reports", payload.toString(), accessToken)
    }

    fun forumMe(accessToken: String, page: Int = 1): ForumSelf =
        parseForumSelf(get("/api/v1/forum/me?page=$page&limit=20", accessToken).body)

    fun saveForumNickname(accessToken: String, nickname: String): String =
        parseForumSelf(put("/api/v1/forum/me/profile", JSONObject().put("nickname", nickname).toString(), accessToken)).nickname.orEmpty()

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

    private fun deleteJson(path: String, json: String, accessToken: String): String {
        val request = Request.Builder()
            .url(baseUrl.trimEnd('/') + path)
            .header("authorization", "Bearer $accessToken")
            .delete(json.toRequestBody(JSON))
            .build()
        return execute(request).body
    }

    private fun put(path: String, json: String, accessToken: String): String {
        val request = Request.Builder()
            .url(baseUrl.trimEnd('/') + path)
            .header("authorization", "Bearer $accessToken")
            .put(json.toRequestBody(JSON))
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
