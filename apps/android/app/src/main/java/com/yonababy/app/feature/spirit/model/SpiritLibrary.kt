package com.yonababy.app.feature.spirit.model

data class SpiritSource(
    val title: String,
    val url: String?,
    val organization: String?,
)

data class SpiritItem(
    val id: String,
    val type: String,
    val title: String,
    val summary: String,
    val body: String,
    val sources: List<SpiritSource>,
    val arabicText: String = "",
    val transliteration: String = "",
    val mealSource: String = "",
    val surahName: String = "",
    val surahNumber: Int? = null,
    val ayahNumber: Int? = null,
    val theme: String = "",
    val weekStart: Int? = null,
    val weekEnd: Int? = null,
)

data class SpiritPlace(
    val id: String,
    val title: String,
    val group: String,
)

data class SpiritTheme(
    val slug: String,
    val label: String,
    val kind: String,
)

data class SpiritCatalog(
    val items: List<SpiritItem>,
    val daily: SpiritItem?,
)

data class SpiritJourney(
    val date: String,
    val week: Int?,
    val intention: SpiritItem?,
    val prayer: SpiritItem?,
    val reading: SpiritItem?,
    val reflection: SpiritItem?,
    val dhikr: SpiritItem?,
    val prompt: String,
    val babyNote: String?,
)

data class SpiritWeekBoard(
    val items: List<SpiritItem>,
    val matched: Boolean,
)

data class SpiritLibrary(
    val closed: Boolean,
    val note: String,
    val hub: List<SpiritPlace>,
    val categories: List<SpiritPlace>,
)

const val unpublishedSpirit = "Onaylı ve yayımlanmış içerik henüz yok. Kaynağı olmayan metin gösterilmez."

fun spiritLibrary(enabled: Boolean): SpiritLibrary {
    if (!enabled) {
        return SpiritLibrary(
            closed = true,
            note = "Manevi içerikler kapalı.",
            hub = emptyList(),
            categories = emptyList(),
        )
    }
    return SpiritLibrary(
        closed = false,
        note = unpublishedSpirit,
        hub = listOf(
            SpiritPlace("dua", "Haftanın duası", "dua"),
            SpiritPlace("writing", "İlham verici yazı", "editorial"),
            SpiritPlace("verse", "Kur'an'dan bir ayet", "ayet"),
            SpiritPlace("dhikr", "Günün zikri", "zikir"),
        ),
        categories = emptyList(),
    )
}

fun publishedSpiritText(id: String): String? = null

private val spiritTypes = setOf("ayet", "hadis", "dua", "editorial", "zikir")

fun spiritItemOrNull(
    id: String,
    type: String,
    title: String,
    summary: String,
    body: String,
    sources: List<SpiritSource>,
    arabicText: String = "",
    transliteration: String = "",
    mealSource: String = "",
    surahName: String = "",
    surahNumber: Int? = null,
    ayahNumber: Int? = null,
    theme: String = "",
    weekStart: Int? = null,
    weekEnd: Int? = null,
): SpiritItem? {
    val usable = sources.filter { it.title.isNotBlank() }
    if (id.isBlank() || type !in spiritTypes || title.isBlank() || body.isBlank() || usable.isEmpty()) {
        return null
    }
    return SpiritItem(
        id.trim(),
        type,
        title.trim(),
        summary.trim(),
        body.trim(),
        usable,
        arabicText.trim(),
        transliteration.trim(),
        mealSource.trim(),
        surahName.trim(),
        surahNumber,
        ayahNumber,
        theme.trim(),
        weekStart,
        weekEnd,
    )
}

fun spiritWeekBoard(items: List<SpiritItem>, week: Int?): SpiritWeekBoard {
    val general = items.filter { it.weekStart == null && it.weekEnd == null }
    if (week == null) {
        return SpiritWeekBoard(if (general.isEmpty()) items else general, false)
    }
    val matched = items.filter { item ->
        val start = item.weekStart ?: return@filter false
        val end = item.weekEnd ?: return@filter false
        week in start..end
    }
    if (matched.isNotEmpty()) {
        return SpiritWeekBoard(matched, true)
    }
    return SpiritWeekBoard(general, false)
}

fun spiritShareText(item: SpiritItem): String {
    val place = listOf(item.surahName, item.surahNumber?.toString(), item.ayahNumber?.let { "ayet $it" })
        .filter { !it.isNullOrBlank() }
        .joinToString(" ")
    val meal = item.mealSource.takeIf { it.isNotBlank() }?.let { "Meal kaynağı: $it. Bu meal tek yorum değildir." }
    val sources = item.sources.joinToString("\n") { source ->
        listOf(source.title, source.organization, source.url).filter { !it.isNullOrBlank() }.joinToString(" · ")
    }
    return listOf(item.title, place, item.arabicText, item.transliteration, item.body, meal, sources)
        .filter { !it.isNullOrBlank() }
        .joinToString("\n\n")
}

fun spiritItemsOf(items: List<SpiritItem>, type: String): List<SpiritItem> = items.filter { it.type == type }

fun spiritLoadMessage(status: Int?, message: String?): String =
    if (status == null) "Bağlantı kurulamadı. Daha önce görüntülediğin içerikler kullanılabilir." else message?.ifBlank { null } ?: "Manevi içerik alınamadı."

fun spiritFavoriteMessage(status: Int?, message: String?): String =
    if (status == null) "Bağlantı yok. Favori kaydedilemedi." else message?.ifBlank { null } ?: "Favori kaydedilemedi."
