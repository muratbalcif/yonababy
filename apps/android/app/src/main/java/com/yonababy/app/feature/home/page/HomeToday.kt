package com.yonababy.app.feature.home.page

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yonababy.app.feature.daily.model.DailyItem
import com.yonababy.app.feature.daily.model.dailyCategoryLabel
import com.yonababy.app.feature.home.model.homeSpiritArabic
import com.yonababy.app.feature.home.model.homeSpiritKind
import com.yonababy.app.feature.home.model.homeSpiritPreview
import com.yonababy.app.feature.pregnancy.model.WeekContent
import com.yonababy.app.feature.pregnancy.weekBabyDrawable
import com.yonababy.app.feature.spirit.model.SpiritItem
import com.yonababy.app.ui.Border
import com.yonababy.app.ui.DeepFuchsia
import com.yonababy.app.ui.Fuchsia
import com.yonababy.app.ui.Lavender
import com.yonababy.app.ui.Spiritual
import com.yonababy.app.ui.TextPrimary
import com.yonababy.app.ui.TextSecondary
import com.yonababy.app.ui.White

private val Ink = TextPrimary
private val Muted = TextSecondary
private val Clay = DeepFuchsia
private val Plum = Spiritual
private val Card = White
private val shape = RoundedCornerShape(20.dp)

@Composable
fun TodayHero(week: Int, weekLine: String, dueNote: String, onEditDate: () -> Unit) {
    val art = weekBabyDrawable(week)
    Column(
        Modifier
            .fillMaxWidth()
            .shadow(2.dp, shape)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(DeepFuchsia, Fuchsia)))
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("$week", color = Color.White, fontSize = 48.sp, fontWeight = FontWeight.Bold)
                Text("HAFTA", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Text(weekLine, color = Color.White, fontSize = 16.sp, lineHeight = 22.sp)
            }
            if (art != null) {
                Image(
                    painterResource(art),
                    contentDescription = "$week. hafta gelişim çizimi",
                    modifier = Modifier
                        .size(104.dp)
                        .border(2.dp, Color.White, CircleShape)
                        .padding(2.dp)
                        .clip(CircleShape),
                    contentScale = ContentScale.Crop,
                )
            }
        }
        if (dueNote.isNotBlank()) {
            Text(dueNote, color = Color.White.copy(alpha = 0.9f), fontSize = 14.sp, lineHeight = 20.sp)
        }
        Text(
            "Gebelik tarihini değiştir",
            color = Color.White,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier
                .heightIn(min = 48.dp)
                .clickable(onClick = onEditDate)
                .semantics { role = Role.Button; contentDescription = "Gebelik tarihini değiştir" }
                .padding(top = 12.dp),
        )
    }
}

@Composable
fun TodayDatePrompt(message: String, onEditDate: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().shadow(1.dp, shape).clip(shape).background(Card).border(1.dp, Border, shape).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(message, color = Ink, fontSize = 18.sp, lineHeight = 26.sp)
        Text(
            "Gebelik tarihi ekle",
            color = Clay,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier
                .heightIn(min = 48.dp)
                .clickable(onClick = onEditDate)
                .semantics { role = Role.Button; contentDescription = "Gebelik tarihi ekle" }
                .padding(top = 8.dp),
        )
    }
}

