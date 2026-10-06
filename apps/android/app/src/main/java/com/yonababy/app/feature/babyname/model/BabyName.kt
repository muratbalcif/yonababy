package com.yonababy.app.feature.babyname.model

const val babyNamePageSize = 20

data class BabyTrait(val key: String, val name: String)

data class BabyNameCard(
    val id: String,
    val name: String,
    val traitNames: List<String>,
    val callout: String?,
    val favorited: Boolean,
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
