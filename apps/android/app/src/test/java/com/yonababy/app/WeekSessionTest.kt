package com.yonababy.app

import com.yonababy.app.session.weekCacheKey
import com.yonababy.app.feature.pregnancy.model.WeekContent
import com.yonababy.app.feature.pregnancy.model.WeekPayload
import com.yonababy.app.feature.pregnancy.WeekSession
import com.yonababy.app.feature.pregnancy.model.WeekSizeView
import com.yonababy.app.feature.pregnancy.model.WeekSource
import com.yonababy.app.feature.pregnancy.offlineWeekPayload
import com.yonababy.app.feature.pregnancy.weekCacheContent
import com.yonababy.app.feature.pregnancy.weekCacheJson
import com.yonababy.app.feature.pregnancy.weekCachePayload
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WeekSessionTest {
    @Test
    fun oneInFlightRequestServesTheSameWeekTwice() = runBlocking {
        val session = WeekSession()
        val first = session.begin(8, force = false)
        val joined = session.current(8)
        assertTrue(joined === first.deferred)
        val page = page(8, "güncel")
        assertTrue(session.complete(first, page))
        assertEquals(page, joined?.await())
        assertEquals(page, session.cached(8))
        assertNull(session.current(8))
    }

    @Test
    fun aFinishedWeekDoesNotStartAnotherLoad() {
        val session = WeekSession()
        val load = session.begin(8, force = false)
        session.complete(load, page(8, "güncel"))
        assertNotNull(session.cached(8))
        assertNull(session.current(8))
    }

    @Test
    fun differentWeeksKeepSeparateLoads() {
        val session = WeekSession()
        session.begin(8, force = false)
        session.begin(12, force = false)
        assertTrue(session.current(8) !== session.current(12))
    }

    @Test
    fun aDateChangeKeepsTheOldWeekAndLeavesTheNewWeekEmpty() {
        val session = WeekSession()
        val load = session.begin(8, force = false)
        session.complete(load, page(8, "sekiz"))
        assertEquals("sekiz", session.cached(8)?.content?.summary)
        assertNull(session.cached(12))
    }

    @Test
    fun refreshDropsMemoryAndRejectsTheRequestStillInFlight() {
        val session = WeekSession()
        val stale = session.begin(8, force = false)
        session.invalidate()
        assertFalse(session.complete(stale, page(8, "eski")))
        assertNull(session.cached(8))
    }

    @Test
    fun aRetryKeepsTheLaterResponse() {
        val session = WeekSession()
        val first = session.begin(8, force = false)
        val retry = session.begin(8, force = true)
        assertFalse(session.complete(first, page(8, "eski")))
        assertTrue(session.complete(retry, page(8, "yeni")))
        assertEquals("yeni", session.cached(8)?.content?.summary)
    }

    @Test
    fun offlineFallbackUsesTheRequestedWeek() {
        val content = note("yedek")
        val payload = offlineWeekPayload(8, content)
        assertEquals(8, payload.week)
        assertEquals("unknown", payload.timing)
        assertNull(payload.size)
        assertEquals("yedek", payload.content?.summary)
    }

    @Test
    fun weekCacheKeepsLengthAndWeightAndLegacyTextRefetches() {
        val size = WeekSizeView("Limon", 6.5, "crown_rump", 20.0, null, "Kaynak")
        val heel = WeekSizeView("Avokado", 16.5, "crown_heel", 300.0, null, "Kaynak")
        val raw = weekCacheJson(WeekPayload(12, 12, "current", note("özet"), size))
        val restored = weekCachePayload(raw, 12)
        assertEquals("Limon", restored?.size?.comparisonName)
        assertEquals(6.5, restored?.size?.lengthCm)
        assertEquals("crown_rump", restored?.size?.measurementType)
        assertEquals(20.0, restored?.size?.weightGrams)
        val heelRaw = weekCacheJson(WeekPayload(20, 20, "current", note("özet"), heel))
        assertEquals("crown_heel", weekCachePayload(heelRaw, 20)?.size?.measurementType)
        val missing = weekCacheJson(WeekPayload(4, 4, "current", note("özet"), null))
        assertNull(weekCachePayload(missing, 4)?.size)
        assertEquals("özet", weekCachePayload(missing, 4)?.content?.summary)
        val legacy = """{"title":"Başlık","summary":"eski","babyDevelopment":"Bebek","motherChanges":"Anne","notes":"","sources":[{"title":"Kaynak"}]}"""
        assertNull(weekCachePayload(legacy, 8))
        assertEquals("eski", weekCacheContent(legacy)?.summary)
    }

    @Test
    fun diskKeysStayWithTheUser() {
        assertEquals("week.user-a.8", weekCacheKey("user-a", 8))
        assertTrue(weekCacheKey("user-a", 8) != weekCacheKey("user-b", 8))
        assertTrue(weekCacheKey("user-a", 8) != weekCacheKey("user-a", 9))
    }

    private fun page(week: Int, summary: String) = WeekPayload(week, week, "current", note(summary), null)

    private fun note(summary: String) = WeekContent(
        "Başlık",
        summary,
        "Bebek",
        "Anne",
        "",
        listOf(WeekSource("Kaynak", null, null)),
    )
}
