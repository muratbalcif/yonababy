package com.yonababy.app.feature.home.model

fun homeDiscoveryPreview(title: String, summary: String, body: String): String {
    val heading = title.trim()
    val note = summary.trim()
    if (note.isNotEmpty() && note != heading) return note
    val full = body.trim()
    if (full.isNotEmpty() && full != heading) return full
    return ""
}

fun homeDiscoveryWeek(week: Int?): Int? = week?.takeIf { it >= 0 }
