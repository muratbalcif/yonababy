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
    }
}
