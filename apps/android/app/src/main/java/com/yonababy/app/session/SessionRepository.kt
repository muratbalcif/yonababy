package com.yonababy.app.session

import com.yonababy.app.api.ApiException
import com.yonababy.app.api.AuthSession
import com.yonababy.app.api.UserGlance
import com.yonababy.app.api.YonababyApi
import com.yonababy.app.week.PregnancySnapshot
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
) {
    private val refreshMutex = Mutex()

    fun hasSession(): Boolean = tokens.read() != null

    suspend fun continueAsGuest(): AuthSession = withContext(Dispatchers.IO) {
        val session = api.guest()
        tokens.save(session.accessToken, session.refreshToken)
        session
    }

    suspend fun me(): UserGlance = authorized { api.me(it) }

    suspend fun pregnancy(): PregnancySnapshot? = authorized { api.pregnancy(it) }

    suspend fun savePregnancy(kind: String, date: String): PregnancySnapshot =
        authorized { api.savePregnancy(it, kind, date) }

    suspend fun week(week: Int): WeekPayload = authorized { api.week(it, week) }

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
