package com.yonababy.app.feature.babyname.model

const val babyNamePageSize = 20

data class BabyTrait(val key: String, val name: String)

data class BabyNameCard(
    val id: String,
    val name: String,
    val gender: String?,
    val origin: String?,
    val meaning: String?,
    val traitNames: List<String>,
    val favorited: Boolean,
)

data class BabyNameQuery(
    val seed: String,
    val gender: String = "unknown",
    val traits: List<String> = emptyList(),
    val search: String = "",
    val favorites: Boolean = false,
)

data class BabyNamePage(val items: List<BabyNameCard>, val nextCursor: String?, val hasMore: Boolean)

fun toggleBabyTrait(selected: List<String>, key: String): List<String>? {
    if (selected.contains(key)) {
        return selected.filterNot { it == key }
    }
    if (selected.size >= 3) {
        return null
    }
    return selected + key
}

private val turkish = java.util.Locale.forLanguageTag("tr")
private val writableName = Regex("^\\p{L}[\\p{L}'’.\\- ]{1,39}$")

/** Aranan isim listede yoksa olduğu gibi kaydedilebilir. Kural sunucudaki isim kuralıyla aynıdır. */
fun ownBabyName(search: String, names: List<BabyNameCard>): String? {
    val clean = search.trim().replace(Regex("\\s+"), " ")
    if (!writableName.matches(clean)) return null
    return clean.takeIf { names.none { it.name.lowercase(turkish) == clean.lowercase(turkish) } }
}

fun babyTraitEmoji(key: String): String = when (key) {
    "strong" -> "🦁"
    "adventurous" -> "🧭"
    "peaceful" -> "🌿"
    "bright" -> "✨"
    "free" -> "🌊"
    "loving" -> "💕"
    "leader" -> "👑"
    "mysterious" -> "🌙"
    "elegant" -> "🌸"
    "brave" -> "🔥"
    "wise" -> "🧠"
    "creative" -> "🎨"
    "nature" -> "🌱"
    "spiritual" -> "🤍"
    else -> "•"
}
