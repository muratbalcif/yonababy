package com.yonababy.app.feature.daily.model

import com.yonababy.core.watchface.localization.localized

import com.yonababy.app.feature.pregnancy.model.formatIsoDateTr
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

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

private val labels get() = mapOf(
    "message" to localized("loc_dailycontent_gunun_mesaji"),
    "growth" to localized("loc_dailycontent_gebelik_ve_bebek_gelisimi"),
    "advice" to localized("loc_dailycontent_anne_adayina_oneriler"),
    "care" to localized("loc_dailycontent_beslenme_ve_saglikli_yasam"),
    "spirit" to localized("spiritual_readings"),
    "motivation" to localized("loc_dailycontent_gunluk_motivasyon"),
    "rest" to localized("loc_dailycontent_kendine_zaman"),
    "caution" to localized("loc_dailycontent_dikkat_edilmesi_gerekenler"),
    "general" to localized("loc_dailycontent_genel"),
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

fun dailyCategoryLabel(category: String): String = labels[category] ?: localized("daily_reading")

fun formatDailyPublishedDate(iso: String, locale: Locale): String {
    val parsed = runCatching { LocalDate.parse(iso) }.getOrNull() ?: return iso
    if (locale.language == "tr") return formatIsoDateTr(iso)
    return DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).withLocale(locale).format(parsed)
}

fun dailySummaryVisible(summary: String, body: String): Boolean {
    val text = summary.trim()
    return text.isNotEmpty() && text != body.trim()
}

fun dailyShareText(title: String, summary: String, body: String): String {
    val heading = title.trim()
    val note = summary.trim().ifEmpty { body.trim() }
    return if (note.isEmpty() || note == heading) heading else "$heading\n\n$note"
}

fun dailySourceHttpUrl(url: String?): String? {
    val raw = url?.trim().orEmpty()
    if (!raw.startsWith("https://") && !raw.startsWith("http://")) return null
    return raw
}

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
