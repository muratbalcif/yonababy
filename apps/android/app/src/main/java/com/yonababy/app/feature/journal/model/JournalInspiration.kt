package com.yonababy.app.feature.journal.model

enum class JournalInspirationCategory { LETTER, FEELINGS, PHOTO }

object JournalInspiration {
    fun suggestion(category: JournalInspirationCategory, index: Int): String = ""
    fun append(body: String, suggestion: String): String? = body
}
