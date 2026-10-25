package com.yonababy.app.feature.reminder.page

import com.yonababy.core.watchface.localization.localized

import androidx.compose.ui.res.stringResource
import com.yonababy.app.R
import com.yonababy.core.designsystem.theme.HeroTitle
import com.yonababy.core.designsystem.theme.SectionTitle
import com.yonababy.core.designsystem.theme.CardTitle
import com.yonababy.core.designsystem.theme.BodyLarge
import com.yonababy.core.designsystem.theme.BodySmall

import com.yonababy.app.feature.reminder.presentation.ReminderActions

import com.yonababy.app.feature.reminder.state.ReminderUi

import com.yonababy.app.ui.*

import android.Manifest
import android.app.NotificationManager
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yonababy.app.feature.reminder.model.ReminderPlan
import com.yonababy.app.feature.reminder.model.localNowStamp
import com.yonababy.app.feature.reminder.model.nextReminderSlot
import com.yonababy.app.feature.reminder.model.reminderRecurrenceLabel
import com.yonababy.app.feature.reminder.model.reminderTypeLabel
import java.time.ZonedDateTime

@Composable
fun ReminderScreen(
    state: ReminderUi,
    actions: ReminderActions,
    guest: Boolean,
    dailyEnabled: Boolean,
    dailyTime: String,
    onProfile: () -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val allowed = context.getSystemService(NotificationManager::class.java).areNotificationsEnabled()
    BackHandler(enabled = !state.editing) {
        if (state.selected != null) actions.backToList() else onBack()
    }
    val pages = rememberSaveableStateHolder()
    val pageKey = when {
        state.editing -> "editor:${state.selected?.id ?: "new"}"
        state.selected != null -> "detail:${state.selected?.id}"
        else -> "list"
    }
    pages.SaveableStateProvider(pageKey) {
        when {
            state.editing -> ReminderEditor(state.selected, state.loading, state.error, actions::save, actions::closeEditor)
            state.selected != null -> ReminderDetail(state, actions, onProfile)
            else -> ReminderList(state, guest, dailyEnabled, dailyTime, allowed, actions, onProfile, onBack)
        }
    }
}

@Composable
private fun ReminderList(
    state: ReminderUi,
    guest: Boolean,
    dailyEnabled: Boolean,
    dailyTime: String,
    allowed: Boolean,
    actions: ReminderActions,
    onProfile: () -> Unit,
    onBack: () -> Unit,
) {
    val copyCommonRetry = stringResource(R.string.common_retry)
    val context = LocalContext.current
    val now = ZonedDateTime.now()
    Column(Modifier.fillMaxSize()) {
        ScreenToolbar(stringResource(R.string.reminders), onBack, inset = false)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(if (dailyEnabled) localized("loc_reminderscreen_gunluk_icerik_bildirimi_acik_kisisel_hatirlatmalardan_ayridir", dailyTime) else localized("loc_reminderscreen_gunluk_icerik_bildirimi_kapali_kisisel_hatirlatmalar_bundan_etkil"), style = BodySmall, color = MutedInk)
        QuietLink(stringResource(R.string.change_daily_notification_profile), onClick = onProfile)
        if (!allowed) {
            Text(stringResource(R.string.notification_permission_off_reminders_saved_but), style = BodySmall, color = MutedInk)
            SecondaryButton(stringResource(R.string.open_settings_lower)) {
                context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}")))
            }
        }
        Text(stringResource(R.string.battery_protection_can_shift_notification_by), style = BodySmall, color = MutedInk)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(stringResource(R.string.show_title_lock_screen), style = BodySmall, color = MutedInk, modifier = Modifier.weight(1f))
            Switch(checked = state.showPreview, onCheckedChange = actions::setPreview,colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = Color(0xFF8C306D),
                uncheckedThumbColor =Color(0x838C306D),
                uncheckedTrackColor = Color(0xFFE8E2E5)
            ))
        }
        if (guest) {
            Text(stringResource(R.string.reminders_stay_guest_account_if_create), style = BodySmall, color = MutedInk)
        }
        if (state.missing) Text(stringResource(R.string.reminder_no_longer_here), style = BodySmall, color = MutedInk)
        if (state.loading && state.items.isEmpty()) CircularProgressIndicator(color = Clay)
        state.error?.let {
            Text(it, style = BodyLarge, color = ErrorRed)
            SecondaryButton(copyCommonRetry) { actions.load() }
        }
        if (!state.loading && state.error == null && state.items.isEmpty()) {
            Text(stringResource(R.string.do_not_have_personal_reminder_yet), style = BodyLarge, color = MutedInk)
        }
        val active = state.items.filter { it.isEnabled }
        val paused = state.items.filter { !it.isEnabled }
        if (active.isNotEmpty()) Text(stringResource(R.string.upcoming), style = CardTitle, color = Ink)
        active.sortedBy { nextReminderSlot(it, now)?.date ?: "9999" }.forEach { ReminderCard(it, now) { actions.open(it) } }
        if (paused.isNotEmpty()) Text(stringResource(R.string.paused), style = CardTitle, color = Ink)
        paused.forEach { ReminderCard(it, now) { actions.open(it) } }
        PrimaryButton(stringResource(R.string.new_reminder), enabled = !state.loading, onClick = actions::startCreate)
        }
    }
}

