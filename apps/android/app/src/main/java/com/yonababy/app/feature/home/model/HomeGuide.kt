package com.yonababy.app.feature.home.model

import com.yonababy.app.feature.guide.model.GuideCard

const val HOME_GUIDE_LIMIT = 3

fun homeGuideCards(items: List<GuideCard>): List<GuideCard> =
    items.filter { it.slug.isNotBlank() && it.titleTr.isNotBlank() }.take(HOME_GUIDE_LIMIT)

fun guideCoverHttps(key: String?): String? = key?.trim()?.takeIf { it.startsWith("https://") }

fun guideWeekRange(minDay: Int?, maxDay: Int?): IntRange? {
    if (minDay == null || maxDay == null || minDay < 0 || maxDay < minDay) return null
    return (minDay / 7)..(maxDay / 7)
}
