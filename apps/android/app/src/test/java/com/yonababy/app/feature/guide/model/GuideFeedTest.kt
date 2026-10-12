package com.yonababy.app.feature.guide.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GuideFeedTest {
    @Test
    fun adsFollowEachFullTrioWhenAnotherArticleRemains() {
        val cards = (1..7).map { GuideCard(slug = "yazi-$it", titleTr = "Başlık $it") }
        val feed = guideFeed(cards, adsOpen = true)
        val keys = feed.map(::guideFeedKey)
        assertEquals(keys.size, keys.toSet().size)
        assertEquals(
            listOf(
                "article-yazi-1",
                "article-yazi-2",
                "article-yazi-3",
                "ad-yazi-3",
                "article-yazi-4",
                "article-yazi-5",
                "article-yazi-6",
                "ad-yazi-6",
                "article-yazi-7",
            ),
            keys,
        )
    }

    @Test
    fun exactTrioAndClosedAdsLeaveNoAd() {
        val cards = (1..3).map { GuideCard(slug = "yazi-$it", titleTr = "Başlık $it") }
        assertTrue(guideFeed(cards, adsOpen = true).none { it is GuideFeedRow.Ad })
        val six = (1..6).map { GuideCard(slug = "yazi-$it", titleTr = "Başlık $it") }
        assertTrue(guideFeed(six, adsOpen = false).none { it is GuideFeedRow.Ad })
        assertEquals(listOf("ad-yazi-3"), guideFeed(six, adsOpen = true).filterIsInstance<GuideFeedRow.Ad>().map { "ad-${it.afterSlug}" })
    }
}
