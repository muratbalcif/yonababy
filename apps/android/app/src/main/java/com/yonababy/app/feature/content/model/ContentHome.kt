package com.yonababy.app.feature.content.model

fun contentMessageLine(summary: String?, body: String?, notice: String?): String {
    val published = summary?.trim().orEmpty().ifBlank { body?.trim().orEmpty() }
    if (published.isNotBlank()) {
        return published
    }
    return notice?.trim().orEmpty().ifBlank { "Bugün için yayımlanmış bir günlük içerik yok." }
}

fun contentSizeLine(comparison: String?, growthEnabled: Boolean): String? {
    if (!growthEnabled) {
        return null
    }
    val name = comparison?.trim().orEmpty()
    if (name.isEmpty()) {
        return null
    }
    return "Bebeğin bu hafta $name büyüklüğünde."
}
