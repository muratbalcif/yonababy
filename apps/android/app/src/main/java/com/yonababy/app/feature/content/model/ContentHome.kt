package com.yonababy.app.feature.content.model

import com.yonababy.core.watchface.localization.localized

fun contentMessageLine(summary: String?, body: String?, notice: String?): String {
    val published = summary?.trim().orEmpty().ifBlank { body?.trim().orEmpty() }
    if (published.isNotBlank()) {
        return published
    }
    return notice?.trim().orEmpty().ifBlank { localized("there_no_published_daily_reading_today") }
}

fun contentSizeLine(comparison: String?, growthEnabled: Boolean): String? {
    if (!growthEnabled) {
        return null
    }
    val name = comparison?.trim().orEmpty()
    if (name.isEmpty()) {
        return null
    }
    return localized("loc_contenthome_bebegin_bu_hafta_buyuklugunde", name)
}
