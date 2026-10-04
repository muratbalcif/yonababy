package com.yonababy.app

import com.yonababy.app.feature.home.model.daysUntil
import com.yonababy.app.feature.home.model.homeBoard
import com.yonababy.app.feature.home.model.homeGreeting
import com.yonababy.app.feature.home.model.homeMonth
import com.yonababy.app.feature.reminder.model.ReminderPlan
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

class HomeBoardTest {
    private val zone = ZoneId.of("Europe/Istanbul")
    private val now = ZonedDateTime.of(2026, 10, 4, 9, 0, 0, 0, zone)

    @Test
    fun greetingFollowsTheHour() {
        assertEquals("Günaydın", homeGreeting(8))
        assertEquals("İyi günler", homeGreeting(14))
        assertEquals("İyi akşamlar", homeGreeting(19))
        assertEquals("İyi geceler", homeGreeting(23))
    }

    @Test
    fun monthUsesRecordedDays() {
        assertEquals(1, homeMonth(0))
        assertEquals(6, homeMonth(154))
        assertNull(homeMonth(null))
    }

    @Test
    fun boardSplitsRitualsVisitsAndTasks() {
        val board = homeBoard(
            listOf(
                plan("water", "Su", "daily"),
                plan("walk", "Yürüyüş", "daily"),
                plan("ultrasound", "Detaylı ultrason", "once", onceDate = "2026-10-09", time = "16:30"),
                plan("custom", "Hastane çantası", "once", onceDate = "2026-10-06", time = "10:00"),
                plan("custom", "Uzak iş", "once", onceDate = "2026-12-01", time = "10:00"),
            ),
            now,
        )
        assertEquals(listOf("Su", "Yürüyüş"), board.rituals.map { it.title })
        assertEquals("Detaylı ultrason", board.visit?.plan?.title)
        assertEquals("2026-10-09", board.visit?.slot?.date)
        assertEquals(listOf("Hastane çantası"), board.tasks.map { it.plan.title })
        assertEquals(5, daysUntil(LocalDate.of(2026, 10, 4), "2026-10-09"))
    }

    private fun plan(
        type: String,
        title: String,
        recurrence: String,
        onceDate: String? = null,
        time: String = "09:00",
    ) = ReminderPlan(
        id = title,
        title = title,
        description = null,
        type = type,
        time = time,
        recurrenceType = recurrence,
        recurrenceDays = emptyList(),
        onceDate = onceDate,
        startDate = null,
        endDate = null,
        isEnabled = true,
    )
}
