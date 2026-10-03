package com.yonababy.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yonababy.app.week.homeCopy
import com.yonababy.app.week.progressPercent

private val Page = Color(0xFFF3F7F5)
private val Journey = Color(0xFFD7E6DC)
private val Forest = Color(0xFF1B4A42)
private val SpiritWash = Color(0xFFE4EEF4)
private val JournalWash = Color(0xFFF4EFE6)
private val CommunityWash = Color(0xFFE7F3F1)
private val HeartWash = Color(0xFFE7F0F4)
private val Track = Color(0xFFF7FBFA)
private val LeafGreen = Color(0xFF3E7A45)
private const val LAST_TRACKED_WEEK = 41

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
    onOpenDaily: () -> Unit,
    onJournal: () -> Unit,
    onForum: () -> Unit,
) {
    val copy = homeCopy(state.pregnancy)
    val week = state.pregnancy?.week
    val day = state.pregnancy?.day
    var confirmRelease by rememberSaveable { mutableStateOf(false) }
    Column(
        modifier = Modifier.fillMaxSize().background(Page).verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("YONABABY", color = MutedInk, fontSize = 12.sp, letterSpacing = 1.2.sp)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Merhaba, ${state.name}", color = Ink, fontSize = 26.sp, fontWeight = FontWeight.SemiBold)
                    MiniLeaf()
                }
                Text("Bu yolculukta her gün yeni bir başlangıç.", color = MutedInk, fontSize = 14.sp, lineHeight = 20.sp)
            }
            HeartButton(onClick = onProfile)
        }
        if (state.role == "guest") {
            QuietLink("Hesabını oluştur", onClick = onRegister)
        }
        JourneyCard(state, copy, week, day)
        DailyHomeCard(state.dailyItem, state.dailyDate, state.dailyNotice, onOpenDaily)
        if (week != null && day != null && state.preferences.growth) {
            ForestButton("Bugünün gelişimini keşfet", onClick = onOpenWeek)
        } else if (state.pregnancy == null) {
            ForestButton("Gebelik tarihi ekle", onClick = onEditDate)
        }
        Row(Modifier.fillMaxWidth().heightIn(min = 132.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ActionTile(
                title = "Manevi Yolculuk",
                body = if (state.preferences.spirit) "Kalbine iyi gelecek içerikler" else "Kapalı.",
                wash = SpiritWash,
                icon = { BookMark(Forest) },
                onClick = onSpirit,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
            ActionTile(
                title = "Anı Defterim",
                body = if (state.preferences.journal) "Biriktirdiğin güzel anlar" else "Hatırlatma kapalı. Defter açık.",
                wash = JournalWash,
                icon = { NoteMark(Forest) },
                onClick = onJournal,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
        }
        ActionTile(
            title = "Topluluk",
            body = "Deneyimini rumuzunla paylaş",
            wash = CommunityWash,
            icon = { CommunityMark() },
            onClick = onForum,
            modifier = Modifier.fillMaxWidth(),
        )
        state.homeNote?.let { Text(it, color = MutedInk, fontSize = 14.sp, lineHeight = 20.sp) }
        if (state.preferences.growth && state.homeArticle != null) {
            Text(
                "Gelişim kişiden kişiye değişebilir. Bu not teşhis veya tedavi önerisi değildir.",
                color = MutedInk,
                fontSize = 14.sp,
                lineHeight = 20.sp,
            )
        }
        state.notice?.let { Text(it, color = Ink, fontSize = 16.sp) }
        state.error?.let { Text(it, color = ErrorRed, fontSize = 16.sp) }
        QuietLink(if (state.pregnancy == null) "Gebelik tarihi ekle" else "Gebelik tarihini değiştir", onClick = onEditDate)
        if (state.pregnancy != null) {
            if (state.confirmClose) {
                Text("Bu gebelik kaydı kapatılsın mı? Kayıt silinmez ve yeniden açılmaz. Neden sorulmaz.", color = MutedInk, fontSize = 16.sp, lineHeight = 24.sp)
                SecondaryButton("Gebeliği kapat", enabled = !state.busy, onClick = onClose)
                QuietLink("Vazgeç", enabled = !state.busy, onClick = onCancelClose)
            } else {
                QuietLink("Gebeliği kapat", enabled = !state.busy, onClick = onAskClose)
            }
        }
        if (confirmRelease) {
            Text("Kayıtlı oturum bırakılsın mı? Yalnızca bu cihazdaki oturum silinir. Sunucudaki hesap silinmez.", color = MutedInk, fontSize = 16.sp, lineHeight = 24.sp)
            SecondaryButton("Oturumu bırak", enabled = !state.busy, onClick = onRelease)
            QuietLink("Vazgeç", enabled = !state.busy) { confirmRelease = false }
        } else {
            QuietLink("Oturumu bırak", enabled = !state.busy) { confirmRelease = true }
        }
    }
}

@Composable
private fun JourneyCard(state: UiState, copy: com.yonababy.app.week.HomeCopy, week: Int?, day: Int?) {
    Surface(shape = RoundedCornerShape(24.dp), color = Journey, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Gebelik yolculuğun", color = Forest, fontSize = 16.sp, fontWeight = FontWeight.Medium)
            if (week != null && day != null) {
                Text("$week. hafta, $day. gün", color = Ink, fontSize = 32.sp, fontWeight = FontWeight.SemiBold)
                Text(copy.note, color = Forest, fontSize = 15.sp, lineHeight = 22.sp)
                state.pregnancy?.daysRemaining?.let { days ->
                    Text(
                        if (days >= 0) "Doğuma $days gün" else "Tahmini doğum tarihi geçti",
                        color = Forest,
                        fontSize = 15.sp,
                    )
                }
                state.pregnancy?.trimester?.let { trimester ->
                    Text("$trimester. trimester", color = Forest, fontSize = 15.sp)
                }
                Text("Bu hesap tıbbi değerlendirme değildir.", color = Forest, fontSize = 13.sp)
                if (state.preferences.growth) {
                    state.homeSizeLine?.let { Text(it, color = Ink, fontSize = 15.sp, lineHeight = 22.sp) }
                }
                val percent = progressPercent(week, day)
                LinearProgressIndicator(
                    progress = { percent / 100f },
                    modifier = Modifier.fillMaxWidth().height(8.dp).semantics {
                        progressBarRangeInfo = ProgressBarRangeInfo(percent.toFloat(), 0f..100f, 0)
                        contentDescription = "Hafta ilerlemesi, $week / $LAST_TRACKED_WEEK"
                    },
                    color = Forest,
                    trackColor = Track,
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Hafta ilerlemesi", color = Forest, fontSize = 13.sp)
                    Text("$week / $LAST_TRACKED_WEEK", color = Forest, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                }
            } else {
                Text(copy.title, color = Ink, fontSize = 28.sp, fontWeight = FontWeight.SemiBold)
                Text(copy.note, color = Forest, fontSize = 15.sp, lineHeight = 22.sp)
            }
        }
    }
}

@Composable
private fun ActionTile(
    title: String,
    body: String,
    wash: Color,
    icon: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val content: @Composable () -> Unit = {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            icon()
            Text(title, color = Ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Text(body, color = MutedInk, fontSize = 13.sp, lineHeight = 18.sp)
        }
    }
    if (onClick == null) {
        Surface(shape = RoundedCornerShape(20.dp), color = wash, modifier = modifier, content = content)
    } else {
        Surface(onClick = onClick, shape = RoundedCornerShape(20.dp), color = wash, modifier = modifier, content = content)
    }
}

@Composable
private fun ForestButton(label: String, enabled: Boolean = true, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Forest,
            contentColor = Color.White,
            disabledContainerColor = ClayWash,
            disabledContentColor = MutedInk,
        ),
    ) {
        Text(label, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
    }
}

