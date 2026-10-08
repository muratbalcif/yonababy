package com.yonababy.app.session

import android.util.Log
import com.yonababy.app.BuildConfig
import com.yonababy.app.feature.couple.model.CoupleInviteResult
import com.yonababy.app.feature.couple.model.CouplePreview
import com.yonababy.app.feature.couple.model.CoupleSpace
import com.yonababy.app.feature.couple.model.CoupleStatus
import com.yonababy.app.feature.reminder.model.ReminderPlan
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
import com.yonababy.app.feature.notification.model.isFcmRegistrationToken
import com.yonababy.app.api.ApiException
import com.yonababy.app.api.AuthSession
import com.yonababy.app.api.DeletionGlance
import com.yonababy.app.api.UserGlance
import com.yonababy.app.api.YonababyApi
import com.yonababy.app.feature.daily.model.DailyItem
import com.yonababy.app.feature.daily.model.DailyNotificationPref
import com.yonababy.app.feature.daily.model.DailyPage
import com.yonababy.app.feature.spirit.model.SpiritCatalog
import com.yonababy.app.feature.spirit.model.SpiritItem
import com.yonababy.app.feature.spirit.model.SpiritJourney
import com.yonababy.app.feature.spirit.model.SpiritTheme
import com.yonababy.app.feature.pregnancy.model.ContentPreferences
import com.yonababy.app.feature.pregnancy.model.PregnancySnapshot
import com.yonababy.app.feature.pregnancy.model.WeekContent
import com.yonababy.app.feature.pregnancy.model.WeekPayload
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SessionRepository @Inject constructor(
    private val tokens: TokenStore,
    private val api: YonababyApi,
    private val cache: LocalCache,
) {
    private val refreshMutex = Mutex()
    var userId: String = ""
        private set

    fun hasSession(): Boolean = tokens.read() != null

    suspend fun continueAsGuest(): AuthSession = store(withContext(Dispatchers.IO) { api.guest() })

    suspend fun login(email: String, password: String): AuthSession =
        store(withContext(Dispatchers.IO) { api.login(email, password) })

    suspend fun register(email: String, password: String, displayName: String): AuthSession =
        store(withContext(Dispatchers.IO) { api.register(email, password, displayName) })

    suspend fun upgrade(email: String, password: String, displayName: String): AuthSession =
        store(authorized { api.upgradeGuest(it, email, password, displayName) })

    suspend fun passwordReset(email: String): Pair<Int, String> = withContext(Dispatchers.IO) { api.passwordReset(email) }

    suspend fun me(): UserGlance = authorized { api.me(it) }

    suspend fun pregnancy(): PregnancySnapshot? = authorized { api.pregnancy(it) }

    suspend fun savePregnancy(kind: String, date: String): PregnancySnapshot =
        authorized { api.savePregnancy(it, kind, date) }

    suspend fun saveBabyName(name: String): PregnancySnapshot = authorized { api.saveBabyName(it, name) }

    suspend fun babyNameTraits() = authorized { api.babyNameTraits(it) }

    suspend fun babyNames(seed: String, gender: String, traits: List<String>, cursor: String?) =
        authorized { api.babyNames(it, seed, gender, traits, cursor) }

    suspend fun favoriteBabyName(id: String, favorite: Boolean) = authorized { api.favoriteBabyName(it, id, favorite) }

    suspend fun preferences(): ContentPreferences = authorized { api.preferences(it) }

    suspend fun savePreferences(preferences: ContentPreferences): ContentPreferences =
        authorized { api.savePreferences(it, preferences) }

    suspend fun closePregnancy() {
        authorized { api.closePregnancy(it) }
        cache.clearOnboarding(userId)
    }

    suspend fun updateProfile(displayName: String): UserGlance = authorized { api.updateProfile(it, displayName) }

    suspend fun requestDeletion(): DeletionGlance = authorized { api.requestDeletion(it) }

    suspend fun cancelDeletion(): DeletionGlance = authorized { api.cancelDeletion(it) }

    suspend fun week(week: Int): WeekPayload = authorized { api.week(it, week) }

    suspend fun spiritCatalog(): SpiritCatalog = authorized { api.spiritCatalog(it) }

    suspend fun spiritContent(id: String): SpiritItem? = authorized { api.spiritContent(it, id) }

    suspend fun spiritJourney(): SpiritJourney = authorized { api.spiritJourney(it) }

    suspend fun spiritJourneyCached(): SpiritJourney {
        val today = LocalDate.now(ZoneId.of("Europe/Istanbul")).toString()
        val id = userId
        if (id.isNotBlank()) {
            val cached = withContext(Dispatchers.IO) {
                runCatching { cache.readSpiritJourney(id, today) }.getOrNull()
            }
            if (cached != null) {
                spiritCacheLog("SpiritJourney cache HIT: $today")
                return cached
            }
            spiritCacheLog("SpiritJourney cache MISS: $today")
        }
        val journey = spiritJourney()
        if (id.isNotBlank()) {
            val date = journey.date.ifBlank { today }
            val stored = if (journey.date.isBlank()) journey.copy(date = date) else journey
            withContext(Dispatchers.IO) {
                runCatching { cache.saveSpiritJourney(id, date, stored) }
            }
            spiritCacheLog("SpiritJourney API loaded: $date")
        }
        return journey
    }

    suspend fun refreshSpiritJourney(role: String, exclude: String): SpiritItem? =
        authorized { api.refreshSpiritJourney(it, role, exclude) }

    suspend fun journeyDone(date: String): Set<String> {
        val id = userId
        if (id.isBlank() || date.isBlank()) {
            return emptySet()
        }
        return withContext(Dispatchers.IO) { cache.readJourneyDone(id, date) }
    }

    suspend fun storeJourneyDone(date: String, done: Set<String>) {
        val id = userId
        if (id.isBlank() || date.isBlank()) {
            return
        }
        withContext(Dispatchers.IO) { cache.writeJourneyDone(id, date, done) }
    }

    suspend fun storeSpiritJourney(journey: SpiritJourney) {
        val id = userId
        val date = journey.date
        if (id.isBlank() || date.isBlank()) {
            return
        }
        withContext(Dispatchers.IO) {
            runCatching { cache.saveSpiritJourney(id, date, journey) }
        }
    }

    suspend fun birthPreparation(): com.yonababy.app.feature.spirit.model.SpiritJourney = authorized { api.birthPreparation(it) }

    suspend fun spiritThemes(): List<SpiritTheme> = authorized { api.spiritThemes(it) }

    suspend fun spiritFavorites(): List<SpiritItem> = authorized { api.spiritFavorites(it) }

    suspend fun spiritHistory(): List<SpiritItem> = authorized { api.spiritHistory(it) }

    suspend fun addSpiritFavorite(id: String) = authorized { api.addSpiritFavorite(it, id) }

    suspend fun removeSpiritFavorite(id: String) = authorized { api.removeSpiritFavorite(it, id) }

    suspend fun daily(): DailyPage = authorized { api.daily(it) }

    suspend fun dailyNotice(): DailyPage = authorized { api.dailyNotice(it) }

    suspend fun dailyById(id: String): DailyItem? = authorized { api.dailyById(it, id) }

    suspend fun dailyCategories(): Map<String, Boolean> = authorized { api.dailyCategories(it) }

    suspend fun saveDailyCategories(categories: Map<String, Boolean>): Map<String, Boolean> =
        authorized { api.saveDailyCategories(it, categories) }

    suspend fun dailyNotification(): DailyNotificationPref = authorized { api.dailyNotification(it) }

    suspend fun saveDailyNotification(enabled: Boolean, time: String?): DailyNotificationPref =
        authorized { api.saveDailyNotification(it, enabled, time) }

    suspend fun notificationTypes(): Map<String, Boolean> = authorized { api.notificationTypes(it) }

    suspend fun saveNotificationTypes(pushEnabled: Boolean?, types: Map<String, Boolean>?): Map<String, Boolean> =
        authorized { api.saveNotificationTypes(it, pushEnabled, types) }

    fun hiddenNoticeIds(): Set<String> = cache.readHiddenNotices(userId)

    fun hideNotices(ids: Collection<String>) {
        if (userId.isBlank()) {
            return
        }
        cache.writeHiddenNotices(userId, cache.readHiddenNotices(userId) + ids.filter { it.isNotBlank() })
    }

    suspend fun notifications(unread: Boolean): List<com.yonababy.app.feature.notification.model.InboxNote> =
        authorized { api.notifications(it, unread) }

    suspend fun unreadNotificationCount(): Int = authorized { api.unreadNotificationCount(it) }

    suspend fun readNotification(id: String) = authorized { api.readNotification(it, id) }

    suspend fun readAllNotifications() = authorized { api.readAllNotifications(it) }

    fun storePushToken(token: String) {
        cache.savePushToken(token)
    }

    fun noticeChoice(): String? = cache.readNoticeChoice(userId)

    fun saveNoticeChoice(choice: String) {
        cache.saveNoticeChoice(userId, choice)
    }

    suspend fun registerStoredPushToken(fresh: String? = null): Boolean {
        val token = (fresh ?: cache.readPushToken())?.trim()?.takeIf { isFcmRegistrationToken(it) } ?: return false
        if (!hasSession()) {
            return false
        }
        cache.savePushToken(token)
        val id = authorized { api.registerDevice(it, cache.readInstallationId(), token) }
        if (id.isNullOrBlank()) {
            return false
        }
        cache.savePushDeviceId(id)
        return true
    }

    suspend fun removeStoredPushDevice() {
        val id = cache.readPushDeviceId() ?: return
        val access = tokens.read()?.accessToken ?: return
        withContext(Dispatchers.IO) { api.removeDevice(access, id) }
        cache.clearPushDeviceId()
    }

    suspend fun journal(page: Int): JournalPage = authorized { api.journal(it, page) }

    suspend fun createJournal(body: com.yonababy.app.feature.journal.model.JournalWrite): JournalEntry = authorized { api.createJournal(it, body) }

    suspend fun updateJournal(id: String, body: com.yonababy.app.feature.journal.model.JournalWrite): JournalEntry = authorized { api.updateJournal(it, id, body) }

    suspend fun deleteJournal(id: String) = authorized { api.deleteJournal(it, id) }

    suspend fun reminders(): List<ReminderPlan> = authorized { api.reminders(it) }

    suspend fun createReminder(body: com.yonababy.app.feature.reminder.model.ReminderWrite): ReminderPlan = authorized { api.createReminder(it, body) }

    suspend fun updateReminder(id: String, body: com.yonababy.app.feature.reminder.model.ReminderWrite): ReminderPlan = authorized { api.updateReminder(it, id, body) }

    suspend fun deleteReminder(id: String) = authorized { api.deleteReminder(it, id) }

    suspend fun coupleStatus(): CoupleStatus = authorized { api.coupleStatus(it) }

    suspend fun coupleInvite(email: String, message: String): CoupleInviteResult =
        authorized { api.coupleInvite(it, email, message) }

    suspend fun couplePreview(token: String): CouplePreview = authorized { api.couplePreview(it, token) }

    suspend fun coupleAccept(id: String, token: String) = authorized { api.coupleAccept(it, id, token) }

    suspend fun coupleDecline(id: String, token: String) = authorized { api.coupleDecline(it, id, token) }

    suspend fun coupleRevoke(id: String) = authorized { api.coupleRevoke(it, id) }

    suspend fun coupleEnd() = authorized { api.coupleEnd(it) }

    suspend fun coupleLeave() = authorized { api.coupleLeave(it) }

    suspend fun coupleSpace(): CoupleSpace = authorized { api.coupleSpace(it) }

    suspend fun coupleMemory(body: String) = authorized { api.coupleMemory(it, body) }

    suspend fun coupleDeleteMemory(id: String) = authorized { api.coupleDeleteMemory(it, id) }

    suspend fun coupleReminder(body: com.yonababy.app.feature.couple.model.CoupleReminderWrite) = authorized { api.coupleReminder(it, body) }

    suspend fun forumCategories(): ForumCatalog = authorized { api.forumCategories(it) }

    suspend fun forumTopics(categoryId: String?, page: Int, sort: String? = null, query: String? = null): ForumTopicPage =
        authorized { api.forumTopics(it, categoryId, page, sort, query) }

    suspend fun followForumTopic(id: String): Boolean = authorized { api.followForumTopic(it, id) }

    suspend fun unfollowForumTopic(id: String): Boolean = authorized { api.unfollowForumTopic(it, id) }

    suspend fun forumFollowing(page: Int, query: String): ForumTopicPage =
        authorized { api.forumFollowing(it, page, query.takeIf { it.isNotBlank() }) }

    suspend fun forumTopic(id: String): ForumTopicDetail = authorized { api.forumTopic(it, id) }

    suspend fun forumReplies(topicId: String, page: Int): ForumReplyPage = authorized { api.forumReplies(it, topicId, page) }

    suspend fun createForumTopic(categoryId: String, title: String, body: String): ForumTopic =
        authorized { api.createForumTopic(it, categoryId, title, body) }

    suspend fun updateForumTopic(id: String, title: String, body: String): ForumTopic =
        authorized { api.updateForumTopic(it, id, title, body) }

    suspend fun deleteForumTopic(id: String) = authorized { api.deleteForumTopic(it, id) }

    suspend fun createForumReply(topicId: String, body: String): ForumReply = authorized { api.createForumReply(it, topicId, body) }

    suspend fun updateForumReply(id: String, body: String): ForumReply = authorized { api.updateForumReply(it, id, body) }

    suspend fun deleteForumReply(id: String) = authorized { api.deleteForumReply(it, id) }

    suspend fun likeForum(targetType: String, targetId: String, liked: Boolean): ForumLikeResult =
        authorized { if (liked) api.unlikeForum(it, targetType, targetId) else api.likeForum(it, targetType, targetId) }

    suspend fun reportForum(targetType: String, targetId: String, reason: String, note: String) =
        authorized { api.reportForum(it, targetType, targetId, reason, note) }

    suspend fun forumMe(): ForumSelf = authorized { token ->
        val topics = linkedMapOf<String, com.yonababy.app.feature.forum.model.ForumTopic>()
        val replies = linkedMapOf<String, com.yonababy.app.feature.forum.model.ForumReply>()
        var nickname: String? = null
        var page = 1
        while (page <= 10) {
            val part = api.forumMe(token, page)
            nickname = part.nickname
            val topicCount = topics.size
            val replyCount = replies.size
            part.topics.forEach { topics[it.id] = it }
            part.replies.forEach { replies[it.id] = it }
            val topicsDone = part.topics.size < 20
            val repliesDone = part.replies.size < 20
            if ((topicsDone && repliesDone) || (topics.size == topicCount && replies.size == replyCount)) break
            page += 1
        }
        ForumSelf(nickname, topics.values.toList(), replies.values.toList())
    }

    suspend fun saveForumNickname(nickname: String): String = authorized { api.saveForumNickname(it, nickname) }

    fun remember(user: UserGlance) {
        if (user.userId.isNotBlank()) {
            userId = user.userId
        }
    }

    fun saveOnboarding(pregnancy: PregnancySnapshot, preferences: ContentPreferences) {
        if (userId.isNotBlank()) {
            cache.saveOnboarding(userId, pregnancy, preferences)
        }
    }

    fun readOnboarding(): Pair<PregnancySnapshot, ContentPreferences>? =
        if (userId.isBlank()) null else cache.readOnboarding(userId)

    fun saveWeek(week: Int, content: WeekContent) {
        if (userId.isNotBlank()) {
            cache.saveWeek(userId, week, content)
        }
    }

    fun readWeek(week: Int): WeekContent? = if (userId.isBlank()) null else cache.readWeek(userId, week)

    fun clearWeek(week: Int) {
        if (userId.isNotBlank()) {
            cache.clearWeek(userId, week)
        }
    }

    suspend fun logout() {
        val refresh = tokens.read()?.refreshToken
        val id = userId
        try {
            removeStoredPushDevice()
        } catch (_: Exception) {
        }
        try {
            if (refresh != null) {
                withContext(Dispatchers.IO) { api.logout(refresh) }
            }
        } finally {
            cache.clearUser(id)
            tokens.clear()
            userId = ""
        }
    }

    suspend fun changePassword(currentPassword: String, password: String): AuthSession {
        val stored = tokens.read() ?: throw ApiException(401, "Oturum yenilenemedi.")
        val access = stored.accessToken ?: refresh(stored.refreshToken)
        return try {
            store(withContext(Dispatchers.IO) { api.changePassword(access, currentPassword, password) })
        } catch (error: ApiException) {
            if (error.status != 401 || error.message == "Mevcut parola hatalı.") {
                throw error
            }
            val renewed = refresh(tokens.read()?.refreshToken ?: stored.refreshToken)
            store(withContext(Dispatchers.IO) { api.changePassword(renewed, currentPassword, password) })
        }
    }

    fun clear() {
        cache.clearUser(userId)
        tokens.clear()
        userId = ""
    }

    private fun spiritCacheLog(message: String) {
        if (BuildConfig.DEBUG) {
            Log.d("SpiritJourney", message)
        }
    }

    private suspend fun <T> authorized(block: (String) -> T): T {
        val stored = tokens.read() ?: throw ApiException(401, "Oturum yenilenemedi.")
        val access = stored.accessToken ?: refresh(stored.refreshToken)
        return try {
            withContext(Dispatchers.IO) { block(access) }
        } catch (error: ApiException) {
            if (error.status != 401) {
                throw error
            }
            val renewed = refresh(tokens.read()?.refreshToken ?: stored.refreshToken)
            withContext(Dispatchers.IO) { block(renewed) }
        }
    }

    private fun store(session: AuthSession): AuthSession {
        tokens.save(session.accessToken, session.refreshToken)
        userId = session.userId
        return session
    }

    private suspend fun refresh(refreshToken: String): String = refreshMutex.withLock {
        val current = tokens.read()
        if (current != null && current.refreshToken != refreshToken && !current.accessToken.isNullOrBlank()) {
            return@withLock current.accessToken
        }
        try {
            val session = withContext(Dispatchers.IO) { api.refresh(refreshToken) }
            tokens.save(session.accessToken, session.refreshToken)
            session.accessToken
        } catch (error: ApiException) {
            if (error.status == 401) {
                cache.clearUser(userId)
                tokens.clear()
                userId = ""
            }
            throw error
        }
    }
}
