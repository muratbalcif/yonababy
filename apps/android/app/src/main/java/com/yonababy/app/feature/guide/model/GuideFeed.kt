package com.yonababy.app.feature.guide.model

import com.yonababy.app.feature.ads.model.guideNativeAfter

sealed interface GuideFeedRow {
    data class Article(val card: GuideCard) : GuideFeedRow
    data class Ad(val afterSlug: String) : GuideFeedRow
}

fun guideFeed(cards: List<GuideCard>, adsOpen: Boolean): List<GuideFeedRow> = buildList {
    cards.forEachIndexed { index, card ->
        add(GuideFeedRow.Article(card))
        if (adsOpen && guideNativeAfter(index, cards.size)) add(GuideFeedRow.Ad(card.slug))
    }
}

fun guideFeedKey(row: GuideFeedRow): String = when (row) {
    is GuideFeedRow.Article -> "article-${row.card.slug}"
    is GuideFeedRow.Ad -> "ad-${row.afterSlug}"
}
