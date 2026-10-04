package com.yonababy.app.feature.pregnancy

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import com.yonababy.app.ui.ErrorRed
import com.yonababy.app.ui.Ink
import com.yonababy.app.ui.MutedInk
import com.yonababy.app.ui.PrimaryButton
import com.yonababy.app.ui.SecondaryButton
import com.yonababy.app.ui.UiState
import com.yonababy.app.feature.pregnancy.model.formatIsoDateTr

@Composable
fun PregnancyDatesScreen(state: UiState, onSave: (String, String) -> Unit) {
    val pregnancy = state.pregnancy
    var kind by rememberSaveable { mutableStateOf("lastPeriod") }
    var date by rememberSaveable { mutableStateOf(pregnancy?.startDate.orEmpty()) }
    val week = pregnancy?.week
    val day = pregnancy?.day
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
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
    }
}
