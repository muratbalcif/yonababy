package com.yonababy.app

import com.yonababy.app.api.ApiException
import com.yonababy.app.feature.journal.domain.repository.JournalRepository
import com.yonababy.app.feature.journal.model.*
import com.yonababy.app.feature.journal.viewmodel.JournalViewModel
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.Assert.*

@OptIn(ExperimentalCoroutinesApi::class)
class JournalEditorConcurrencyTest {
    @Before fun setUp() { Dispatchers.setMain(UnconfinedTestDispatcher()) }
    @After fun tearDown() { Dispatchers.resetMain() }

    @Test fun closingPendingSaveReleasesLoadingAfterLateSuccess() = verifyClosingSave(false)
    @Test fun closingPendingSaveReleasesLoadingAfterLateFailure() = verifyClosingSave(true)

    private fun verifyClosingSave(fail: Boolean) = runTest {
        val result = CompletableDeferred<JournalEntry>()
        val repository = object : JournalRepository {
            override suspend fun journal(page: Int, week: Int?) = JournalPage(emptyList(), 1, false)
            override suspend fun createJournal(body: JournalWrite) = result.await()
            override suspend fun updateJournal(id: String, body: JournalWrite) = result.await()
            override suspend fun deleteJournal(id: String) = Unit
        }
        val model = JournalViewModel(repository)
        model.startCreate()
        model.save("Anım", "Bugün güzel geçti", "2026-10-26", null, "note")
        assertTrue(model.state.value.loading)
        model.closeEditor()
        assertFalse(model.state.value.loading)
        model.startCreate()
        if (fail) result.completeExceptionally(ApiException(500, "failure"))
        else result.complete(JournalEntry("old", "Anım", "Anım", "Bugün güzel geçti", "Bugün", "2026-10-26", null, null, null, "note", "", ""))
        runCurrent()
        assertFalse(model.state.value.loading)
        assertTrue(model.state.value.editing)
        assertNull(model.state.value.selected)
        assertNull(model.state.value.error)
    }
}
