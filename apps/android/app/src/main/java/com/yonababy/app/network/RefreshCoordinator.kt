package com.yonababy.app.network

import com.yonababy.app.api.ApiException
import com.yonababy.app.api.RefreshBody
import com.yonababy.app.api.toSession
import com.yonababy.app.di.RefreshClient
import com.yonababy.app.feature.auth.data.api.AuthApi
import com.yonababy.app.session.TokenStore
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import retrofit2.HttpException
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RefreshCoordinator @Inject constructor(
    private val tokens: TokenStore,
    @param:RefreshClient private val refreshApi: AuthApi,
    private val events: SessionEvents,
) {
    private val mutex = Mutex()

    suspend fun refresh(staleAccess: String?, sessionId: String? = tokens.read()?.sessionId): String? = mutex.withLock {
        val current = tokens.read() ?: return@withLock null
        if (current.sessionId != sessionId) return@withLock null
        val latest = current.accessToken
        if (!latest.isNullOrBlank() && latest != staleAccess) {
            return@withLock latest
        }
        try {
            val session = refreshApi.refresh(RefreshBody(current.refreshToken)).toSession()
            if (tokens.rotate(current, session.accessToken, session.refreshToken)) session.accessToken else null
        } catch (error: HttpException) {
            synchronized(tokens) {
                if (error.code() == 401 && tokens.clearIfSession(current.sessionId)) {
                    events.expired()
                }
            }
            null
        } catch (_: IOException) {
            null
        } catch (_: ApiException) {
            null
        }
    }
}
