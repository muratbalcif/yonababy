package com.yonababy.app

import com.yonababy.app.feature.journal.model.journalSampleSize
import com.yonababy.app.feature.journal.model.journalComposerTypes
import com.yonababy.app.feature.journal.model.journalDateLabel
import com.yonababy.app.feature.journal.model.journalDisplayTitle
import com.yonababy.app.feature.journal.model.journalErrorCopy
import com.yonababy.app.feature.journal.model.journalFeelingChoices
import com.yonababy.app.feature.journal.model.journalLetterHeading
import com.yonababy.app.feature.journal.model.journalListDate
import com.yonababy.app.feature.journal.model.journalListBadge
import com.yonababy.app.feature.journal.model.journalMoodLabel
import com.yonababy.app.feature.journal.model.journalWeekLabel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class JournalTextTest {
    @Test
    fun displayTitleUsesTheFirstLineWithoutChangingTheNote() {
        assertEquals("İlk satır", journalDisplayTitle(null, "İlk satır\nİkinci", "2026-10-03"))
        assertEquals("Başlık", journalDisplayTitle("  Başlık  ", "Not", "2026-10-03"))
        assertEquals("2026-10-03", journalDisplayTitle("  ", "   ", "2026-10-03"))
    }

    @Test
    fun composerOffersAJournalALetterAndAFeeling() {
        assertEquals(listOf("note", "letter", "feeling"), journalComposerTypes(null))
        assertEquals(listOf("note", "letter", "feeling", "moment"), journalComposerTypes("moment"))
        assertEquals("Mutlu", journalMoodLabel("happy"))
        assertEquals("Şükür dolu", journalMoodLabel("grateful"))
        assertEquals("Huzur", journalMoodLabel("huzur"))
        assertEquals("😊 Mutlu", journalListBadge("note", "happy"))
        assertEquals("💌 Bebeğime mektup", journalListBadge("letter", "happy"))
        assertEquals("Atlas için bir mektup yaz", journalLetterHeading("Atlas"))
        assertEquals("Bebeğime mektup", journalLetterHeading("  "))
        assertEquals("06 Ekim", journalDateLabel("2026-10-06", false))
        assertEquals("06 Ekim 2026", journalDateLabel("2026-10-06", true))
        assertEquals("8 Ekim 2026", journalListDate("2026-10-08"))
        assertEquals("12 Ekim 2026", journalListDate("2026-10-12"))
        assertEquals("12. Hafta", journalWeekLabel(12, 3, false))
        assertEquals("12. Hafta, 3. gün", journalWeekLabel(12, 3, true))
        assertEquals(listOf("happy", "peaceful", "emotional", "anxious", "tired", "excited", "grateful", "overwhelmed"), journalFeelingChoices(null))
        assertFalse(journalFeelingChoices(null).any { it.contains("photo") || it.contains("camera") })
        assertEquals(1, journalSampleSize(800, 600, 1280))
        assertEquals(4, journalSampleSize(8000, 6000, 1280))
        assertEquals("Not boş bırakılamaz.", journalErrorCopy(400, "Not boş bırakılamaz."))
        assertEquals("Bir sorun oluştu. Lütfen tekrar deneyin.", journalErrorCopy(500, "Internal Server Error"))
    }
}
