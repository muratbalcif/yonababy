package com.yonababy.app.feature.pregnancy.page

import androidx.compose.ui.res.stringResource
import com.yonababy.app.R

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import com.yonababy.app.state.UiState
import com.yonababy.app.feature.pregnancy.PregnancyDateChooser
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
            Text(stringResource(R.string.there_no_saved_pregnancy_date), color = MutedInk, fontSize = 16.sp)
        } else {
            Text("Başlangıç ${formatIsoDateTr(pregnancy.startDate)}", color = Ink, fontSize = 16.sp)
            Text("Tahmini doğum ${formatIsoDateTr(pregnancy.dueDate)}", color = Ink, fontSize = 16.sp)
            if (week != null && day != null) {
                Text("$week. hafta, $day. gün", color = Ink, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
            }
            pregnancy.message?.let { Text(it, color = MutedInk, fontSize = 16.sp, lineHeight = 24.sp) }
        }
        state.notice?.let { Text(it, color = Ink, fontSize = 16.sp) }
        Text(stringResource(R.string.choose_one_date_other_date_week), color = MutedInk, fontSize = 14.sp, lineHeight = 20.sp)
        PregnancyDateChooser(
            kind,
            date,
            enabled = !state.busy,
            onKind = { next ->
                kind = next
                date = if (next == "due") pregnancy?.dueDate.orEmpty() else pregnancy?.startDate.orEmpty()
            },
            onDate = { date = it },
        )
        state.error?.let { Text(it, color = ErrorRed, fontSize = 16.sp) }
        PrimaryButton(stringResource(R.string.common_save), enabled = !state.busy) { onSave(kind, date.trim()) }
    }
}
