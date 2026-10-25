package com.yonababy.app

import com.yonababy.app.feature.pregnancy.keptDateForKind
import com.yonababy.app.feature.pregnancy.model.dateInsideBounds
import com.yonababy.app.feature.pregnancy.model.pregnancyDateBounds
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class PregnancyDateBoundsTest {
    private val today = LocalDate.of(2026, 10, 4)

    @Test
    fun lastPeriodStaysInsideTheOngoingWindow() {
        val bounds = pregnancyDateBounds("lastPeriod", today)
        assertEquals(LocalDate.of(2025, 12, 15), bounds.start)
        assertEquals(today, bounds.endInclusive)
    }

    @Test
    fun dueDateReachesTwoHundredEightyDaysAhead() {
        val bounds = pregnancyDateBounds("due", today)
        assertEquals(LocalDate.of(2026, 9, 21), bounds.start)
        assertEquals(LocalDate.of(2027, 7, 11), bounds.endInclusive)
    }

    @Test
    fun lastPeriodIncludesDayZeroAndDay293AndRejectsDay294() {
        val bounds = pregnancyDateBounds("lastPeriod", today)
        assertTrue(dateInsideBounds("lastPeriod", today.toString(), today))
        assertTrue(dateInsideBounds("lastPeriod", today.minusDays(293).toString(), today))
        assertFalse(dateInsideBounds("lastPeriod", today.minusDays(294).toString(), today))
        assertTrue(bounds.contains(today))
        assertFalse(bounds.contains(today.plusDays(1)))
    }

    @Test
    fun invalidCalendarDateStaysOutsideTheWindow() {
        assertFalse(dateInsideBounds("lastPeriod", "2026-02-31", today))
        assertFalse(dateInsideBounds("due", "bugun", today))
    }

    @Test
    fun switchingKindDropsADateOutsideTheNewWindow() {
        assertEquals("", keptDateForKind("lastPeriod", "2027-07-11", today))
        assertEquals("2026-08-01", keptDateForKind("lastPeriod", "2026-08-01", today))
        assertFalse(pregnancyDateBounds("due", today).contains(today.minusDays(14)))
    }
}
