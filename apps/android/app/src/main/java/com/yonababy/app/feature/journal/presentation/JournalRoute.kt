package com.yonababy.app.feature.journal.presentation

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.res.stringResource
import com.yonababy.app.R
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yonababy.app.feature.journal.page.JournalScreen
import com.yonababy.app.feature.journal.viewmodel.JournalViewModel
import com.yonababy.app.navigation.LaunchInbox

@Composable
fun JournalRoute(
    userId: String,
    guest: Boolean,
    babyName: String?,
    onBack: () -> Unit,
    playPhoto: (String, (Boolean) -> Unit) -> Unit = { _, done -> done(false) },
) {
    val model: JournalViewModel = hiltViewModel()
    val state by model.state.collectAsStateWithLifecycle()
    val tick by LaunchInbox.ticks.collectAsStateWithLifecycle()
    LaunchedEffect(userId) {
        model.bindOwner(userId)
        val pending = LaunchInbox.journalEntry
        LaunchInbox.journalEntry = null
        val week = LaunchInbox.journalWeek
        LaunchInbox.journalWeek = null
        model.load(reset = true, open = pending, week = week)
    }
    LaunchedEffect(tick) {
        if (LaunchInbox.journalCreate) {
            LaunchInbox.journalCreate = false
            model.startCreate()
        }
        LaunchInbox.journalEntry?.let { entry ->
            LaunchInbox.journalEntry = null
            model.open(entry)
        }
    }
    if (state.photoChallenge != null && !state.photoRewardApproved) {
        AlertDialog(
            onDismissRequest = { model.onEvent(JournalEvent.CancelPhotoReward) },
            title = { Text(stringResource(R.string.journal_photo_ad_title)) },
            text = { Text(stringResource(R.string.journal_photo_ad_message)) },
            confirmButton = {
                TextButton(onClick = { model.onEvent(JournalEvent.ConfirmPhotoReward) }) {
                    Text(stringResource(R.string.journal_photo_watch_add))
                }
            },
            dismissButton = {
                TextButton(onClick = { model.onEvent(JournalEvent.CancelPhotoReward) }) {
                    Text(stringResource(R.string.common_cancel))
                }
            },
        )
    }
    LaunchedEffect(state.photoChallenge, state.photoRewardApproved) {
        val ticket = model.claimPhotoAd() ?: return@LaunchedEffect
        playPhoto(state.photoChallenge ?: return@LaunchedEffect) { earned ->
            model.completePhotoAd(ticket, earned)
        }
    }
    JournalScreen(state, guest, babyName, userId, onBack, model::onEvent)
}
