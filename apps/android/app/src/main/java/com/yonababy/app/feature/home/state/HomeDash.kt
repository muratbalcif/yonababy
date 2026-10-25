package com.yonababy.app.feature.home.state

import com.yonababy.app.feature.home.model.HomeVisit
import com.yonababy.app.feature.journal.model.JournalEntry
import com.yonababy.app.feature.spirit.model.SpiritJourney

data class HomeDash(
    val loading: Boolean = false,
    val error: String? = null,
    val saved: String? = null,
    val saving: Boolean = false,
    val mood: String? = null,
    val note: String = "",
    val journalId: String? = null,
    val latestJournal: JournalEntry? = null,
    val journalLoading: Boolean = false,
    val journalError: Boolean = false,
    val spirit: SpiritJourney? = null,
    val spiritLoading: Boolean = false,
    val spiritError: Boolean = false,
    val birth: SpiritJourney? = null,
    val birthLoading: Boolean = false,
    val birthError: Boolean = false,
    val unread: Int = 0,
    val visit: HomeVisit? = null,
)
