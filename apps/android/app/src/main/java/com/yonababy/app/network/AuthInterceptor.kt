package com.yonababy.app.network

import com.yonababy.app.api.parseErrorMessage
import com.yonababy.app.session.TokenStore
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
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
        val prepared = authorize(request)
        val response = chain.proceed(prepared)
        if (response.code != 401 || request.tag(Retried::class.java) != null || isCredentialFailure(response)) {
            return response
        }
        val renewed = runBlocking { refresh.refresh(prepared.header("Authorization")?.removePrefix("Bearer ")?.trim()) }
        if (renewed.isNullOrBlank()) {
            return response
        }
        response.close()
        val retry = prepared.newBuilder()
            .header("Authorization", "Bearer $renewed")
            .tag(Retried::class.java, Retried)
            .build()
        return chain.proceed(retry)
    }

    private fun authorize(request: Request): Request {
        if (request.header("Authorization") != null) {
            return request
        }
        val existing = tokens.read()?.accessToken
        val token = existing?.takeIf { it.isNotBlank() }
            ?: runBlocking { refresh.refresh(existing) }
        if (token.isNullOrBlank()) {
            return request
        }
        return request.newBuilder().header("Authorization", "Bearer $token").build()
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
