package com.yonababy.app

import com.yonababy.app.feature.spirit.model.SpiritSource
import com.yonababy.app.feature.spirit.model.publishedSpiritText
import com.yonababy.app.feature.spirit.model.SpiritItem
import com.yonababy.app.feature.spirit.model.spiritItemOrNull
import com.yonababy.app.feature.spirit.model.spiritShareText
import com.yonababy.app.feature.spirit.model.spiritFavoriteMessage
import com.yonababy.app.feature.spirit.model.spiritLibrary
import com.yonababy.app.feature.spirit.model.spiritLoadMessage
import com.yonababy.app.feature.spirit.model.unpublishedSpirit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SpiritLibraryTest {
    @Test
    fun offlineSpiritLoadKeepsTheServerMessageWhenTheStatusIsKnown() {
        assertEquals("Bağlantı yok. Manevi içerik alınamadı.", spiritLoadMessage(null, "detay"))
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
        assertEquals(
            listOf("Dualar", "Kur'an'dan ayetler", "Peygamberimizden öğütler", "İlham verici yazılar", "Zikirler", "Ruh sağlığı ve huzur"),
            library.categories.map { it.title },
        )
        assertEquals(unpublishedSpirit, library.note)
        library.hub.forEach { assertNull(publishedSpiritText(it.id)) }
        library.categories.forEach { assertNull(publishedSpiritText(it.id)) }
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
