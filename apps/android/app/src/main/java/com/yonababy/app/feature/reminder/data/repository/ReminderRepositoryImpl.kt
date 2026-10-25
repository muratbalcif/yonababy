package com.yonababy.app.feature.reminder.data.repository

import com.yonababy.app.api.YonababyApi
import com.yonababy.app.feature.reminder.domain.repository.ReminderRepository
import com.yonababy.app.feature.reminder.model.ReminderPlan
import com.yonababy.app.feature.reminder.model.ReminderWrite
import com.yonababy.app.session.SessionManager
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ReminderRepositoryImpl @Inject constructor(
    private val api: YonababyApi,
    private val session: SessionManager,
) : ReminderRepository {
    override suspend fun reminders(): List<ReminderPlan> = session.requireSession { api.reminders() }

    override suspend fun createReminder(body: ReminderWrite): ReminderPlan = session.requireSession { api.createReminder(body) }

    override suspend fun updateReminder(id: String, body: ReminderWrite): ReminderPlan =
        session.requireSession { api.updateReminder(id, body) }

    override suspend fun deleteReminder(id: String) {
        session.requireSession { api.deleteReminder(id) }
    }
}
