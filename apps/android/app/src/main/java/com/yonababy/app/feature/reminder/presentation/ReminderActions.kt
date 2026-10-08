package com.yonababy.app.feature.reminder.presentation

import com.yonababy.app.feature.reminder.model.ReminderPlan

interface ReminderActions {
    fun load()
    fun open(plan: ReminderPlan)
    fun startCreate()
    fun startEdit()
    fun closeEditor()
    fun backToList()
    fun setPreview(enabled: Boolean)
    fun save(
        title: String,
        description: String,
        type: String,
        time: String,
        recurrenceType: String,
        days: List<Int>,
        onceDate: String,
        endDate: String,
        isEnabled: Boolean,
    )
    fun askDelete()
    fun cancelDelete()
    fun confirmDelete()
}
