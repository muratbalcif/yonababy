package com.yonababy.app.feature.home.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yonababy.app.feature.daily.viewmodel.DailyViewModel
import com.yonababy.app.feature.home.page.HomeScreen
import com.yonababy.app.feature.home.viewmodel.HomeViewModel
import com.yonababy.app.feature.journal.model.JournalEntry
import com.yonababy.app.feature.pregnancy.model.approachingBirth
import com.yonababy.app.feature.pregnancy.viewmodel.PregnancyViewModel
import com.yonababy.app.state.UiState

@Composable
fun HomeRoute(
    state: UiState,
    onEditDate: () -> Unit,
    onRegister: () -> Unit,
    onAskClose: () -> Unit,
    onCancelClose: () -> Unit,
    onRelease: () -> Unit,
    onSpirit: () -> Unit,
    onBirth: () -> Unit,
    onSpiritDaily: () -> Unit,
    onSpiritPrayers: () -> Unit,
    onJournal: () -> Unit,
    onOpenJournal: () -> Unit,
    onOpenLatest: (JournalEntry) -> Unit,
    onSpiritItem: (String) -> Unit,
    onNotifications: () -> Unit,
    onBabyName: () -> Unit,
) {
    val home: HomeViewModel = hiltViewModel()
    val pregnancy: PregnancyViewModel = hiltViewModel()
    val daily: DailyViewModel = hiltViewModel()
    val dash by home.state.collectAsStateWithLifecycle()
    val spiritOn = state.preferences.spirit
    val birthOn = spiritOn && approachingBirth(state.pregnancy?.trimester)
    LaunchedEffect(state.userId) {
        if (state.userId.isNotBlank()) daily.loadForHome()
        home.loadJournal()
    }
    LaunchedEffect(state.userId, spiritOn) { home.loadSpirit(spiritOn) }
    LaunchedEffect(state.userId, birthOn) { home.loadBirth(birthOn) }
    HomeScreen(
        state,
        dash,
        pregnancy::openWeek,
        onEditDate,
        onRegister,
        onAskClose,
        pregnancy::closePregnancy,
        onCancelClose,
        onRelease,
        onSpirit,
        onBirth,
        onSpiritDaily,
        onSpiritPrayers,
        onJournal,
        onOpenJournal,
        onOpenLatest,
        onSpiritItem,
        pregnancy::reloadHomeDevelopment,
        onNotifications,
        onBabyName,
        onDaily = daily::openToday,
        onOpenDailyList = daily::openReadings,
        onRetryDaily = daily::loadForHome,
        onRetryJournal = home::loadJournal,
        onRetrySpirit = { home.loadSpirit(true) },
        onRetryBirth = { home.loadBirth(true) },
    )
}
