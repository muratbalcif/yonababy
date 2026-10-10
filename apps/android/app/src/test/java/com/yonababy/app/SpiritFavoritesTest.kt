package com.yonababy.app

import com.yonababy.app.feature.spirit.model.SpiritItem
import com.yonababy.app.feature.spirit.page.favoriteCaption
import com.yonababy.app.feature.spirit.page.favoriteFilterKey
import org.junit.Assert.assertEquals
import org.junit.Test

class SpiritFavoritesTest {
    @Test
    fun filterKeepsTypeKeysAndStillAcceptsTheOldLabels() {
        assertEquals("", favoriteFilterKey("Tümü"))
        assertEquals("", favoriteFilterKey(""))
        assertEquals("dua", favoriteFilterKey("Dualar"))
        assertEquals("dua", favoriteFilterKey("dua"))
        assertEquals("ayet", favoriteFilterKey("Ayetler"))
        assertEquals("editorial", favoriteFilterKey("editorial"))
        assertEquals("zikir", favoriteFilterKey("zikir"))
    }

    @Test
    fun captionUsesTheThemeOrATypeDefault() {
        assertEquals("Sabah", favoriteCaption(item("dua", "Sabah")))
        assertEquals("Kaydedilen dua", favoriteCaption(item("dua", "")))
        assertEquals("Kaydedilen ayet", favoriteCaption(item("ayet", "  ")))
        assertEquals("Kaynaklı metin", favoriteCaption(item("note", "")))
    }

    private fun item(type: String, theme: String) = SpiritItem(
        id = "1",
        type = type,
        title = "Başlık",
        summary = "",
        body = "",
        sources = emptyList(),
        theme = theme,
    )
}
