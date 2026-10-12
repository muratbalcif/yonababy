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
                R.drawable.onboarding_couple,
            ),
            introSlides.map { it.art },
        )
        val spouse = introSlides.last()
        assertEquals("Bu yolculuk birlikte daha güzel 💕", spouse.title)
        assertEquals(false, spouse.title.contains("Eşimi Davet Et"))
        assertEquals(true, spouse.note.contains("eşinizle paylaşabilirsiniz"))
    }
}
