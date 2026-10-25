package com.yonababy.app.feature.auth.data.repository

import com.yonababy.app.api.ApiException
import com.yonababy.app.api.apiGson
import com.yonababy.app.feature.auth.data.api.AuthApi
import com.yonababy.app.session.TokenStore
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import com.yonababy.app.feature.babyname.data.repository.BabyNameRepositoryImpl
import com.yonababy.app.feature.journal.data.repository.JournalRepositoryImpl
import kotlinx.coroutines.runBlocking

class AuthRepositoryTest {
    @Test
    fun continueAsGuestReadsTheSession() = runBlocking {
        val server = MockWebServer()
        server.start()
        val repository = AuthRepositoryImpl(api(server))
        server.enqueue(MockResponse().setResponseCode(200).setBody(sessionBody("guest")))
        val session = repository.continueAsGuest()
        assertEquals("u1", session.userId)
        assertEquals("guest", session.status)
        assertEquals("access", session.accessToken)
        assertEquals("refresh", session.refreshToken)
        assertEquals("/api/v1/auth/guest", server.takeRequest().path)
        server.shutdown()
    }

    @Test
    fun loginSuccessAndFailure() = runBlocking {
        val server = MockWebServer()
        server.start()
        val api = api(server)
        val repository = AuthRepositoryImpl(api)
        server.enqueue(MockResponse().setResponseCode(200).setBody(sessionBody("active")))
        val session = repository.login("A@B.co", "secret")
        assertEquals("u1", session.userId)
        assertEquals("access", session.accessToken)
        val login = server.takeRequest()
        assertEquals("/api/v1/auth/login", login.path)
        assertTrue(login.body.readUtf8().contains("a@b.co"))
        server.enqueue(MockResponse().setResponseCode(401).setBody("""{"message":"E-posta veya parola hatalı."}"""))
        val error = runCatching { repository.login("a@b.co", "bad") }.exceptionOrNull()
        assertTrue(error is ApiException)
        assertEquals(401, (error as ApiException).status)
        assertEquals("E-posta veya parola hatalı.", error.message)
        server.shutdown()
    }

    @Test
    fun passwordResetKeepsBackendMessage() = runBlocking {
        val server = MockWebServer()
        server.start()
        val repository = AuthRepositoryImpl(api(server))
        server.enqueue(MockResponse().setResponseCode(422).setBody("""{"message":"E-posta bulunamadı."}"""))
        val result = repository.requestPasswordReset("missing@b.co")
        assertEquals(422, result.first)
        assertEquals("E-posta bulunamadı.", result.second)
        server.shutdown()
    }

    @Test
    fun wrongPasswordMessageIsPreserved() = runBlocking {
        val server = MockWebServer()
        server.start()
        val repository = AuthRepositoryImpl(api(server))
        server.enqueue(MockResponse().setResponseCode(401).setBody("""{"message":"Mevcut parola hatalı."}"""))
        val error = runCatching {
            repository.changePassword("old", "new")
        }.exceptionOrNull()
        assertTrue(error is ApiException)
        assertEquals("Mevcut parola hatalı.", error?.message)
        server.shutdown()
    }

    @Test
    fun authRepositoryDoesNotDependOnTokenStore() {
        val types = AuthRepositoryImpl::class.java.declaredConstructors.single().parameterTypes.toList()
        assertFalse(types.contains(TokenStore::class.java))
        assertFalse(JournalRepositoryImpl::class.java.declaredConstructors.single().parameterTypes.contains(com.yonababy.app.feature.auth.domain.repository.AuthRepository::class.java))
        assertFalse(BabyNameRepositoryImpl::class.java.declaredConstructors.single().parameterTypes.contains(com.yonababy.app.feature.auth.domain.repository.AuthRepository::class.java))
    }

    private fun api(server: MockWebServer): AuthApi = Retrofit.Builder()
        .baseUrl(server.url("/"))
        .client(OkHttpClient())
        .addConverterFactory(GsonConverterFactory.create(apiGson))
        .build()
        .create(AuthApi::class.java)
}

private fun sessionBody(status: String) =
    """{"user":{"id":"u1","displayName":"Ada","status":"$status"},"tokens":{"accessToken":"access","refreshToken":"refresh"}}"""
