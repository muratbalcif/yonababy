package com.yonababy.app.feature.reminder.domain

import com.yonababy.app.feature.reminder.model.ReminderPlan

interface ReminderScheduler {
    fun showPreview(): Boolean

    fun firedIds(): Set<String>

    fun clearFired(id: String)

    fun sync(plans: List<ReminderPlan>, showPreview: Boolean)
}
