package com.yonababy.app.feature.journal.state

import com.yonababy.app.feature.journal.model.JournalEntry

data class JournalUi(
    val loading: Boolean = false,
    val error: String? = null,
    val items: List<JournalEntry> = emptyList(),
    val page: Int = 1,
    val hasMore: Boolean = false,
    val selected: JournalEntry? = null,
    val editing: Boolean = false,
    val confirmDelete: Boolean = false,
)
