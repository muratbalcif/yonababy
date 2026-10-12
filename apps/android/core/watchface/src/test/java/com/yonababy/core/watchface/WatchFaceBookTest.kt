package com.yonababy.core.watchface

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WatchFaceBookTest {
    @Test
    fun failedPublishDoesNotReplaceTheLastSuccess() {
        val relay = MemoryWatchRelay()
        val book = WatchFaceBook(relay)
        book.publishPregnancy(
            userId = "u1",
            accountStatus = "registered",
            week = 20,
            day = 2,
            weekLine = "20. hafta, 2. gün",
            dueLine = "Tahmini doğum 1 Mart 2027",
            daysRemaining = 140,
            development = "Kısa not",
            developmentMissing = false,
            syncedAt = "2026-10-10T10:00:00Z",
            syncedLabel = "Son güncelleme 10 Eki 13:00",
        )
        book.fail("u1")
        val last = relay.sent.last()
        assertTrue(last.failed)
        assertEquals("2026-10-10T10:00:00Z", relay.sent.first().face?.syncedAt)
        assertNull(last.face)
    }

    @Test
    fun dailyBeforePregnancyWaitsForTheSameUser() {
        val relay = MemoryWatchRelay()
        val book = WatchFaceBook(relay)
        book.publishDaily("u1", "Bugün", "Kısa bakım", "2026-10-10T11:00:00Z", "Son güncelleme 10 Eki 14:00")
        assertTrue(relay.sent.isEmpty())
        book.publishPregnancy(
            userId = "u1",
            accountStatus = "guest",
            week = 10,
            day = 1,
            weekLine = "10. hafta, 1. gün",
            dueLine = null,
            daysRemaining = null,
            development = "",
            developmentMissing = true,
            syncedAt = "2026-10-10T11:01:00Z",
            syncedLabel = "Son güncelleme 10 Eki 14:01",
        )
        assertEquals("Bugün", relay.sent.last().face?.dailyTitle)
        assertEquals("guest", relay.sent.last().face?.accountStatus)
        assertNull(relay.sent.last().face?.daysRemaining)
    }

    @Test
    fun identicalPregnancyIsNotSentAgain() {
        val relay = MemoryWatchRelay()
        val book = WatchFaceBook(relay)
        book.publishPregnancy(
            userId = "u1",
            accountStatus = "registered",
            week = 24,
            day = 3,
            weekLine = "24. hafta, 3. gün",
            dueLine = null,
            daysRemaining = 122,
            development = "Not",
            developmentMissing = false,
            syncedAt = "t1",
            syncedLabel = "Son güncelleme 10 Eki 13:00",
            pregnancyStatus = "active",
        )
        book.publishPregnancy(
            userId = "u1",
            accountStatus = "registered",
            week = 24,
            day = 3,
            weekLine = "24. hafta, 3. gün",
            dueLine = null,
            daysRemaining = 122,
            development = "Not",
            developmentMissing = false,
            syncedAt = "t2",
            syncedLabel = "Son güncelleme 11 Eki 13:00",
            pregnancyStatus = "active",
        )
        assertEquals(1, relay.sent.size)
    }

    @Test
    fun otherUserFailureKeepsTheStoredFace() {
        val relay = MemoryWatchRelay()
        val book = WatchFaceBook(relay)
        book.publishPregnancy(
            userId = "u1",
            accountStatus = "registered",
            week = 4,
            day = 1,
            weekLine = "4. hafta, 1. gün",
            dueLine = null,
            daysRemaining = 200,
            development = "",
            developmentMissing = true,
            syncedAt = "t",
            syncedLabel = "Son güncelleme 1 Oca 00:00",
        )
        book.fail("u2")
        val last = relay.sent.last()
        assertTrue(last.failed)
        assertEquals(false, last.clear)
        assertEquals(4, relay.sent.first().face?.week)
    }
}
