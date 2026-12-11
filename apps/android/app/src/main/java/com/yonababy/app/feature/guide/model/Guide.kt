package com.yonababy.app.feature.guide.model

data class GuideCategory(
    val slug: String = "",
    val titleTr: String = "",
    val titleEn: String = "",
    val description: String? = null,
    val sortOrder: Int = 0,
)

data class GuideCard(
    val slug: String = "",
    val titleTr: String = "",
    val summaryTr: String = "",
    val categorySlug: String = "",
    val categoryTitleTr: String = "",
    val readingMinutes: Int = 1,
    val publishedAt: String? = null,
    val minPregnancyDay: Int? = null,
    val maxPregnancyDay: Int? = null,
    val coverImageKey: String? = null,
    val saved: Boolean = false,
    val forYourWeek: Boolean = false,
)

data class GuidePage(
    val items: List<GuideCard> = emptyList(),
    val nextOffset: Int? = null,
)

data class GuideSuggested(
    val gestationalDay: Int? = null,
    val week: Int? = null,
    val noticeTr: String = "",
    val items: List<GuideCard> = emptyList(),
)

data class GuideSource(
    val sourceTitle: String = "",
    val publisher: String = "",
    val sourceUrl: String = "",
    val publicationYear: Int = 0,
    val publicationNumber: String = "",
    val sourcePageStart: Int = 0,
    val sourcePageEnd: Int = 0,
    val verifiedAt: String = "",
    val citation: String = "",
)

data class GuideArticle(
    val slug: String = "",
    val titleTr: String = "",
    val summaryTr: String = "",
    val bodyTr: String = "",
    val categorySlug: String = "",
    val categoryTitleTr: String = "",
    val readingMinutes: Int = 1,
    val publishedAt: String? = null,
    val coverImageKey: String? = null,
    val saved: Boolean = false,
    val updatedAt: String = "",
    val noticeTr: String = "",
    val sources: List<GuideSource> = emptyList(),
)

fun shouldLoadSuggested(userId: String, loadedFor: String?, ready: Boolean): Boolean {
    if (userId.isBlank()) return false
    return loadedFor != userId || !ready
}

/** İncelenen haftanın günleriyle kesişen yazılar. Aralığı olmayan yazı haftaya özel sayılmaz. */
fun guideForWeek(cards: List<GuideCard>, week: Int): List<GuideCard> = cards.filter { card ->
    val from = card.minPregnancyDay
    val to = card.maxPregnancyDay
    (from != null || to != null) && (from ?: 0) <= week * 7 + 6 && (to ?: Int.MAX_VALUE) >= week * 7
}.take(6)
