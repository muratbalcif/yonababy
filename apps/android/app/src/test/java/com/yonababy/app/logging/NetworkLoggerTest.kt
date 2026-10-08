package com.yonababy.app.logging

import com.yonababy.app.api.ApiException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.net.ssl.SSLException

class NetworkLoggerTest {
    @Test
    fun redactsTokensAndKeepsOtherFields() {
        val raw = """{"email":"test@example.com","accessToken":"secret-token","password":"hunter2"}"""
        val pretty = GsonLogger.redact(raw)
        assertTrue(pretty.contains("test@example.com"))
        assertTrue(pretty.contains("***REDACTED***"))
        assertFalse(pretty.contains("secret-token"))
        assertFalse(pretty.contains("hunter2"))
    }

    @Test
    fun redactsAuthHeaders() {
        assertTrue(GsonLogger.isSecretKey("Authorization"))
        assertTrue(GsonLogger.isSecretKey("Cookie"))
        assertTrue(GsonLogger.isSecretKey("Set-Cookie"))
        assertTrue(GsonLogger.isSecretKey("X-Api-Key"))
        assertTrue(GsonLogger.isSecretKey("X-Auth-Token"))
        assertTrue(GsonLogger.isSecretKey("Refresh-Token"))
        assertTrue(GsonLogger.isSecretKey("access-token"))
    }

    @Test
    fun requestIdUsesLocalPrefix() {
        val id = newRequestId()
        assertTrue(id.matches(Regex("NUR-[0-9A-F]{6}")))
    }

    @Test
    fun classifiesHttpAndTransport() {
        assertEquals(AppErrorType.Server, httpErrorType(500))
        assertEquals(AppErrorType.Unauthorized, httpErrorType(401))
        assertEquals(AppErrorType.NotFound, httpErrorType(404))
        assertEquals(AppErrorType.Validation, httpErrorType(422))
        assertEquals("TIMEOUT", transportKind(SocketTimeoutException()))
        assertEquals("DNS", transportKind(UnknownHostException()))
        assertEquals("SSL", transportKind(SSLException("bad")))
        val mapped = ApiException(500, "patladı").toAppError()
        assertEquals(AppErrorType.Server, mapped.type)
        assertEquals("Sunucuya şu anda ulaşılamıyor.", mapped.userMessage)
        assertEquals("HTTP 500", mapped.technicalMessage)
    }
}
