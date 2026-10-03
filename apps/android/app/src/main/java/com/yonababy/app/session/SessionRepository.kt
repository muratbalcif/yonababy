package com.yonababy.app.session

import com.yonababy.app.journal.JournalEntry
import com.yonababy.app.journal.JournalPage
import com.yonababy.app.api.ApiException
import com.yonababy.app.api.AuthSession
import com.yonababy.app.api.DeletionGlance
import com.yonababy.app.api.UserGlance
import com.yonababy.app.api.YonababyApi
import com.yonababy.app.daily.DailyItem
import com.yonababy.app.daily.DailyNotificationPref
import com.yonababy.app.daily.DailyPage
import com.yonababy.app.spirit.SpiritCatalog
import com.yonababy.app.spirit.SpiritItem
import com.yonababy.app.week.ContentPreferences
import com.yonababy.app.week.PregnancySnapshot
import com.yonababy.app.week.WeekContent
import com.yonababy.app.week.WeekPayload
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

    suspend fun register(email: String, password: String): AuthSession =
        store(withContext(Dispatchers.IO) { api.register(email, password) })

    suspend fun upgrade(email: String, password: String): AuthSession =
        store(authorized { api.upgradeGuest(it, email, password) })

    suspend fun passwordReset(email: String): Pair<Int, String> = withContext(Dispatchers.IO) { api.passwordReset(email) }

    suspend fun me(): UserGlance = authorized { api.me(it) }

    suspend fun pregnancy(): PregnancySnapshot? = authorized { api.pregnancy(it) }

    suspend fun savePregnancy(kind: String, date: String): PregnancySnapshot =
        authorized { api.savePregnancy(it, kind, date) }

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

    suspend fun journal(page: Int): JournalPage = authorized { api.journal(it, page) }

    suspend fun createJournal(body: String): JournalEntry = authorized { api.createJournal(it, body) }

    suspend fun updateJournal(id: String, body: String): JournalEntry = authorized { api.updateJournal(it, id, body) }

    suspend fun deleteJournal(id: String) = authorized { api.deleteJournal(it, id) }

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
        if (refresh != null) {
            withContext(Dispatchers.IO) { api.logout(refresh) }
        }
        tokens.clear()
    }

    fun clear() {
        tokens.clear()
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
        val session = withContext(Dispatchers.IO) { api.refresh(refreshToken) }
        tokens.save(session.accessToken, session.refreshToken)
        session.accessToken
    }
}
