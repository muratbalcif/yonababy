package com.yonababy.app.api

import com.yonababy.core.watchface.localization.localized

import com.yonababy.app.feature.auth.data.api.AuthApi
import com.yonababy.app.feature.babyname.data.api.BabyNameApi
import com.yonababy.app.feature.babyname.model.BabyNamePage
import com.yonababy.app.feature.babyname.model.BabyNameQuery
import com.yonababy.app.feature.babyname.model.BabyTrait
import com.yonababy.app.feature.babyname.model.babyNamePageSize
import com.yonababy.app.feature.couple.data.api.CoupleApi
import com.yonababy.app.feature.couple.model.CoupleInviteResult
import com.yonababy.app.feature.couple.model.CouplePreview
import com.yonababy.app.feature.couple.model.CoupleReminderWrite
import com.yonababy.app.feature.couple.model.CoupleSpace
import com.yonababy.app.feature.couple.model.CoupleStatus
import com.yonababy.app.feature.daily.data.api.DailyApi
import com.yonababy.app.feature.forum.data.remote.ForumApi
import com.yonababy.app.feature.forum.model.ForumCatalog
import com.yonababy.app.feature.forum.model.ForumPromptBoard
import com.yonababy.app.feature.forum.model.ForumLikeResult
import com.yonababy.app.feature.forum.model.ForumReply
import com.yonababy.app.feature.forum.model.ForumReplyPage
import com.yonababy.app.feature.forum.model.ForumSelf
import com.yonababy.app.feature.forum.model.ForumTopic
import com.yonababy.app.feature.forum.model.ForumTopicDetail
import com.yonababy.app.feature.forum.model.ForumTopicPage
import com.yonababy.app.feature.journal.data.api.JournalApi
import com.yonababy.app.feature.journal.model.JournalEntry
import com.yonababy.app.feature.journal.model.JournalPage
import com.yonababy.app.feature.journal.model.JournalWrite
import com.yonababy.app.feature.notification.data.api.NotificationApi
import com.yonababy.app.feature.notification.model.InboxNote
import com.yonababy.app.feature.pregnancy.data.api.PregnancyApi
import com.yonababy.app.feature.pregnancy.model.ContentPreferences
import com.yonababy.app.feature.pregnancy.model.PregnancySnapshot
import com.yonababy.app.feature.pregnancy.model.WeekPayload
import com.yonababy.app.feature.reminder.data.api.ReminderApi
import com.yonababy.app.feature.reminder.model.ReminderPlan
import com.yonababy.app.feature.reminder.model.ReminderWrite
import com.yonababy.app.feature.spirit.data.api.SpiritApi
import com.yonababy.app.network.messageOutcome
import com.yonababy.app.network.networkCall
import retrofit2.HttpException
import retrofit2.Response
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class YonababyApi @Inject constructor(
    private val auth: AuthApi,
    private val pregnancyApi: PregnancyApi,
    private val dailyApi: DailyApi,
    private val notificationApi: NotificationApi,
    private val journalApi: JournalApi,
    private val reminderApi: ReminderApi,
    private val coupleApi: CoupleApi,
    private val babyNameApi: BabyNameApi,
    private val spiritApi: SpiritApi,
    private val forumApi: ForumApi,
) {
    private val empty = EmptyBody()

    suspend fun guest(): AuthSession = required { auth.guest(empty) }.toSession()

    suspend fun login(email: String, password: String): AuthSession =
        required { auth.login(credentials(email, password)) }.toSession()

    suspend fun register(email: String, password: String, displayName: String): AuthSession =
        required { auth.register(RegisterBody(email.trim().lowercase(), password, displayName.trim())) }.toSession()

    suspend fun upgradeGuest(email: String, password: String, displayName: String): AuthSession =
        required { auth.upgradeGuest(UpgradeBody("password", email.trim().lowercase(), password, displayName.trim())) }.toSession()

    suspend fun changePassword(currentPassword: String, password: String): AuthSession =
        required { auth.changePassword(PasswordChangeBody(currentPassword, password)) }.toSession()

    suspend fun passwordReset(email: String): Pair<Int, String> =
        messageOutcome { auth.passwordReset(EmailBody(email.trim().lowercase())) }

    suspend fun refresh(refreshToken: String): AuthSession = required { auth.refresh(RefreshBody(refreshToken)) }.toSession()

    suspend fun logout(refreshToken: String) {
        skip { auth.logout(RefreshBody(refreshToken)) }
    }

    suspend fun me(): UserGlance = required { auth.me() }.toGlance()

    suspend fun pregnancy(): PregnancySnapshot? = networkCall {
        // Retrofit 2.11 treats a nullable suspend body as non-null, so an empty 204 must stay a Response.
        val response = pregnancyApi.pregnancy()
        if (!response.isSuccessful) throw HttpException(response)
        response.body()?.toSnapshot()
    }

    suspend fun closePregnancy() {
        skip { pregnancyApi.closePregnancy(empty) }
    }

    suspend fun recordBirth(birthDate: String, babyName: String?): PregnancySnapshot =
        required { pregnancyApi.recordBirth(BirthBody(birthDate, babyName)) }.toSnapshot()

    suspend fun correctBirth(birthDate: String, babyName: String?): PregnancySnapshot =
        required { pregnancyApi.correctBirth(BirthBody(birthDate, babyName)) }.toSnapshot()

    suspend fun undoBirth(): PregnancySnapshot = required { pregnancyApi.undoBirth(empty) }.toSnapshot()

    suspend fun preferences(): ContentPreferences = required { pregnancyApi.preferences() }.toPreferences()

    suspend fun savePreferences(preferences: ContentPreferences): ContentPreferences {
        val body = PreferencesWire(preferences.growth, preferences.spirit, preferences.care, preferences.journal, preferences.spiritTheme)
        return required { pregnancyApi.savePreferences(body) }.toPreferences()
    }

    suspend fun updateProfile(displayName: String): UserGlance =
        required { auth.updateProfile(ProfileBody(displayName)) }.toGlance()

    suspend fun requestDeletion(): DeletionGlance = required { auth.deleteMe() }.toGlance()

    suspend fun cancelDeletion(): DeletionGlance = required { auth.cancelDeletion(empty) }.toGlance()

    suspend fun savePregnancy(kind: String, date: String): PregnancySnapshot =
        required { pregnancyApi.savePregnancy(PregnancyBody(kind, date)) }.toSnapshot()

    suspend fun saveBabyName(babyName: String): PregnancySnapshot {
        val clean = babyName.trim().ifBlank { null }
        return required { pregnancyApi.saveBabyName(BabyNameBody(clean)) }.toSnapshot()
    }

    suspend fun babyNameTraits(): List<BabyTrait> = required { babyNameApi.babyNameTraits() }.toTraits()

    suspend fun babyNames(query: BabyNameQuery, cursor: String?): BabyNamePage = required {
        babyNameApi.babyNames(
            limit = babyNamePageSize,
            seed = query.seed,
            gender = query.gender.takeIf { it == "female" || it == "male" || it == "unisex" },
            traits = query.traits.take(3).joinToString(",").ifBlank { null },
            search = query.search.trim().take(40).ifBlank { null },
            favorites = if (query.favorites) "true" else null,
            cursor = cursor,
        )
    }.toPage()

    suspend fun favoriteBabyName(id: String, favorite: Boolean) {
        skip { babyNameApi.favoriteBabyName(id, FavoriteBody(favorite)) }
    }

    suspend fun daily() = required { dailyApi.daily() }.toPage()

    suspend fun dailyNotice() = required { dailyApi.dailyNotice() }.toPage()

    suspend fun dailyById(id: String) = required { dailyApi.dailyById(id) }.toItem()

    suspend fun dailyNotification() = required { notificationApi.notificationPreferences() }.toPref()

    suspend fun dailyCategories(): Map<String, Boolean> = required { dailyApi.dailyCategories() }.toMap()

    suspend fun saveDailyCategories(categories: Map<String, Boolean>): Map<String, Boolean> =
        required { dailyApi.saveDailyCategories(CategoriesBody(categories)) }.toMap()

    suspend fun saveDailyNotification(enabled: Boolean, time: String?) =
        required { notificationApi.saveNotificationPreferences(NotificationBody(enabled, time)) }.toPref()

    suspend fun notificationTypes(): Map<String, Boolean> {
        val wire = required { notificationApi.notificationPreferences() }
        val types = wire.types?.toMutableMap() ?: mutableMapOf()
        types["DAILY_CONTENT"] = wire.enabled != false
        types["push"] = wire.pushEnabled != false
        return types
    }

    suspend fun saveNotificationTypes(pushEnabled: Boolean?, types: Map<String, Boolean>?): Map<String, Boolean> {
        val wire = required { notificationApi.saveNotificationTypes(NotificationTypesBody(pushEnabled, types)) }
        val saved = wire.types?.toMutableMap() ?: mutableMapOf()
        saved["DAILY_CONTENT"] = wire.enabled != false
        saved["push"] = wire.pushEnabled != false
        return saved
    }

    suspend fun notifications(unread: Boolean): List<InboxNote> =
        required { notificationApi.notifications(if (unread) "true" else null) }.items.orEmpty().mapNotNull { item ->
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

    suspend fun readNotification(id: String) {
        skip { notificationApi.readNotification(id) }
    }

    suspend fun unreadNotificationCount(): Int = required { notificationApi.notificationUnread() }.count ?: 0

    suspend fun readAllNotifications() {
        skip { notificationApi.readAllNotifications() }
    }

    suspend fun registerDevice(installationId: String, token: String): String? =
        required { notificationApi.registerDevice(DeviceBody(installationId, token, "ANDROID")) }.id

    suspend fun removeDevice(id: String) {
        skip { notificationApi.removeDevice(id) }
    }

    suspend fun journal(page: Int, week: Int? = null): JournalPage = required { journalApi.journal(page, 20, week) }.toPage()

    suspend fun createJournal(body: JournalWrite): JournalEntry = required { journalApi.createJournal(body) }.toEntry()

    suspend fun updateJournal(id: String, body: JournalWrite): JournalEntry =
        required { journalApi.updateJournal(id, body) }.toEntry()

    suspend fun deleteJournal(id: String) {
        skip { journalApi.deleteJournal(id) }
    }

    suspend fun photoAllowance(entryId: String): com.yonababy.app.feature.journal.model.PhotoAllowance {
        val body = required { journalApi.photoAllowance(entryId) }
        return com.yonababy.app.feature.journal.model.PhotoAllowance(
            body.date,
            body.resetsOn,
            body.freeAvailable,
            body.freeUsed,
            body.rewardAvailable,
            body.rewardRequired,
            body.entryPhotoCount,
            body.entryPhotoRemaining,
            body.entryPhotoLimit,
            body.rewardVerification,
        )
    }

    suspend fun photoChallenge(): com.yonababy.app.feature.journal.model.PhotoChallenge {
        val body = required { journalApi.photoChallenge() }
        return com.yonababy.app.feature.journal.model.PhotoChallenge(body.challengeId, body.customData)
    }

    suspend fun uploadJournalPhoto(entryId: String, body: okhttp3.RequestBody) {
        required { journalApi.uploadJournalMedia(entryId, body) }
    }

    suspend fun journalCover(entryId: String): ByteArray? {
        val page = required { journalApi.journalMedia(entryId) }
        val mediaId = page.items.firstOrNull()?.id ?: return null
        return required { journalApi.journalMediaContent(entryId, mediaId) }.bytes()
    }

    suspend fun journalImages(entryId: String): List<ByteArray> {
        val page = required { journalApi.journalMedia(entryId) }
        return page.items.map { item -> required { journalApi.journalMediaContent(entryId, item.id) }.bytes() }
    }

    suspend fun reminders(): List<ReminderPlan> = required { reminderApi.reminders() }.toPlans()

    suspend fun createReminder(body: ReminderWrite): ReminderPlan = required { reminderApi.createReminder(body) }.toPlan()

    suspend fun updateReminder(id: String, body: ReminderWrite): ReminderPlan =
        required { reminderApi.updateReminder(id, body) }.toPlan()

    suspend fun deleteReminder(id: String) {
        skip { reminderApi.deleteReminder(id) }
    }

    suspend fun coupleStatus(): CoupleStatus = required { coupleApi.coupleStatus() }.toStatus()

    suspend fun coupleInvite(email: String, message: String): CoupleInviteResult =
        required { coupleApi.coupleInvite(CoupleInviteBody(email, message)) }.toResult()

    suspend fun couplePreview(token: String): CouplePreview =
        required { coupleApi.couplePreview(CoupleTokenBody(token)) }.toPreview()

    suspend fun coupleAccept(id: String, token: String) {
        skip { coupleApi.coupleAccept(id, CoupleAcceptBody(token, true)) }
    }

    suspend fun coupleDecline(id: String, token: String) {
        skip { coupleApi.coupleDecline(id, CoupleTokenBody(token)) }
    }

    suspend fun coupleRevoke(id: String) {
        skip { coupleApi.coupleRevoke(id, empty) }
    }

    suspend fun coupleEnd() {
        skip { coupleApi.coupleEnd(empty) }
    }

    suspend fun coupleLeave() {
        skip { coupleApi.coupleLeave(empty) }
    }

    suspend fun coupleSpace(): CoupleSpace = required { coupleApi.coupleSpace() }.toSpace()

    suspend fun coupleMemory(body: String) {
        skip { coupleApi.coupleMemory(CoupleMemoryBody(body)) }
    }

    suspend fun coupleDeleteMemory(id: String) {
        skip { coupleApi.coupleDeleteMemory(id) }
    }

    suspend fun coupleReminder(body: CoupleReminderWrite) {
        skip { coupleApi.coupleReminder(body) }
    }

    suspend fun forumCategories(): ForumCatalog = required { forumApi.categories() }.toCatalog()

    suspend fun forumPrompts(): ForumPromptBoard {
        val list = required { forumApi.questionTemplates(null) }
        val daily = required { forumApi.dailyQuestion() }
        return ForumPromptBoard(
            day = daily.date.orEmpty(),
            daily = daily.item?.toPrompt(),
            items = list.items.orEmpty().mapNotNull { it.toPrompt() },
        )
    }

    suspend fun forumTopics(categoryId: String?, page: Int, sort: String? = null, query: String? = null): ForumTopicPage =
        required {
            forumApi.topics(page, 20, categoryId?.takeIf { it.isNotBlank() }, query?.takeIf { it.isNotBlank() }, sort?.takeIf { it.isNotBlank() })
        }.toPage()

    suspend fun followForumTopic(id: String): Boolean = required { forumApi.follow(id, empty) }.following == true

    suspend fun unfollowForumTopic(id: String): Boolean = required { forumApi.unfollow(id) }.following == true

    suspend fun forumFollowing(page: Int, query: String?): ForumTopicPage =
        required { forumApi.following(page, 20, query?.takeIf { it.isNotBlank() }) }.toPage()

    suspend fun forumTopic(id: String, focusReplyId: String? = null): ForumTopicDetail =
        required { forumApi.topic(id, true, focusReplyId?.takeIf { it.isNotBlank() }) }.toDetail()

    suspend fun forumReplies(topicId: String, page: Int, parentReplyId: String? = null, rootsOnly: Boolean = false): ForumReplyPage =
        required {
            forumApi.replies(topicId, page, 20, parentReplyId?.takeIf { it.isNotBlank() }, if (rootsOnly && parentReplyId.isNullOrBlank()) true else null)
        }.toPage()

    suspend fun createForumTopic(categoryId: String, title: String, body: String): ForumTopic =
        required { forumApi.createTopic(ForumTopicBody(categoryId, title, body)) }.toTopic()

    suspend fun updateForumTopic(id: String, title: String, body: String): ForumTopic =
        required { forumApi.updateTopic(id, ForumTopicEditBody(title, body)) }.toTopic()

    suspend fun deleteForumTopic(id: String) {
        skip { accepted(forumApi.deleteTopic(id)) }
    }

    suspend fun createForumReply(topicId: String, body: String, parentReplyId: String? = null): ForumReply =
        required { forumApi.createReply(topicId, ForumReplyBody(body, parentReplyId?.takeIf { it.isNotBlank() })) }.toReply()

    suspend fun updateForumReply(id: String, body: String): ForumReply =
        required { forumApi.updateReply(id, ForumReplyBody(body)) }.toReply()

    suspend fun deleteForumReply(id: String) {
        skip { accepted(forumApi.deleteReply(id)) }
    }

    suspend fun likeForum(targetType: String, targetId: String): ForumLikeResult =
        required { forumApi.like(ForumTargetBody(targetType, targetId)) }.toResult()

    suspend fun unlikeForum(targetType: String, targetId: String): ForumLikeResult =
        required { forumApi.unlike(ForumTargetBody(targetType, targetId)) }.toResult()

    suspend fun reportForum(targetType: String, targetId: String, reason: String, note: String) {
        skip { forumApi.report(ForumReportBody(targetType, targetId, reason, note.ifBlank { null })) }
    }

    suspend fun forumMe(page: Int = 1): ForumSelf = required { forumApi.me(page, 20) }.toSelf()

    suspend fun forumActivitySummary() = required { forumApi.activitySummary() }.toSummary()

    suspend fun forumMyTopics(page: Int) = required { forumApi.myTopics(page, 20) }.toPage()

    suspend fun forumMyComments(page: Int) = required { forumApi.myComments(page, 20) }.toPage()

    suspend fun forumDirectReplies(page: Int) = required { forumApi.directReplies(page, 20) }.toPage()

    suspend fun forumMyFollowing(page: Int) = required { forumApi.myFollowing(page, 20) }.toPage()

    suspend fun saveForumNickname(nickname: String): String =
        required { forumApi.saveNickname(ForumNicknameBody(nickname)) }.toSelf().nickname.orEmpty()

    suspend fun spiritCatalog() = required { spiritApi.spiritCatalog() }.toCatalog()

    suspend fun spiritContent(id: String) = required { spiritApi.spiritContent(id) }.toSpiritItem()

    suspend fun spiritJourney() = required { spiritApi.spiritJourney() }.toJourney()

    suspend fun refreshSpiritJourney(role: String, exclude: String): com.yonababy.app.feature.spirit.model.SpiritItem? =
        required { spiritApi.refreshSpiritJourney(role, exclude) }.toRefreshedItem()

    suspend fun birthPreparation() = required { spiritApi.birthPreparation() }.toJourney()

    suspend fun spiritThemes() = required { spiritApi.spiritThemes() }.toThemes()

    suspend fun spiritFavorites() = required { spiritApi.spiritFavorites() }.toItems()

    suspend fun spiritHistory() = required { spiritApi.spiritHistory() }.toItems()

    suspend fun addSpiritFavorite(id: String) {
        skip { spiritApi.addSpiritFavorite(id, empty) }
    }

    suspend fun removeSpiritFavorite(id: String) {
        skip { spiritApi.removeSpiritFavorite(id) }
    }

    suspend fun week(week: Int): WeekPayload =
        networkCall { pregnancyApi.week(week) }?.toPayload(week) ?: WeekPayload(week, null, "unknown", null, null)

    private fun credentials(email: String, password: String) = CredentialsBody(email.trim().lowercase(), password)

    private suspend fun <T : Any> required(block: suspend () -> T?): T =
        networkCall(block) ?: throw ApiException(null, localized("loc_networkcall_islem_tamamlanamadi"))

    private suspend fun skip(block: suspend () -> Any?) {
        networkCall(block)
    }

    private fun accepted(response: Response<Unit>) {
        if (!response.isSuccessful) throw HttpException(response)
    }
}
