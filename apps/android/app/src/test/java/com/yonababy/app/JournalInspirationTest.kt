package com.yonababy.app

import com.yonababy.app.feature.journal.model.JournalInspiration
import com.yonababy.app.feature.journal.model.JournalInspirationCategory
import org.junit.Assert.*
import org.junit.Test

class JournalInspirationTest {
    @Test fun eachCategoryHasFifteenDistinctNonEmptyStarters() {
        val all = JournalInspirationCategory.entries.flatMap { category ->
            val starters = (0 until 15).map { JournalInspiration.suggestion(category, it) }
            assertEquals(15, starters.toSet().size)
            assertTrue(starters.all { it.isNotBlank() })
            starters
        }
        assertEquals(45, all.toSet().size)
    }

    @Test fun browsingWrapsWithoutChangingTheDraft() {
        val category = JournalInspirationCategory.LETTER
        assertEquals(JournalInspiration.suggestion(category, 0), JournalInspiration.suggestion(category, 15))
        assertNotEquals(JournalInspiration.suggestion(category, 0), JournalInspiration.suggestion(category, 1))
    }

    @Test fun insertionPreservesExistingTextIncludingWhitespace() {
        assertEquals("Bugün sana…", JournalInspiration.append("", "Bugün sana…"))
        assertEquals("Kendi yazım  \n\n\nBugün sana…", JournalInspiration.append("Kendi yazım  \n", "Bugün sana…"))
    }

    @Test fun insertionNeverTruncatesTheDraftOrExceedsTheApiLimit() {
        assertNull(JournalInspiration.append("a".repeat(3998), "x"))
        assertEquals(4000, JournalInspiration.append("a".repeat(3997), "x")?.length)
        assertNull(JournalInspiration.append("Anım", "  "))
        assertNull(JournalInspiration.append("😀".repeat(1999), "x"))
    }
}
