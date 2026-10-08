package com.yonababy.app.feature.reminder.viewmodel

import com.yonababy.app.feature.reminder.state.ReminderUi

import com.yonababy.app.ui.*

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yonababy.app.api.ApiException
import com.yonababy.app.feature.reminder.model.ReminderPlan
import com.yonababy.app.feature.reminder.model.localNowStamp
import com.yonababy.app.feature.reminder.model.reminderWrite
import com.yonababy.app.feature.reminder.domain.ReminderScheduler
import com.yonababy.app.feature.reminder.domain.repository.ReminderRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ReminderViewModel @Inject constructor(
    private val reminders: ReminderRepository,
    private val scheduler: ReminderScheduler,
) : ViewModel(), com.yonababy.app.feature.reminder.presentation.ReminderActions {
    private val stateFlow = MutableStateFlow(ReminderUi(showPreview = scheduler.showPreview()))
    val state: StateFlow<ReminderUi> = stateFlow
    private var pendingFocus: String? = null

    override fun load() {
        viewModelScope.launch {
            stateFlow.update {
                it.copy(loading = true, error = null, items = emptyList(), selected = null, editing = false, confirmDelete = false)
            }
            try {
                var items = reminders.reminders()
                scheduler.firedIds().forEach { id ->
                    val current = items.find { it.id == id && it.isEnabled } ?: return@forEach
                    items = items.map { item ->
                        if (item.id != id) item else reminders.updateReminder(id, reminderWrite(current.title, current.description.orEmpty(), current.type, current.time, current.recurrenceType, current.recurrenceDays, current.onceDate.orEmpty(), current.endDate.orEmpty(), false, localNowStamp()))
                    }
                    scheduler.clearFired(id)
                }
                scheduler.sync(items, stateFlow.value.showPreview)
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

    override fun startCreate() = stateFlow.update { it.copy(selected = null, editing = true, error = null, confirmDelete = false, missing = false) }

    override fun open(plan: ReminderPlan) = stateFlow.update { it.copy(selected = plan, editing = false, error = null, confirmDelete = false) }

    override fun startEdit() = stateFlow.update { it.copy(editing = true, error = null) }

    override fun closeEditor() = stateFlow.update { it.copy(editing = false) }

    override fun backToList() = stateFlow.update { it.copy(selected = null, editing = false, confirmDelete = false, missing = false) }

    override fun setPreview(enabled: Boolean) {
        stateFlow.update { it.copy(showPreview = enabled) }
        scheduler.sync(stateFlow.value.items, enabled)
    }

    override fun save(title: String, description: String, type: String, time: String, recurrenceType: String, days: List<Int>, onceDate: String, endDate: String, isEnabled: Boolean) {
        val payload = reminderWrite(title, description, type, time, recurrenceType, days, onceDate, endDate, isEnabled, localNowStamp())
        val current = stateFlow.value.selected
        viewModelScope.launch {
            stateFlow.update { it.copy(loading = true, error = null) }
            try {
                if (current == null) reminders.createReminder(payload) else reminders.updateReminder(current.id, payload)
                stateFlow.update { it.copy(editing = false, selected = null) }
                load()
            } catch (error: ApiException) {
                stateFlow.update { it.copy(loading = false, error = error.message) }
            }
        }
    }

    override fun askDelete() = stateFlow.update { it.copy(confirmDelete = true) }

    override fun cancelDelete() = stateFlow.update { it.copy(confirmDelete = false) }

    override fun confirmDelete() {
        val id = stateFlow.value.selected?.id ?: return
        viewModelScope.launch {
            stateFlow.update { it.copy(loading = true, confirmDelete = false, error = null) }
            try {
                reminders.deleteReminder(id)
                stateFlow.update { it.copy(selected = null, editing = false) }
                load()
            } catch (error: ApiException) {
                stateFlow.update { it.copy(loading = false, error = error.message) }
            }
        }
    }
}
