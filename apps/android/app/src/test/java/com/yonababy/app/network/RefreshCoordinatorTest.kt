package com.yonababy.app.network

import com.yonababy.app.api.apiGson
import com.yonababy.app.feature.auth.data.api.AuthApi
import com.yonababy.app.session.StoredTokens
import com.yonababy.app.session.TokenStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.atomic.AtomicInteger

class RefreshCoordinatorTest {
    @Test
    fun oneUnauthorizedCallRefreshesOnceAndRetries() = runBlocking {
        val harness = Harness()
        harness.store.save("stale", "refresh-old")
        harness.respond(body = refreshThenSuccess())
        val user = harness.api.me()
        assertEquals("u1", user.id)
        assertEquals(1, harness.refreshCount.get())
        assertEquals("access-1", harness.store.read()?.accessToken)
        harness.server.shutdown()
    }

    @Test
    fun twoConcurrentUnauthorizedCallsShareOneRefresh() = runBlocking {
        val harness = Harness()
        harness.store.save("stale", "refresh-old")
        harness.respond(body = refreshThenSuccess())
        val results = List(2) { async(Dispatchers.IO) { harness.api.me() } }.awaitAll()
        assertEquals(2, results.size)
        assertEquals(1, harness.refreshCount.get())
        harness.server.shutdown()
    }

    @Test
    fun tenConcurrentUnauthorizedCallsShareOneRefresh() = runBlocking {
        val harness = Harness()
        harness.store.save("stale", "refresh-old")
        harness.respond(body = refreshThenSuccess())
        val results = List(10) { async(Dispatchers.IO) { harness.api.me() } }.awaitAll()
        assertEquals(10, results.size)
        assertEquals(1, harness.refreshCount.get())
        harness.server.shutdown()
    }

    @Test
    fun refreshUnauthorizedClearsSession() = runBlocking {
        val harness = Harness()
        harness.store.save("stale", "refresh-old")
        var expired = false
        harness.events.onExpired = { expired = true }
        harness.respond(handleRefresh = false) { request ->
            if (request.path == "/api/v1/auth/refresh") {
                harness.refreshCount.incrementAndGet()
                MockResponse().setResponseCode(401).setBody("""{"message":"Oturum yenilenemedi."}""")
            } else {
                MockResponse().setResponseCode(401).setBody("""{"message":"expired"}""")
            }
        }
        val error = runCatching { harness.api.me() }.exceptionOrNull()
        assertTrue(error is HttpException)
        assertEquals(401, (error as HttpException).code())
        assertEquals(1, harness.refreshCount.get())
        assertNull(harness.store.read())
        assertTrue(expired)
        harness.server.shutdown()
    }

    @Test
    fun secondUnauthorizedAfterRefreshDoesNotRefreshAgain() = runBlocking {
        val harness = Harness()
        harness.store.save("stale", "refresh-old")
        harness.respond { request ->
            if (request.path == "/api/v1/auth/refresh") {
                harness.refreshCount.incrementAndGet()
                MockResponse().setResponseCode(200).setBody(sessionBody("access-1", "refresh-1"))
            } else {
                MockResponse().setResponseCode(401).setBody("""{"message":"still"}""")
            }
        }
        val error = runCatching { harness.api.me() }.exceptionOrNull()
        assertTrue(error is HttpException)
        assertEquals(1, harness.refreshCount.get())
        assertEquals("access-1", harness.store.read()?.accessToken)
        harness.server.shutdown()
    }

    @Test
    fun anonymousLoginDoesNotSendAuthorization() = runBlocking {
        val harness = Harness()
        harness.store.save("stale", "refresh-old")
        harness.respond { MockResponse().setResponseCode(200).setBody(sessionBody("access-1", "refresh-1")) }
        harness.api.login(com.yonababy.app.api.CredentialsBody("a@b.co", "secret"))
        val recorded = harness.server.takeRequest()
        assertEquals("/api/v1/auth/login", recorded.path)
        assertNull(recorded.getHeader("Authorization"))
        assertEquals(0, harness.refreshCount.get())
        harness.server.shutdown()
    }

    @Test
    fun wrongPasswordDoesNotRefresh() = runBlocking {
        val harness = Harness()
        harness.store.save("stale", "refresh-old")
        harness.respond {
            MockResponse().setResponseCode(401).setBody("""{"message":"Mevcut parola hatalı."}""")
        }
        val error = runCatching {
            harness.api.changePassword(com.yonababy.app.api.PasswordChangeBody("old", "new"))
        }.exceptionOrNull()
        assertTrue(error is HttpException)
        assertEquals(0, harness.refreshCount.get())
        assertEquals("stale", harness.store.read()?.accessToken)
        harness.server.shutdown()
    }

