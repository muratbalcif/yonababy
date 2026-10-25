package com.yonababy.app.session

import com.yonababy.core.watchface.localization.localized

import com.yonababy.app.api.ApiException
import com.yonababy.app.api.AuthSession
import com.yonababy.app.api.UserGlance
import com.yonababy.app.feature.auth.domain.repository.AuthRepository
import com.yonababy.app.feature.auth.model.CredentialGateway
import com.yonababy.app.feature.notification.data.DeviceLogout
import com.yonababy.app.logging.CrashSignals
import com.yonababy.app.network.SessionEvents
import com.yonababy.app.feature.watch.DhikrSync
import com.yonababy.app.feature.watch.NoDhikrSync
import com.yonababy.core.watchface.NoOpWatchFaceRelay
import com.yonababy.core.watchface.WatchFaceBook
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext

@Singleton
class SessionManager @Inject constructor(
    private val tokens: TokenStore,
    private val auth: AuthRepository,
    private val cache: SessionCache,
    private val events: SessionEvents,
    private val devices: DeviceLogout,
    private val credentials: CredentialGateway = CredentialGateway.Unavailable,
    private val watch: WatchFaceBook = WatchFaceBook(NoOpWatchFaceRelay()),
    private val dhikr: DhikrSync = NoDhikrSync,
) {
    private val stateFlow = MutableStateFlow(initialState())
    val state: StateFlow<SessionState> = stateFlow
    private val voluntary = AtomicBoolean(false)
    private var closedUserId = ""

    init {
        events.onExpired = { expire() }
    }

    fun hasSession(): Boolean = tokens.read() != null

    private fun wipeWatch() {
        watch.clear()
        dhikr.clear()
    }

    fun userId(): String = when (val current = stateFlow.value) {
        is SessionState.Guest -> current.userId
        is SessionState.Authenticated -> current.userId
        is SessionState.SignedIn -> current.userId
        SessionState.LoggedOut -> ""
    }

    fun remember(user: UserGlance) {
        if (user.userId.isBlank()) {
            return
        }
        stateFlow.value = when {
            user.status == "guest" -> SessionState.Guest(user.userId)
            user.status.isBlank() && stateFlow.value is SessionState.Guest -> SessionState.Guest(user.userId)
            else -> SessionState.Authenticated(user.userId)
        }
        CrashSignals.bindUser(user.userId)
    }

    suspend fun continueAsGuest(): AuthSession = accept(auth.continueAsGuest())

    suspend fun login(email: String, password: String): AuthSession = accept(auth.login(email, password))

    suspend fun register(email: String, password: String, displayName: String): AuthSession =
        accept(auth.register(email, password, displayName))

    suspend fun exchangeIdentity(idToken: String, displayName: String?): AuthSession =
        accept(auth.exchangeIdentity(idToken, displayName))

    suspend fun upgradeIdentity(idToken: String, displayName: String): AuthSession {
        if (!hasSession()) {
            throw ApiException(401, localized("loc_appviewmodel_oturum_yenilenemedi"))
        }
        return accept(auth.upgradeIdentity(idToken, displayName))
    }

    suspend fun linkIdentity(idToken: String): AuthSession {
        if (!hasSession()) {
            throw ApiException(401, localized("loc_appviewmodel_oturum_yenilenemedi"))
        }
        return accept(auth.linkIdentity(idToken))
    }

    suspend fun upgrade(email: String, password: String, displayName: String): AuthSession {
        if (!hasSession()) {
            throw ApiException(401, localized("loc_appviewmodel_oturum_yenilenemedi"))
        }
        return accept(auth.upgrade(email, password, displayName))
    }

    suspend fun changePassword(currentPassword: String, password: String): AuthSession {
        if (!hasSession()) {
            throw ApiException(401, localized("loc_appviewmodel_oturum_yenilenemedi"))
        }
        return accept(auth.changePassword(currentPassword, password))
    }

    fun markEntered() {
        cache.markEntered()
    }

    fun hasEntered(): Boolean = cache.hasEntered()

    fun consumeVoluntary(): Boolean = voluntary.getAndSet(false)

    suspend fun logout() {
        voluntary.set(true)
        val refresh = tokens.read()?.refreshToken
        val id = userId()
        try {
            devices.remove()
        } catch (_: Exception) {
        }
        try {
            if (refresh != null) {
                auth.logout(refresh)
            }
        } catch (_: Exception) {
        } finally {
            runCatching { credentials.signOut() }
            wipeWatch()
            cache.sealSession(id)
            closedUserId = id
            tokens.clear()
            CrashSignals.reporter.clearUserId()
            val open = stateFlow.value !is SessionState.LoggedOut
            stateFlow.value = SessionState.LoggedOut
            if (!open) {
                voluntary.set(false)
            }
        }
    }

    fun clear() {
        runCatching { credentials.signOut() }
        wipeWatch()
        cache.clearUser(userId())
        tokens.clear()
        CrashSignals.reporter.clearUserId()
        stateFlow.value = SessionState.LoggedOut
    }

    suspend fun <T> requireSession(block: suspend () -> T): T {
        if (tokens.read() == null) {
            throw ApiException(401, localized("loc_appviewmodel_oturum_yenilenemedi"))
        }
        return withContext(Dispatchers.IO) { block() }
    }

    private fun accept(session: AuthSession): AuthSession {
        val previous = userId().ifBlank { closedUserId }
        if (previous.isNotBlank() && previous != session.userId) {
            cache.clearUser(previous)
            wipeWatch()
        }
        closedUserId = ""
        cache.markEntered()
        tokens.save(session.accessToken, session.refreshToken)
        stateFlow.value = if (session.status == "guest") {
            SessionState.Guest(session.userId)
        } else {
            SessionState.Authenticated(session.userId)
        }
        CrashSignals.bindUser(session.userId)
        return session
    }

    private fun expire() {
        runCatching { credentials.signOut() }
        wipeWatch()
        cache.clearUser(userId())
        tokens.clear()
        CrashSignals.reporter.clearUserId()
        stateFlow.value = SessionState.LoggedOut
    }

    private fun initialState(): SessionState =
        if (tokens.read() != null) SessionState.SignedIn("") else SessionState.LoggedOut
}
