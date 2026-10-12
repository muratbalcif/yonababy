package com.yonababy.app.feature.pregnancy.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yonababy.app.feature.birth.page.BirthDialog
import com.yonababy.app.feature.journal.viewmodel.JournalViewModel
import com.yonababy.app.feature.pregnancy.navigation.PregnancyDestination
import com.yonababy.app.feature.pregnancy.page.PregnancyDatesScreen
import com.yonababy.app.feature.pregnancy.page.SetupScreen
import com.yonababy.app.feature.pregnancy.viewmodel.PregnancyViewModel
import com.yonababy.app.feature.settings.page.AppPreferencesScreen
import com.yonababy.app.navigation.LaunchInbox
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
    val birth by pregnancy.birth.collectAsStateWithLifecycle()
    PregnancyDatesScreen(state, pregnancy::savePregnancyDates) { pregnancy.openBirth(false) }
    if (birth.open) {
        BirthDialog(
            birth,
            state.pregnancy,
            pregnancy::editBirthDate,
            pregnancy::editBirthName,
            pregnancy::submitBirth,
            pregnancy::dismissBirth,
        )
    }
}

@Composable
fun ContentPreferencesRoute(state: UiState) {
    val pregnancy: PregnancyViewModel = hiltViewModel()
    AppPreferencesScreen(state, pregnancy::saveContentPreference)
}

@Composable
fun WeekRoute(state: UiState, onBack: () -> Unit, onOpenJournal: () -> Unit, onChooseName: () -> Unit, onPrenatal: () -> Unit = {}, onGuide: () -> Unit = {}) {
    val pregnancy: PregnancyViewModel = hiltViewModel()
    val journal: JournalViewModel = hiltViewModel()
    val memories by journal.state.collectAsStateWithLifecycle()
    val page = pregnancyState(state) ?: return
    val week = page.week
    LaunchedEffect(state.userId, week) {
        journal.bindOwner(state.userId)
        journal.reloadWeek(week)
    }
    PregnancyDestination(
        state = page,
        babyName = state.pregnancy?.babyName,
        trimester = state.pregnancy?.trimester,
        memories = memories.weekMemory,
        onBack = onBack,
        onPrevious = { pregnancy.changeWeek(week - 1) },
        onNext = { pregnancy.changeWeek(week + 1) },
        onRetry = pregnancy::retryWeek,
        onOpenCurrent = pregnancy::changeWeek,
        onChooseName = onChooseName,
        onAddMemory = {
            LaunchInbox.journalWeek = null
            LaunchInbox.journalEntry = null
            LaunchInbox.journalCreate = true
            LaunchInbox.publish()
            onOpenJournal()
        },
        onOpenMemory = { entry ->
            LaunchInbox.journalWeek = null
            LaunchInbox.journalCreate = false
            LaunchInbox.journalEntry = entry
            LaunchInbox.publish()
            onOpenJournal()
        },
        onOpenMemories = {
            LaunchInbox.journalCreate = false
            LaunchInbox.journalEntry = null
            LaunchInbox.journalWeek = week
            onOpenJournal()
        },
        onRetryMemories = { journal.reloadWeek(week) },
        onPrenatal = onPrenatal,
        onGuide = onGuide,
    )
}
