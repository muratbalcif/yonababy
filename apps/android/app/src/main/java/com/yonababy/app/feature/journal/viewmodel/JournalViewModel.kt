package com.yonababy.app.feature.journal.viewmodel

import com.yonababy.app.feature.journal.state.JournalUi

import com.yonababy.app.ui.*

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yonababy.app.analytics.Analytics
import com.yonababy.app.analytics.AnalyticsEvent
import com.yonababy.app.analytics.NoOpAnalytics
import com.yonababy.app.analytics.analyticsReason
import com.yonababy.app.api.ApiException
import com.yonababy.app.feature.journal.model.JournalEntry
import com.yonababy.app.feature.journal.model.journalErrorCopy
import com.yonababy.app.feature.journal.domain.repository.JournalRepository
import com.yonababy.app.feature.journal.presentation.JournalEvent
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class JournalViewModel @Inject constructor(
    private val journal: JournalRepository,
    private val analytics: Analytics = NoOpAnalytics,
) : ViewModel() {
    private val stateFlow = MutableStateFlow(JournalUi())
    val state: StateFlow<JournalUi> = stateFlow

    fun onEvent(event: JournalEvent) {
        when (event) {
            is JournalEvent.Load -> load(event.reset)
            is JournalEvent.Open -> open(event.entry)
            JournalEvent.StartCreate -> startCreate()
            JournalEvent.StartEdit -> startEdit()
            JournalEvent.CloseEditor -> closeEditor()
            JournalEvent.BackToList -> backToList()
            is JournalEvent.Save -> save(event.title, event.body, event.entryDate, event.mood, event.entryType)
            JournalEvent.AskDelete -> askDelete()
            JournalEvent.CancelDelete -> cancelDelete()
            JournalEvent.ConfirmDelete -> confirmDelete()
        }
    }

    fun load(reset: Boolean = true) {
        val page = if (reset) 1 else stateFlow.value.page + 1
        viewModelScope.launch {
            stateFlow.update {
                it.copy(
                    loading = true,
                    error = null,
                    items = if (reset) emptyList() else it.items,
                    selected = if (reset) null else it.selected,
                    editing = if (reset) false else it.editing,
                    confirmDelete = if (reset) false else it.confirmDelete,
                )
            }
            try {
                val result = journal.journal(page)
                stateFlow.update { current ->
                    current.copy(
                        loading = false,
                        items = if (reset) result.items else current.items + result.items,
                        page = result.page,
                        hasMore = result.hasMore,
                    )
                }
            } catch (error: ApiException) {
                stateFlow.update { it.copy(loading = false, error = journalErrorCopy(error.status, error.message)) }
            }
        }
    }

    fun open(entry: JournalEntry) = stateFlow.update { it.copy(selected = entry, editing = false, error = null, confirmDelete = false) }

    fun startCreate() = stateFlow.update { it.copy(selected = null, editing = true, error = null, confirmDelete = false) }

    fun startEdit() = stateFlow.update { it.copy(editing = true, error = null) }

    fun closeEditor() = stateFlow.update { it.copy(editing = false, error = null) }

    fun backToList() = stateFlow.update { it.copy(selected = null, editing = false, confirmDelete = false, error = null) }

    fun save(title: String, body: String, entryDate: String, mood: String?, entryType: String) {
        val payload = com.yonababy.app.feature.journal.model.journalWrite(title, body, entryDate, mood, entryType)
        val current = stateFlow.value.selected
        viewModelScope.launch {
            stateFlow.update { it.copy(loading = true, error = null) }
            try {
                val saved = if (current == null) journal.createJournal(payload) else journal.updateJournal(current.id, payload)
                if (current == null) {
                    analytics.track(AnalyticsEvent.JournalEntryCreated(entryType))
                }
                stateFlow.update { it.copy(loading = false, selected = saved, editing = false) }
                load()
            } catch (error: ApiException) {
                if (current == null) {
                    analytics.track(AnalyticsEvent.FlowFailed("journal", analyticsReason(error.status)))
                }
                stateFlow.update { it.copy(loading = false, error = journalErrorCopy(error.status, error.message)) }
            }
        }
    }

    fun askDelete() = stateFlow.update { it.copy(confirmDelete = true) }

    fun cancelDelete() = stateFlow.update { it.copy(confirmDelete = false) }

    fun confirmDelete() {
        val id = stateFlow.value.selected?.id ?: return
        viewModelScope.launch {
            stateFlow.update { it.copy(loading = true, confirmDelete = false, error = null) }
            try {
                journal.deleteJournal(id)
                stateFlow.update { it.copy(loading = false, selected = null, editing = false) }
                load()
            } catch (error: ApiException) {
                stateFlow.update { it.copy(loading = false, error = journalErrorCopy(error.status, error.message)) }
            }
        }
    }
}
