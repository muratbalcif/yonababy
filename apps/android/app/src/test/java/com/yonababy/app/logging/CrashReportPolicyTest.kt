package com.yonababy.app.logging

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CrashReportPolicyTest {
    @Test
    fun httpClientErrorsStayOutOfCrashReports() {
        listOf(200, 204, 400, 401, 403, 404, 409, 422, 429).forEach { status ->
            assertFalse(CrashReportPolicy.recordsHttp(status))
        }
        assertTrue(CrashReportPolicy.recordsHttp(500))
        assertTrue(CrashReportPolicy.recordsHttp(503))
    }

    @Test
    fun userIdRejectsPersonalData() {
        assertTrue(CrashReportPolicy.acceptableUserId("6f1c2a40-0b1e-4c2a-9d11-0a1b2c3d4e5f"))
        assertFalse(CrashReportPolicy.acceptableUserId("anne@example.com"))
        assertFalse(CrashReportPolicy.acceptableUserId("0555 111 22 33"))
        assertFalse(CrashReportPolicy.acceptableUserId("Ayşe Yılmaz"))
    }

    @Test
    fun logDropsSecretsAndScreenStaysARouteName() {
        assertNull(CrashReportPolicy.logLine("Bearer secret-token"))
        assertNull(CrashReportPolicy.logLine("anne@example.com"))
        assertEquals("home", CrashReportPolicy.screen("Home"))
        assertEquals("unknown", CrashReportPolicy.screen("week:12"))
        assertEquals("offline", CrashReportPolicy.network(false))
    }

    @Test
    fun recordedHttpUsesStatusOnly() {
        val seen = mutableListOf<String>()
        val previous = CrashSignals.reporter
        CrashSignals.reporter = object : CrashReporter {
            override fun log(message: String) = Unit
            override fun recordException(error: Throwable) {
                seen += error.message.orEmpty()
            }
            override fun setCustomKey(key: String, value: String) = Unit
            override fun setUserId(id: String) = Unit
            override fun clearUserId() = Unit
        }
        try {
            CrashSignals.http(401, "GET", "/api/v1/home?token=secret")
            CrashSignals.http(500, "GET", "/api/v1/home?token=secret")
            CrashSignals.parse()
            assertEquals(listOf("http_500", "json_parse"), seen)
        } finally {
            CrashSignals.reporter = previous
        }
    }
}
