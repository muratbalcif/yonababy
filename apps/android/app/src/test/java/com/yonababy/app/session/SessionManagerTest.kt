package com.yonababy.app.session

import com.yonababy.app.api.ApiException
import com.yonababy.app.api.UserGlance
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionManagerTest {
    @Test
    fun loginSuccessStoresTokensAndAuthenticatedState() = runBlocking {
        val (manager, tokens) = harness()
        val session = manager.login("a@b.co", "secret")
        assertEquals("u1", session.userId)
        assertEquals("access", tokens.read()?.accessToken)
        assertEquals(SessionState.Authenticated("u1"), manager.state.value)
        assertEquals("u1", manager.userId())
    }

    @Test
    fun loginFailureLeavesLoggedOut() = runBlocking {
        val (manager, tokens, auth) = harness()
        auth.loginError = ApiException(401, "E-posta veya parola hatalı.")
        val error = runCatching { manager.login("a@b.co", "bad") }.exceptionOrNull()
        assertTrue(error is ApiException)
        assertEquals("E-posta veya parola hatalı.", error?.message)
        assertEquals(SessionState.LoggedOut, manager.state.value)
        assertEquals(null, tokens.read())
    }

    @Test
    fun registerSuccessOpensAuthenticatedSession() = runBlocking {
        val (manager, _) = harness()
        manager.register("a@b.co", "secret", "Ada")
        assertEquals(SessionState.Authenticated("u1"), manager.state.value)
    }

    @Test
    fun rememberKeepsCurrentUserOnSessionState() = runBlocking {
        val (manager, _) = harness()
        manager.login("a@b.co", "secret")
        manager.remember(UserGlance("u1", "a@b.co", "Ada", "active", true, true, false, null))
        assertTrue(manager.state.value is SessionState.Authenticated)
        assertEquals("u1", manager.userId())
    }
}

class GuestSessionTest {
    @Test
    fun guestSessionIsDistinctFromAuthenticated() = runBlocking {
        val (manager, tokens) = harness()
        val created = manager.continueAsGuest()
        assertEquals("guest", created.status)
        assertEquals(SessionState.Guest("guest-1"), manager.state.value)
        assertEquals("access", tokens.read()?.accessToken)
        val upgraded = manager.upgrade("a@b.co", "secret", "Ada")
        assertEquals("active", upgraded.status)
        assertEquals(SessionState.Authenticated("guest-1"), manager.state.value)
        assertEquals("upgraded", tokens.read()?.accessToken)
    }

    @Test
    fun switchingAccountsClearsThePreviousUserCache() = runBlocking {
        val cache = MemoryCache()
        val auth = FakeAuth()
        val manager = SessionManager(MemoryTokens(), auth, cache, com.yonababy.app.network.SessionEvents(), RecordingDevices())
        manager.login("a@b.co", "secret")
        auth.account = auth.account.copy(userId = "u2", accessToken = "other")
        manager.login("b@b.co", "secret")
        assertEquals(listOf("u1"), cache.cleared)
        assertEquals("u2", manager.userId())
    }

    @Test
    fun guestUpgradeKeepsTheSameCache() = runBlocking {
        val cache = MemoryCache()
        val manager = SessionManager(MemoryTokens(), FakeAuth(), cache, com.yonababy.app.network.SessionEvents(), RecordingDevices())
        manager.continueAsGuest()
        manager.upgrade("a@b.co", "secret", "Ada")
        assertEquals(emptyList<String>(), cache.cleared)
        assertEquals("guest-1", manager.userId())
    }
}

class AuthenticatedSessionTest {
    @Test
    fun restoredTokensStartSignedInUntilProfileArrives() {
        val tokens = MemoryTokens()
        tokens.save("access", "refresh")
        val manager = SessionManager(tokens, FakeAuth(), MemoryCache(), com.yonababy.app.network.SessionEvents(), RecordingDevices())
        assertTrue(manager.hasSession())
        assertEquals(SessionState.SignedIn(""), manager.state.value)
        manager.remember(UserGlance("u9", null, null, "guest", null, false, false, null))
        assertEquals(SessionState.Guest("u9"), manager.state.value)
    }
}

class LogoutTest {
    @Test
    fun logoutClearsTokensCacheAndDevice() = runBlocking {
        val tokens = MemoryTokens()
        val cache = MemoryCache()
        val auth = FakeAuth()
        val devices = RecordingDevices()
        val manager = SessionManager(tokens, auth, cache, com.yonababy.app.network.SessionEvents(), devices)
        manager.login("a@b.co", "secret")
        manager.logout()
        assertEquals(SessionState.LoggedOut, manager.state.value)
        assertEquals(null, tokens.read())
        assertEquals(emptyList<String>(), cache.cleared)
        assertEquals(listOf("u1"), cache.sealed)
        assertTrue(cache.entered)
        assertTrue(manager.consumeVoluntary())
        assertEquals("refresh", auth.loggedOut)
        assertEquals(1, devices.removed)
        assertTrue(!manager.hasSession())
    }

    @Test
    fun logoutKeepsTheSameAccountCacheAndClearsADifferentOne() = runBlocking {
        val cache = MemoryCache()
        val auth = FakeAuth()
        val manager = SessionManager(MemoryTokens(), auth, cache, com.yonababy.app.network.SessionEvents(), RecordingDevices())
        manager.login("a@b.co", "secret")
        manager.logout()
        manager.login("a@b.co", "secret")
        assertEquals(emptyList<String>(), cache.cleared)
        manager.logout()
        auth.account = auth.account.copy(userId = "u2", accessToken = "other")
        manager.login("b@b.co", "secret")
        assertEquals(listOf("u1"), cache.cleared)
        assertEquals("u2", manager.userId())
    }

    @Test
    fun logoutStillEndsWhenTheServerCallFails() = runBlocking {
        val tokens = MemoryTokens()
        val cache = MemoryCache()
        val auth = FakeAuth()
        auth.logoutError = IllegalStateException("empty")
        val manager = SessionManager(tokens, auth, cache, com.yonababy.app.network.SessionEvents(), RecordingDevices())
        manager.login("a@b.co", "secret")
        manager.logout()
        assertEquals(SessionState.LoggedOut, manager.state.value)
        assertEquals(null, tokens.read())
        assertEquals(emptyList<String>(), cache.cleared)
    }
}

class SessionRefreshFailureTest {
    @Test
    fun sessionExpiredEventLogsOut() = runBlocking {
        val tokens = MemoryTokens()
        val cache = MemoryCache()
        val events = com.yonababy.app.network.SessionEvents()
        val manager = SessionManager(tokens, FakeAuth(), cache, events, RecordingDevices())
        manager.login("a@b.co", "secret")
        tokens.clear()
        events.expired()
        assertEquals(SessionState.LoggedOut, manager.state.value)
        assertEquals(listOf("u1"), cache.cleared)
        assertTrue(!manager.hasSession())
    }
}
