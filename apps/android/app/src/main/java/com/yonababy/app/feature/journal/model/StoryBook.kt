package com.yonababy.app.feature.journal.model

data class StorySection(val week: Int?, val entries: List<JournalEntry>)

fun storySections(items: List<JournalEntry>): List<StorySection> {
    val sorted = items.sortedWith(
        compareBy<JournalEntry> { it.pregnancyWeek ?: Int.MAX_VALUE }
            .thenBy { it.pregnancyDay ?: 0 }
            .thenBy { it.entryDate }
            .thenBy { it.id },
    )
    val sections = mutableListOf<StorySection>()
    for (entry in sorted) {
        val last = sections.lastOrNull()
        if (last != null && last.week == entry.pregnancyWeek) {
            sections[sections.lastIndex] = last.copy(entries = last.entries + entry)
        } else {
            sections += StorySection(entry.pregnancyWeek, listOf(entry))
        }
    }
    return sections
}
