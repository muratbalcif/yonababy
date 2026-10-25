package com.yonababy.app.session

import com.yonababy.app.api.ApiException
import com.yonababy.app.api.AuthSession
import com.yonababy.app.feature.auth.domain.repository.AuthRepository
import com.yonababy.app.feature.notification.data.DeviceLogout
import com.yonababy.app.network.SessionEvents

internal class MemoryTokens : TokenStore {
    private var stored: StoredTokens? = null
    override fun read(): StoredTokens? = stored
    override fun save(accessToken: String, refreshToken: String) {
        stored = StoredTokens(accessToken, refreshToken)
    }
    override fun rotate(expected: StoredTokens, accessToken: String, refreshToken: String): Boolean = synchronized(this) {
        if (stored != expected) false else {
            stored = expected.copy(accessToken = accessToken, refreshToken = refreshToken)
            true
        }
    }
    override fun clear() {
        stored = null
    }
}

internal class MemoryCache : SessionCache {
    val cleared = mutableListOf<String>()
    val sealed = mutableListOf<String>()
    var entered = false
    override fun clearUser(userId: String) {
        cleared += userId
    }
    override fun sealSession(userId: String) {
        sealed += userId
    }
    override fun markEntered() {
        entered = true
    }
    override fun hasEntered(): Boolean = entered
}

internal class RecordingDevices : DeviceLogout {
    var removed = 0
    override suspend fun remove() {
        removed += 1
    }
}

internal class FakeAuth : AuthRepository {
    var loginError: ApiException? = null
    var loggedOut: String? = null
    var logoutError: Exception? = null
    var account = AuthSession("u1", "Ada", "active", "access", "refresh")

    override suspend fun continueAsGuest(): AuthSession = account.copy(userId = "guest-1", status = "guest", displayName = null)

    override suspend fun login(email: String, password: String): AuthSession = loginError?.let { throw it } ?: account

    override suspend fun register(email: String, password: String, displayName: String): AuthSession =
        account.copy(displayName = displayName, status = "active")

    override suspend fun upgrade(email: String, password: String, displayName: String): AuthSession =
        account.copy(userId = "guest-1", displayName = displayName, status = "active", accessToken = "upgraded")

    override suspend fun exchangeIdentity(idToken: String, displayName: String?): AuthSession = account

    override suspend fun upgradeIdentity(idToken: String, displayName: String): AuthSession =
        account.copy(displayName = displayName, status = "active")

    override suspend fun linkIdentity(idToken: String): AuthSession = account

    override suspend fun changePassword(currentPassword: String, password: String): AuthSession =
        account.copy(accessToken = "after-password")

    override suspend fun requestPasswordReset(email: String): Pair<Int, String> = 200 to "ok"

    override suspend fun logout(refreshToken: String) {
        loggedOut = refreshToken
        logoutError?.let { throw it }
    }
}

internal fun harness(): Triple<SessionManager, MemoryTokens, FakeAuth> {
    val tokens = MemoryTokens()
    val auth = FakeAuth()
    val manager = SessionManager(tokens, auth, MemoryCache(), SessionEvents(), RecordingDevices())
    return Triple(manager, tokens, auth)
}
