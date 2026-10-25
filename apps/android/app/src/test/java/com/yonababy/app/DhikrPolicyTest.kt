package com.yonababy.app

import com.yonababy.app.feature.dhikr.model.DHIKR_NAME_DUPLICATE
import com.yonababy.app.feature.dhikr.model.DHIKR_NAME_EMPTY
import com.yonababy.app.feature.dhikr.model.DHIKR_NAME_LONG
import com.yonababy.app.feature.dhikr.model.DHIKR_NAME_SHORT
import com.yonababy.app.feature.dhikr.model.absorbWatchDhikr
import com.yonababy.app.feature.dhikr.model.againDhikr
import com.yonababy.app.feature.dhikr.model.exportDhikrClock
import com.yonababy.core.watchface.DhikrClock
import com.yonababy.core.watchface.DhikrClockRules
import com.yonababy.app.feature.dhikr.model.chooseDhikr
import com.yonababy.app.feature.dhikr.model.createCustomDhikr
import com.yonababy.app.feature.dhikr.model.decodeDhikr
import com.yonababy.app.feature.dhikr.model.deleteCustomDhikr
import com.yonababy.app.feature.dhikr.model.encodeDhikr
import com.yonababy.app.feature.dhikr.model.freshDhikr
import com.yonababy.app.feature.dhikr.model.hapticDhikr
import com.yonababy.app.feature.dhikr.model.resetDhikr
import com.yonababy.app.feature.dhikr.model.retargetDhikr
import com.yonababy.app.feature.dhikr.model.tickDhikr
import com.yonababy.app.feature.dhikr.model.todayTotal
import com.yonababy.app.feature.dhikr.model.updateCustomDhikr
import com.yonababy.app.feature.dhikr.model.useCustomDhikr
import com.yonababy.app.feature.dhikr.model.weekBars
import com.yonababy.app.session.userScopedKey
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DhikrPolicyTest {
    private val day = "2026-10-07"

    @Test
    fun countStopsAtTheTarget() {
        var saved = freshDhikr(1)
        repeat(34) { saved = tickDhikr(saved, day, 2) }
        assertEquals(33, saved.session.count)
        assertEquals(33, saved.session.target)
        assertTrue(saved.session.completed)
        assertEquals(1, saved.history.size)
        assertEquals(33, todayTotal(saved, day))
    }

    @Test
    fun targetsKeepTheCurrentCount() {
        var saved = freshDhikr(1)
        repeat(12) { saved = tickDhikr(saved, day, 2) }
        listOf(33, 99, 100, 1000).forEach { target ->
            val next = retargetDhikr(saved, target)
            assertEquals(target, next.session.target)
            assertEquals(12, next.session.count)
        }
    }

    @Test
    fun resetClearsTheCounterAndKeepsToday() {
        var saved = freshDhikr(1)
        repeat(12) { saved = tickDhikr(saved, day, 2) }
        val reset = resetDhikr(saved, 3)
        assertEquals(0, reset.session.count)
        assertEquals(33, reset.session.target)
        assertEquals(12, todayTotal(reset, day))
        assertEquals(1, reset.history.size)
        assertFalse(reset.history.first().completed)
    }

    @Test
    fun storedCountSurvivesEncode() {
        var saved = freshDhikr(10)
        repeat(12) { saved = tickDhikr(saved, day, 11) }
        val loaded = decodeDhikr(encodeDhikr(saved), 12)
        assertEquals("Subhanallah", loaded.session.name)
        assertEquals(12, loaded.session.count)
        assertEquals(33, loaded.session.target)
        assertEquals(12, todayTotal(loaded, day))
    }

    @Test
    fun choosingAnotherNameStartsANewSession() {
        var saved = freshDhikr(1)
        repeat(4) { saved = tickDhikr(saved, day, 2) }
        val next = chooseDhikr(saved, "Elhamdulillah", 3)
        assertEquals("Elhamdulillah", next.session.name)
        assertEquals(0, next.session.count)
        assertEquals(4, todayTotal(next, day))
        assertEquals("Subhanallah", next.history.first().dhikrName)
    }

    @Test
    fun hapticPreferenceStaysWithTheSession() {
        val saved = hapticDhikr(freshDhikr(1), false)
        val ticked = tickDhikr(saved, day, 2)
        assertFalse(ticked.session.hapticEnabled)
    }

    @Test
    fun againStartsAtZeroAfterCompletion() {
        var saved = freshDhikr(1)
        repeat(33) { saved = tickDhikr(saved, day, 2) }
        val next = againDhikr(saved, 4)
        assertEquals(0, next.session.count)
        assertFalse(next.session.completed)
        assertEquals(1, next.history.size)
    }

    @Test
    fun weekEndsOnTheIstanbulDay() {
        val bars = weekBars(mapOf(day to 147), LocalDate.parse(day))
        assertEquals(7, bars.size)
        assertEquals("Çar", bars.last().label)
        assertEquals(147, bars.last().total)
    }

    @Test
    fun guestStoreIsTiedToTheUser() {
        assertTrue(userScopedKey("dhikr.guest-1", "guest-1"))
        assertFalse(userScopedKey("dhikr.guest-1", "other"))
    }

    @Test
    fun customDhikrIsListedWithoutStartingTheCounter() {
        val (saved, error) = createCustomDhikr(freshDhikr(1), "Hasbünallah", 99, 2, "id-1")
        assertEquals(null, error)
        assertEquals("Hasbünallah", saved.customs.first().name)
        assertEquals(99, saved.customs.first().defaultTarget)
        assertEquals("Subhanallah", saved.session.name)
        assertEquals(0, saved.session.count)
        assertEquals(null, saved.session.dhikrId)
    }

    @Test
    fun duplicateNamesAreRejected() {
        val (saved, _) = createCustomDhikr(freshDhikr(1), "Hasbünallah", 33, 2, "id-1")
        val again = createCustomDhikr(saved, "  HASBÜNALLAH ", 99, 3, "id-2")
        assertEquals(DHIKR_NAME_DUPLICATE, again.second)
        assertEquals(1, again.first.customs.size)
        val suggested = createCustomDhikr(freshDhikr(1), "subhanallah", 33, 2, "id-3")
        assertEquals(DHIKR_NAME_DUPLICATE, suggested.second)
    }

    @Test
    fun nameRulesRejectBlankShortAndLongValues() {
        val fresh = freshDhikr(1)
        assertEquals(DHIKR_NAME_EMPTY, createCustomDhikr(fresh, "", 33, 2, "a").second)
        assertEquals(DHIKR_NAME_EMPTY, createCustomDhikr(fresh, "   ", 33, 2, "b").second)
        assertEquals(DHIKR_NAME_SHORT, createCustomDhikr(fresh, "a", 33, 2, "c").second)
        assertEquals(DHIKR_NAME_LONG, createCustomDhikr(fresh, "a".repeat(61), 33, 2, "d").second)
    }

    @Test
    fun turkishAndArabicNamesAreStoredAsText() {
        val names = listOf("Şükür", "Salât", "اللهم", "<b>Şükür</b>")
        var saved = freshDhikr(1)
        names.forEachIndexed { index, name ->
            val (next, error) = createCustomDhikr(saved, name, 33, index + 2L, "id-$index")
            assertEquals(null, error)
            saved = next
        }
        assertEquals(names.asReversed(), saved.customs.map { it.name })
    }

    @Test
    fun editingChangesTheDefaultAndLeavesTheActiveCount() {
        val (created, _) = createCustomDhikr(freshDhikr(1), "Hasbünallah", 33, 2, "id-1")
        var saved = useCustomDhikr(created, "id-1", 3)
        repeat(12) { saved = tickDhikr(saved, day, 4) }
        val (edited, error) = updateCustomDhikr(saved, "id-1", "Hasbünallah", 100, 5)
        assertEquals(null, error)
        assertEquals("id-1", edited.customs.first().id)
        assertEquals(2L, edited.customs.first().createdAt)
        assertEquals(5L, edited.customs.first().updatedAt)
        assertEquals(100, edited.customs.first().defaultTarget)
        assertEquals(12, edited.session.count)
        assertEquals(33, edited.session.target)
    }

    @Test
    fun deletingACustomDhikrKeepsCompletedHistory() {
        val (created, _) = createCustomDhikr(freshDhikr(1), "Hasbünallah", 99, 2, "id-1")
        var saved = useCustomDhikr(created, "id-1", 3)
        repeat(99) { saved = tickDhikr(saved, day, 4) }
        val removed = deleteCustomDhikr(saved, "id-1")
        assertTrue(removed.customs.isEmpty())
        assertEquals("Hasbünallah", removed.history.first().dhikrName)
        assertEquals(99, removed.history.first().count)
        assertEquals("id-1", removed.history.first().dhikrId)
        val loaded = decodeDhikr(encodeDhikr(removed), 6)
        assertEquals("Hasbünallah", loaded.history.first().dhikrName)
    }

    @Test
    fun customDhikrSurvivesEncode() {
        val (saved, _) = createCustomDhikr(freshDhikr(1), "Şükür", 100, 2, "id-1")
        val loaded = decodeDhikr(encodeDhikr(saved), 3)
        assertEquals("id-1", loaded.customs.first().id)
        assertEquals("Şükür", loaded.customs.first().name)
        assertEquals(100, loaded.customs.first().defaultTarget)
    }

    @Test
    fun watchReplayDoesNotDoubleCount() {
        var saved = freshDhikr(1)
        repeat(2) { saved = tickDhikr(saved, day, 2) }
        val remote = DhikrClock("u", saved.session.startedAt.toString(), saved.session.name, 33, true, mapOf(DhikrClockRules.WATCH to 3), 9)
        val once = absorbWatchDhikr(saved, remote, day, 10)
        val twice = absorbWatchDhikr(once, remote, day, 11)
        assertEquals(5, once.session.count)
        assertEquals(2, once.phoneSlot)
        assertEquals(3, once.watchSlot)
        assertEquals(5, twice.session.count)
        assertEquals(5, todayTotal(twice, day))
        val exported = exportDhikrClock("u", twice, 12)
        assertEquals(2, exported.slots[DhikrClockRules.PHONE])
        assertEquals(3, exported.slots[DhikrClockRules.WATCH])
    }

    @Test
    fun staleWatchSlotDoesNotReplaceANewerReset() {
        val saved = resetDhikr(tickDhikr(freshDhikr(1), day, 2), 50)
        val remote = DhikrClock("u", "1", "Subhanallah", 33, true, mapOf(DhikrClockRules.WATCH to 4), 10)
        val next = absorbWatchDhikr(saved, remote, day, 60)
        assertEquals(0, next.session.count)
        assertEquals(50, next.session.startedAt)
    }
}