@Composable
private fun ReminderCard(plan: ReminderPlan, now: ZonedDateTime, onClick: () -> Unit) {
    val next = nextReminderSlot(plan, now)
    Surface(onClick = onClick, shape = RoundedCornerShape(20.dp), color = androidx.compose.ui.graphics.Color.White, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(plan.title, style = SectionTitle, color = Ink)
            plan.description?.let { Text(it, style = BodySmall, color = MutedInk) }
            Text(reminderRecurrenceLabel(plan), style = BodySmall, color = MutedInk)
            val unplanned = stringResource(R.string.nothing_planned)
            Text(next?.let { "${it.date} ${it.time}" } ?: unplanned, style = BodySmall, color = MutedInk)
        }
    }
}

@Composable
private fun ReminderDetail(state: ReminderUi, actions: ReminderActions, onProfile: () -> Unit) {
    val plan = state.selected ?: return
    if (state.confirmDelete) {
        AlertDialog(
            onDismissRequest = actions::cancelDelete,
            title = { Text(stringResource(R.string.delete_reminder)) },
            text = { Text(stringResource(R.string.notification_deleted_reminder_removed_well)) },
            confirmButton = { TextButton(onClick = actions::confirmDelete) { Text(stringResource(R.string.common_delete)) } },
            dismissButton = { TextButton(onClick = actions::cancelDelete) { Text(stringResource(R.string.common_cancel)) } },
        )
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        QuietLink(stringResource(R.string.back_list), onClick = actions::backToList)
        Text(plan.title, style = HeroTitle, color = Ink)
        Text(reminderTypeLabel(plan.type), style = BodySmall, color = MutedInk)
        Text(reminderRecurrenceLabel(plan), style = BodySmall, color = MutedInk)
        plan.description?.let { Text(it, style = BodyLarge, color = Ink) }
        Text(if (plan.isEnabled) localized("common_on") else localized("loc_reminderscreen_durduruldu"), style = BodySmall, color = MutedInk)
        Text(stringResource(R.string.reminder_not_medical_instruction), style = BodySmall, color = MutedInk)
        state.error?.let { Text(it, style = BodyLarge, color = ErrorRed) }
        PrimaryButton(stringResource(R.string.common_edit), enabled = !state.loading, onClick = actions::startEdit)
        SecondaryButton(stringResource(R.string.common_delete), enabled = !state.loading, onClick = actions::askDelete)
        QuietLink(stringResource(R.string.back_profile), onClick = onProfile)
    }
}