@Composable
fun TodayBabyCard(article: WeekContent, onOpen: () -> Unit) {
    val preview = article.babyDevelopment.ifBlank { article.summary }
    TodayCard(onOpen, "Bebeğin bu hafta, devamını oku") {
        Text("Bebeğin bu hafta", color = Ink, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
        Text(preview, color = Muted, fontSize = 15.sp, lineHeight = 22.sp, maxLines = 4, overflow = TextOverflow.Ellipsis)
        Text("Devamını oku", color = Clay, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun TodayQuiet(text: String) {
    Text(text, color = Muted, fontSize = 15.sp, lineHeight = 22.sp)
}

@Composable
fun TodaySpiritCard(item: SpiritItem, onOpen: () -> Unit) {
    val kind = homeSpiritKind(item)
    val arabic = homeSpiritArabic(item)
    val preview = homeSpiritPreview(item)
    TodayCard(onOpen, "Bugünün manevi yolculuğu, devamını oku", Lavender) {
        Text("Bugünün manevi yolculuğu", color = Ink, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        Text(kind, color = Plum, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        if ((kind == "Bir Ayet" || kind == "Bir Dua") && arabic.isNotBlank()) {
            Text(
                arabic,
                color = Ink,
                fontSize = 18.sp,
                lineHeight = 30.sp,
                textAlign = TextAlign.End,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth(),
                style = TextStyle(textDirection = TextDirection.Rtl),
            )
        }
        if (preview.isNotBlank()) {
            Text(preview, color = Muted, fontSize = 15.sp, lineHeight = 22.sp, maxLines = 3, overflow = TextOverflow.Ellipsis)
        }
        Text("Devamını oku", color = Clay, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun TodayDailyCard(item: DailyItem, onOpenList: () -> Unit, onOpenDetail: () -> Unit) {
    val preview = item.summary.ifBlank { item.body }
    Column(
        Modifier.fillMaxWidth().shadow(1.dp, shape).clip(shape).background(Card).border(1.dp, Border, shape).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpenList)
                .semantics { role = Role.Button; contentDescription = "Günün içerikleri" },
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Günlük içerik", color = Ink, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = Muted, modifier = Modifier.size(22.dp))
            }
            Text(dailyCategoryLabel(item.category), color = Plum, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Text(item.title, color = Ink, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
            if (preview.isNotBlank()) {
                Text(preview, color = Muted, fontSize = 15.sp, lineHeight = 22.sp, maxLines = 3, overflow = TextOverflow.Ellipsis)
            }
        }
        Text(
            "Devamını oku",
            color = Clay,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier
                .heightIn(min = 48.dp)
                .clickable(onClick = onOpenDetail)
                .semantics { role = Role.Button; contentDescription = "Devamını oku" }
                .padding(top = 4.dp),
        )
    }
}

@Composable
fun TodayJournalCard(preview: String?, onWrite: () -> Unit, onOpen: (() -> Unit)?, onOpenJournal: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().shadow(1.dp, shape).clip(shape).background(Card).border(1.dp, Border, shape).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clickable(onClick = onOpenJournal)
                .semantics { role = Role.Button; contentDescription = "Anne Günlüğüm" },
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Anne Günlüğüm", color = Ink, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = Muted, modifier = Modifier.size(22.dp))
        }
        Text("Bugün nasıl hissediyorsun?", color = Muted, fontSize = 15.sp, lineHeight = 22.sp)
        if (!preview.isNullOrBlank() && onOpen != null) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpen)
                    .semantics { role = Role.Button; contentDescription = "Son anın" },
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text("Son anın", color = Plum, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Text(preview, color = Ink, fontSize = 15.sp, lineHeight = 22.sp, maxLines = 3, overflow = TextOverflow.Ellipsis)
            }
        }
        Text(
            "Bugününü yaz",
            color = Clay,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier
                .heightIn(min = 48.dp)
                .clickable(onClick = onWrite)
                .semantics { role = Role.Button; contentDescription = "Bugününü yaz" }
                .padding(top = 8.dp),
        )
    }
}

@Composable
fun TodayNameCard(babyName: String?, weekLine: String?, onOpen: () -> Unit) {
    val named = babyName?.trim().orEmpty()
    TodayCard(onOpen, if (named.isEmpty()) "İsim keşfet" else "İsmi değiştir") {
        Text("Bebeğim", color = Ink, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
        if (named.isEmpty()) {
            Text("Bebeğine bir isim vermek ister misin?", color = Muted, fontSize = 15.sp, lineHeight = 22.sp)
            Text("İsim keşfet", color = Clay, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        } else {
            Text("Bebeğim $named 💗", color = Ink, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
            weekLine?.let { Text(it, color = Muted, fontSize = 15.sp) }
            Text("İsmi değiştir", color = Clay, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
fun TodayBirthCard(onOpen: () -> Unit) {
    TodayCard(onOpen, "Doğuma hazırlık") {
        Text("Doğuma hazırlanırken", color = Ink, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
        Text(
            "Kalbine iyi gelen birkaç dakikayı kendine ayır.",
            color = Muted,
            fontSize = 15.sp,
            lineHeight = 22.sp,
        )
        Text("Doğuma Hazırlık", color = Clay, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun TodayRetry(onRetry: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text("Şu anda yüklenemiyor.", color = Muted, fontSize = 15.sp)
        Text(
            "Tekrar dene",
            color = Clay,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier
                .heightIn(min = 48.dp)
                .clickable(onClick = onRetry)
                .semantics { role = Role.Button; contentDescription = "Tekrar dene" }
                .padding(top = 4.dp),
        )
    }
}

@Composable
fun TodaySkeleton(height: Dp) {
    Box(Modifier.fillMaxWidth().height(height).clip(shape).background(Card))
}

@Composable
private fun TodayCard(
    onOpen: () -> Unit,
    description: String,
    color: Color = Card,
    content: @Composable () -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .shadow(1.dp, shape)
            .clip(shape)
            .background(color)
            .border(1.dp, Border, shape)
            .clickable(onClick = onOpen)
            .semantics { role = Role.Button; contentDescription = description }
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        content = { content() },
    )
}
