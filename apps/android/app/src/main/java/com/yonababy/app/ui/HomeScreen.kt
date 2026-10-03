package com.yonababy.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yonababy.app.week.homeCopy
import com.yonababy.app.week.progressPercent

@Composable
fun HomeScreen(
    state: UiState,
    onOpenWeek: () -> Unit,
    onEditDate: () -> Unit,
    onProfile: () -> Unit,
    onRegister: () -> Unit,
    onAskClose: () -> Unit,
    onClose: () -> Unit,
    onCancelClose: () -> Unit,
    onRelease: () -> Unit,
    onSpirit: () -> Unit,
) {
    val copy = homeCopy(state.pregnancy)
    var confirmRelease by rememberSaveable { mutableStateOf(false) }
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Merhaba", color = MutedInk, fontSize = 14.sp)
        Text(state.name, color = Ink, fontSize = 28.sp, fontWeight = FontWeight.SemiBold)
        Text("Sen ve minik mucizen bugün de harikasınız.", color = MutedInk, fontSize = 16.sp, lineHeight = 24.sp)
        if (state.role == "guest") {
            QuietLink("Hesabını oluştur", onClick = onRegister)
        }
        WeekHero(state, copy)
        if (state.pregnancy?.week != null && state.pregnancy.day != null && state.preferences.growth) {
            PrimaryButton("Haftalık gelişime bak", onClick = onOpenWeek)
        }
        SecondaryButton(if (state.pregnancy == null) "Gebelik tarihi ekle" else "Gebelik tarihini değiştir", onClick = onEditDate)
        if (state.pregnancy != null) {
            if (state.confirmClose) {
                Text("Bu gebelik kaydı kapatılsın mı? Kayıt silinmez ve yeniden açılmaz. Neden sorulmaz.", color = MutedInk, fontSize = 16.sp, lineHeight = 24.sp)
                SecondaryButton("Gebeliği kapat", enabled = !state.busy, onClick = onClose)
                QuietLink("Vazgeç", enabled = !state.busy, onClick = onCancelClose)
            } else {
                QuietLink("Gebeliği kapat", enabled = !state.busy, onClick = onAskClose)
            }
        }
        state.notice?.let { Text(it, color = Ink, fontSize = 16.sp) }
        Tile(
            "Manevi yolculuk",
            if (state.preferences.spirit) "Onaylı dua, ayet ve kısa içerikler" else "Kapalı.",
            onClick = onSpirit,
        )
        Tile("Bu haftanın rehberi", if (state.preferences.growth) "Anne ve bebek notu, tarihten sonra." else "Kapalı.")
        Tile("Anı defterim", if (state.preferences.journal) "Tercih açık. Bildirim gönderilmez." else "Hatırlatma kapalı.")
        Tile("Kendine iyi bak", if (state.preferences.care) "Bugünün küçük notu sonra eklenecek." else "Kapalı.")
        Text("Her adımda birlikte büyüyoruz", color = Ink, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        Text("Bilimsel takip ve isteğe bağlı manevi içerik yan yana durur.", color = MutedInk, fontSize = 16.sp, lineHeight = 24.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Ana Sayfa", color = Ink, fontWeight = FontWeight.SemiBold)
            Text("Keşfet", color = MutedInk)
            Text("Anı Defteri", color = MutedInk)
            QuietLink("Manevi", onClick = onSpirit)
        }
        SecondaryButton("Profil", onClick = onProfile)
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

@Composable
private fun WeekHero(state: UiState, copy: com.yonababy.app.week.HomeCopy) {
    val week = state.pregnancy?.week
    val day = state.pregnancy?.day
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        HomeMark()
        if (week != null) {
            Text("$week. Hafta", color = Ink, fontSize = 28.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
            if (day != null) {
                Text("$day. gün", color = MutedInk, fontSize = 16.sp, textAlign = TextAlign.Center)
            }
            Text(copy.note, color = MutedInk, fontSize = 16.sp, lineHeight = 24.sp, textAlign = TextAlign.Center)
        } else {
            Text(copy.title, color = Ink, fontSize = 28.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
            Text(copy.note, color = MutedInk, fontSize = 16.sp, lineHeight = 24.sp, textAlign = TextAlign.Center)
        }
        if (week != null && day != null) {
            val percent = progressPercent(week, day)
            LinearProgressIndicator(
                progress = { percent / 100f },
                modifier = Modifier.fillMaxWidth().height(8.dp).semantics {
                    progressBarRangeInfo = ProgressBarRangeInfo(percent.toFloat(), 0f..100f, 0)
                },
                color = Clay,
                trackColor = ClayWash,
            )
        }
        if (state.preferences.growth) {
            state.homeSizeLine?.let {
                Text(it, color = Ink, fontSize = 16.sp, lineHeight = 24.sp, textAlign = TextAlign.Center)
            }
            state.homeNote?.let {
                Text(it, color = MutedInk, fontSize = 16.sp, lineHeight = 24.sp, textAlign = TextAlign.Center)
            }
            if (week != null && state.homeArticle != null) {
                Text(
                    "Gelişim kişiden kişiye değişebilir. Bu not teşhis veya tedavi önerisi değildir.",
                    color = MutedInk,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    textAlign = TextAlign.Center,
                )
            }
        } else {
            state.homeNote?.let {
                Text(it, color = MutedInk, fontSize = 16.sp, lineHeight = 24.sp, textAlign = TextAlign.Center)
            }
        }
    }
}

@Composable
private fun HomeMark(markSize: Dp = 148.dp) {
    val scale = markSize / 148.dp
    Box(Modifier.size(markSize).clearAndSetSemantics { }) {
        Box(Modifier.offset(12.dp * scale, 12.dp * scale).size(124.dp * scale).background(ClayWash, CircleShape))
        Box(Modifier.offset(34.dp * scale, 38.dp * scale).size(72.dp * scale).background(Clay, CircleShape))
        Box(Modifier.offset(56.dp * scale, 46.dp * scale).size(56.dp * scale).background(ClayWash, CircleShape))
        Box(
            Modifier
                .offset(96.dp * scale, 22.dp * scale)
                .size(16.dp * scale, 36.dp * scale)
                .graphicsLayer { rotationZ = -36f }
                .background(Leaf, RoundedCornerShape(12.dp * scale)),
        )
    }
}

@Composable
private fun Tile(title: String, body: String, onClick: (() -> Unit)? = null) {
    val bodyContent: @Composable () -> Unit = {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, color = Ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Text(body, color = MutedInk, fontSize = 14.sp, lineHeight = 20.sp)
        }
    }
    if (onClick == null) {
        Surface(shape = RoundedCornerShape(20.dp), color = androidx.compose.ui.graphics.Color.White, modifier = Modifier.fillMaxWidth(), content = bodyContent)
    } else {
        Surface(onClick = onClick, shape = RoundedCornerShape(20.dp), color = androidx.compose.ui.graphics.Color.White, modifier = Modifier.fillMaxWidth(), content = bodyContent)
    }
}
