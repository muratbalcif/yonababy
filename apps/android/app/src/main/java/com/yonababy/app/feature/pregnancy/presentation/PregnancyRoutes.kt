package com.yonababy.app.feature.pregnancy.presentation

import androidx.compose.runtime.Composable
import androidx.hilt.navigation.compose.hiltViewModel
import com.yonababy.app.feature.pregnancy.navigation.PregnancyDestination
import com.yonababy.app.feature.pregnancy.page.PregnancyDatesScreen
import com.yonababy.app.feature.pregnancy.page.SetupScreen
import com.yonababy.app.feature.pregnancy.viewmodel.PregnancyViewModel
import com.yonababy.app.feature.settings.page.AppPreferencesScreen
import com.yonababy.app.navigation.pregnancyState
import com.yonababy.app.state.UiState

@Composable
fun SetupRoute(state: UiState) {
    val pregnancy: PregnancyViewModel = hiltViewModel()
    SetupScreen(state, pregnancy::saveOnboarding)
}

@Composable
fun PregnancyDatesRoute(state: UiState) {
    val pregnancy: PregnancyViewModel = hiltViewModel()
    PregnancyDatesScreen(state, pregnancy::savePregnancyDates)
}

@Composable
fun ContentPreferencesRoute(state: UiState) {
    val pregnancy: PregnancyViewModel = hiltViewModel()
    AppPreferencesScreen(state, pregnancy::saveContentPreference)
}

@Composable
fun WeekRoute(state: UiState, onBack: () -> Unit) {
    val pregnancy: PregnancyViewModel = hiltViewModel()
    val page = pregnancyState(state) ?: return
    val week = page.week
    PregnancyDestination(
        state = page,
        onBack = onBack,
        onPrevious = { pregnancy.changeWeek(week - 1) },
        onNext = { pregnancy.changeWeek(week + 1) },
        onRetry = pregnancy::retryWeek,
        onOpenCurrent = pregnancy::changeWeek,
    )
}
