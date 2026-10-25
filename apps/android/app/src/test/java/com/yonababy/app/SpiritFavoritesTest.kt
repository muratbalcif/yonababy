package com.yonababy.app

import com.yonababy.app.feature.spirit.model.SpiritItem
import com.yonababy.app.feature.spirit.page.favoriteEmptyKey
import com.yonababy.app.feature.spirit.page.favoriteFilterKey
import com.yonababy.app.feature.spirit.page.favoriteItems
import com.yonababy.app.feature.spirit.page.favoriteKindKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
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
    fun filterUsesTheLoadedListAndDropsAHiddenRow() {
        val items = listOf(
            item("1", "dua"),
            item("2", "ayet"),
            item("3", "editorial"),
            item("4", "zikir"),
        )
        assertEquals(listOf("1", "2", "3", "4"), favoriteItems(items, "Tümü").map { it.id })
        assertEquals(listOf("2"), favoriteItems(items, "Ayetler").map { it.id })
        assertEquals(listOf("3"), favoriteItems(items, "editorial").map { it.id })
        assertTrue(favoriteItems(items, "zikir", hidden = setOf("4")).isEmpty())
        assertEquals(listOf("1", "2", "3"), favoriteItems(items, "", hidden = setOf("4")).map { it.id })
    }

    @Test
    fun emptyCopyFollowsTheSelectedKind() {
        assertEquals("", favoriteEmptyKey("Tümü"))
        assertEquals("dua", favoriteEmptyKey("Dualar"))
        assertEquals("ayet", favoriteEmptyKey("ayet"))
        assertEquals("editorial", favoriteEmptyKey("Yazılar"))
        assertEquals("zikir", favoriteEmptyKey("Zikirler"))
    }

    @Test
    fun kindLabelStaysWithTheContentType() {
        assertEquals("dua", favoriteKindKey("dua"))
        assertEquals("ayet", favoriteKindKey("ayet"))
        assertEquals("editorial", favoriteKindKey("editorial"))
        assertEquals("zikir", favoriteKindKey("zikir"))
        assertEquals("hadis", favoriteKindKey("hadis"))
        assertEquals("other", favoriteKindKey("note"))
    }

    private fun item(id: String, type: String) = SpiritItem(
        id = id,
        type = type,
        title = "Başlık",
        summary = "",
        body = "Kısa metin",
        sources = emptyList(),
    )
}
