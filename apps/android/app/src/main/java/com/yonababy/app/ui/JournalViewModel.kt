package com.yonababy.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yonababy.app.api.ApiException
import com.yonababy.app.journal.JournalEntry
import com.yonababy.app.session.SessionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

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

@HiltViewModel
class JournalViewModel @Inject constructor(
    private val session: SessionRepository,
) : ViewModel() {
    private val stateFlow = MutableStateFlow(JournalUi())
    val state: StateFlow<JournalUi> = stateFlow

    fun load(reset: Boolean = true) {
        val page = if (reset) 1 else stateFlow.value.page + 1
        viewModelScope.launch {
            stateFlow.update { it.copy(loading = true, error = null) }
            try {
                val result = session.journal(page)
                stateFlow.update { current ->
                    current.copy(
                        loading = false,
                        items = if (reset) result.items else current.items + result.items,
                        page = result.page,
                        hasMore = result.hasMore,
                    )
                }
            } catch (error: ApiException) {
                stateFlow.update { it.copy(loading = false, error = error.message) }
            }
        }
    }

    fun open(entry: JournalEntry) = stateFlow.update { it.copy(selected = entry, editing = false, error = null, confirmDelete = false) }

    fun startCreate() = stateFlow.update { it.copy(selected = null, editing = true, error = null, confirmDelete = false) }

    fun startEdit() = stateFlow.update { it.copy(editing = true, error = null) }

    fun closeEditor() = stateFlow.update { it.copy(editing = false, error = null) }

    fun backToList() = stateFlow.update { it.copy(selected = null, editing = false, confirmDelete = false, error = null) }

    fun save(title: String, body: String, entryDate: String, mood: String?, entryType: String) {
        val payload = com.yonababy.app.journal.journalPayload(title, body, entryDate, mood, entryType)
        val current = stateFlow.value.selected
        viewModelScope.launch {
            stateFlow.update { it.copy(loading = true, error = null) }
            try {
                val saved = if (current == null) session.createJournal(payload) else session.updateJournal(current.id, payload)
                stateFlow.update { it.copy(loading = false, selected = saved, editing = false) }
                load()
            } catch (error: ApiException) {
                stateFlow.update { it.copy(loading = false, error = error.message) }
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
                session.deleteJournal(id)
                stateFlow.update { it.copy(loading = false, selected = null, editing = false) }
                load()
            } catch (error: ApiException) {
                stateFlow.update { it.copy(loading = false, error = error.message) }
            }
        }
    }
}
