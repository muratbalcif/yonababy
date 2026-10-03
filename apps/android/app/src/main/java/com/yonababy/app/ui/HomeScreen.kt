package com.yonababy.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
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
import androidx.compose.material3.OutlinedTextField
import com.yonababy.app.week.homeCopy

@Composable
fun DateScreen(state: UiState, onSave: (String, String) -> Unit) {
    var kind by rememberSaveable { mutableStateOf("lastPeriod") }
    var date by rememberSaveable { mutableStateOf("") }
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Gebelik tarihi", color = Ink, fontSize = 28.sp, fontWeight = FontWeight.SemiBold)
        Text("Son adet veya tahmini doğum tarihini yıl-ay-gün olarak yaz. Haftayı sunucu hesaplar.", color = MutedInk, fontSize = 16.sp, lineHeight = 24.sp)
        SecondaryButton(if (kind == "lastPeriod") "Son adet tarihi seçili" else "Son adet tarihi") { kind = "lastPeriod" }
        SecondaryButton(if (kind == "due") "Tahmini doğum tarihi seçili" else "Tahmini doğum tarihi") { kind = "due" }
        OutlinedTextField(
            value = date,
            onValueChange = { date = it.trim() },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("YYYY-AA-GG") },
            singleLine = true,
        )
        state.error?.let { Text(it, color = ErrorRed, fontSize = 16.sp) }
        PrimaryButton("Kaydet", enabled = !state.busy, onClick = { onSave(kind, date) })
    }
}

@Composable
fun HomeScreen(state: UiState, onOpenWeek: () -> Unit, onEditDate: () -> Unit, onRelease: () -> Unit) {
    val copy = homeCopy(state.pregnancy)
    var confirmRelease by rememberSaveable { mutableStateOf(false) }
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Merhaba", color = MutedInk, fontSize = 14.sp)
        Text(state.name, color = Ink, fontSize = 28.sp, fontWeight = FontWeight.SemiBold)
        Text("Sen ve minik mucizen bugün de harikasınız.", color = MutedInk, fontSize = 16.sp, lineHeight = 24.sp)
        Surface(shape = RoundedCornerShape(20.dp), color = androidx.compose.ui.graphics.Color.White, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(copy.kicker, color = MutedInk, fontSize = 14.sp)
                Text(copy.title, color = Ink, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
                Text(copy.note, color = MutedInk, fontSize = 16.sp, lineHeight = 24.sp)
            }
        }
        if (state.pregnancy?.week != null && state.pregnancy.day != null) {
            PrimaryButton("Haftalık gelişime bak", onClick = onOpenWeek)
        }
        SecondaryButton(if (state.pregnancy == null) "Gebelik tarihi ekle" else "Gebelik tarihini değiştir", onClick = onEditDate)
        if (confirmRelease) {
            Text("Kayıtlı oturum bırakılsın mı? Yalnızca bu cihazdaki oturum silinir. Sunucudaki hesap silinmez.", color = MutedInk, fontSize = 16.sp, lineHeight = 24.sp)
            SecondaryButton("Oturumu bırak", enabled = !state.busy, onClick = onRelease)
            QuietLink("Vazgeç", enabled = !state.busy) { confirmRelease = false }
        } else {
            QuietLink("Oturumu bırak", enabled = !state.busy) { confirmRelease = true }
        }
        state.error?.let { Text(it, color = ErrorRed, fontSize = 16.sp) }
    }
}