@Composable
private fun HeartButton(onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = HeartWash,
        modifier = Modifier.size(48.dp).semantics { contentDescription = "Profil" },
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Canvas(Modifier.size(18.dp)) {
                val path = Path().apply {
                    moveTo(size.width / 2f, size.height * 0.88f)
                    cubicTo(size.width * -0.1f, size.height * 0.45f, size.width * 0.2f, 0f, size.width / 2f, size.height * 0.32f)
                    cubicTo(size.width * 0.8f, 0f, size.width * 1.1f, size.height * 0.45f, size.width / 2f, size.height * 0.88f)
                    close()
                }
                drawPath(path, Forest)
            }
        }
    }
}

@Composable
private fun MiniLeaf() {
    Box(
        Modifier
            .size(10.dp, 16.dp)
            .graphicsLayer { rotationZ = -32f }
            .background(LeafGreen, RoundedCornerShape(8.dp)),
    )
}

@Composable
private fun BookMark(color: Color) {
    Canvas(Modifier.size(22.dp)) {
        val stroke = 1.6.dp.toPx()
        drawRoundRect(color = color, style = Stroke(stroke), cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()))
        drawLine(color, Offset(size.width * 0.38f, size.height * 0.22f), Offset(size.width * 0.38f, size.height * 0.78f), stroke)
    }
}

@Composable
private fun NoteMark(color: Color) {
    Canvas(Modifier.size(22.dp)) {
        val stroke = 1.6.dp.toPx()
        drawRoundRect(color = color, style = Stroke(stroke), cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()))
        drawLine(color, Offset(size.width * 0.28f, size.height * 0.38f), Offset(size.width * 0.72f, size.height * 0.38f), stroke)
        drawLine(color, Offset(size.width * 0.28f, size.height * 0.58f), Offset(size.width * 0.62f, size.height * 0.58f), stroke)
    }
}

@Composable
private fun CommunityMark() {
    Canvas(Modifier.size(22.dp)) {
        val stroke = 1.6.dp.toPx()
        drawCircle(color = Forest, radius = size.minDimension * 0.16f, center = Offset(size.width * 0.36f, size.height * 0.38f), style = Stroke(stroke))
        drawCircle(color = Forest, radius = size.minDimension * 0.16f, center = Offset(size.width * 0.66f, size.height * 0.38f), style = Stroke(stroke))
        drawArc(
            color = Forest,
            startAngle = 20f,
            sweepAngle = 140f,
            useCenter = false,
            topLeft = Offset(size.width * 0.16f, size.height * 0.48f),
            size = androidx.compose.ui.geometry.Size(size.width * 0.32f, size.height * 0.36f),
            style = Stroke(stroke),
        )
        drawArc(
            color = Forest,
            startAngle = 20f,
            sweepAngle = 140f,
            useCenter = false,
            topLeft = Offset(size.width * 0.5f, size.height * 0.48f),
            size = androidx.compose.ui.geometry.Size(size.width * 0.32f, size.height * 0.36f),
            style = Stroke(stroke),
        )
    }
}
