package com.yonababy.app.feature.spirit.model

data class SpiritSource(
    val title: String,
    val url: String?,
    val organization: String?,
)

data class QuranVerse(
    val verseKey: String,
    val chapterNumber: Int,
    val verseNumber: Int,
    val chapterName: String,
    val arabicText: String,
    val translationText: String,
    val translationName: String,
    val source: String,
)

data class RelatedHadith(
    val id: String,
    val title: String,
    val collection: String = "",
    val hadithNumber: String = "",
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
    val quranVerse: QuranVerse? = null,
    val relatedHadiths: List<RelatedHadith> = emptyList(),
    val purpose: String = "",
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
    val shownIntention: List<String>? = null,
    val shownPrayer: List<String>? = null,
    val shownReading: List<String>? = null,
    val shownReflection: List<String>? = null,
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
const val intentionEmpty = "Bugün için yayımlanmış bir niyet yok."
const val SPIRIT_REFRESH_NOTICE = "Yeni içerik alınamadı"

fun spiritRefreshRole(kind: String): String? = when (kind) {
    "prayer" -> "prayer"
    "verse" -> "reading"
    "intention" -> "intention"
    "reflection" -> "reflection"
    else -> null
}

fun spiritRefreshLabel(kind: String): String = when (kind) {
    "prayer" -> "Duayı yenile"
    "verse" -> "Ayeti yenile"
    "intention" -> "Niyeti yenile"
    "reflection" -> "Bugün düşün içeriğini yenile"
    else -> "İçeriği yenile"
}

fun spiritRefreshBusy(refreshing: Set<String>, kind: String): Boolean {
    val role = spiritRefreshRole(kind) ?: return true
    return role in refreshing
}

fun spiritRefreshExclude(currentId: String, shown: List<String>?): List<String> {
    return (shown.orEmpty() + currentId).map { it.trim() }.filter { it.isNotEmpty() }.distinct().takeLast(12)
}

fun spiritMomentItem(journey: SpiritJourney, role: String): SpiritItem? = when (role) {
    "prayer" -> journey.prayer
    "reading" -> journey.reading
    "intention" -> journey.intention
    "reflection" -> journey.reflection
    else -> null
}

fun replaceSpiritMoment(journey: SpiritJourney, kind: String, item: SpiritItem): SpiritJourney {
    val role = spiritRefreshRole(kind) ?: return journey
    val current = spiritMomentItem(journey, role)
    if (current?.id == item.id) {
        return journey
    }
    val shown = if (current == null) spiritShown(journey, role) else spiritRefreshExclude(current.id, spiritShown(journey, role))
    return when (role) {
        "prayer" -> journey.copy(prayer = item, shownPrayer = shown)
        "reading" -> journey.copy(reading = item, shownReading = shown)
        "intention" -> journey.copy(intention = item, shownIntention = shown)
        "reflection" -> journey.copy(reflection = item, shownReflection = shown)
        else -> journey
    }
}

fun spiritShown(journey: SpiritJourney, role: String): List<String>? = when (role) {
    "prayer" -> journey.shownPrayer
    "reading" -> journey.shownReading
    "intention" -> journey.shownIntention
    "reflection" -> journey.shownReflection
    else -> null
}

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
    quranVerse: QuranVerse? = null,
    relatedHadiths: List<RelatedHadith> = emptyList(),
    purpose: String = "",
): SpiritItem? {
    val usable = sources.filter { it.title.isNotBlank() }
    if (id.isBlank() || type !in spiritTypes || title.isBlank() || body.isBlank() || (purpose != "intention" && usable.isEmpty())) {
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
        quranVerse,
        relatedHadiths,
        purpose,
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

data class SpiritMoment(
    val item: SpiritItem,
    val kind: String,
)

fun spiritWeekPill(week: Int?, day: Int?): String? = when {
    week != null && day != null -> "$week. Hafta · $day. Gün"
    week != null -> "$week. Hafta"
    else -> null
}

fun spiritCardPreview(item: SpiritItem): String {
    val translation = item.quranVerse?.translationText?.trim().orEmpty()
    val source = if (item.type == "ayet" && translation.isNotEmpty()) translation else item.body.ifBlank { item.summary.ifBlank { item.title } }
    return previewSpiritText(source)
}

fun spiritCardArabic(item: SpiritItem): String? {
    val linked = item.quranVerse?.arabicText?.trim().orEmpty()
    if (linked.isNotEmpty()) {
        return linked
    }
    return item.arabicText.trim().takeIf { item.type == "ayet" && it.isNotEmpty() }
}

fun spiritVerseUnavailable(item: SpiritItem): Boolean =
    item.type == "ayet" && spiritCardArabic(item) == null && item.body.isBlank()

fun spiritQuranReference(chapterName: String, verseNumber: Int): String {
    val name = chapterName.trim()
    val titled = if (name.endsWith("Suresi")) name else "$name Suresi"
    return "$titled · $verseNumber. Ayet"
}

const val spiritVerseMissing = "Bu içerik şu anda görüntülenemiyor."
const val birthPreparationEmpty = "Şu anda yayımlanmış bir içerik bulunmuyor."
const val birthPreparationError = "İçerik yüklenirken bir sorun oluştu."

fun birthVerse(journey: SpiritJourney?): SpiritItem? {
    val reading = journey?.reading ?: return null
    return if (reading.type == "ayet" || reading.quranVerse != null) reading else null
}

fun birthHasContent(journey: SpiritJourney?): Boolean {
    return journey?.prayer != null || birthVerse(journey) != null || journey?.dhikr != null || journey?.intention != null
}

fun previewSpiritText(text: String, limit: Int = 170): String {
    val clean = text.replace(Regex("\\s+"), " ").trim()
    if (clean.length <= limit) {
        return clean
    }
    val window = clean.substring(0, limit + 1)
    val sentence = window.lastIndexOfAny(charArrayOf('.', '!', '?'))
    if (sentence >= limit / 2) {
        return clean.substring(0, sentence + 1).trimEnd()
    }
    val space = window.lastIndexOf(' ')
    val cut = if (space >= limit / 2) space else limit
    return clean.substring(0, cut).trimEnd() + "…"
}

fun journeyStepKinds(journey: SpiritJourney?): List<String> {
    if (journey == null) {
        return emptyList()
    }
    val steps = mutableListOf<String>()
    if (journey.intention != null) {
        steps += "intention"
    }
    if (journey.prayer != null) {
        steps += "prayer"
    }
    journey.reading?.let { item ->
        steps += if (item.type == "ayet") "verse" else "reading"
    }
    journey.reflection?.let { item ->
        if (journey.reading?.id != item.id) {
            steps += "reflection"
        }
    }
    steps += "step"
    return steps
}

fun journeyDoneCount(steps: List<String>, done: Set<String>): Int = steps.count { it in done }

fun journeyFinished(steps: List<String>, done: Set<String>): Boolean =
    steps.isNotEmpty() && steps.all { it in done }

fun spiritMoments(journey: SpiritJourney?): List<SpiritMoment> {
    if (journey == null) {
        return emptyList()
    }
    val moments = mutableListOf<SpiritMoment>()
    journey.intention?.let { moments += SpiritMoment(it, "intention") }
    journey.prayer?.let { moments += SpiritMoment(it, "prayer") }
    journey.reading?.let { item ->
        moments += SpiritMoment(item, if (item.type == "ayet") "verse" else "reading")
    }
    journey.reflection?.let { item ->
        if (moments.none { it.item.id == item.id }) {
            moments += SpiritMoment(item, "reflection")
        }
    }
    journey.dhikr?.let { item ->
        if (moments.none { it.item.id == item.id }) {
            moments += SpiritMoment(item, "dhikr")
        }
    }
    return moments
}

fun spiritVerseReference(item: SpiritItem): String? {
    val name = item.surahName
    val ayah = item.ayahNumber ?: return null
    if (name.isBlank()) {
        return null
    }
    val number = item.surahNumber?.let { "$it/" }.orEmpty()
    return "$name, $number$ayah"
}

fun spiritCalmNotice(error: String?): String {
    if (error.isNullOrBlank() || error.contains("Exception") || error.contains("failed", ignoreCase = true)) {
        return "Daha sonra tekrar bak."
    }
    return error
}

fun spiritOfferRoute(id: String, published: List<SpiritItem>): String {
    val first = published.firstOrNull()
    return when {
        id == "dhikr" -> "dhikr"
        published.size == 1 && first != null -> "item:${first.id}"
        else -> "place:$id"
    }
}

fun spiritOfferItems(items: List<SpiritItem>, week: Int?, type: String): List<SpiritItem> {
    val inBoard = spiritItemsOf(spiritWeekBoard(items, week).items, type)
    if (inBoard.isNotEmpty()) {
        return inBoard
    }
    val general = spiritItemsOf(items.filter { it.weekStart == null && it.weekEnd == null }, type)
    if (general.isNotEmpty()) {
        return general
    }
    return spiritItemsOf(items, type)
}

fun spiritLoadMessage(status: Int?, message: String?): String =
    if (status == null) "Bağlantı kurulamadı. Daha önce görüntülediğin içerikler kullanılabilir." else message?.ifBlank { null } ?: "Manevi içerik alınamadı."

fun spiritFavoriteMessage(status: Int?, message: String?): String =
    if (status == null) "Bağlantı yok. Favori kaydedilemedi." else message?.ifBlank { null } ?: "Favori kaydedilemedi."
