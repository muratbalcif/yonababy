package com.yonababy.app.feature.auth.presentation

import com.yonababy.app.api.ApiException
import com.yonababy.app.api.AuthSession
import com.yonababy.app.feature.auth.domain.repository.AuthRepository
import com.yonababy.app.feature.auth.model.CredentialGateway
import com.yonababy.app.feature.auth.model.CredentialProof
import com.yonababy.app.feature.auth.model.GoogleSignResult
import com.yonababy.app.feature.notification.data.DeviceLogout
import com.yonababy.app.network.SessionEvents
import com.yonababy.app.session.SessionCache
import com.yonababy.app.session.SessionManager
import com.yonababy.app.session.StoredTokens
import com.yonababy.app.session.TokenStore
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CredentialFlowsTest {
    @Test
    fun failedLinkDoesNotClaimSuccessOrTrustTheClientFlag() = runBlocking {
        val auth = FlowAuth()
        auth.exchangeError = ApiException(409, "Bu e-posta mevcut bir hesapla otomatik birleştirilmedi.", "google_account_not_linked")
        auth.linkError = ApiException(409, "Hesaplar birleştirilmedi.", "link_rejected")
        val gateway = FlowGateway(CredentialProof.Token("firebase-token-123456", "ada@b.co", false, true))
        val outcome = flows(auth, gateway).emailLogin("ada@b.co", "guvenliParola12")
        val session = outcome as EmailOutcome.Session
        assertEquals("legacy", session.session.accessToken)
        assertEquals(1, auth.links)
        assertFalse(session.notice == "Hesap bağlandı.")
    }

    @Test
    fun wrongPasswordDoesNotExchangeOrLink() = runBlocking {
        val auth = FlowAuth()
        auth.loginError = ApiException(401, "E-posta veya parola hatalı.")
        val gateway = FlowGateway(CredentialProof.Rejected)
        val error = runCatching { flows(auth, gateway).emailLogin("ada@b.co", "yanlisParola1") }.exceptionOrNull()
        assertTrue(error is ApiException)
        assertEquals(0, auth.exchanges)
        assertEquals(0, auth.links)
    }

    @Test
    fun networkFailureStaysOnTheForm() = runBlocking {
        val auth = FlowAuth()
        val error = runCatching {
            flows(auth, FlowGateway(CredentialProof.Failed("network"))).emailLogin("ada@b.co", "guvenliParola12")
        }.exceptionOrNull()
        assertTrue(error is ApiException)
        assertEquals(null, (error as ApiException).status)
        assertEquals(0, auth.exchanges)
    }

    @Test
    fun googleCancelIsNotAFailure() = runBlocking {
        val gateway = FlowGateway(CredentialProof.Missing)
        gateway.googleResult = GoogleSignResult.Cancelled
        assertTrue(flows(FlowAuth(), gateway).google(null, false) is GoogleOutcome.Cancelled)
    }

    @Test
    fun repeatedGoogleSignInResumesTheSameSession() = runBlocking {
        val auth = FlowAuth()
        val gateway = FlowGateway(CredentialProof.Missing)
        gateway.googleResult = GoogleSignResult.Ready("firebase-token-123456", "ada@b.co", false)
        val first = flows(auth, gateway).google("Ada Yılmaz", false) as GoogleOutcome.Session
        val second = flows(auth, gateway).google(null, false) as GoogleOutcome.Session
        assertEquals(first.session.userId, second.session.userId)
        assertEquals(2, auth.exchanges)
        assertEquals(0, auth.createdUsers)
    }

    private fun flows(auth: FlowAuth, gateway: FlowGateway): CredentialFlows {
        val sessions = SessionManager(MemoryTokens(), auth, object : SessionCache {
            override fun clearUser(userId: String) = Unit
        }, SessionEvents(), DeviceLogout {})
        return CredentialFlows(sessions, gateway)
    }
}

private class MemoryTokens : TokenStore {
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

private class FlowAuth : AuthRepository {
    var exchangeError: ApiException? = null
    var linkError: ApiException? = null
    var loginError: ApiException? = null
    var exchanges = 0
    var links = 0
    var createdUsers = 0
    private val session = AuthSession("u1", "Ada", "active", "access", "refresh")

    override suspend fun continueAsGuest(): AuthSession = session.copy(status = "guest")
    override suspend fun login(email: String, password: String): AuthSession = loginError?.let { throw it } ?: session.copy(accessToken = "legacy")
    override suspend fun register(email: String, password: String, displayName: String): AuthSession = session
    override suspend fun upgrade(email: String, password: String, displayName: String): AuthSession = session
    override suspend fun exchangeIdentity(idToken: String, displayName: String?): AuthSession {
        exchanges += 1
        exchangeError?.let { throw it }
        return session
    }
    override suspend fun upgradeIdentity(idToken: String, displayName: String): AuthSession {
        createdUsers += 1
        return session
    }
    override suspend fun linkIdentity(idToken: String): AuthSession {
        links += 1
        linkError?.let { throw it }
        return session.copy(accessToken = "linked")
    }
    override suspend fun changePassword(currentPassword: String, password: String): AuthSession = session
    override suspend fun requestPasswordReset(email: String): Pair<Int, String> = 200 to "E-posta adresin kayıtlıysa sıfırlama bağlantısı gönderilir."
    override suspend fun logout(refreshToken: String) = Unit
}

private class FlowGateway(private val proof: CredentialProof) : CredentialGateway {
    var googleResult: GoogleSignResult = GoogleSignResult.Cancelled
    override suspend fun emailSignIn(email: String, password: String): CredentialProof = proof
    override suspend fun emailRegister(email: String, password: String): CredentialProof = CredentialProof.Failed("conflict")
    override suspend fun sendPasswordReset(email: String): Pair<Int, String> = 200 to "E-posta adresin kayıtlıysa sıfırlama bağlantısı gönderilir."
    override suspend fun sendEmailVerification(): Pair<Int, String> = 200 to "Doğrulama e-postası gönderildi."
    override suspend fun google(): GoogleSignResult = googleResult
    override fun signOut() = Unit
}
