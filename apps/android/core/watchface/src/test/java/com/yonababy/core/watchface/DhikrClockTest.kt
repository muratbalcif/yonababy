package com.yonababy.core.watchface

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DhikrClockTest {
    @Test
    fun replayOfTheSameSlotDoesNotAdd() {
        val phone = DhikrClock("u", "1", "Subhanallah", 33, true, mapOf(DhikrClockRules.PHONE to 4), 10)
        val watch = DhikrClock("u", "1", "Subhanallah", 33, true, mapOf(DhikrClockRules.WATCH to 3), 11)
        val once = DhikrClockRules.accept(phone, watch)
        val twice = DhikrClockRules.accept(once, watch)
        assertEquals(7, once?.count)
        assertEquals(7, twice?.count)
    }

    @Test
    fun staleLowerSlotIsIgnored() {
        val local = DhikrClock("u", "1", "Subhanallah", 33, true, mapOf(DhikrClockRules.WATCH to 5), 20)
        val stale = DhikrClock("u", "1", "Subhanallah", 33, true, mapOf(DhikrClockRules.WATCH to 2), 30)
        assertEquals(5, DhikrClockRules.accept(local, stale)?.slots?.get(DhikrClockRules.WATCH))
    }

    @Test
    fun phoneSlotStaysSeparateFromTheWatchSlot() {
        val phone = DhikrClock("u", "1", "Subhanallah", 99, true, mapOf(DhikrClockRules.PHONE to 2), 10)
        val watch = DhikrClock("u", "1", "Subhanallah", 99, true, mapOf(DhikrClockRules.WATCH to 3), 12)
        val merged = DhikrClockRules.accept(watch, phone)
        assertEquals(2, merged?.slots?.get(DhikrClockRules.PHONE))
        assertEquals(3, merged?.slots?.get(DhikrClockRules.WATCH))
        assertEquals(5, merged?.count)
    }

    @Test
    fun newerSessionReplacesTheOlderOne() {
        val local = DhikrClock("u", "1", "Subhanallah", 33, true, mapOf(DhikrClockRules.PHONE to 8), 10)
        val reset = DhikrClock("u", "40", "Elhamdulillah", 99, true, emptyMap(), 40)
        val next = DhikrClockRules.accept(local, reset)
        assertEquals("40", next?.sessionId)
        assertEquals(0, next?.count)
        assertEquals("Elhamdulillah", next?.name)
    }

    @Test
    fun anotherUserReplacesInsteadOfMerging() {
        val local = DhikrClock("a", "1", "Subhanallah", 33, true, mapOf(DhikrClockRules.PHONE to 4), 10)
        val other = DhikrClock("b", "2", "Salavat", 33, true, mapOf(DhikrClockRules.WATCH to 1), 5)
        assertEquals("b", DhikrClockRules.accept(local, other)?.userId)
        assertEquals(1, DhikrClockRules.accept(local, other)?.count)
    }

    @Test
    fun tickStopsAtTheTarget() {
        var clock = DhikrClock("u", "1", "Subhanallah", 33, true, mapOf(DhikrClockRules.WATCH to 32), 1)
        clock = DhikrClockRules.tick(clock, DhikrClockRules.WATCH, 2)
        val again = DhikrClockRules.tick(clock, DhikrClockRules.WATCH, 3)
        assertEquals(33, clock.count)
        assertEquals(clock, again)
    }

    @Test
    fun clearPayloadIsNotAClock() {
        assertNull(DhikrClockCodec.decode(DhikrClockCodec.encodeClear()))
        assertEquals(true, DhikrClockCodec.isClear(DhikrClockCodec.encodeClear()))
    }
}
