package com.yonababy.app.feature.couple.page

import com.yonababy.core.watchface.localization.localized

import androidx.compose.ui.res.stringResource
import com.yonababy.app.R
import com.yonababy.core.designsystem.theme.SectionTitle
import com.yonababy.core.designsystem.theme.CardTitle
import com.yonababy.core.designsystem.theme.BodyLarge
import com.yonababy.core.designsystem.theme.BodySmall

import com.yonababy.app.feature.couple.presentation.CoupleActions
import com.yonababy.app.feature.couple.state.CoupleUi

import com.yonababy.app.ui.*

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yonababy.app.feature.couple.model.CoupleSpace

@Composable
fun CoupleScreen(
    state: CoupleUi,
    actions: CoupleActions,
    userId: String,
    onRegister: () -> Unit,
    onWeek: (Int) -> Unit,
    onSpirit: () -> Unit,
) {
    val copyEmailCouldNotSentShareCode = stringResource(R.string.email_could_not_sent_share_code)
    var email by rememberSaveable { mutableStateOf("") }
    var message by rememberSaveable { mutableStateOf("") }
    var token by rememberSaveable { mutableStateOf("") }
    var note by rememberSaveable { mutableStateOf("") }
    var reminderTitle by rememberSaveable { mutableStateOf("") }
    var reminderDate by rememberSaveable { mutableStateOf("") }
    var reminderTime by rememberSaveable { mutableStateOf("09:00") }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(stringResource(R.string.invitation_shared_space_stay_account), style = BodyLarge, color = MutedInk)
        Text(
            stringResource(R.string.partner_who_accepts_invitation_can_see), style = BodyLarge,
            color = MutedInk,
        )
        if (state.loading) {
            CircularProgressIndicator(color = Clay)
        }
        state.error?.let { Text(it, style = BodyLarge, color = ErrorRed) }
        val status = state.status
        when {
            status?.accountRequired == true -> {
                Text(stringResource(R.string.create_account_invite_partner_rest_app), style = BodyLarge, color = Ink)
                PrimaryButton(stringResource(R.string.create_account), onClick = onRegister)
            }
            status?.ownedStatus == "pending" -> {
                Text(stringResource(R.string.loc_couplescreen_davet_bekliyor, status.invitedEmail ?: ""), style = BodyLarge, color = Ink)
                if (state.mailSent) {
                    Text(stringResource(R.string.invitation_email_was_sent), style = BodySmall, color = MutedInk)
                }
                state.tokenOnce?.let {
                    Text(copyEmailCouldNotSentShareCode, style = BodySmall, color = MutedInk)
                    Text(it, style = BodySmall, color = Ink)
                }
                SecondaryButton(stringResource(R.string.cancel_invitation)) { actions.revoke() }
            }
            status?.ownedStatus == "active" || status?.joined == true -> {
                SharedSpace(state.space, userId, onWeek, onSpirit, note, { note = it }, reminderTitle, { reminderTitle = it }, reminderDate, { reminderDate = it }, reminderTime, { reminderTime = it }, actions)
                if (status.ownedStatus == "active") {
                    if (state.confirmEnd) {
                        Text(stringResource(R.string.partners_access_ends_right_away_pregnancy), style = BodyLarge, color = Ink)
                        PrimaryButton(stringResource(R.string.end_sharing)) { actions.end() }
                        QuietLink(stringResource(R.string.common_cancel)) { actions.askEnd(false) }
                    } else {
                        SecondaryButton(stringResource(R.string.end_sharing)) { actions.askEnd(true) }
                    }
                } else if (state.confirmLeave) {
                    Text(stringResource(R.string.leave_shared_space_own_account_not), style = BodyLarge, color = Ink)
                    PrimaryButton(stringResource(R.string.leave)) { actions.leave() }
                    QuietLink(stringResource(R.string.common_cancel)) { actions.askLeave(false) }
                } else {
                    SecondaryButton(stringResource(R.string.leave_share)) { actions.askLeave(true) }
                }
            }
            status != null && state.preview != null -> {
                val preview = state.preview!!
                Text(stringResource(R.string.loc_couplescreen_gebeligine_katilacaksin, preview.ownerName), style = SectionTitle, color = Ink)
                preview.week?.let { Text(stringResource(R.string.loc_pregnancysessionviewmodel_hafta_gun, it, preview.day ?: 0), style = BodyLarge, color = MutedInk) }
                Text(preview.scope, style = BodyLarge, color = MutedInk)
                PrimaryButton(stringResource(R.string.agree)) { actions.accept() }
                SecondaryButton(localized("loc_couplescreen_reddet")) { actions.decline() }
            }
            status != null -> {
                Text(stringResource(R.string.partners_email_address), style = CardTitle, color = Ink)
                OutlinedTextField(email, { email = it }, Modifier.fillMaxWidth().aboveKeyboard(), label = { Text(stringResource(R.string.loc_accountscreens_e_posta)) }, singleLine = true)
                OutlinedTextField(message, { message = it }, Modifier.fillMaxWidth().aboveKeyboard(), label = { Text(stringResource(R.string.short_note_optional)) })
                PrimaryButton(stringResource(R.string.create_invitation), enabled = !state.loading) { actions.invite(email, message) }
                Text(stringResource(R.string.if_received_code), style = CardTitle, color = Ink)
                OutlinedTextField(token, { token = it }, Modifier.fillMaxWidth().aboveKeyboard(), label = { Text(stringResource(R.string.invitation_code)) })
                SecondaryButton(stringResource(R.string.view_invitation)) { actions.preview(token) }
            }
        }
    }
}

