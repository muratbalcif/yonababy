package com.yonababy.app.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yonababy.app.api.ApiException
import com.yonababy.app.reminder.ReminderPlan
import com.yonababy.app.reminder.clearReminderFired
import com.yonababy.app.reminder.localNowStamp
import com.yonababy.app.reminder.reminderFiredIds
import com.yonababy.app.reminder.reminderPayload
import com.yonababy.app.reminder.reminderShowPreview
import com.yonababy.app.reminder.syncReminderAlarms
import com.yonababy.app.session.SessionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ReminderUi(
    val loading: Boolean = false,
    val error: String? = null,
    val items: List<ReminderPlan> = emptyList(),
    val selected: ReminderPlan? = null,
    val editing: Boolean = false,
    val confirmDelete: Boolean = false,
    val missing: Boolean = false,
    val showPreview: Boolean = false,
)

@HiltViewModel
class ReminderViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val session: SessionRepository,
) : ViewModel() {
    private val stateFlow = MutableStateFlow(ReminderUi(showPreview = reminderShowPreview(context)))
    val state: StateFlow<ReminderUi> = stateFlow
    private var pendingFocus: String? = null

    fun load() {
        viewModelScope.launch {
            stateFlow.update { it.copy(loading = true, error = null) }
            try {
                var items = session.reminders()
                reminderFiredIds(context).forEach { id ->
                    val current = items.find { it.id == id && it.isEnabled } ?: return@forEach
                    items = items.map { item ->
                        if (item.id != id) item else session.updateReminder(id, reminderPayload(current.title, current.description.orEmpty(), current.type, current.time, current.recurrenceType, current.recurrenceDays, current.onceDate.orEmpty(), current.endDate.orEmpty(), false, localNowStamp()))
                    }
                    clearReminderFired(context, id)
                }
                syncReminderAlarms(context, items, stateFlow.value.showPreview)
                val focus = pendingFocus
                pendingFocus = null
                stateFlow.update {
                    it.copy(
                        loading = false,
                        items = items,
                        missing = focus != null && items.none { item -> item.id == focus },
                        selected = focus?.let { id -> items.find { item -> item.id == id } } ?: it.selected?.let { selected -> items.find { item -> item.id == selected.id } },
                    )
                }
            } catch (error: ApiException) {
                stateFlow.update { it.copy(loading = false, error = error.message) }
            }
        }
    }

    fun focus(id: String) {
        pendingFocus = id
        val known = stateFlow.value.items.find { it.id == id }
        if (known != null) {
            stateFlow.update { it.copy(selected = known, editing = false, missing = false) }
        } else {
            load()
        }
    }

    fun startCreate() = stateFlow.update { it.copy(selected = null, editing = true, error = null, confirmDelete = false, missing = false) }

    fun open(plan: ReminderPlan) = stateFlow.update { it.copy(selected = plan, editing = false, error = null, confirmDelete = false) }

    fun startEdit() = stateFlow.update { it.copy(editing = true, error = null) }

    fun closeEditor() = stateFlow.update { it.copy(editing = false) }

    fun backToList() = stateFlow.update { it.copy(selected = null, editing = false, confirmDelete = false, missing = false) }

    fun setPreview(enabled: Boolean) {
        stateFlow.update { it.copy(showPreview = enabled) }
        syncReminderAlarms(context, stateFlow.value.items, enabled)
    }

    fun save(title: String, description: String, type: String, time: String, recurrenceType: String, days: List<Int>, onceDate: String, endDate: String, isEnabled: Boolean) {
        val payload = reminderPayload(title, description, type, time, recurrenceType, days, onceDate, endDate, isEnabled, localNowStamp())
        val current = stateFlow.value.selected
        viewModelScope.launch {
            stateFlow.update { it.copy(loading = true, error = null) }
            try {
                if (current == null) session.createReminder(payload) else session.updateReminder(current.id, payload)
                stateFlow.update { it.copy(editing = false, selected = null) }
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
                session.deleteReminder(id)
                stateFlow.update { it.copy(selected = null, editing = false) }
                load()
            } catch (error: ApiException) {
                stateFlow.update { it.copy(loading = false, error = error.message) }
            }
        }
    }
}
