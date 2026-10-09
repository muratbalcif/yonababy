package com.yonababy.app.feature.daily.model

import java.time.Duration
import java.time.Instant
import java.time.ZoneId

data class DailySource(val title: String, val url: String?, val organization: String?)

data class DailyItem(
    val id: String,
    val title: String,
    val summary: String,
    val body: String,
    val category: String,
    val date: String,
    val sources: List<DailySource>,
)

data class DailyPage(val date: String, val item: DailyItem?, val readings: List<DailyItem> = emptyList())

data class DailyNotificationPref(val enabled: Boolean, val time: String?)

private val labels = mapOf(
    "message" to "Günün mesajı",
    "growth" to "Gebelik ve bebek gelişimi",
    "advice" to "Anne adayına öneriler",
    "care" to "Beslenme ve sağlıklı yaşam",
    "spirit" to "Manevi içerikler",
    "motivation" to "Günlük motivasyon",
    "rest" to "Kendine zaman",
    "caution" to "Dikkat edilmesi gerekenler",
    "general" to "Genel",
)

val dailyUserCategories = listOf(
    "message",
    "growth",
    "advice",
    "care",
    "spirit",
    "motivation",
    "rest",
    "caution",
)

fun dailyCategoryLabel(category: String): String = labels[category] ?: "Günlük içerik"

enum class DailyCatalog {
    Loading,
    Failed,
    Empty,
    Ready,
}

/** Liste, ana sayfanın yüklediği `readings` dizisini kullanır. Satır başına istek açılmaz. */
fun dailyCatalog(date: String?, notice: String?, count: Int): DailyCatalog {
    if (count > 0) {
        return DailyCatalog.Ready
    }
    if (!notice.isNullOrBlank() && date == null) {
        return DailyCatalog.Failed
    }
    if (date == null) {
        return DailyCatalog.Loading
    }
    return DailyCatalog.Empty
}

fun dailyItemOrNull(
    id: String,
    title: String,
    summary: String,
    body: String,
    category: String,
    date: String,
    sources: List<DailySource>,
): DailyItem? {
    if (id.isBlank() || title.isBlank() || body.isBlank() || category !in labels || !date.matches(Regex("\\d{4}-\\d{2}-\\d{2}"))) {
        return null
    }
    return DailyItem(id, title.trim(), summary.trim(), body.trim(), category, date, sources.filter { it.title.isNotBlank() })
}

fun dailyNoticeDue(enabled: Boolean, title: String?, contentDate: String?, shownDate: String?, today: String): Boolean {
    return enabled && !title.isNullOrBlank() && !contentDate.isNullOrBlank() && contentDate <= today && shownDate != today
}

fun nextIstanbulDelayMillis(nowMillis: Long, hour: Int, minute: Int): Long {
    val zone = ZoneId.of("Europe/Istanbul")
    val now = Instant.ofEpochMilli(nowMillis).atZone(zone)
    var target = now.withHour(hour).withMinute(minute).withSecond(0).withNano(0)
    if (!target.isAfter(now)) {
        target = target.plusDays(1)
    }
    return Duration.between(now, target).toMillis()
}
