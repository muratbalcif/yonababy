package com.yonababy.app.feature.reminder.page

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
import androidx.compose.ui.text.font.FontWeight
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
    val context = LocalContext.current
    val now = ZonedDateTime.now()
    Column(Modifier.fillMaxSize()) {
        ScreenToolbar("Hatırlatmalar", onBack, inset = false)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(if (dailyEnabled) "Günlük içerik bildirimi açık ($dailyTime). Kişisel hatırlatmalardan ayrıdır." else "Günlük içerik bildirimi kapalı. Kişisel hatırlatmalar bundan etkilenmez.", color = MutedInk, fontSize = 14.sp, lineHeight = 20.sp)
        QuietLink("Günlük bildirimi profilde değiştir", onClick = onProfile)
        if (!allowed) {
            Text("Bildirim izni kapalı. Hatırlatmalar kaydedilir, telefon bildirimi gösterilmez.", color = MutedInk, fontSize = 14.sp, lineHeight = 20.sp)
            SecondaryButton("Ayarları aç") {
                context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}")))
            }
        }
        Text("Pil koruması bildirimi birkaç dakika kaydırabilir. Kaçırılan günler topluca gönderilmez.", color = MutedInk, fontSize = 13.sp, lineHeight = 18.sp)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Kilit ekranında başlığı göster", color = MutedInk, fontSize = 14.sp, modifier = Modifier.weight(1f))
            Switch(checked = state.showPreview, onCheckedChange = actions::setPreview,colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = Color(0xFF8C306D),
                uncheckedThumbColor =Color(0x838C306D),
                uncheckedTrackColor = Color(0xFFE8E2E5)
            ))
        }
        if (guest) {
            Text("Hatırlatmalar bu misafir hesabında durur. Hesabını oluşturursan aynı kayıtlar kalır.", color = MutedInk, fontSize = 14.sp, lineHeight = 20.sp)
        }
        if (state.missing) Text("Bu hatırlatma artık yok.", color = MutedInk, fontSize = 14.sp)
        if (state.loading && state.items.isEmpty()) CircularProgressIndicator(color = Clay)
        state.error?.let {
            Text(it, color = ErrorRed, fontSize = 16.sp)
            SecondaryButton("Tekrar dene") { actions.load() }
        }
        if (!state.loading && state.error == null && state.items.isEmpty()) {
            Text("Henüz kişisel hatırlatman yok. İstersen bir saat seçebilirsin.", color = MutedInk, fontSize = 16.sp, lineHeight = 24.sp)
        }
        val active = state.items.filter { it.isEnabled }
        val paused = state.items.filter { !it.isEnabled }
        if (active.isNotEmpty()) Text("Yaklaşan", color = Ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        active.sortedBy { nextReminderSlot(it, now)?.date ?: "9999" }.forEach { ReminderCard(it, now) { actions.open(it) } }
        if (paused.isNotEmpty()) Text("Durdurulan", color = Ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        paused.forEach { ReminderCard(it, now) { actions.open(it) } }
        PrimaryButton("Yeni hatırlatma", enabled = !state.loading, onClick = actions::startCreate)
        }
    }
}

@Composable
private fun ReminderCard(plan: ReminderPlan, now: ZonedDateTime, onClick: () -> Unit) {
    val next = nextReminderSlot(plan, now)
    Surface(onClick = onClick, shape = RoundedCornerShape(20.dp), color = androidx.compose.ui.graphics.Color.White, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(plan.title, color = Ink, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            plan.description?.let { Text(it, color = MutedInk, fontSize = 14.sp) }
            Text(reminderRecurrenceLabel(plan), color = MutedInk, fontSize = 13.sp)
            Text(next?.let { "${it.date} ${it.time}" } ?: "Planlı bir zaman yok", color = MutedInk, fontSize = 13.sp)
        }
    }
}