    @Test
    fun oldRequestIsNeverRetriedWithAnotherAccountsToken() = runBlocking {
        val harness = Harness()
        harness.store.save("account-a", "refresh-a")
        harness.respond { request ->
            if (request.getHeader("Authorization") == "Bearer account-a") {
                harness.store.save("account-b", "refresh-b")
                MockResponse().setResponseCode(401)
            } else MockResponse().setResponseCode(200).setBody("""{"id":"account-b","status":"active"}""")
        }
        assertTrue(runCatching { harness.api.me() }.isFailure)
        assertEquals(1, harness.server.requestCount)
        assertEquals("account-b", harness.store.read()?.accessToken)
        harness.server.shutdown()
    }

    @Test
    fun oldRefreshCannotOverwriteAnotherAccountsSession() = runBlocking {
        val harness = Harness()
        harness.store.save("account-a", "refresh-a")
        harness.respond(handleRefresh = false) { request ->
            if (request.path == "/api/v1/auth/refresh") {
                harness.store.save("account-b", "refresh-b")
                MockResponse().setResponseCode(200).setBody(sessionBody("renewed-a", "renewed-refresh-a"))
            } else MockResponse().setResponseCode(401)
        }
        runCatching { harness.api.me() }
        assertEquals("account-b", harness.store.read()?.accessToken)
        assertEquals(2, harness.server.requestCount)
        harness.server.shutdown()
    }

    @Test
    fun oldRejectedRefreshCannotClearAnotherAccountsSession() = runBlocking {
        val harness = Harness()
        harness.store.save("account-a", "refresh-a")
        var expired = false
        harness.events.onExpired = { expired = true }
        harness.respond(handleRefresh = false) { request ->
            if (request.path == "/api/v1/auth/refresh") harness.store.save("account-b", "refresh-b")
            MockResponse().setResponseCode(401)
        }
        runCatching { harness.api.me() }
        assertEquals("account-b", harness.store.read()?.accessToken)
        assertTrue(!expired)
        harness.server.shutdown()
    }

    @Test
    fun successfulOldResponseIsDiscardedAfterLogout() = runBlocking {
        val harness = Harness()
        harness.store.save("account-a", "refresh-a")
        harness.respond {
            harness.store.clear()
            MockResponse().setResponseCode(200).setBody("""{"id":"account-a","status":"active"}""")
        }
        assertTrue(runCatching { harness.api.me() }.isFailure)
        harness.server.shutdown()
    }

    private fun refreshThenSuccess(): (RecordedRequest) -> MockResponse = { request ->
        if (request.path == "/api/v1/auth/refresh") {
            error("refresh counter is owned by the harness")
        } else if (request.getHeader("Authorization") == "Bearer stale") {
            MockResponse().setResponseCode(401).setBody("""{"message":"expired"}""")
        } else {
            MockResponse().setResponseCode(200).setBody("""{"id":"u1","status":"active"}""")
        }
    }

    private class Harness {
        val server = MockWebServer().apply { start() }
        val refreshCount = AtomicInteger(0)
        val store = MemoryTokenStore()
        val events = SessionEvents()
        val api: AuthApi

        init {
            val refreshApi = retrofit(OkHttpClient()).create(AuthApi::class.java)
            val coordinator = RefreshCoordinator(store, refreshApi, events)
            val client = OkHttpClient.Builder().addInterceptor(AuthInterceptor(store, coordinator)).build()
            api = retrofit(client).create(AuthApi::class.java)
        }

        fun respond(handleRefresh: Boolean = true, body: (RecordedRequest) -> MockResponse) {
            val count = refreshCount
            server.dispatcher = object : Dispatcher() {
                override fun dispatch(request: RecordedRequest): MockResponse {
                    if (handleRefresh && request.path == "/api/v1/auth/refresh") {
                        val n = count.incrementAndGet()
                        return MockResponse().setResponseCode(200).setBody(sessionBody("access-$n", "refresh-$n"))
                    }
                    return body(request)
                }
            }
        }

        private fun retrofit(client: OkHttpClient): Retrofit = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .client(client)
            .addConverterFactory(GsonConverterFactory.create(apiGson))
            .build()
    }

    private class MemoryTokenStore : TokenStore {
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
}

private fun sessionBody(access: String, refresh: String) =
    """{"user":{"id":"u1","displayName":"A","status":"active"},"tokens":{"accessToken":"$access","refreshToken":"$refresh"}}"""
