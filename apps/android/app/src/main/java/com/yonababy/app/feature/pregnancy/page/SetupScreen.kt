package com.yonababy.app.feature.pregnancy.page

import com.yonababy.app.state.UiState
import com.yonababy.app.ui.*

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Switch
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
import com.yonababy.app.feature.pregnancy.PregnancyDateChooser
import com.yonababy.app.feature.pregnancy.keptDateForKind
import com.yonababy.app.feature.pregnancy.model.ContentPreferences
import java.time.LocalDate
import java.time.ZoneId

@Composable
fun SetupScreen(state: UiState, onSave: (String, String, ContentPreferences) -> Unit) {
    var step by rememberSaveable { mutableStateOf(0) }
    var kind by rememberSaveable { mutableStateOf("lastPeriod") }
    var date by rememberSaveable { mutableStateOf("") }
    var growth by rememberSaveable { mutableStateOf(true) }
    var spirit by rememberSaveable { mutableStateOf(true) }
    var care by rememberSaveable { mutableStateOf(true) }
    var journal by rememberSaveable { mutableStateOf(false) }
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Adım ${step + 1} / 3", color = MutedInk, fontSize = 14.sp)
        when (step) {
            0 -> {
                Text("Yolculuğunun başlangıcını belirleyelim.", color = Ink, fontSize = 28.sp, fontWeight = FontWeight.SemiBold, lineHeight = 36.sp)
                Text("Bebeğinin gelişimini doğru haftada takip edebilmen için bir tarih seç. Haftayı sunucu hesaplar.", color = MutedInk, fontSize = 16.sp, lineHeight = 24.sp)
                PregnancyDateChooser(
                    kind,
                    date,
                    enabled = !state.busy,
                    onKind = { next ->
                        kind = next
                        date = keptDateForKind(next, date, LocalDate.now(ZoneId.of("Europe/Istanbul")))
                    },
                    onDate = { date = it },
                )
                PrimaryButton("Devam", enabled = date.isNotBlank()) { step = 1 }
            }
            1 -> {
                Text("Sana neler eşlik etsin?", color = Ink, fontSize = 28.sp, fontWeight = FontWeight.SemiBold, lineHeight = 36.sp)
                Text("İstediğini kapatabilirsin. Bildirim izni istenmez.", color = MutedInk, fontSize = 16.sp, lineHeight = 24.sp)
                Choice("Gebelik gelişimi", "Haftalık takip.", growth) { growth = it }
                Choice("Manevi içerikler", "İsteğe bağlı.", spirit) { spirit = it }
                Choice("Sağlıklı yaşam önerileri", "Kaynaklı notlar sonraki aşamada.", care) { care = it }
                Choice("Anı defteri hatırlatmaları", "Kayıt tutulur. Bildirim gönderilmez.", journal) { journal = it }
                PrimaryButton("Devam") { step = 2 }
                QuietLink("Geri") { step = 0 }
            }
            else -> {
                Text("Hazırsın", color = Ink, fontSize = 28.sp, fontWeight = FontWeight.SemiBold)
                Text("Tarih ve tercihler sunucudaki hesabına yazılır.", color = MutedInk, fontSize = 16.sp, lineHeight = 24.sp)
                state.error?.let { Text(it, color = ErrorRed, fontSize = 16.sp) }
                PrimaryButton("Ana sayfaya geç", enabled = !state.busy) {
                    onSave(kind, date, ContentPreferences(growth, spirit, care, journal))
                }
                QuietLink("Geri", enabled = !state.busy) { step = 1 }
            }
        }
    }
}

@Composable
private fun Choice(title: String, body: String, value: Boolean, onChange: (Boolean) -> Unit) {
    androidx.compose.foundation.layout.Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(Modifier.weight(1f)) {
            Text(title, color = Ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Text(body, color = MutedInk, fontSize = 14.sp)
        }
        Switch(checked = value, onCheckedChange = onChange)
    }
}
