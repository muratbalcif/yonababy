package com.yonababy.app

import com.yonababy.app.api.apiGson
import com.yonababy.app.feature.spirit.model.QuranVerse
import com.yonababy.app.feature.spirit.model.SpiritItem
import com.yonababy.app.feature.spirit.model.SpiritJourney
import com.yonababy.app.feature.spirit.model.SpiritSource
import com.yonababy.app.session.acceptedSpiritJourney
import com.yonababy.app.session.spiritJourneyCacheKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SpiritJourneyCacheTest {
    @Test
    fun cacheKeyIsScopedToTheUserAndDay() {
        assertEquals("spirit.journey.user123.2026-10-07", spiritJourneyCacheKey("user123", "2026-10-07"))
    }

    @Test
    fun dailyJourneyIncludingTheVerseRoundTrips() {
        val source = SpiritSource("Kur'an", "https://quran.com/94/5", "Quran Foundation")
        val verse = QuranVerse("94:5", 94, 5, "İnşirah", "فَإِنَّ مَعَ الْعُسْرِ يُسْرًا", "Şüphesiz güçlükle beraber bir kolaylık vardır.", "Elmalılı", "quran-foundation")
        val reading = SpiritItem("v", "ayet", "Bir Ayet", "", "Kısa not", listOf(source), quranVerse = verse)
        val journey = SpiritJourney("2026-10-07", 12, null, null, reading, null, null, "Not", null)
        val parsed = acceptedSpiritJourney(apiGson.toJson(journey), "2026-10-07")
        assertEquals(journey, parsed)
        assertEquals(verse.translationText, parsed?.reading?.quranVerse?.translationText)
    }

    @Test
    fun anotherDayOrBrokenJsonIsRejected() {
        val journey = SpiritJourney("2026-10-07", null, null, null, null, null, null, "Not", null)
        assertNull(acceptedSpiritJourney(apiGson.toJson(journey), "2026-10-08"))
        assertNull(acceptedSpiritJourney("{", "2026-10-07"))
        assertNull(acceptedSpiritJourney("", "2026-10-07"))
    }
}
