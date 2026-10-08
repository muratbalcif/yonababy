package com.yonababy.app.feature.reminder.data

import android.content.Context
import com.yonababy.app.feature.reminder.clearReminderFired
import com.yonababy.app.feature.reminder.domain.ReminderScheduler
import com.yonababy.app.feature.reminder.model.ReminderPlan
import com.yonababy.app.feature.reminder.reminderFiredIds
import com.yonababy.app.feature.reminder.reminderShowPreview
import com.yonababy.app.feature.reminder.syncReminderAlarms
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ReminderSchedulerImpl @Inject constructor(
    @ApplicationContext private val context: Context,
) : ReminderScheduler {
    override fun showPreview(): Boolean = reminderShowPreview(context)

    override fun firedIds(): Set<String> = reminderFiredIds(context)

    override fun clearFired(id: String) = clearReminderFired(context, id)

    override fun sync(plans: List<ReminderPlan>, showPreview: Boolean) = syncReminderAlarms(context, plans, showPreview)
}
