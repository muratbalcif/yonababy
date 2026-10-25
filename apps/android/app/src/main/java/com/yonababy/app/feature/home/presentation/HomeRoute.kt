package com.yonababy.app.feature.home.presentation

import androidx.compose.ui.res.stringResource
import com.yonababy.app.R

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yonababy.app.feature.pregnancy.model.millisUntilNextIstanbulDay
import kotlinx.coroutines.delay
import com.yonababy.app.feature.birth.page.BirthDialog
import com.yonababy.app.feature.daily.viewmodel.DailyViewModel
import com.yonababy.app.feature.home.page.HomeScreen
import com.yonababy.app.feature.home.viewmodel.HomeViewModel
import com.yonababy.app.feature.journal.model.JournalEntry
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
    onForum: () -> Unit,
    onOpenStory: () -> Unit,
    onProfile: () -> Unit,
    onReminders: () -> Unit,
    onBabyDevelop: () -> Unit,
    onHospitalBag: () -> Unit,
    onPrenatal: () -> Unit,
    onGuide: (String?) -> Unit,
) {
    val guides: com.yonababy.app.feature.guide.viewmodel.GuideViewModel = hiltViewModel()
    val guideState by guides.state.collectAsStateWithLifecycle()
    val home: HomeViewModel = hiltViewModel()
    val pregnancy: PregnancyViewModel = hiltViewModel()
    val daily: DailyViewModel = hiltViewModel()
    val dash by home.state.collectAsStateWithLifecycle()
    val birth by pregnancy.birth.collectAsStateWithLifecycle()
    var undoAsk by remember { mutableStateOf(false) }
    val spiritOn = state.preferences.spirit
    LaunchedEffect(state.userId) {
        if (state.userId.isNotBlank()) {
            daily.loadForHome()
            home.loadUnread()
            home.loadVisit()
            guides.ensureSuggested(state.userId)
        }
        home.loadJournal()
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(state.userId) {
        if (state.userId.isBlank()) return@LaunchedEffect
        while (true) {
            delay(millisUntilNextIstanbulDay())
            pregnancy.refreshForNewDay()
            daily.loadForHome()
        }
    }
    LaunchedEffect(state.userId, spiritOn) {
        home.loadSpirit(spiritOn, state.userId)
        if (spiritOn) {
            while (true) {
                delay(millisUntilNextIstanbulDay())
                home.loadSpirit(true, state.userId)
            }
        }
    }
    DisposableEffect(lifecycleOwner, spiritOn) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                home.loadSpirit(spiritOn, state.userId)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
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
        onForum,
        onDaily = daily::openToday,
        onOpenDailyList = daily::openReadings,
        onRetryDaily = daily::loadForHome,
        onRetryJournal = home::loadJournal,
        onRetrySpirit = { home.loadSpirit(true, state.userId) },
        onRetryBirth = { home.loadBirth(true) },
        onCorrectBirth = { pregnancy.openBirth(true) },
        onUndoBirth = { undoAsk = true },
        onOpenStory = onOpenStory,
        onProfile = onProfile,
        onReminders = onReminders,
        onOpenReading = daily::openListedReading,
        onBabyDevelop = onBabyDevelop,
        onRecordBirth = { pregnancy.openBirth(false) },
        onHospitalBag = onHospitalBag,
        onPrenatal = onPrenatal,
        guideCards = guideState.suggested,
        onOpenGuide = onGuide,
    )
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
    if (undoAsk) {
        AlertDialog(
            onDismissRequest = { undoAsk = false },
            title = { Text(stringResource(R.string.undo_birth_record)) },
            text = { Text(stringResource(R.string.pregnancy_opens_again_memories_not_deleted)) },
            confirmButton = {
                TextButton(onClick = {
                    undoAsk = false
                    pregnancy.undoBirth()
                }) { Text(stringResource(R.string.common_undo)) }
            },
            dismissButton = { TextButton(onClick = { undoAsk = false }) { Text(stringResource(R.string.common_cancel)) } },
        )
    }
}
