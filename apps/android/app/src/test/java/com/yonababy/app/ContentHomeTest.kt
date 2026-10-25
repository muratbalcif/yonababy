package com.yonababy.app

import com.yonababy.app.feature.content.model.contentMessageLine
import com.yonababy.app.feature.content.model.contentSizeLine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ContentHomeTest {
    @Test
    fun messageUsesPublishedTextAndDoesNotInventAQuote() {
        assertEquals("Yayımlanmış özet", contentMessageLine("Yayımlanmış özet", "gövde", null))
        assertEquals("Yayımlanmış gövde", contentMessageLine(" ", "Yayımlanmış gövde", null))
        assertEquals("Bugün için yayımlanmış bir günlük içerik yok.", contentMessageLine(null, null, null))
        assertEquals("Bağlantı yok.", contentMessageLine(null, null, "Bağlantı yok."))
    }

    @Test
    fun sizeLineNeedsAPublishedComparisonAndTheGrowthPreference() {
        assertEquals("Bebeğin bu hafta limon büyüklüğünde.", contentSizeLine("limon", true))
        assertNull(contentSizeLine("limon", false))
        assertNull(contentSizeLine(" ", true))
    }
}
