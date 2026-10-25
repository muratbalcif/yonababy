package com.yonababy.app

import com.yonababy.app.feature.daily.model.DailySource
import com.yonababy.app.feature.daily.model.dailyItemOrNull
import com.yonababy.app.feature.daily.model.dailyNoticeDue
import com.yonababy.app.feature.daily.model.dailyShareText
import com.yonababy.app.feature.daily.model.dailySourceHttpUrl
import com.yonababy.app.feature.daily.model.dailySummaryVisible
import com.yonababy.app.feature.daily.model.formatDailyPublishedDate
import com.yonababy.app.feature.daily.model.nextIstanbulDelayMillis
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

class DailyScheduleTest {
    @Test
    fun delayLandsOnTheNextIstanbulClockTime() {
        val zone = ZoneId.of("Europe/Istanbul")
        val now = LocalDateTime.of(2026, 10, 3, 8, 0).atZone(zone).toInstant().toEpochMilli()
        val delay = nextIstanbulDelayMillis(now, 9, 30)
        assertEquals(90L * 60L * 1000L, delay)
    }

    @Test
    fun delayRollsToTheNextDayAfterTheChosenMinute() {
        val zone = ZoneId.of("Europe/Istanbul")
        val now = LocalDateTime.of(2026, 10, 3, 9, 30).atZone(zone).toInstant().toEpochMilli()
        val delay = nextIstanbulDelayMillis(now, 9, 30)
        assertTrue(delay > 23L * 60L * 60L * 1000L)
    }

    @Test
    fun dailyItemDropsBlankOrUnknownCategory() {
        val source = DailySource("Kaynak", null, null)
        assertEquals("message", dailyItemOrNull("1", "Başlık", "", "Gövde", "message", "2026-10-03", listOf(source))?.category)
        assertNull(dailyItemOrNull("1", "Başlık", "", "Gövde", "week_development", "2026-10-03", listOf(source)))
        assertNull(dailyItemOrNull("1", " ", "", "Gövde", "message", "2026-10-03", listOf(source)))
        assertEquals("general", dailyItemOrNull("1", "Başlık", "", "Gövde", "general", "2026-10-03", emptyList())?.category)
    }

    @Test
    fun dailyNoticeIsDueOncePerLocalDay() {
        assertTrue(dailyNoticeDue(true, "Başlık", "2026-10-03", null, "2026-10-03"))
        assertFalse(dailyNoticeDue(true, "Başlık", "2026-10-03", "2026-10-03", "2026-10-03"))
        assertFalse(dailyNoticeDue(false, "Başlık", "2026-10-03", null, "2026-10-03"))
        assertTrue(dailyNoticeDue(true, "Başlık", "2026-10-04", "2026-10-03", "2026-10-04"))
        assertTrue(dailyNoticeDue(true, "Başlık", "2026-10-03", "2026-10-03", "2026-10-04"))
        assertFalse(dailyNoticeDue(true, "Başlık", "2026-10-05", "2026-10-03", "2026-10-04"))
    }

    @Test
    fun publishedDateKeepsTheRecordedDayAndHidesAnIdenticalSummary() {
        assertEquals("13 Ekim 2025", formatDailyPublishedDate("2025-10-13", Locale.forLanguageTag("tr")))
        assertEquals("October 13, 2025", formatDailyPublishedDate("2025-10-13", Locale.US))
        assertEquals("not-a-date", formatDailyPublishedDate("not-a-date", Locale.forLanguageTag("tr")))
        assertFalse(dailySummaryVisible("Aynı metin", "Aynı metin"))
        assertTrue(dailySummaryVisible("Kısa özet", "Kısa özet ve devamı."))
        assertEquals("Başlık\n\nKısa özet", dailyShareText("Başlık", "Kısa özet", "Uzun gövde"))
        assertNull(dailySourceHttpUrl("nur://icerik"))
        assertEquals("https://ornek.org/kaynak", dailySourceHttpUrl(" https://ornek.org/kaynak "))
    }
}
