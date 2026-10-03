package com.yonababy.app.spirit

data class SpiritPlace(
    val id: String,
    val title: String,
    val group: String,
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
        categories = listOf(
            SpiritPlace("duas", "Dualar", "dua"),
            SpiritPlace("verses", "Kur'an'dan ayetler", "ayet"),
            SpiritPlace("hadith", "Peygamberimizden öğütler", "hadis"),
            SpiritPlace("writings", "İlham verici yazılar", "editorial"),
            SpiritPlace("dhikrs", "Zikirler", "zikir"),
            SpiritPlace("calm", "Ruh sağlığı ve huzur", "note"),
        ),
    )
}

fun publishedSpiritText(id: String): String? = null
