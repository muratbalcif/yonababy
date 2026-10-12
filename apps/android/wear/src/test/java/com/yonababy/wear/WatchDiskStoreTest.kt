package com.yonababy.wear

import com.yonababy.core.watchface.WatchEnvelope
import com.yonababy.core.watchface.WatchFace
import java.nio.file.Files
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WatchDiskStoreTest {
    @Test
    fun failedSyncKeepsTheSavedFace() {
        val store = WatchDiskStore(Files.createTempDirectory("watch").toFile())
        store.apply(WatchEnvelope(userId = "u1", face = face("u1", 20)))
        val next = store.apply(WatchEnvelope(failed = true, userId = "u1"))
        assertTrue(next.failed)
        assertEquals(20, next.face?.week)
        assertEquals("2026-10-10T10:00:00Z", store.read().face?.syncedAt)
    }

    @Test
    fun anotherUserReplacesTheSavedPregnancy() {
        val store = WatchDiskStore(Files.createTempDirectory("watch").toFile())
        store.apply(WatchEnvelope(userId = "u1", face = face("u1", 20)))
        val next = store.apply(WatchEnvelope(userId = "u2", face = face("u2", 8)))
        assertEquals("u2", next.face?.userId)
        assertEquals(8, store.read().face?.week)
    }

    @Test
    fun failedSyncForAnotherUserKeepsTheSavedFace() {
        val store = WatchDiskStore(Files.createTempDirectory("watch").toFile())
        store.apply(WatchEnvelope(userId = "u1", face = face("u1", 20)))
        val next = store.apply(WatchEnvelope(failed = true, userId = "u2"))
        assertTrue(next.failed)
        assertEquals("u1", next.face?.userId)
        assertEquals(20, store.read().face?.week)
    }

    @Test
    fun clearRemovesTheFileContents() {
        val store = WatchDiskStore(Files.createTempDirectory("watch").toFile())
        store.apply(WatchEnvelope(userId = "u1", face = face("u1", 20)))
        val next = store.apply(WatchEnvelope(clear = true))
        assertNull(next.face)
        assertNull(store.read().face)
    }

    private fun face(userId: String, week: Int) = WatchFace(
        userId = userId,
        accountStatus = "registered",
        week = week,
        day = 1,
        weekLine = "$week. hafta, 1. gün",
        dueLine = null,
        daysRemaining = 10,
        development = "Not",
        developmentMissing = false,
        dailyTitle = "Bugün",
        dailySummary = "Kısa",
        dailyMissing = false,
        syncedAt = "2026-10-10T10:00:00Z",
        syncedLabel = "Son güncelleme 10 Eki 13:00",
    )
}
