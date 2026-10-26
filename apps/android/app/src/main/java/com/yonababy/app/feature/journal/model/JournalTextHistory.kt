package com.yonababy.app.feature.journal.model

import java.time.LocalDate

/** Local, bounded plain-text edits. Each editor/account identity owns its own history. */
internal class JournalTextHistory private constructor(
    private val identity: String,
    private val snapshots: List<Pair<String, String>>,
    private val cursor: Int,
) {
    constructor(identity: String, title: String, body: String) : this(identity, listOf(title to body), 0)
    val title: String get() = snapshots[cursor].first
    val body: String get() = snapshots[cursor].second
    val canUndo: Boolean get() = cursor > 0
    val canRedo: Boolean get() = cursor < snapshots.lastIndex
    fun edit(title: String, body: String): JournalTextHistory {
        if (this.title == title && this.body == body) return this
        val next = (snapshots.take(cursor + 1) + (title to body)).takeLast(60)
        return JournalTextHistory(identity, next, next.lastIndex)
    }
    fun undo(): JournalTextHistory = if (canUndo) JournalTextHistory(identity, snapshots, cursor - 1) else this
    fun redo(): JournalTextHistory = if (canRedo) JournalTextHistory(identity, snapshots, cursor + 1) else this
    fun reset(identity: String, title: String, body: String): JournalTextHistory =
        if (identity == this.identity) this else JournalTextHistory(identity, title, body)
}

internal fun journalDraftCanSave(type: String, body: String, mood: String?, date: String, today: String): Boolean {
    val validDate = runCatching {
        val parsed = LocalDate.parse(date)
        !parsed.isBefore(LocalDate.of(1900, 1, 1)) && !parsed.isAfter(LocalDate.parse(today))
    }.getOrDefault(false)
    return validDate && body.length <= 4000 && if (type == "feeling") !mood.isNullOrBlank() else body.isNotBlank()
}
