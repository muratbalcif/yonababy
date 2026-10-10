package com.yonababy.core.watchface

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WatchFaceRulesTest {
    @Test
    fun successKeepsServerWeekDayAndRemainingDays() {
        val face = sample(userId = "u1", week = 20, day = 3, daysRemaining = 140)
        val disk = WatchFaceRules.receive(null, WatchEnvelope(userId = "u1", face = face))
        assertEquals(20, disk.face?.week)
        assertEquals(3, disk.face?.day)
        assertEquals("Doğuma 140 gün kaldı", WatchFaceRules.remainingLine(disk.face?.daysRemaining))
        assertFalse(disk.failed)
    }

    @Test
    fun emptyPregnancyShowsNoCountdown() {
        val face = sample(userId = "u1", week = null, day = null, daysRemaining = null)
        val disk = WatchFaceRules.receive(null, WatchEnvelope(userId = "u1", face = face))
        assertNull(disk.face?.week)
        assertNull(WatchFaceRules.remainingLine(disk.face?.daysRemaining))
        assertTrue(disk.face?.developmentMissing == true)
    }

    @Test
    fun failedSyncKeepsThePreviousSnapshotAndTime() {
        val current = sample(userId = "u1", syncedAt = "2026-10-10T10:00:00Z")
        val disk = WatchFaceRules.receive(current, WatchEnvelope(failed = true, userId = "u1"))
        assertEquals("2026-10-10T10:00:00Z", disk.face?.syncedAt)
        assertEquals(20, disk.face?.week)
        assertTrue(disk.failed)
    }

    @Test
    fun userChangeDropsThePreviousPregnancy() {
        val current = sample(userId = "u1", week = 12)
        val disk = WatchFaceRules.receive(current, WatchEnvelope(failed = true, userId = "u2"))
        assertNull(disk.face)
        val replacement = WatchFaceRules.receive(current, WatchEnvelope(userId = "u2", face = sample(userId = "u2", week = 8)))
        assertEquals("u2", replacement.face?.userId)
        assertEquals(8, replacement.face?.week)
    }

    @Test
    fun clearRemovesTheFace() {
        val disk = WatchFaceRules.receive(sample(userId = "u1"), WatchEnvelope(clear = true))
        assertNull(disk.face)
        assertFalse(disk.failed)
    }

    @Test
    fun longDevelopmentIsClipped() {
        val text = "a".repeat(500)
        val clipped = WatchFaceRules.clip(text, WatchFaceRules.DEVELOPMENT_LIMIT)
        assertEquals(400, clipped.length)
        assertTrue(clipped.endsWith("…"))
    }

    @Test
    fun guestSnapshotIsKept() {
        val face = sample(userId = "g1", status = "guest")
        val disk = WatchFaceRules.receive(null, WatchEnvelope(userId = "g1", face = face))
        assertEquals("guest", disk.face?.accountStatus)
        assertEquals(20, disk.face?.week)
    }

    @Test
    fun encodedPayloadHasNoToken() {
        val raw = WatchFaceCodec.encode(WatchEnvelope(userId = "u1", face = sample(userId = "u1")))
        assertFalse(raw.contains("accessToken"))
        assertFalse(raw.contains("refreshToken"))
        assertFalse(raw.contains("password"))
        val decoded = WatchFaceCodec.decode(raw)
        assertEquals(20, decoded?.face?.week)
        assertEquals(140, decoded?.face?.daysRemaining)
    }

    private fun sample(
        userId: String,
        status: String = "registered",
        week: Int? = 20,
        day: Int? = 3,
        daysRemaining: Int? = 140,
        syncedAt: String = "2026-10-10T10:00:00Z",
    ) = WatchFace(
        userId = userId,
        accountStatus = status,
        week = week,
        day = day,
        weekLine = if (week != null && day != null) "$week. hafta, $day. gün" else null,
        dueLine = "Tahmini doğum 1 Mart 2027",
        daysRemaining = daysRemaining,
        development = "",
        developmentMissing = true,
        dailyTitle = "",
        dailySummary = "",
        dailyMissing = true,
        syncedAt = syncedAt,
        syncedLabel = "Son güncelleme 10 Eki 13:00",
    )
}
