package com.yonababy.app

import com.yonababy.app.feature.pregnancy.model.approachingBirth
import com.yonababy.app.feature.pregnancy.viewmodel.PregnancyViewModel
import com.yonababy.app.feature.pregnancy.state.PregnancyInput
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PregnancyPresenterTest {
    @Test
    fun birthPreparationAppearsInTheThirdTrimester() {
        assertFalse(approachingBirth(null))
        assertFalse(approachingBirth(1))
        assertFalse(approachingBirth(2))
        assertTrue(approachingBirth(3))
    }

    @Test
    fun weekEndsStayInsideTheSelector() {
        val first = PregnancyViewModel.present(input(week = 0, currentWeek = 8))
        val last = PregnancyViewModel.present(input(week = 41, currentWeek = 8))
        assertFalse(first.canPrevious)
        assertTrue(first.canNext)
        assertEquals(listOf(20, 21, 22, 23, 24, 25, 26), PregnancyViewModel.present(input(week = 22, currentWeek = 22)).chips)
        assertEquals(8, first.returnWeek)
        assertTrue(last.canPrevious)
        assertFalse(last.canNext)
    }

    @Test
    fun theCurrentWeekHidesTheReturnAction() {
        val state = PregnancyViewModel.present(input(week = 8, currentWeek = 8))
        assertNull(state.returnWeek)
    }

    @Test
    fun loadingHidesTheFailureLine() {
        val state = PregnancyViewModel.present(input(week = 8, currentWeek = 8, loading = true, failure = "Bağlantı yok."))
        assertTrue(state.loading)
        assertNull(state.failure)
        assertFalse(state.showRetry)
    }

    private fun input(week: Int, currentWeek: Int?, loading: Boolean = false, failure: String? = null) = PregnancyInput(
        week = week,
        loading = loading,
        title = "Gelişim notu",
        size = null,
        failure = failure,
        future = null,
        status = null,
        article = null,
        currentWeek = currentWeek,
        showRetry = failure != null,
    )
}
