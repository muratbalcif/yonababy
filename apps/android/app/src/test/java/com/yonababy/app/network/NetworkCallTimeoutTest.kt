package com.yonababy.app.network

import com.yonababy.app.api.ApiException
import com.yonababy.app.api.MessageWire
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.SocketTimeoutException

class NetworkCallTimeoutTest {
    @Test
    fun timeoutBecomesRecoverableApiError() = runBlocking {
        val failure = runCatching {
            networkCall<Unit> { throw SocketTimeoutException("timeout") }
        }.exceptionOrNull()
        assertTrue(failure is ApiException)
        assertEquals("Sunucu yanıt vermedi. Lütfen tekrar deneyin.", failure?.message)
    }

    @Test
    fun messageOutcomeReturnsTimeoutMessage() = runBlocking {
        val result = messageOutcome {
            throw SocketTimeoutException("timeout")
            @Suppress("UNREACHABLE_CODE")
            MessageWire()
        }
        assertEquals(0, result.first)
        assertEquals("Sunucu yanıt vermedi. Lütfen tekrar deneyin.", result.second)
    }
}
