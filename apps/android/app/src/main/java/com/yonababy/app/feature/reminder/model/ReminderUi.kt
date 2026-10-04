package com.yonababy.app.feature.reminder.model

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
