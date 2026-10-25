package com.yonababy.app.feature.journal.data.repository

import com.yonababy.app.api.YonababyApi
import com.yonababy.app.feature.journal.domain.repository.JournalRepository
import com.yonababy.app.feature.journal.model.JournalEntry
import com.yonababy.app.feature.journal.model.JournalPage
import com.yonababy.app.feature.journal.model.JournalWrite
import com.yonababy.app.session.SessionManager
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class JournalRepositoryImpl @Inject constructor(
    private val api: YonababyApi,
    private val session: SessionManager,
) : JournalRepository {
    override suspend fun journal(page: Int, week: Int?): JournalPage = session.requireSession { api.journal(page, week) }

    override suspend fun createJournal(body: JournalWrite): JournalEntry = session.requireSession { api.createJournal(body) }

    override suspend fun updateJournal(id: String, body: JournalWrite): JournalEntry =
        session.requireSession { api.updateJournal(id, body) }

    override suspend fun deleteJournal(id: String) {
        session.requireSession { api.deleteJournal(id) }
    }
}
