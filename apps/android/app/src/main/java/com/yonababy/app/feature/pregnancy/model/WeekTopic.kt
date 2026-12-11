package com.yonababy.app.feature.pregnancy.model

import java.util.Locale

/**
 * Yayımlanmış düz metni konu satırlarına ayırır. Metin aynen kalır; yalnız başlık ve ikon seçilir.
 * shortcut: konu Türkçe kelime köküyle bulunur, API konu alanı verirse bu dosya kalkar.
 */
enum class WeekTopic(internal val stems: List<String>) {
    Brain(listOf("beyin", "beyn", "sinir", "nöral", "omurilik")),
    Heart(listOf("kalp", "kalb", "dolaşım", "damar")),
    Bones(listOf("kemik", "kas", "iskelet", "kıkırdak")),
    Face(listOf("hatlar", "burun", "burn", "dudak", "çene", "göz", "kaş", "kirpik")),
    Senses(listOf("duyu", "duya", "duyma", "işit", "kulak", "koku", "tat")),
    Movement(listOf("hareket", "tekme", "kıpır", "yutkun")),
    Growth(emptyList()),

    Attention(listOf("doktor", "hekim", "acil", "kanama", "ateş")),
    Nutrition(listOf("beslen", "besin", "protein", "vitamin", "demir", "öğün", "yemek")),
    Care(listOf("dinlen", "uyku", "uyu", "yürüyüş", "egzersiz", "mola")),
    Symptoms(listOf("bulantı", "kabız", "ağrı", "yorgun", "şiş", "kramp", "yanma")),
    Body(emptyList()),
    ;

    companion object {
        val baby = listOf(Brain, Heart, Bones, Face, Senses, Movement, Growth)
        val mother = listOf(Attention, Nutrition, Care, Symptoms, Body)
    }
}

data class WeekTopicItem(val topic: WeekTopic, val text: String)

private val sentenceEnd = Regex("(?<=[^\\d\\s][.!?])\\s+(?=\\p{Lu})")
private val turkish = Locale.forLanguageTag("tr")

fun weekTopicItems(text: String, topics: List<WeekTopic>): List<WeekTopicItem> {
    val paragraphs = weekParagraphs(text)
    val whole = paragraphs.size > 1
    val pieces = if (whole) paragraphs else paragraphs.flatMap { it.split(sentenceEnd) }
    val rows = mutableListOf<WeekTopicItem>()
    pieces.forEach { piece ->
        val words = piece.lowercase(turkish).split(Regex("[^\\p{L}]+"))
        val found = topics
            .map { topic -> topic to words.count { word -> topic.stems.any(word::startsWith) } }
            .filter { it.second > 0 }
            .maxByOrNull { it.second }?.first
        val last = rows.lastOrNull()
        when {
            // Konusu belli olmayan cümle önceki cümlenin devamıdır.
            last != null && !whole && (found == null || found == last.topic) ->
                rows[rows.lastIndex] = last.copy(text = last.text + " " + piece)
            else -> rows += WeekTopicItem(found ?: topics.last(), piece)
        }
    }
    return rows
}

/** Sunucudaki `gestationalTrimester` sınırlarıyla aynıdır; incelenen hafta kullanıcınınkinden farklı olabilir. */
fun weekTrimester(week: Int): Int = if (week <= 13) 1 else if (week <= 27) 2 else 3
