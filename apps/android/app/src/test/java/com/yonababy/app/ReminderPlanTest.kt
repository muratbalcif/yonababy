package com.yonababy.app

import com.yonababy.app.feature.reminder.model.ReminderPlan
import com.yonababy.app.feature.reminder.model.ReminderSlot
import com.yonababy.app.feature.reminder.model.nextReminderSlot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class ReminderPlanTest {
    private val zone = ZoneId.of("Europe/Istanbul")
    private val now = ZonedDateTime.of(2026, 10, 3, 12, 0, 0, 0, zone)

    @Test
    fun nextSlotSkipsPastTimesAndDisabledPlans() {
        val daily = plan(time = "09:00", recurrence = "daily")
        assertEquals(ReminderSlot("2026-10-04", "09:00"), nextReminderSlot(daily, now))
        assertEquals(ReminderSlot("2026-10-03", "13:00"), nextReminderSlot(daily.copy(time = "13:00"), now))
        assertEquals(ReminderSlot("2026-10-05", "18:00"), nextReminderSlot(plan(time = "18:00", recurrence = "weekly", days = listOf(1)), now))
        assertNull(nextReminderSlot(daily.copy(isEnabled = false), now))
        assertNull(nextReminderSlot(plan(time = "09:00", recurrence = "once", onceDate = "2026-10-03"), now))
    }

    private fun plan(
        time: String,
        recurrence: String,
        days: List<Int> = emptyList(),
        onceDate: String? = null,
    ) = ReminderPlan("1", "Su molası", null, "water", time, recurrence, days, onceDate, null, null, true)
}
