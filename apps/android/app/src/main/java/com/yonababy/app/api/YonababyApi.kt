package com.yonababy.app.api

import com.google.gson.JsonSyntaxException
import com.yonababy.app.feature.babyname.model.BabyNamePage
import com.yonababy.app.feature.babyname.model.BabyTrait
import com.yonababy.app.feature.babyname.model.babyNamePageSize
import com.yonababy.app.feature.couple.model.CoupleInviteResult
import com.yonababy.app.feature.couple.model.CouplePreview
import com.yonababy.app.feature.couple.model.CoupleReminderWrite
import com.yonababy.app.feature.couple.model.CoupleSpace
import com.yonababy.app.feature.couple.model.CoupleStatus
import com.yonababy.app.feature.forum.data.remote.ForumApi
import com.yonababy.app.feature.forum.model.ForumCatalog
import com.yonababy.app.feature.forum.model.ForumLikeResult
import com.yonababy.app.feature.forum.model.ForumReply
import com.yonababy.app.feature.forum.model.ForumReplyPage
import com.yonababy.app.feature.forum.model.ForumSelf
import com.yonababy.app.feature.forum.model.ForumTopic
import com.yonababy.app.feature.forum.model.ForumTopicDetail
import com.yonababy.app.feature.forum.model.ForumTopicPage
import com.yonababy.app.feature.journal.model.JournalEntry
import com.yonababy.app.feature.journal.model.JournalPage
import com.yonababy.app.feature.journal.model.JournalWrite
import com.yonababy.app.feature.reminder.model.ReminderPlan
import com.yonababy.app.feature.reminder.model.ReminderWrite
import com.yonababy.app.feature.notification.model.InboxNote
import com.yonababy.app.feature.pregnancy.model.ContentPreferences
import com.yonababy.app.feature.pregnancy.model.PregnancySnapshot
import com.yonababy.app.feature.pregnancy.model.WeekPayload
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.ResponseBody
import retrofit2.Call
import retrofit2.Converter
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.io.IOException
import java.lang.reflect.Type
import java.util.concurrent.TimeUnit

