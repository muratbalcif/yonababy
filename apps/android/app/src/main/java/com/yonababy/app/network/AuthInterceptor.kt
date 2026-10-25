package com.yonababy.app.network

import com.yonababy.app.api.parseErrorMessage
import com.yonababy.app.session.TokenStore
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import java.io.IOException
import okhttp3.Request
import okhttp3.Response
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthInterceptor @Inject constructor(
    private val tokens: TokenStore,
    private val refresh: RefreshCoordinator,
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        if (isAnonymousPath(request.url.encodedPath)) {
            return chain.proceed(request)
        }
        val snapshot = tokens.read()
        val prepared = authorize(request, snapshot?.sessionId)
        checkSession(snapshot?.sessionId)
        val response = chain.proceed(prepared)
        if (tokens.read()?.sessionId != snapshot?.sessionId) {
            response.close()
            throw IOException("Session changed")
        }
        if (response.code != 401 || request.tag(Retried::class.java) != null || isCredentialFailure(response)) {
            return response
        }
        val renewed = runBlocking { refresh.refresh(prepared.header("Authorization")?.removePrefix("Bearer ")?.trim(), snapshot?.sessionId) }
        if (renewed.isNullOrBlank()) {
            if (tokens.read() != null) checkSession(snapshot?.sessionId)
            return response
        }
        response.close()
        val retry = prepared.newBuilder()
            .header("Authorization", "Bearer $renewed")
            .tag(Retried::class.java, Retried)
            .build()
        checkSession(snapshot?.sessionId)
        val retried = chain.proceed(retry)
        if (tokens.read()?.sessionId != snapshot?.sessionId) {
            retried.close()
            throw IOException("Session changed")
        }
        return retried
    }

    private fun authorize(request: Request, sessionId: String?): Request {
        if (request.header("Authorization") != null) {
            return request
        }
        val existing = tokens.read()?.accessToken
        val token = existing?.takeIf { it.isNotBlank() }
            ?: runBlocking { refresh.refresh(existing, sessionId) }
        if (token.isNullOrBlank()) {
            return request
        }
        return request.newBuilder().header("Authorization", "Bearer $token").build()
    }

    private fun checkSession(sessionId: String?) {
        if (tokens.read()?.sessionId != sessionId) throw IOException("Session changed")
    }

    private fun isCredentialFailure(response: Response): Boolean {
        val message = parseErrorMessage(response.peekBody(MAX_ERROR).string(), "")
        return message == "Mevcut parola hatalı."
    }

    private object Retried

    private companion object {
        const val MAX_ERROR = 4_096L
    }
}
