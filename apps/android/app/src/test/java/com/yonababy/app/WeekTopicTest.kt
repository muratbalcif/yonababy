package com.yonababy.app

import com.yonababy.app.feature.guide.model.GuideCard
import com.yonababy.app.feature.guide.model.guideForWeek
import com.yonababy.app.feature.pregnancy.model.WeekTopic
import com.yonababy.app.feature.pregnancy.model.weekTopicItems
import com.yonababy.app.feature.pregnancy.model.weekTrimester
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WeekTopicTest {
    @Test
    fun sentencesKeepTheirWordsAndOrder() {
        val text = "Bu hafta büyüme sürer. Kalp atışı düzenlidir. Yaklaşık 14. Haftada belirginleşir. Kemikler sertleşir."
        val items = weekTopicItems(text, WeekTopic.baby)
        assertEquals(listOf(WeekTopic.Growth, WeekTopic.Heart, WeekTopic.Bones), items.map { it.topic })
        assertEquals(text, items.joinToString(" ") { it.text })
    }

    @Test
    fun paragraphsStaySeparateAndEmptyTextHasNoRow() {
        val items = weekTopicItems("Dinlenmeye zaman ayır.\n\nŞiddetli ağrı olursa doktoruna başvur.", WeekTopic.mother)
        assertEquals(listOf(WeekTopic.Care, WeekTopic.Attention), items.map { it.topic })
        assertTrue(weekTopicItems("  ", WeekTopic.baby).isEmpty())
    }

    @Test
    fun articlesFollowTheBrowsedWeek() {
        val cards = listOf(GuideCard("a", minPregnancyDay = 98, maxPregnancyDay = 104), GuideCard("b", minPregnancyDay = 105), GuideCard("c"))
        assertEquals(listOf("a"), guideForWeek(cards, 14).map { it.slug })
        assertEquals(listOf("b"), guideForWeek(cards, 15).map { it.slug })
    }

    @Test
    fun trimesterFollowsTheServerLimits() {
        assertEquals(listOf(1, 2, 2, 3), listOf(13, 14, 27, 28).map(::weekTrimester))
    }
}
