package com.yonababy.app

import com.yonababy.app.feature.journal.model.JournalEntry
import com.yonababy.app.feature.journal.model.storySections
import com.yonababy.app.feature.pregnancy.model.birthDateBounds
import com.yonababy.app.feature.pregnancy.model.birthDateIssue
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BirthStoryTest {
    private val today = LocalDate.of(2026, 10, 10)

    @Test
    fun birthDateRejectsFutureAndDatesBeforeTheStart() {
        assertEquals("Doğum tarihi bugünden sonra olamaz.", birthDateIssue("2026-10-11", "2026-07-01", today))
        assertEquals("Doğum tarihi gebelik başlangıcından önce olamaz.", birthDateIssue("2026-06-01", "2026-07-01", today))
        assertEquals("Bu tarih geçerli değil.", birthDateIssue("2026-02-31", "2026-07-01", today))
        assertNull(birthDateIssue("2026-10-10", "2026-07-01", today))
    }

    @Test
    fun birthPickerRunsFromTheStartThroughToday() {
        val bounds = birthDateBounds("2026-07-01", today)
        assertEquals(LocalDate.of(2026, 7, 1), bounds.start)
        assertEquals(today, bounds.endInclusive)
        assertEquals(today.minusYears(1), birthDateBounds(null, today).start)
    }

    @Test
    fun storyKeepsOriginalTextInWeekOrder() {
        val sections = storySections(listOf(
            memory("2", 20, 1, "2026-09-01", "İkinci metin"),
            memory("1", 8, 3, "2026-08-02", "İlk metin"),
            memory("3", 8, 1, "2026-08-01", "Aynı hafta"),
        ))
        assertEquals(listOf(8, 20), sections.map { it.week })
        assertEquals(listOf("Aynı hafta", "İlk metin"), sections[0].entries.map { it.body })
        assertEquals("İkinci metin", sections[1].entries[0].body)
    }

    @Test
    fun emptyStoryHasNoSections() {
        assertTrue(storySections(emptyList()).isEmpty())
    }
}

private fun memory(id: String, week: Int, day: Int, date: String, body: String) = JournalEntry(
    id = id,
    title = "Anı $id",
    displayTitle = "Anı $id",
    body = body,
    preview = body,
    entryDate = date,
    pregnancyWeek = week,
    pregnancyDay = day,
    mood = "peaceful",
    entryType = "note",
    createdAt = date,
    updatedAt = date,
)
