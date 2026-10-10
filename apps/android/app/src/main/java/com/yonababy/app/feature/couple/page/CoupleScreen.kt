package com.yonababy.app.feature.couple.page

import androidx.compose.ui.res.stringResource
import com.yonababy.app.R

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
import androidx.compose.ui.text.font.FontWeight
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
        Text(stringResource(R.string.invitation_shared_space_stay_account), color = MutedInk, fontSize = 16.sp, lineHeight = 24.sp)
        Text(
            stringResource(R.string.partner_who_accepts_invitation_can_see),
            color = MutedInk,
            fontSize = 16.sp,
            lineHeight = 22.sp,
        )
        if (state.loading) {
            CircularProgressIndicator(color = Clay)
        }
        state.error?.let { Text(it, color = ErrorRed, fontSize = 16.sp) }
        val status = state.status
        when {
            status?.accountRequired == true -> {
                Text(stringResource(R.string.create_account_invite_partner_rest_app), color = Ink, fontSize = 16.sp, lineHeight = 22.sp)
                PrimaryButton(stringResource(R.string.create_account), onClick = onRegister)
            }
            status?.ownedStatus == "pending" -> {
                Text("Davet bekliyor: ${status.invitedEmail ?: ""}", color = Ink, fontSize = 16.sp)
                if (state.mailSent) {
                    Text(stringResource(R.string.invitation_email_was_sent), color = MutedInk, fontSize = 14.sp, lineHeight = 20.sp)
                }
                state.tokenOnce?.let {
                    Text(copyEmailCouldNotSentShareCode, color = MutedInk, fontSize = 14.sp, lineHeight = 20.sp)
                    Text(it, color = Ink, fontSize = 14.sp)
                }
                SecondaryButton(stringResource(R.string.cancel_invitation)) { actions.revoke() }
            }
            status?.ownedStatus == "active" || status?.joined == true -> {
                SharedSpace(state.space, userId, onWeek, onSpirit, note, { note = it }, reminderTitle, { reminderTitle = it }, reminderDate, { reminderDate = it }, reminderTime, { reminderTime = it }, actions)
                if (status.ownedStatus == "active") {
                    if (state.confirmEnd) {
                        Text(stringResource(R.string.partners_access_ends_right_away_pregnancy), color = Ink, fontSize = 16.sp)
                        PrimaryButton(stringResource(R.string.end_sharing)) { actions.end() }
                        QuietLink(stringResource(R.string.common_cancel)) { actions.askEnd(false) }
                    } else {
                        SecondaryButton(stringResource(R.string.end_sharing)) { actions.askEnd(true) }
                    }
                } else if (state.confirmLeave) {
                    Text(stringResource(R.string.leave_shared_space_own_account_not), color = Ink, fontSize = 16.sp)
                    PrimaryButton(stringResource(R.string.leave)) { actions.leave() }
                    QuietLink(stringResource(R.string.common_cancel)) { actions.askLeave(false) }
                } else {
                    SecondaryButton(stringResource(R.string.leave_share)) { actions.askLeave(true) }
                }
            }
            status != null && state.preview != null -> {
                val preview = state.preview!!
                Text("${preview.ownerName} gebeliğine katılacaksın.", color = Ink, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                preview.week?.let { Text("$it. hafta, ${preview.day ?: 0}. gün", color = MutedInk, fontSize = 16.sp) }
                Text(preview.scope, color = MutedInk, fontSize = 16.sp, lineHeight = 22.sp)
                PrimaryButton(stringResource(R.string.agree)) { actions.accept() }
                SecondaryButton("Reddet") { actions.decline() }
            }
            status != null -> {
                Text(stringResource(R.string.partners_email_address), color = Ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                OutlinedTextField(email, { email = it }, Modifier.fillMaxWidth().aboveKeyboard(), label = { Text("E-posta") }, singleLine = true)
                OutlinedTextField(message, { message = it }, Modifier.fillMaxWidth().aboveKeyboard(), label = { Text(stringResource(R.string.short_note_optional)) })
                PrimaryButton(stringResource(R.string.create_invitation), enabled = !state.loading) { actions.invite(email, message) }
                Text(stringResource(R.string.if_received_code), color = Ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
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
        Text(stringResource(R.string.shared_space_could_not_loaded), color = MutedInk, fontSize = 16.sp)
        return
    }
    val week = space.week
    Text(
        if (week == null) "Gebelik haftası henüz yok." else "$week. hafta, ${space.day ?: 0}. gün",
        color = Ink,
        fontSize = 20.sp,
        fontWeight = FontWeight.SemiBold,
    )
    space.dueDate?.let { Text("Tahmini doğum: $it", color = MutedInk, fontSize = 16.sp) }
    if (week != null) SecondaryButton(stringResource(R.string.baby_development)) { onWeek(week) }
    SecondaryButton(stringResource(R.string.spiritual_readings), onClick = onSpirit)
    space.dailyTitle?.let { Text("Günün içeriği: $it", color = Ink, fontSize = 16.sp) }
    Text(stringResource(R.string.memory_book), color = Ink, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
    if (space.journal.isEmpty()) Text(stringResource(R.string.no_memories_yet), color = MutedInk, fontSize = 16.sp)
    space.journal.forEach { Text(it.title, color = Ink, fontSize = 16.sp) }
    Text(stringResource(R.string.shared_memories), color = Ink, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
    if (space.memories.isEmpty()) Text(stringResource(R.string.no_shared_memory_yet), color = MutedInk, fontSize = 16.sp)
    space.memories.forEach { item ->
        Text(item.title, color = Ink, fontSize = 16.sp)
        if (item.createdByUserId == userId) QuietLink(copyCommonDelete) { actions.deleteMemory(item.id) }
    }
    OutlinedTextField(note, onNote, Modifier.fillMaxWidth().aboveKeyboard(), label = { Text(stringResource(R.string.shared_memory)) })
    SecondaryButton(stringResource(R.string.add_shared_memory)) { actions.addMemory(note) }
    Text(stringResource(R.string.shared_reminders), color = Ink, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
    if (space.reminders.isEmpty()) Text(stringResource(R.string.no_shared_reminder_yet), color = MutedInk, fontSize = 16.sp)
    space.reminders.forEach { Text("${it.title} ${it.body}".trim(), color = Ink, fontSize = 16.sp) }
    OutlinedTextField(reminderTitle, onReminderTitle, Modifier.fillMaxWidth().aboveKeyboard(), label = { Text(stringResource(R.string.title)) }, singleLine = true)
    OutlinedTextField(reminderDate, onReminderDate, Modifier.fillMaxWidth().aboveKeyboard(), label = { Text(stringResource(R.string.date_yyyy_mm_dd)) }, singleLine = true)
    OutlinedTextField(reminderTime, onReminderTime, Modifier.fillMaxWidth().aboveKeyboard(), label = { Text("Saat") }, singleLine = true)
    SecondaryButton(stringResource(R.string.add_shared_reminder)) { actions.addReminder(reminderTitle, reminderDate, reminderTime) }
}