class YonababyApi(
    baseUrl: String,
    traffic: Interceptor? = null,
    client: OkHttpClient = OkHttpClient.Builder()
        .callTimeout(20, TimeUnit.SECONDS)
        .apply { if (traffic != null) addInterceptor(traffic) }
        .build(),
) {
    private val retrofit = Retrofit.Builder()
        .baseUrl(baseUrl.trimEnd('/') + "/")
        .client(client)
        .addConverterFactory(EmptyBodyFactory())
        .addConverterFactory(GsonConverterFactory.create(apiGson))
        .build()
    private val service = retrofit.create(YonababyService::class.java)
    private val forumApi = retrofit.create(ForumApi::class.java)

    private val empty = EmptyBody()

    fun guest(): AuthSession = ok(service.guest(empty)).toSession()

    fun login(email: String, password: String): AuthSession = ok(service.login(credentials(email, password))).toSession()

    fun register(email: String, password: String, displayName: String): AuthSession =
        ok(service.register(RegisterBody(email.trim().lowercase(), password, displayName.trim()))).toSession()

    fun upgradeGuest(accessToken: String, email: String, password: String, displayName: String): AuthSession =
        ok(
            service.upgradeGuest(
                bearer(accessToken),
                UpgradeBody("password", email.trim().lowercase(), password, displayName.trim()),
            ),
        ).toSession()

    fun changePassword(accessToken: String, currentPassword: String, password: String): AuthSession =
        ok(service.changePassword(bearer(accessToken), PasswordChangeBody(currentPassword, password))).toSession()

    fun passwordReset(email: String): Pair<Int, String> {
        val response = try {
            service.passwordReset(EmailBody(email.trim().lowercase())).execute()
        } catch (_: IOException) {
            return 0 to "Bağlantı kurulamadı."
        } catch (_: JsonSyntaxException) {
            return 0 to "İşlem tamamlanamadı."
        }
        val message = if (response.isSuccessful) {
            response.body()?.message?.ifBlank { null } ?: "İşlem tamamlanamadı."
        } else {
            parseErrorMessage(response.errorBody()?.string().orEmpty(), "İşlem tamamlanamadı.")
        }
        return response.code() to message
    }

    fun refresh(refreshToken: String): AuthSession = ok(service.refresh(RefreshBody(refreshToken))).toSession()

    fun logout(refreshToken: String) {
        done(service.logout(RefreshBody(refreshToken)))
    }

    fun me(accessToken: String): UserGlance = ok(service.me(bearer(accessToken))).toGlance()

    fun pregnancy(accessToken: String): PregnancySnapshot? = maybe(service.pregnancy(bearer(accessToken)))?.toSnapshot()

    fun closePregnancy(accessToken: String) {
        done(service.closePregnancy(bearer(accessToken), empty))
    }

    fun preferences(accessToken: String): ContentPreferences = ok(service.preferences(bearer(accessToken))).toPreferences()

    fun savePreferences(accessToken: String, preferences: ContentPreferences): ContentPreferences {
        val body = PreferencesWire(preferences.growth, preferences.spirit, preferences.care, preferences.journal, preferences.spiritTheme)
        return ok(service.savePreferences(bearer(accessToken), body)).toPreferences()
    }

    fun updateProfile(accessToken: String, displayName: String): UserGlance =
        ok(service.updateProfile(bearer(accessToken), ProfileBody(displayName))).toGlance()

    fun requestDeletion(accessToken: String): DeletionGlance = ok(service.deleteMe(bearer(accessToken))).toGlance()

    fun cancelDeletion(accessToken: String): DeletionGlance = ok(service.cancelDeletion(bearer(accessToken), empty)).toGlance()

    fun savePregnancy(accessToken: String, kind: String, date: String): PregnancySnapshot =
        ok(service.savePregnancy(bearer(accessToken), PregnancyBody(kind, date))).toSnapshot()

    fun saveBabyName(accessToken: String, babyName: String): PregnancySnapshot {
        val clean = babyName.trim().ifBlank { null }
        return ok(service.saveBabyName(bearer(accessToken), BabyNameBody(clean))).toSnapshot()
    }

    fun babyNameTraits(accessToken: String): List<BabyTrait> =
        ok(service.babyNameTraits(bearer(accessToken))).toTraits()

    fun babyNames(accessToken: String, seed: String, gender: String, traits: List<String>, cursor: String?): BabyNamePage {
        val genderQuery = gender.takeIf { it == "female" || it == "male" || it == "unisex" }
        val traitQuery = traits.take(3).joinToString(",").ifBlank { null }
        return ok(service.babyNames(bearer(accessToken), babyNamePageSize, seed, genderQuery, traitQuery, cursor)).toPage()
    }

    fun favoriteBabyName(accessToken: String, id: String, favorite: Boolean) {
        ok(service.favoriteBabyName(bearer(accessToken), id, FavoriteBody(favorite)))
    }

    fun daily(accessToken: String) = ok(service.daily(bearer(accessToken))).toPage()

    fun dailyNotice(accessToken: String) = ok(service.dailyNotice(bearer(accessToken))).toPage()

    fun dailyById(accessToken: String, id: String) = ok(service.dailyById(bearer(accessToken), id)).toItem()

    fun dailyNotification(accessToken: String) = ok(service.notificationPreferences(bearer(accessToken))).toPref()

    fun dailyCategories(accessToken: String): Map<String, Boolean> = ok(service.dailyCategories(bearer(accessToken))).toMap()

    fun saveDailyCategories(accessToken: String, categories: Map<String, Boolean>): Map<String, Boolean> =
        ok(service.saveDailyCategories(bearer(accessToken), CategoriesBody(categories))).toMap()

    fun saveDailyNotification(accessToken: String, enabled: Boolean, time: String?) =
        ok(service.saveNotificationPreferences(bearer(accessToken), NotificationBody(enabled, time))).toPref()

    fun notificationTypes(accessToken: String): Map<String, Boolean> {
        val wire = ok(service.notificationPreferences(bearer(accessToken)))
        val types = wire.types?.toMutableMap() ?: mutableMapOf()
        types["DAILY_CONTENT"] = wire.enabled == true
        types["push"] = wire.pushEnabled == true
        return types
    }

    fun saveNotificationTypes(accessToken: String, pushEnabled: Boolean?, types: Map<String, Boolean>?): Map<String, Boolean> {
        val wire = ok(service.saveNotificationTypes(bearer(accessToken), NotificationTypesBody(pushEnabled, types)))
        val saved = wire.types?.toMutableMap() ?: mutableMapOf()
        saved["DAILY_CONTENT"] = wire.enabled == true
        saved["push"] = wire.pushEnabled == true
        return saved
    }

    fun notifications(accessToken: String, unread: Boolean): List<InboxNote> =
        ok(service.notifications(bearer(accessToken), if (unread) "true" else null)).items.orEmpty().mapNotNull { item ->
            val id = item.id ?: return@mapNotNull null
            InboxNote(
                id,
                item.title.orEmpty(),
                item.body.orEmpty(),
                item.deepLink.orEmpty(),
                item.isRead == true,
                item.createdAt.orEmpty(),
                item.type.orEmpty(),
            )
        }

    fun readNotification(accessToken: String, id: String) {
        done(service.readNotification(bearer(accessToken), id))
    }

    fun unreadNotificationCount(accessToken: String): Int =
        ok(service.notificationUnread(bearer(accessToken))).count ?: 0

    fun readAllNotifications(accessToken: String) {
        done(service.readAllNotifications(bearer(accessToken)))
    }

    fun registerDevice(accessToken: String, installationId: String, token: String): String? =
        ok(service.registerDevice(bearer(accessToken), DeviceBody(installationId, token, "ANDROID"))).id

    fun removeDevice(accessToken: String, id: String) {
        done(service.removeDevice(bearer(accessToken), id))
    }

    fun journal(accessToken: String, page: Int): JournalPage = ok(service.journal(bearer(accessToken), page, 20)).toPage()

    fun createJournal(accessToken: String, body: JournalWrite): JournalEntry =
        ok(service.createJournal(bearer(accessToken), body)).toEntry()

    fun updateJournal(accessToken: String, id: String, body: JournalWrite): JournalEntry =
        ok(service.updateJournal(bearer(accessToken), id, body)).toEntry()

    fun deleteJournal(accessToken: String, id: String) {
        done(service.deleteJournal(bearer(accessToken), id))
    }

    fun reminders(accessToken: String): List<ReminderPlan> = ok(service.reminders(bearer(accessToken))).toPlans()

    fun createReminder(accessToken: String, body: ReminderWrite): ReminderPlan =
        ok(service.createReminder(bearer(accessToken), body)).toPlan()

    fun updateReminder(accessToken: String, id: String, body: ReminderWrite): ReminderPlan =
        ok(service.updateReminder(bearer(accessToken), id, body)).toPlan()

    fun deleteReminder(accessToken: String, id: String) {
        done(service.deleteReminder(bearer(accessToken), id))
    }

    fun coupleStatus(accessToken: String): CoupleStatus = ok(service.coupleStatus(bearer(accessToken))).toStatus()

    fun coupleInvite(accessToken: String, email: String, message: String): CoupleInviteResult =
        ok(service.coupleInvite(bearer(accessToken), CoupleInviteBody(email, message))).toResult()

    fun couplePreview(accessToken: String, token: String): CouplePreview =
        ok(service.couplePreview(bearer(accessToken), CoupleTokenBody(token))).toPreview()

    fun coupleAccept(accessToken: String, id: String, token: String) {
        done(service.coupleAccept(bearer(accessToken), id, CoupleAcceptBody(token, true)))
    }

    fun coupleDecline(accessToken: String, id: String, token: String) {
        done(service.coupleDecline(bearer(accessToken), id, CoupleTokenBody(token)))
    }

    fun coupleRevoke(accessToken: String, id: String) {
        done(service.coupleRevoke(bearer(accessToken), id, empty))
    }

    fun coupleEnd(accessToken: String) {
        done(service.coupleEnd(bearer(accessToken), empty))
    }

    fun coupleLeave(accessToken: String) {
        done(service.coupleLeave(bearer(accessToken), empty))
    }

    fun coupleSpace(accessToken: String): CoupleSpace = ok(service.coupleSpace(bearer(accessToken))).toSpace()

    fun coupleMemory(accessToken: String, body: String) {
        done(service.coupleMemory(bearer(accessToken), CoupleMemoryBody(body)))
    }

    fun coupleDeleteMemory(accessToken: String, id: String) {
        done(service.coupleDeleteMemory(bearer(accessToken), id))
    }

    fun coupleReminder(accessToken: String, body: CoupleReminderWrite) {
        done(service.coupleReminder(bearer(accessToken), body))
    }

    fun forumCategories(accessToken: String): ForumCatalog = ok(forumApi.categories(bearer(accessToken))).toCatalog()

    fun forumTopics(accessToken: String, categoryId: String?, page: Int, sort: String? = null, query: String? = null): ForumTopicPage =
        ok(forumApi.topics(bearer(accessToken), page, 20, categoryId?.takeIf { it.isNotBlank() }, query?.takeIf { it.isNotBlank() }, sort?.takeIf { it.isNotBlank() })).toPage()

    fun followForumTopic(accessToken: String, id: String): Boolean =
        ok(forumApi.follow(bearer(accessToken), id, empty)).following == true

    fun unfollowForumTopic(accessToken: String, id: String): Boolean =
        ok(forumApi.unfollow(bearer(accessToken), id)).following == true

    fun forumFollowing(accessToken: String, page: Int, query: String?): ForumTopicPage =
        ok(forumApi.following(bearer(accessToken), page, 20, query?.takeIf { it.isNotBlank() })).toPage()

    fun forumTopic(accessToken: String, id: String): ForumTopicDetail = ok(forumApi.topic(bearer(accessToken), id)).toDetail()

    fun forumReplies(accessToken: String, topicId: String, page: Int): ForumReplyPage =
        ok(forumApi.replies(bearer(accessToken), topicId, page, 20)).toPage()

    fun createForumTopic(accessToken: String, categoryId: String, title: String, body: String): ForumTopic =
        ok(forumApi.createTopic(bearer(accessToken), ForumTopicBody(categoryId, title, body))).toTopic()

    fun updateForumTopic(accessToken: String, id: String, title: String, body: String): ForumTopic =
        ok(forumApi.updateTopic(bearer(accessToken), id, ForumTopicEditBody(title, body))).toTopic()

    fun deleteForumTopic(accessToken: String, id: String) {
        done(forumApi.deleteTopic(bearer(accessToken), id))
    }

    fun createForumReply(accessToken: String, topicId: String, body: String): ForumReply =
        ok(forumApi.createReply(bearer(accessToken), topicId, ForumReplyBody(body))).toReply()

    fun updateForumReply(accessToken: String, id: String, body: String): ForumReply =
        ok(forumApi.updateReply(bearer(accessToken), id, ForumReplyBody(body))).toReply()

    fun deleteForumReply(accessToken: String, id: String) {
        done(forumApi.deleteReply(bearer(accessToken), id))
    }

    fun likeForum(accessToken: String, targetType: String, targetId: String): ForumLikeResult =
        ok(forumApi.like(bearer(accessToken), ForumTargetBody(targetType, targetId))).toResult()

    fun unlikeForum(accessToken: String, targetType: String, targetId: String): ForumLikeResult =
        ok(forumApi.unlike(bearer(accessToken), ForumTargetBody(targetType, targetId))).toResult()

    fun reportForum(accessToken: String, targetType: String, targetId: String, reason: String, note: String) {
        done(forumApi.report(bearer(accessToken), ForumReportBody(targetType, targetId, reason, note.ifBlank { null })))
    }

    fun forumMe(accessToken: String, page: Int = 1): ForumSelf = ok(forumApi.me(bearer(accessToken), page, 20)).toSelf()

    fun saveForumNickname(accessToken: String, nickname: String): String =
        ok(forumApi.saveNickname(bearer(accessToken), ForumNicknameBody(nickname))).toSelf().nickname.orEmpty()

    fun spiritCatalog(accessToken: String) = ok(service.spiritCatalog(bearer(accessToken))).toCatalog()

    fun spiritContent(accessToken: String, id: String) = ok(service.spiritContent(bearer(accessToken), id)).toSpiritItem()

    fun spiritJourney(accessToken: String) = ok(service.spiritJourney(bearer(accessToken))).toJourney()

    fun refreshSpiritJourney(accessToken: String, role: String, exclude: String): com.yonababy.app.feature.spirit.model.SpiritItem? =
        ok(service.refreshSpiritJourney(bearer(accessToken), role, exclude)).toRefreshedItem()

    fun birthPreparation(accessToken: String) = ok(service.birthPreparation(bearer(accessToken))).toJourney()

    fun spiritThemes(accessToken: String) = ok(service.spiritThemes(bearer(accessToken))).toThemes()

    fun spiritFavorites(accessToken: String) = ok(service.spiritFavorites(bearer(accessToken))).toItems()

    fun spiritHistory(accessToken: String) = ok(service.spiritHistory(bearer(accessToken))).toItems()

    fun addSpiritFavorite(accessToken: String, id: String) {
        done(service.addSpiritFavorite(bearer(accessToken), id, empty))
    }

    fun removeSpiritFavorite(accessToken: String, id: String) {
        done(service.removeSpiritFavorite(bearer(accessToken), id))
    }

    fun week(accessToken: String, week: Int): WeekPayload {
        return maybe(service.week(bearer(accessToken), week))?.toPayload(week)
            ?: WeekPayload(week, null, "unknown", null, null)
    }

    private fun credentials(email: String, password: String) = CredentialsBody(email.trim().lowercase(), password)

    private fun bearer(accessToken: String) = "Bearer $accessToken"

    private fun <T> ok(call: Call<T>): T = maybe(call) ?: throw ApiException(null, "İşlem tamamlanamadı.")

    private fun <T> maybe(call: Call<T>): T? = execute(call).body()

    private fun done(call: Call<*>) {
        execute(call)
    }

    private fun <T> execute(call: Call<T>): Response<T> {
        val response = try {
            call.execute()
        } catch (_: IOException) {
            throw ApiException(null, "Bağlantı kurulamadı.")
        } catch (_: JsonSyntaxException) {
            throw ApiException(null, "İşlem tamamlanamadı.")
        }
        if (!response.isSuccessful) {
            throw ApiException(response.code(), parseErrorMessage(response.errorBody()?.string().orEmpty(), "İşlem tamamlanamadı."))
        }
        return response
    }
}

private class EmptyBodyFactory : Converter.Factory() {
    override fun responseBodyConverter(
        type: Type,
        annotations: Array<out Annotation>,
        retrofit: Retrofit,
    ): Converter<ResponseBody, *> {
        val delegate = retrofit.nextResponseBodyConverter<Any>(this, type, annotations)
        return Converter { body ->
            val source = body.source()
            source.request(Long.MAX_VALUE)
            if (source.buffer.size == 0L) null else delegate.convert(body)
        }
    }
}
