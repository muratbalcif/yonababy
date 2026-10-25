package com.yonababy.app.feature.home.model

import com.yonababy.app.feature.guide.model.GuideCard
import com.yonababy.app.feature.guide.model.shouldLoadSuggested
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeGuideTest {
    @Test
    fun homeShowsAtMostThreeTitledArticles() {
        val cards = (1..5).map { guideCard("yazi-$it", "Başlık $it") }
        val home = homeGuideCards(cards + guideCard("", "Boş") + guideCard("adsiz", " "))
        assertEquals(listOf("yazi-1", "yazi-2", "yazi-3"), home.map { it.slug })
    }

    @Test
    fun emptyGuideLeavesNoCards() {
        assertTrue(homeGuideCards(emptyList()).isEmpty())
        assertTrue(homeGuideCards(listOf(guideCard("yazi", " "))).isEmpty())
    }

    @Test
    fun coverUsesOnlyHttps() {
        assertEquals("https://cdn.example/a.jpg", guideCoverHttps(" https://cdn.example/a.jpg "))
        assertNull(guideCoverHttps(null))
        assertNull(guideCoverHttps(""))
        assertNull(guideCoverHttps("http://cdn.example/a.jpg"))
    }

    @Test
    fun weekRangeComesFromStoredDays() {
        assertEquals(0..2, guideWeekRange(0, 20))
        assertNull(guideWeekRange(null, 20))
        assertNull(guideWeekRange(10, null))
        assertNull(guideWeekRange(12, 4))
    }

    @Test
    fun sameAccountDoesNotReloadAReadyList() {
        assertFalse(shouldLoadSuggested("user-1", "user-1", ready = true))
        assertTrue(shouldLoadSuggested("user-1", "user-1", ready = false))
        assertTrue(shouldLoadSuggested("user-2", "user-1", ready = true))
        assertFalse(shouldLoadSuggested("", "user-1", ready = false))
    }

    private fun guideCard(slug: String, title: String) = GuideCard(slug = slug, titleTr = title)
}
