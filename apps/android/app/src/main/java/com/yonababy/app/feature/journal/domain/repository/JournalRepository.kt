package com.yonababy.app.feature.journal.domain.repository

import com.yonababy.app.feature.journal.model.JournalEntry
import com.yonababy.app.feature.journal.model.JournalPage
import com.yonababy.app.feature.journal.model.JournalWrite

interface JournalRepository {
    suspend fun journal(page: Int, week: Int? = null): JournalPage

    suspend fun createJournal(body: JournalWrite): JournalEntry

    suspend fun updateJournal(id: String, body: JournalWrite): JournalEntry

    suspend fun deleteJournal(id: String)
}
