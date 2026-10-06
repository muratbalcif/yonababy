package com.yonababy.app.feature.pregnancy.page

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
import com.yonababy.app.ui.Ink
import com.yonababy.app.ui.MutedInk
import com.yonababy.app.ui.PrimaryButton
import com.yonababy.app.ui.QuietLink
import com.yonababy.app.state.UiState
import com.yonababy.app.feature.pregnancy.model.formatIsoDateTr
import com.yonababy.app.feature.pregnancy.model.homeCopy

@Composable
fun PregnancyHubScreen(state: UiState, onWeek: () -> Unit, onEditDate: () -> Unit, onBabyName: () -> Unit) {
    val pregnancy = state.pregnancy
    val copy = homeCopy(pregnancy)
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        val named = pregnancy?.babyName?.trim().orEmpty()
        if (named.isEmpty()) {
            Text("Bebeğine bir isim ver 💗", color = Ink, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
            Text("Henüz bir isim belirlemediysen sana uygun isimleri birlikte keşfedelim.", color = MutedInk, fontSize = 16.sp, lineHeight = 24.sp)
            PrimaryButton("İsim keşfet", onClick = onBabyName)
        } else {
            Text("Bebeğim $named 💗", color = Ink, fontSize = 28.sp, fontWeight = FontWeight.SemiBold)
            QuietLink("İsmi değiştir", onClick = onBabyName)
        }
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