@Composable
private fun ReminderDetail(state: ReminderUi, actions: ReminderActions, onProfile: () -> Unit) {
    val plan = state.selected ?: return
    if (state.confirmDelete) {
        AlertDialog(
            onDismissRequest = actions::cancelDelete,
            title = { Text("Bu hatırlatma silinsin mi?") },
            text = { Text("Silinen hatırlatmanın bildirimi de kalkar.") },
            confirmButton = { TextButton(onClick = actions::confirmDelete) { Text("Sil") } },
            dismissButton = { TextButton(onClick = actions::cancelDelete) { Text("Vazgeç") } },
        )
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        QuietLink("Listeye dön", onClick = actions::backToList)
        Text(plan.title, color = Ink, fontSize = 28.sp, fontWeight = FontWeight.SemiBold)
        Text(reminderTypeLabel(plan.type), color = MutedInk, fontSize = 14.sp)
        Text(reminderRecurrenceLabel(plan), color = MutedInk, fontSize = 14.sp)
        plan.description?.let { Text(it, color = Ink, fontSize = 16.sp, lineHeight = 24.sp) }
        Text(if (plan.isEnabled) "Açık" else "Durduruldu", color = MutedInk, fontSize = 14.sp)
        Text("Bu hatırlatma tıbbi bir talimat değildir.", color = MutedInk, fontSize = 13.sp)
        state.error?.let { Text(it, color = ErrorRed, fontSize = 16.sp) }
        PrimaryButton("Düzenle", enabled = !state.loading, onClick = actions::startEdit)
        SecondaryButton("Sil", enabled = !state.loading, onClick = actions::askDelete)
        QuietLink("Profile dön", onClick = onProfile)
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
        QuietLink("Vazgeç", onClick = onClose)
        Text(if (existing == null) "Yeni hatırlatma" else "Hatırlatmayı düzenle", color = Ink, fontSize = 28.sp, fontWeight = FontWeight.SemiBold)
        if (!more) QuietLink("Hazır türler") { more = true } else {
            listOf("water", "rest", "walk", "appointment", "journal", "spirit", "custom").forEach { kind ->
                TextButton(onClick = {
                    type = kind
                    if (title.isBlank()) title = reminderTypeLabel(kind)
                }) { Text(reminderTypeLabel(kind), color = if (type == kind) Clay else MutedInk) }
            }
        }
        OutlinedTextField(title, { title = it }, Modifier.fillMaxWidth().aboveKeyboard(), label = { Text("Başlık") }, singleLine = true)
        OutlinedTextField(description, { description = it }, Modifier.fillMaxWidth().aboveKeyboard(), label = { Text("Açıklama") })
        OutlinedTextField(time, { time = it }, Modifier.fillMaxWidth().aboveKeyboard(), label = { Text("Saat") }, singleLine = true)
        Row {
            listOf("once" to "Bir kez", "daily" to "Her gün", "weekly" to "Haftalık", "custom" to "Özel").forEach { (value, label) ->
                TextButton(onClick = { recurrence = value }) { Text(label, color = if (recurrence == value) Clay else MutedInk, fontSize = 13.sp) }
            }
        }
        if (recurrence == "once") OutlinedTextField(onceDate, { onceDate = it }, Modifier.fillMaxWidth().aboveKeyboard(), label = { Text("Tarih") }, singleLine = true)
        if (recurrence == "weekly" || recurrence == "custom") {
            val selected = days.split(",").mapNotNull { it.trim().toIntOrNull() }.toSet()
            Row(Modifier.fillMaxWidth()) {
                listOf(1 to "Pt", 2 to "Sa", 3 to "Ça", 4 to "Pe", 5 to "Cu", 6 to "Ct", 7 to "Pz").forEach { (day, label) ->
                    TextButton(onClick = {
                        val next = if (day in selected) selected - day else selected + day
                        days = next.sorted().joinToString(",")
                    }) { Text(label, color = if (day in selected) Clay else MutedInk, fontSize = 13.sp) }
                }
            }
        }
        OutlinedTextField(endDate, { endDate = it }, Modifier.fillMaxWidth().aboveKeyboard(), label = { Text("Bitiş tarihi") }, singleLine = true)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Açık", color = Ink, fontSize = 16.sp)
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
        Text("Su, yürüyüş veya randevu metni tıbbi talimat değildir. İstediğin cümleyi yazabilirsin.", color = MutedInk, fontSize = 13.sp, lineHeight = 18.sp)
        error?.let { Text(it, color = ErrorRed, fontSize = 16.sp) }
        if (loading) CircularProgressIndicator(color = Clay)
        PrimaryButton("Kaydet", enabled = !loading && title.isNotBlank(), onClick = {
            val parsedDays = days.split(",").mapNotNull { it.trim().toIntOrNull() }
            onSave(title, description, type, time, recurrence, parsedDays, if (recurrence == "once") onceDate else "", endDate, enabled)
        })
    }
}
