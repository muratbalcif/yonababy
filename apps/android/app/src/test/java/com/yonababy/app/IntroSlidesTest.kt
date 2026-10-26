package com.yonababy.app

import com.yonababy.app.feature.auth.page.introSlides
import org.junit.Assert.assertEquals
import org.junit.Test

class IntroSlidesTest {
    @Test
    fun introShowsGrowthSpiritAndJournalArt() {
        assertEquals(
            listOf(
                R.drawable.onboarding_growth,
                R.drawable.onboarding_spirit,
                R.drawable.onboarding_journal,
            ),
            introSlides.map { it.art },
        )
        val journal = introSlides.last()
        assertEquals("Anılarını sakla", journal.title)
        assertEquals(false, journal.title.contains("Eşimi Davet Et"))
        assertEquals(true, journal.note.contains("Profil"))
    }
}
