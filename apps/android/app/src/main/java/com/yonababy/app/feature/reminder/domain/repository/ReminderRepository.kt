package com.yonababy.app.feature.reminder.domain.repository

import com.yonababy.app.feature.reminder.model.ReminderPlan
import com.yonababy.app.feature.reminder.model.ReminderWrite

interface ReminderRepository {
    suspend fun reminders(): List<ReminderPlan>

    suspend fun createReminder(body: ReminderWrite): ReminderPlan

    suspend fun updateReminder(id: String, body: ReminderWrite): ReminderPlan

    suspend fun deleteReminder(id: String)
}