@Composable
private fun SharedSpace(
    space: CoupleSpace?,
    userId: String,
    onWeek: (Int) -> Unit,
    onSpirit: () -> Unit,
    note: String,
    onNote: (String) -> Unit,
    reminderTitle: String,
    onReminderTitle: (String) -> Unit,
    reminderDate: String,
    onReminderDate: (String) -> Unit,
    reminderTime: String,
    onReminderTime: (String) -> Unit,
    actions: CoupleActions,
) {
    val copyCommonDelete = stringResource(R.string.common_delete)
    if (space == null) {
        Text(stringResource(R.string.shared_space_could_not_loaded), style = BodyLarge, color = MutedInk)
        return
    }
    val week = space.week
    Text(
        if (week == null) localized("loc_couplescreen_gebelik_haftasi_henuz_yok") else localized("loc_pregnancysessionviewmodel_hafta_gun", week, space.day ?: 0),
        style = SectionTitle,
        color = Ink,
    )
    space.dueDate?.let { Text(stringResource(R.string.home_due_line, it), style = BodyLarge, color = MutedInk) }
    if (week != null) SecondaryButton(stringResource(R.string.baby_development)) { onWeek(week) }
    SecondaryButton(stringResource(R.string.spiritual_readings), onClick = onSpirit)
    space.dailyTitle?.let { Text(stringResource(R.string.loc_couplescreen_gunun_icerigi, it), style = BodyLarge, color = Ink) }
    Text(stringResource(R.string.memory_book), style = SectionTitle, color = Ink)
    if (space.journal.isEmpty()) Text(stringResource(R.string.no_memories_yet), style = BodyLarge, color = MutedInk)
    space.journal.forEach { Text(it.title, style = BodyLarge, color = Ink) }
    Text(stringResource(R.string.shared_memories), style = SectionTitle, color = Ink)
    if (space.memories.isEmpty()) Text(stringResource(R.string.no_shared_memory_yet), style = BodyLarge, color = MutedInk)
    space.memories.forEach { item ->
        Text(item.title, style = BodyLarge, color = Ink)
        if (item.createdByUserId == userId) QuietLink(copyCommonDelete) { actions.deleteMemory(item.id) }
    }
    OutlinedTextField(note, onNote, Modifier.fillMaxWidth().aboveKeyboard(), label = { Text(stringResource(R.string.shared_memory)) })
    SecondaryButton(stringResource(R.string.add_shared_memory)) { actions.addMemory(note) }
    Text(stringResource(R.string.shared_reminders), style = SectionTitle, color = Ink)
    if (space.reminders.isEmpty()) Text(stringResource(R.string.no_shared_reminder_yet), style = BodyLarge, color = MutedInk)
    space.reminders.forEach { Text(stringResource(R.string.loc_homelayout_, it.title, it.body).trim(), style = BodyLarge, color = Ink) }
    OutlinedTextField(reminderTitle, onReminderTitle, Modifier.fillMaxWidth().aboveKeyboard(), label = { Text(stringResource(R.string.title)) }, singleLine = true)
    OutlinedTextField(reminderDate, onReminderDate, Modifier.fillMaxWidth().aboveKeyboard(), label = { Text(stringResource(R.string.date_yyyy_mm_dd)) }, singleLine = true)
    OutlinedTextField(reminderTime, onReminderTime, Modifier.fillMaxWidth().aboveKeyboard(), label = { Text(stringResource(R.string.loc_reminderscreen_saat)) }, singleLine = true)
    SecondaryButton(stringResource(R.string.add_shared_reminder)) { actions.addReminder(reminderTitle, reminderDate, reminderTime) }
}
