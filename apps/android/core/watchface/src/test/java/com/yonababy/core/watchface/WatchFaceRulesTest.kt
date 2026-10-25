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
        assertEquals("u1", disk.face?.userId)
        assertEquals(12, disk.face?.week)
        assertTrue(disk.failed)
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
    fun summaryUsesServerWeekAndTheSharedGestationScale() {
        val face = sample(userId = "u1", week = 24, day = 3, daysRemaining = 122)
        val summary = watchSummary(face)
        assertEquals(WatchSummaryKind.Pregnant, summary.kind)
        assertEquals("24. Hafta", summary.weekTitle)
        assertEquals("24 hafta 3 gün", summary.detail)
        assertEquals("24+3", summary.mark)
        assertEquals("Doğuma 122 gün kaldı", summary.remaining)
        assertEquals(61, summary.progressPercent)
        assertNull(summary.length)
        assertNull(summary.weight)
    }

    @Test
    fun syncedSizeIsShownAndAMissingSizeStaysBlank() {
        val measured = watchSummary(sample(userId = "u1").copy(length = "16,5 cm", weight = "300 g"))
        assertEquals("16,5 cm", measured.length)
        assertEquals("300 g", measured.weight)
        val raw = WatchFaceCodec.encode(WatchEnvelope(userId = "u1", face = sample(userId = "u1").copy(length = "6,5 cm")))
        assertEquals("6,5 cm", WatchFaceCodec.decode(raw)?.face?.length)
        assertEquals("", WatchFaceCodec.decode(raw)?.face?.weight)
        val legacy = """{"clear":false,"failed":false,"userId":"u1","face":{"userId":"u1","accountStatus":"registered","week":20,"day":3,"development":"","developmentMissing":true,"dailyTitle":"","dailySummary":"","dailyMissing":true,"syncedAt":"2026-10-10T10:00:00Z","syncedLabel":"Son"}}"""
        assertEquals("", WatchFaceCodec.decode(legacy)?.face?.length)
        assertEquals(20, WatchFaceCodec.decode(legacy)?.face?.week)
    }

    @Test
    fun bornAndMissingDateAreDifferentStates() {
        val born = watchSummary(sample(userId = "u1", week = 40, day = 1).copy(pregnancyStatus = "born"))
        assertEquals(WatchSummaryKind.Born, born.kind)
        assertNull(born.weekNumber)
        assertNull(born.daysRemaining)
        val missing = watchSummary(sample(userId = "u1", week = null, day = null, daysRemaining = null))
        assertEquals(WatchSummaryKind.NeedsDate, missing.kind)
        assertNull(missing.weekNumber)
        val empty = watchSummary(null)
        assertEquals(WatchSummaryKind.Empty, empty.kind)
        assertNull(empty.weekNumber)
        assertNull(empty.daysRemaining)
    }

    @Test
    fun progressUses280DayGestationAndClampsPastTheDueDate() {
        assertEquals(100, watchSummary(sample(userId = "u1", week = 40, day = 0, daysRemaining = 0)).progressPercent)
        val overdue = watchSummary(sample(userId = "u1", week = 41, day = 6, daysRemaining = -13))
        assertEquals(100, overdue.progressPercent)
        assertEquals("Tahmini doğum tarihi geçti", overdue.remaining)
        assertEquals(-13, overdue.daysRemaining)
    }

    @Test
    fun sameStoryIgnoresOnlyTheSyncStamp() {
        val first = sample(userId = "u1")
        val stamped = first.copy(syncedAt = "later", syncedLabel = "Son güncelleme 11 Eki 09:00")
        assertTrue(WatchFaceRules.sameStory(first, stamped))
        assertFalse(WatchFaceRules.sameStory(first, first.copy(week = 21)))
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
