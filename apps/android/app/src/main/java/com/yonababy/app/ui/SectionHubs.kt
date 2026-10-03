package com.yonababy.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yonababy.app.week.formatIsoDateTr
import com.yonababy.app.week.homeCopy

@Composable
fun PregnancyHubScreen(state: UiState, onWeek: () -> Unit, onEditDate: () -> Unit) {
    val pregnancy = state.pregnancy
    val copy = homeCopy(pregnancy)
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Gebelik", color = Ink, fontSize = 28.sp, fontWeight = FontWeight.SemiBold)
        val week = pregnancy?.week
        val day = pregnancy?.day
        if (pregnancy != null && week != null && day != null) {
            Text("$week. hafta, $day. gün", color = Ink, fontSize = 32.sp, fontWeight = FontWeight.SemiBold)
            Text("Tahmini doğum ${formatIsoDateTr(pregnancy.dueDate)}", color = MutedInk, fontSize = 16.sp, lineHeight = 24.sp)
            pregnancy.daysRemaining?.let { days ->
                Text(
                    if (days >= 0) "Doğuma $days gün" else "Tahmini doğum tarihi geçti",
                    color = MutedInk,
                    fontSize = 16.sp,
                )
            }
            pregnancy.trimester?.let { trimester ->
                Text("$trimester. trimester", color = MutedInk, fontSize = 16.sp)
            }
            Text("Bu hesap tıbbi değerlendirme değildir.", color = MutedInk, fontSize = 14.sp, lineHeight = 20.sp)
            if (state.preferences.growth) {
                state.homeNote?.let { Text(it, color = Ink, fontSize = 16.sp, lineHeight = 24.sp) }
                state.homeSizeLine?.let { Text(it, color = MutedInk, fontSize = 15.sp, lineHeight = 22.sp) }
                if (state.homeArticle != null) {
                    Text(
                        "Gelişim kişiden kişiye değişebilir. Bu not teşhis veya tedavi önerisi değildir.",
                        color = MutedInk,
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                    )
                }
            } else {
                Text("Gebelik gelişimi kapalı.", color = MutedInk, fontSize = 16.sp)
            }
            PrimaryButton("Haftalık gelişim", onClick = onWeek)
        } else {
            Text(copy.title, color = Ink, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
            Text(copy.note, color = MutedInk, fontSize = 16.sp, lineHeight = 24.sp)
            state.homeNote?.let { Text(it, color = MutedInk, fontSize = 16.sp, lineHeight = 24.sp) }
            PrimaryButton(if (pregnancy == null) "Gebelik tarihi ekle" else "Gebelik tarihini değiştir", onClick = onEditDate)
        }
        if (pregnancy != null && pregnancy.week != null && pregnancy.day != null) {
            QuietLink("Gebelik tarihini değiştir", onClick = onEditDate)
        }
    }
}

@Composable
fun ContentHubScreen(state: UiState, onSpirit: () -> Unit, onDaily: () -> Unit, onJournal: () -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("İçerikler", color = Ink, fontSize = 28.sp, fontWeight = FontWeight.SemiBold)
        Text(
            "Manevi yolculuk, günün içeriği ve anı defteri.",
            color = MutedInk,
            fontSize = 16.sp,
            lineHeight = 24.sp,
        )
        SecondaryButton(
            if (state.preferences.spirit) "Manevi yolculuk" else "Manevi yolculuk kapalı",
            onClick = onSpirit,
        )
        SecondaryButton("Günün içeriği", onClick = onDaily)
        state.dailyNotice?.let { Text(it, color = MutedInk, fontSize = 14.sp, lineHeight = 20.sp) }
        SecondaryButton("Anı defteri", onClick = onJournal)
    }
}
