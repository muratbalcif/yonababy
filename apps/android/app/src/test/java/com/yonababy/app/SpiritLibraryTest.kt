package com.yonababy.app

import com.yonababy.app.spirit.publishedSpiritText
import com.yonababy.app.spirit.spiritLibrary
import com.yonababy.app.spirit.unpublishedSpirit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SpiritLibraryTest {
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
}
