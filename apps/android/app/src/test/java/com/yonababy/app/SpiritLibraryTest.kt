package com.yonababy.app

import com.yonababy.app.feature.spirit.model.SpiritSource
import com.yonababy.app.feature.spirit.model.publishedSpiritText
import com.yonababy.app.feature.spirit.model.SpiritItem
import com.yonababy.app.feature.spirit.model.spiritItemOrNull
import com.yonababy.app.feature.spirit.model.spiritShareText
import com.yonababy.app.feature.spirit.model.spiritFavoriteMessage
import com.yonababy.app.feature.spirit.model.spiritLibrary
import com.yonababy.app.feature.spirit.model.spiritWeekBoard
import com.yonababy.app.feature.spirit.model.spiritLoadMessage
import com.yonababy.app.feature.spirit.model.unpublishedSpirit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SpiritLibraryTest {
    @Test
    fun offlineSpiritLoadKeepsTheServerMessageWhenTheStatusIsKnown() {
        assertEquals(
            "Bağlantı kurulamadı. Daha önce görüntülediğin içerikler kullanılabilir.",
            spiritLoadMessage(null, "detay"),
        )
        assertEquals("Katalog yok.", spiritLoadMessage(404, "Katalog yok."))
        assertEquals("Bağlantı yok. Favori kaydedilemedi.", spiritFavoriteMessage(null, null))
    }

    @Test
    fun closedPreferenceShowsNoSpiritualSections() {
        val library = spiritLibrary(false)
        assertTrue(library.closed)
        assertTrue(library.hub.isEmpty())
        assertTrue(library.categories.isEmpty())
        assertEquals("Manevi içerikler kapalı.", library.note)
    }

    @Test
    fun openLibraryNamesScreensWithoutAPublishedBody() {
        val library = spiritLibrary(true)
        assertEquals(
            listOf("Haftanın duası", "İlham verici yazı", "Kur'an'dan bir ayet", "Günün zikri"),
            library.hub.map { it.title },
        )
        assertTrue(library.categories.isEmpty())
        assertEquals(unpublishedSpirit, library.note)
        library.hub.forEach { assertNull(publishedSpiritText(it.id)) }
    }

    @Test
    fun weekBoardPrefersThePregnancyRangeThenGeneralItems() {
        val source = SpiritSource("Kaynak", "https://example.com/kaynak", null)
        val week = SpiritItem("1", "dua", "Haftalık", "", "Metin", listOf(source), weekStart = 20, weekEnd = 22)
        val other = SpiritItem("2", "dua", "Başka hafta", "", "Metin", listOf(source), weekStart = 4, weekEnd = 6)
        val general = SpiritItem("3", "editorial", "Genel", "", "Metin", listOf(source))
        val matched = spiritWeekBoard(listOf(week, other, general), 21)
        assertTrue(matched.matched)
        assertEquals(listOf("1"), matched.items.map { it.id })
        val fallback = spiritWeekBoard(listOf(other, general), 21)
        assertTrue(!fallback.matched)
        assertEquals(listOf("3"), fallback.items.map { it.id })
    }

    @Test
    fun spiritItemRequiresAKnownTypeAndASource() {
        val source = SpiritSource("Kur'an", "https://quran.com/94/5", "Quran.com")
        assertEquals("ayet", spiritItemOrNull("1", "ayet", "İnşirah", "", "metin", listOf(source))?.type)
        assertNull(spiritItemOrNull("1", "week_development", "Not", "", "metin", listOf(source)))
        assertNull(spiritItemOrNull("1", "ayet", "İnşirah", "", "metin", listOf(SpiritSource(" ", null, null))))
        assertNull(spiritItemOrNull("1", "draft", "İnşirah", "", "metin", listOf(source)))
    }

    @Test
    fun shareTextKeepsTheMealSourceAndTheCitation() {
        val item = SpiritItem(
            "1",
            "ayet",
            "İnşirah",
            "",
            "Meal metni",
            listOf(SpiritSource("Kur'an", "https://quran.com/94/5", "Quran.com")),
            arabicText = "بِسْمِ",
            mealSource = "Diyanet İşleri Başkanlığı meali",
            surahName = "İnşirah",
            ayahNumber = 5,
        )
        val shared = spiritShareText(item)
        assertTrue(shared.contains("Meal kaynağı: Diyanet İşleri Başkanlığı meali"))
        assertTrue(shared.contains("https://quran.com/94/5"))
        assertTrue(shared.contains("tek yorum değildir"))
    }
}
