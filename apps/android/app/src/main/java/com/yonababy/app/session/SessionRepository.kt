package com.yonababy.app.session

import com.yonababy.app.feature.couple.model.CoupleInviteResult
import com.yonababy.app.feature.couple.model.CouplePreview
import com.yonababy.app.feature.couple.model.CoupleSpace
import com.yonababy.app.feature.couple.model.CoupleStatus
import com.yonababy.app.feature.reminder.model.ReminderPlan
import com.yonababy.app.feature.journal.model.JournalEntry
import com.yonababy.app.feature.journal.model.JournalPage
import com.yonababy.app.feature.notification.model.isFcmRegistrationToken
import com.yonababy.app.api.ApiException
import com.yonababy.app.api.AuthSession
import com.yonababy.app.api.DeletionGlance
import com.yonababy.app.api.UserGlance
import com.yonababy.app.api.YonababyApi
import com.yonababy.app.logging.AppLogger
import com.yonababy.app.logging.LogTags
import com.yonababy.app.network.SessionEvents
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
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SessionRepository @Inject constructor(
    private val tokens: TokenStore,
    private val api: YonababyApi,
    private val cache: LocalCache,
    private val logger: AppLogger,
    private val events: SessionEvents,
) {
    var userId: String = ""
        private set

    init {
        events.onExpired = {
            cache.clearUser(userId)
            userId = ""
        }
    }

    fun hasSession(): Boolean = tokens.read() != null

    suspend fun continueAsGuest(): AuthSession = store(withContext(Dispatchers.IO) { api.guest() })

    suspend fun login(email: String, password: String): AuthSession =
        store(withContext(Dispatchers.IO) { api.login(email, password) })

    suspend fun register(email: String, password: String, displayName: String): AuthSession =
        store(withContext(Dispatchers.IO) { api.register(email, password, displayName) })

    suspend fun upgrade(email: String, password: String, displayName: String): AuthSession =
        store(authorized { api.upgradeGuest(email, password, displayName) })

    suspend fun passwordReset(email: String): Pair<Int, String> = withContext(Dispatchers.IO) { api.passwordReset(email) }

    suspend fun me(): UserGlance = authorized { api.me() }

    suspend fun pregnancy(): PregnancySnapshot? = authorized { api.pregnancy() }

    suspend fun savePregnancy(kind: String, date: String): PregnancySnapshot =
        authorized { api.savePregnancy(kind, date) }

    suspend fun saveBabyName(name: String): PregnancySnapshot = authorized { api.saveBabyName(name) }

    suspend fun babyNameTraits() = authorized { api.babyNameTraits() }

    suspend fun babyNames(seed: String, gender: String, traits: List<String>, cursor: String?) =
        authorized { api.babyNames(seed, gender, traits, cursor) }

    suspend fun favoriteBabyName(id: String, favorite: Boolean) = authorized { api.favoriteBabyName(id, favorite) }

    suspend fun preferences(): ContentPreferences = authorized { api.preferences() }

    suspend fun savePreferences(preferences: ContentPreferences): ContentPreferences =
        authorized { api.savePreferences(preferences) }

    suspend fun closePregnancy() {
        authorized { api.closePregnancy() }
        cache.clearOnboarding(userId)
    }

    suspend fun updateProfile(displayName: String): UserGlance = authorized { api.updateProfile(displayName) }

    suspend fun requestDeletion(): DeletionGlance = authorized { api.requestDeletion() }

    suspend fun cancelDeletion(): DeletionGlance = authorized { api.cancelDeletion() }

    suspend fun week(week: Int): WeekPayload = authorized { api.week(week) }

    suspend fun spiritCatalog(): SpiritCatalog = authorized { api.spiritCatalog() }

    suspend fun spiritContent(id: String): SpiritItem? = authorized { api.spiritContent(id) }

    suspend fun spiritJourney(): SpiritJourney = authorized { api.spiritJourney() }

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
        authorized { api.refreshSpiritJourney(role, exclude) }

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

    suspend fun birthPreparation(): com.yonababy.app.feature.spirit.model.SpiritJourney = authorized { api.birthPreparation() }

    suspend fun spiritThemes(): List<SpiritTheme> = authorized { api.spiritThemes() }

    suspend fun spiritFavorites(): List<SpiritItem> = authorized { api.spiritFavorites() }

    suspend fun spiritHistory(): List<SpiritItem> = authorized { api.spiritHistory() }

    suspend fun addSpiritFavorite(id: String) = authorized { api.addSpiritFavorite(id) }

    suspend fun removeSpiritFavorite(id: String) = authorized { api.removeSpiritFavorite(id) }

    suspend fun daily(): DailyPage = authorized { api.daily() }

    suspend fun dailyNotice(): DailyPage = authorized { api.dailyNotice() }

    suspend fun dailyById(id: String): DailyItem? = authorized { api.dailyById(id) }

    suspend fun dailyCategories(): Map<String, Boolean> = authorized { api.dailyCategories() }

    suspend fun saveDailyCategories(categories: Map<String, Boolean>): Map<String, Boolean> =
        authorized { api.saveDailyCategories(categories) }

    suspend fun dailyNotification(): DailyNotificationPref = authorized { api.dailyNotification() }

    suspend fun saveDailyNotification(enabled: Boolean, time: String?): DailyNotificationPref =
        authorized { api.saveDailyNotification(enabled, time) }

    suspend fun notificationTypes(): Map<String, Boolean> = authorized { api.notificationTypes() }

    suspend fun saveNotificationTypes(pushEnabled: Boolean?, types: Map<String, Boolean>?): Map<String, Boolean> =
        authorized { api.saveNotificationTypes(pushEnabled, types) }

    fun hiddenNoticeIds(): Set<String> = cache.readHiddenNotices(userId)

    fun hideNotices(ids: Collection<String>) {
        if (userId.isBlank()) {
            return
        }
        cache.writeHiddenNotices(userId, cache.readHiddenNotices(userId) + ids.filter { it.isNotBlank() })
    }

    suspend fun notifications(unread: Boolean): List<com.yonababy.app.feature.notification.model.InboxNote> =
        authorized { api.notifications(unread) }

    suspend fun unreadNotificationCount(): Int = authorized { api.unreadNotificationCount() }

    suspend fun readNotification(id: String) = authorized { api.readNotification(id) }

    suspend fun readAllNotifications() = authorized { api.readAllNotifications() }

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
        val id = authorized { api.registerDevice(cache.readInstallationId(), token) }
        if (id.isNullOrBlank()) {
            return false
        }
        cache.savePushDeviceId(id)
        return true
    }

    suspend fun removeStoredPushDevice() {
        val id = cache.readPushDeviceId() ?: return
        val access = tokens.read()?.accessToken ?: return
        withContext(Dispatchers.IO) { api.removeDevice(id) }
        cache.clearPushDeviceId()
    }

    suspend fun journal(page: Int): JournalPage = authorized { api.journal(page) }

    suspend fun createJournal(body: com.yonababy.app.feature.journal.model.JournalWrite): JournalEntry = authorized { api.createJournal(body) }

    suspend fun updateJournal(id: String, body: com.yonababy.app.feature.journal.model.JournalWrite): JournalEntry = authorized { api.updateJournal(id, body) }

    suspend fun deleteJournal(id: String) = authorized { api.deleteJournal(id) }

    suspend fun reminders(): List<ReminderPlan> = authorized { api.reminders() }

    suspend fun createReminder(body: com.yonababy.app.feature.reminder.model.ReminderWrite): ReminderPlan = authorized { api.createReminder(body) }

    suspend fun updateReminder(id: String, body: com.yonababy.app.feature.reminder.model.ReminderWrite): ReminderPlan = authorized { api.updateReminder(id, body) }

    suspend fun deleteReminder(id: String) = authorized { api.deleteReminder(id) }

    suspend fun coupleStatus(): CoupleStatus = authorized { api.coupleStatus() }

    suspend fun coupleInvite(email: String, message: String): CoupleInviteResult =
        authorized { api.coupleInvite(email, message) }

    suspend fun couplePreview(token: String): CouplePreview = authorized { api.couplePreview(token) }

    suspend fun coupleAccept(id: String, token: String) = authorized { api.coupleAccept(id, token) }

    suspend fun coupleDecline(id: String, token: String) = authorized { api.coupleDecline(id, token) }

    suspend fun coupleRevoke(id: String) = authorized { api.coupleRevoke(id) }

    suspend fun coupleEnd() = authorized { api.coupleEnd() }

    suspend fun coupleLeave() = authorized { api.coupleLeave() }

    suspend fun coupleSpace(): CoupleSpace = authorized { api.coupleSpace() }

    suspend fun coupleMemory(body: String) = authorized { api.coupleMemory(body) }

    suspend fun coupleDeleteMemory(id: String) = authorized { api.coupleDeleteMemory(id) }

    suspend fun coupleReminder(body: com.yonababy.app.feature.couple.model.CoupleReminderWrite) = authorized { api.coupleReminder(body) }

    suspend fun <T> withAccess(block: suspend () -> T): T = authorized(block)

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
        if (tokens.read() == null) throw ApiException(401, "Oturum yenilenemedi.")
        return store(withContext(Dispatchers.IO) { api.changePassword(currentPassword, password) })
    }

    fun clear() {
        cache.clearUser(userId)
        tokens.clear()
        userId = ""
    }

    private fun spiritCacheLog(message: String) {
        logger.debug(LogTags.SPIRIT, message)
    }

    private suspend fun <T> authorized(block: suspend () -> T): T {
        if (tokens.read() == null) throw ApiException(401, "Oturum yenilenemedi.")
        return withContext(Dispatchers.IO) { block() }
    }

    private fun store(session: AuthSession): AuthSession {
        tokens.save(session.accessToken, session.refreshToken)
        userId = session.userId
        return session
    }
}