@Composable
private fun ReminderEditor(
    existing: ReminderPlan?,
    loading: Boolean,
    error: String?,
    onSave: (String, String, String, String, String, List<Int>, String, String, Boolean) -> Unit,
    onClose: () -> Unit,
) {
    BackHandler(onBack = onClose)
    val context = LocalContext.current
    var title by rememberSaveable { mutableStateOf(existing?.title.orEmpty()) }
    var description by rememberSaveable { mutableStateOf(existing?.description.orEmpty()) }
    var type by rememberSaveable { mutableStateOf(existing?.type ?: "custom") }
    var time by rememberSaveable { mutableStateOf(existing?.time ?: "09:00") }
    var recurrence by rememberSaveable { mutableStateOf(existing?.recurrenceType ?: "once") }
    var onceDate by rememberSaveable { mutableStateOf(existing?.onceDate ?: localNowStamp().substringBefore('T')) }
    var endDate by rememberSaveable { mutableStateOf(existing?.endDate.orEmpty()) }
    var enabled by rememberSaveable { mutableStateOf(existing?.isEnabled ?: true) }
    var days by rememberSaveable { mutableStateOf(existing?.recurrenceDays?.joinToString(",").orEmpty()) }
    var more by rememberSaveable { mutableStateOf(false) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (!granted) enabled = false
    }
    Column(Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        QuietLink(stringResource(R.string.common_cancel), onClick = onClose)
        Text(if (existing == null) localized("new_reminder") else localized("loc_reminderscreen_hatirlatmayi_duzenle"), style = HeroTitle, color = Ink)
        if (!more) QuietLink(stringResource(R.string.ready_made_types)) { more = true } else {
            listOf("water", "rest", "walk", "appointment", "journal", "spirit", "custom").forEach { kind ->
                TextButton(onClick = {
                    type = kind
                    if (title.isBlank()) title = reminderTypeLabel(kind)
                }) { Text(reminderTypeLabel(kind), color = if (type == kind) Clay else MutedInk) }
            }
        }
        OutlinedTextField(title, { title = it }, Modifier.fillMaxWidth().aboveKeyboard(), label = { Text(stringResource(R.string.title)) }, singleLine = true)
        OutlinedTextField(description, { description = it }, Modifier.fillMaxWidth().aboveKeyboard(), label = { Text(stringResource(R.string.description)) })
        OutlinedTextField(time, { time = it }, Modifier.fillMaxWidth().aboveKeyboard(), label = { Text(stringResource(R.string.loc_reminderscreen_saat)) }, singleLine = true)
        Row {
            listOf("once" to localized("loc_reminderscreen_bir_kez"), "daily" to localized("loc_reminderscreen_her_gun"), "weekly" to localized("loc_reminderscreen_haftalik"), "custom" to localized("loc_reminderscreen_ozel")).forEach { (value, label) ->
                TextButton(onClick = { recurrence = value }) { Text(label, style = BodySmall, color = if (recurrence == value) Clay else MutedInk) }
            }
        }
        if (recurrence == "once") OutlinedTextField(onceDate, { onceDate = it }, Modifier.fillMaxWidth().aboveKeyboard(), label = { Text(stringResource(R.string.loc_reminderscreen_tarih)) }, singleLine = true)
        if (recurrence == "weekly" || recurrence == "custom") {
            val selected = days.split(",").mapNotNull { it.trim().toIntOrNull() }.toSet()
            Row(Modifier.fillMaxWidth()) {
                listOf(1 to "Pt", 2 to "Sa", 3 to localized("loc_reminderscreen_ca"), 4 to "Pe", 5 to "Cu", 6 to "Ct", 7 to "Pz").forEach { (day, label) ->
                    TextButton(onClick = {
                        val next = if (day in selected) selected - day else selected + day
                        days = next.sorted().joinToString(",")
                    }) { Text(label, style = BodySmall, color = if (day in selected) Clay else MutedInk) }
                }
            }
        }
        OutlinedTextField(endDate, { endDate = it }, Modifier.fillMaxWidth().aboveKeyboard(), label = { Text(stringResource(R.string.end_date)) }, singleLine = true)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(stringResource(R.string.common_on), style = BodyLarge, color = Ink)
            Switch(checked = enabled, onCheckedChange = { checked ->
                if (!checked) enabled = false
                else if (Build.VERSION.SDK_INT >= 33 && !context.getSystemService(NotificationManager::class.java).areNotificationsEnabled()) {
                    permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                    enabled = true
                } else enabled = true
            },colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = Color(0xFF8C306D),
                uncheckedThumbColor =Color(0x838C306D),
                uncheckedTrackColor = Color(0xFFE8E2E5)
            ))
        }
        Text(stringResource(R.string.note_about_water_walk_appointment_not), style = BodySmall, color = MutedInk)
        error?.let { Text(it, style = BodyLarge, color = ErrorRed) }
        if (loading) CircularProgressIndicator(color = Clay)
        PrimaryButton(stringResource(R.string.common_save), enabled = !loading && title.isNotBlank(), onClick = {
            val parsedDays = days.split(",").mapNotNull { it.trim().toIntOrNull() }
            onSave(title, description, type, time, recurrence, parsedDays, if (recurrence == "once") onceDate else "", endDate, enabled)
        })
    }
}
