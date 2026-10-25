package com.yonababy.app.feature.pregnancy.page


import androidx.compose.ui.res.stringResource
import com.yonababy.app.R
import com.yonababy.core.designsystem.theme.SectionTitle
import com.yonababy.core.designsystem.theme.BodyLarge
import com.yonababy.core.designsystem.theme.BodySmall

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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yonababy.app.ui.ErrorRed
import com.yonababy.app.ui.Ink
import com.yonababy.app.ui.MutedInk
import com.yonababy.app.ui.PrimaryButton
import com.yonababy.app.ui.SecondaryButton
import com.yonababy.app.state.UiState
import com.yonababy.app.feature.pregnancy.PregnancyDateChooser
import com.yonababy.app.feature.pregnancy.model.formatIsoDateTr

@Composable
fun PregnancyDatesScreen(state: UiState, onSave: (String, String) -> Unit, onBirth: () -> Unit) {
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
            Text(stringResource(R.string.loc_settingsscreens_kaydediliyor), style = BodyLarge, color = MutedInk)
        }
        if (pregnancy == null) {
            Text(stringResource(R.string.there_no_saved_pregnancy_date), style = BodyLarge, color = MutedInk)
        } else {
            Text(stringResource(R.string.loc_birthscreens_baslangic, formatIsoDateTr(pregnancy.startDate)), style = BodyLarge, color = Ink)
            Text(stringResource(R.string.loc_homesections_tahmini_dogum, formatIsoDateTr(pregnancy.dueDate)), style = BodyLarge, color = Ink)
            if (week != null && day != null) {
                Text(stringResource(R.string.loc_pregnancysessionviewmodel_hafta_gun, week, day), style = SectionTitle, color = Ink)
            }
            pregnancy.message?.let { Text(it, style = BodyLarge, color = MutedInk) }
        }
        state.notice?.let { Text(it, style = BodyLarge, color = Ink) }
        Text(stringResource(R.string.choose_one_date_other_date_week), style = BodySmall, color = MutedInk)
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
        state.error?.let { Text(it, style = BodyLarge, color = ErrorRed) }
        PrimaryButton(stringResource(R.string.common_save), enabled = !state.busy) { onSave(kind, date.trim()) }
        if (pregnancy != null && pregnancy.status != "born") {
            SecondaryButton(stringResource(R.string.have_given_birth), enabled = !state.busy, onClick = onBirth)
        }
    }
}
