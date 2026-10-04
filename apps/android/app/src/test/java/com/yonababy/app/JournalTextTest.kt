package com.yonababy.app

import com.yonababy.app.feature.journal.model.journalDisplayTitle
import org.junit.Assert.assertEquals
import org.junit.Test

class JournalTextTest {
    @Test
    fun displayTitleUsesTheFirstLineWithoutChangingTheNote() {
        assertEquals("İlk satır", journalDisplayTitle(null, "İlk satır\nİkinci", "2026-10-03"))
        assertEquals("Başlık", journalDisplayTitle("  Başlık  ", "Not", "2026-10-03"))
        assertEquals("2026-10-03", journalDisplayTitle("  ", "   ", "2026-10-03"))
    }
}
