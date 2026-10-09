package com.yonababy.app.feature.couple.page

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
        Text("Davet ve ortak alan bu hesapta durur.", color = MutedInk, fontSize = 16.sp, lineHeight = 24.sp)
        Text(
            "Daveti kabul eden eşin gebelik haftasını, günlük içeriği, anıları ve ortak hatırlatmaları görür. E-posta, parola ve hesap ayarları paylaşılmaz.",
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
                Text("Eşini davet etmek için hesabını oluşturman gerekir. Uygulamanın diğer bölümleri hesapsız kullanılabilir.", color = Ink, fontSize = 16.sp, lineHeight = 22.sp)
                PrimaryButton("Hesap oluştur", onClick = onRegister)
            }
            status?.ownedStatus == "pending" -> {
                Text("Davet bekliyor: ${status.invitedEmail ?: ""}", color = Ink, fontSize = 16.sp)
                if (state.mailSent) {
                    Text("Davet e-postası gönderildi.", color = MutedInk, fontSize = 14.sp, lineHeight = 20.sp)
                }
                state.tokenOnce?.let {
                    Text("E-posta gönderilemedi. Bu kodu yalnızca eşine ilet. Ekrandan çıkınca yeniden gösterilmez.", color = MutedInk, fontSize = 14.sp, lineHeight = 20.sp)
                    Text(it, color = Ink, fontSize = 14.sp)
                }
                SecondaryButton("Daveti iptal et") { actions.revoke() }
            }
            status?.ownedStatus == "active" || status?.joined == true -> {
                SharedSpace(state.space, userId, onWeek, onSpirit, note, { note = it }, reminderTitle, { reminderTitle = it }, reminderDate, { reminderDate = it }, reminderTime, { reminderTime = it }, actions)
                if (status.ownedStatus == "active") {
                    if (state.confirmEnd) {
                        Text("Eşinin erişimi hemen kesilir. Gebelik kayıtların silinmez.", color = Ink, fontSize = 16.sp)
                        PrimaryButton("Paylaşımı sonlandır") { actions.end() }
                        QuietLink("Vazgeç") { actions.askEnd(false) }
                    } else {
                        SecondaryButton("Paylaşımı sonlandır") { actions.askEnd(true) }
                    }
                } else if (state.confirmLeave) {
                    Text("Ortak alandan ayrılırsın. Kendi hesabın silinmez.", color = Ink, fontSize = 16.sp)
                    PrimaryButton("Ayrıl") { actions.leave() }
                    QuietLink("Vazgeç") { actions.askLeave(false) }
                } else {
                    SecondaryButton("Paylaşımdan ayrıl") { actions.askLeave(true) }
                }
            }
            status != null && state.preview != null -> {
                val preview = state.preview!!
                Text("${preview.ownerName} gebeliğine katılacaksın.", color = Ink, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                preview.week?.let { Text("$it. hafta, ${preview.day ?: 0}. gün", color = MutedInk, fontSize = 16.sp) }
                Text(preview.scope, color = MutedInk, fontSize = 16.sp, lineHeight = 22.sp)
                PrimaryButton("Katılıyorum") { actions.accept() }
                SecondaryButton("Reddet") { actions.decline() }
            }
            status != null -> {
                Text("Eşinin e-posta adresi", color = Ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                OutlinedTextField(email, { email = it }, Modifier.fillMaxWidth().aboveKeyboard(), label = { Text("E-posta") }, singleLine = true)
                OutlinedTextField(message, { message = it }, Modifier.fillMaxWidth().aboveKeyboard(), label = { Text("Kısa not, isteğe bağlı") })
                PrimaryButton("Davet oluştur", enabled = !state.loading) { actions.invite(email, message) }
                Text("Sana gelen bir kod varsa", color = Ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                OutlinedTextField(token, { token = it }, Modifier.fillMaxWidth().aboveKeyboard(), label = { Text("Davet kodu") })
                SecondaryButton("Daveti gör") { actions.preview(token) }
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
    if (space == null) {
        Text("Ortak alan yüklenemedi.", color = MutedInk, fontSize = 16.sp)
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
    if (week != null) SecondaryButton("Bebek gelişimi") { onWeek(week) }
    SecondaryButton("Manevi içerikler", onClick = onSpirit)
    space.dailyTitle?.let { Text("Günün içeriği: $it", color = Ink, fontSize = 16.sp) }
    Text("Anı defteri", color = Ink, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
    if (space.journal.isEmpty()) Text("Henüz anı yok.", color = MutedInk, fontSize = 16.sp)
    space.journal.forEach { Text(it.title, color = Ink, fontSize = 16.sp) }
    Text("Ortak anılar", color = Ink, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
    if (space.memories.isEmpty()) Text("Ortak anı yok.", color = MutedInk, fontSize = 16.sp)
    space.memories.forEach { item ->
        Text(item.title, color = Ink, fontSize = 16.sp)
        if (item.createdByUserId == userId) QuietLink("Sil") { actions.deleteMemory(item.id) }
    }
    OutlinedTextField(note, onNote, Modifier.fillMaxWidth().aboveKeyboard(), label = { Text("Ortak anı") })
    SecondaryButton("Ortak anı ekle") { actions.addMemory(note) }
    Text("Ortak hatırlatmalar", color = Ink, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
    if (space.reminders.isEmpty()) Text("Ortak hatırlatma yok.", color = MutedInk, fontSize = 16.sp)
    space.reminders.forEach { Text("${it.title} ${it.body}".trim(), color = Ink, fontSize = 16.sp) }
    OutlinedTextField(reminderTitle, onReminderTitle, Modifier.fillMaxWidth().aboveKeyboard(), label = { Text("Başlık") }, singleLine = true)
    OutlinedTextField(reminderDate, onReminderDate, Modifier.fillMaxWidth().aboveKeyboard(), label = { Text("Tarih YYYY-AA-GG") }, singleLine = true)
    OutlinedTextField(reminderTime, onReminderTime, Modifier.fillMaxWidth().aboveKeyboard(), label = { Text("Saat") }, singleLine = true)
    SecondaryButton("Ortak hatırlatma ekle") { actions.addReminder(reminderTitle, reminderDate, reminderTime) }
}
