package com.yonababy.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yonababy.app.week.formatIsoDateTr

@Composable
fun ProfileHubScreen(
    state: UiState,
    onEdit: () -> Unit,
    onPregnancy: () -> Unit,
    onSettings: () -> Unit,
    onCouple: () -> Unit,
    onRegister: () -> Unit,
    onLogin: () -> Unit,
    onBack: () -> Unit,
) {
    val pregnancy = state.pregnancy
    val week = pregnancy?.week
    val day = pregnancy?.day
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("Profil", color = Ink, fontSize = 28.sp, fontWeight = FontWeight.SemiBold)
        if (state.busy) {
            Text("Yükleniyor.", color = MutedInk, fontSize = 16.sp)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
            ProfileMonogram(state.name)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(state.name, color = Ink, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
                if (state.role == "guest") {
                    Text("Misafir oturumu", color = MutedInk, fontSize = 16.sp)
                } else {
                    state.email?.let { Text(it, color = MutedInk, fontSize = 16.sp) }
                }
            }
        }
        state.notice?.let { Text(it, color = Ink, fontSize = 16.sp) }
        state.error?.let { Text(it, color = ErrorRed, fontSize = 16.sp) }
        if (pregnancy != null && week != null && day != null) {
            Text("$week. hafta, $day. gün", color = Ink, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
            Text("Tahmini doğum ${formatIsoDateTr(pregnancy.dueDate)}", color = MutedInk, fontSize = 16.sp)
        } else if (pregnancy?.message != null) {
            Text(pregnancy.message, color = MutedInk, fontSize = 16.sp, lineHeight = 24.sp)
        } else if (!state.busy) {
            Text("Gebelik tarihi henüz yok.", color = MutedInk, fontSize = 16.sp)
        }
        SecondaryButton("Gebelik bilgilerini düzenle", enabled = !state.busy, onClick = onPregnancy)
        SecondaryButton("Profili düzenle", enabled = !state.busy, onClick = onEdit)
        SecondaryButton("Ayarlar", enabled = !state.busy, onClick = onSettings)
        if (state.role == "guest") {
            SecondaryButton("Giriş yap", onClick = onLogin)
            SecondaryButton("Hesap oluştur", onClick = onRegister)
        }
        QuietLink("Eş paylaşımı", onClick = onCouple)
        QuietLink("Geri dön", onClick = onBack)
    }
}

@Composable
private fun ProfileMonogram(name: String) {
    Box(
        Modifier.size(72.dp).clip(CircleShape).background(FuchsiaWash),
        contentAlignment = Alignment.Center,
    ) {
        Text(profileMonogram(name), color = DeepFuchsia, fontSize = 28.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun ProfileEditScreen(state: UiState, onSave: (String, String) -> Unit, onBack: () -> Unit) {
    val parts = splitProfileName(state.displayName)
    var given by rememberSaveable { mutableStateOf(parts.first) }
    var family by rememberSaveable { mutableStateOf(parts.second) }
    val registered = state.role != "guest"
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Profili düzenle", color = Ink, fontSize = 28.sp, fontWeight = FontWeight.SemiBold)
        if (state.busy) {
            Text("Kaydediliyor.", color = MutedInk, fontSize = 16.sp)
        }
        OutlinedTextField(given, { given = it }, Modifier.fillMaxWidth(), label = { Text("Ad") }, singleLine = true)
        OutlinedTextField(family, { family = it }, Modifier.fillMaxWidth(), label = { Text("Soyad") }, singleLine = true)
        Text("Profil görseli yüklenmez. Varsayılan görsel kullanılır.", color = MutedInk, fontSize = 14.sp, lineHeight = 20.sp)
        if (registered) {
            Text(state.email ?: "E-posta kayıtlı değil", color = Ink, fontSize = 16.sp)
            emailVerificationLabel(state.emailVerified)?.let {
                Text(it, color = MutedInk, fontSize = 16.sp, lineHeight = 24.sp)
            }
        }
        state.error?.let { Text(it, color = ErrorRed, fontSize = 16.sp) }
        PrimaryButton("Kaydet", enabled = !state.busy) { onSave(given, family) }
        QuietLink("Geri dön", onClick = onBack)
    }
}

@Composable
fun PregnancyDatesScreen(state: UiState, onSave: (String, String) -> Unit, onBack: () -> Unit) {
    val pregnancy = state.pregnancy
    var kind by rememberSaveable { mutableStateOf("lastPeriod") }
    var date by rememberSaveable { mutableStateOf(pregnancy?.startDate.orEmpty()) }
    val week = pregnancy?.week
    val day = pregnancy?.day
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Gebelik bilgileri", color = Ink, fontSize = 28.sp, fontWeight = FontWeight.SemiBold)
        if (state.busy) {
            Text("Kaydediliyor.", color = MutedInk, fontSize = 16.sp)
        }
        if (pregnancy == null) {
            Text("Kayıtlı gebelik tarihi yok.", color = MutedInk, fontSize = 16.sp)
        } else {
            Text("Başlangıç ${formatIsoDateTr(pregnancy.startDate)}", color = Ink, fontSize = 16.sp)
            Text("Tahmini doğum ${formatIsoDateTr(pregnancy.dueDate)}", color = Ink, fontSize = 16.sp)
            if (week != null && day != null) {
                Text("$week. hafta, $day. gün", color = Ink, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
            }
            pregnancy.message?.let { Text(it, color = MutedInk, fontSize = 16.sp, lineHeight = 24.sp) }
        }
        state.notice?.let { Text(it, color = Ink, fontSize = 16.sp) }
        Text("Bir tarihi yaz. Diğeri ve hafta, kayıtlı gebelik hesabıyla güncellenir.", color = MutedInk, fontSize = 14.sp, lineHeight = 20.sp)
        SecondaryButton(
            if (kind == "lastPeriod") "Son adet tarihi seçili" else "Son adet tarihini kullan",
            enabled = !state.busy,
        ) {
            kind = "lastPeriod"
            date = pregnancy?.startDate.orEmpty()
        }
        SecondaryButton(
            if (kind == "due") "Tahmini doğum tarihi seçili" else "Tahmini doğum tarihini kullan",
            enabled = !state.busy,
        ) {
            kind = "due"
            date = pregnancy?.dueDate.orEmpty()
        }
        OutlinedTextField(date, { date = it }, Modifier.fillMaxWidth(), label = { Text("Tarih (YYYY-AA-GG)") }, singleLine = true)
        state.error?.let { Text(it, color = ErrorRed, fontSize = 16.sp) }
        PrimaryButton("Kaydet", enabled = !state.busy) { onSave(kind, date.trim()) }
        QuietLink("Geri dön", onClick = onBack)
    }
}
