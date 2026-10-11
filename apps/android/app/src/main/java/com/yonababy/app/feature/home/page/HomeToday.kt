package com.yonababy.app.feature.home.page

import androidx.compose.ui.res.stringResource
import com.yonababy.app.R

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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.yonababy.app.ui.FuchsiaWash
import com.yonababy.app.ui.Lavender
import com.yonababy.app.ui.Spiritual
import com.yonababy.app.ui.TextPrimary
import com.yonababy.app.ui.TextSecondary
import com.yonababy.app.ui.White
import com.yonababy.core.designsystem.color.WatchCanvas

private val Ink = TextPrimary
private val Muted = TextSecondary
private val Clay = DeepFuchsia
private val Plum = Spiritual
private val Card = White
private val shape = RoundedCornerShape(24.dp)

@Composable
fun TodayHero(week: Int, weekLine: String, dueNote: String, onOpen: () -> Unit, onEditDate: () -> Unit) {
    val copyChangePregnancyDate = stringResource(R.string.change_pregnancy_date)
    val art = weekBabyDrawable(week)
    val progress = week.coerceIn(0, 40) / 40f
    Column(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(WatchCanvas)
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            Modifier.fillMaxWidth().clickable(onClick = onOpen),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Hamilelik", color = Clay, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("$week", color = Ink, fontSize = 56.sp, fontWeight = FontWeight.Bold)
                    Text("hafta", color = Ink, fontSize = 18.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(bottom = 10.dp))
                }
                Text(weekLine, color = Muted, fontSize = 15.sp)
            }
            Box(contentAlignment = Alignment.Center) {
                Box(Modifier.size(112.dp).clip(CircleShape).background(FuchsiaWash))
                if (art != null) {
                    Image(
                        painterResource(art),
                        contentDescription = "$week. hafta gelişim çizimi",
                        modifier = Modifier.size(96.dp).clip(CircleShape),
                        contentScale = ContentScale.Fit,
                    )
                }
            }
        }
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(6.dp)),
            color = Fuchsia,
            trackColor = White,
        )
        Text("$week / 40", color = Muted, fontSize = 12.sp)
        if (dueNote.isNotBlank()) Text(dueNote, color = Ink, fontSize = 14.sp)
        Text("Detayları gör", color = Clay, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.clickable(onClick = onOpen))
        Text(
            stringResource(R.string.change_pregnancy_date),
            color = Clay,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier
                .heightIn(min = 44.dp)
                .clickable(onClick = onEditDate)
                .semantics { role = Role.Button; contentDescription = copyChangePregnancyDate },
        )
    }
}
@Composable
fun TodayDatePrompt(message: String, onEditDate: () -> Unit) {
    val copyAddPregnancyDate = stringResource(R.string.add_pregnancy_date)
    Column(
        Modifier.fillMaxWidth().clip(shape).background(Card).border(1.dp, Border, shape).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(message, color = Ink, fontSize = 18.sp, lineHeight = 26.sp)
        Text(
            stringResource(R.string.add_pregnancy_date),
            color = Clay,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier
                .heightIn(min = 48.dp)
                .clickable(onClick = onEditDate)
                .semantics { role = Role.Button; contentDescription = copyAddPregnancyDate }
                .padding(top = 8.dp),
        )
    }
}

@Composable
fun TodayBabyCard(article: WeekContent, onOpen: () -> Unit) {
    val copyBabyThisWeek = stringResource(R.string.baby_this_week)
    val copyRead1 = stringResource(R.string.read)
    val preview = article.babyDevelopment.ifBlank { article.summary }
    TodayCard(onOpen, "Bebeğin bu hafta, devamını oku") {
        Text(copyBabyThisWeek, color = Ink, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
        Text(preview, color = Muted, fontSize = 15.sp, lineHeight = 22.sp, maxLines = 4, overflow = TextOverflow.Ellipsis)
        Text(copyRead1, color = Clay, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun TodayQuiet(text: String) {
    Text(text, color = Muted, fontSize = 15.sp, lineHeight = 22.sp)
}

@Composable
fun TodaySpiritCard(item: SpiritItem, onOpen: () -> Unit) {
    val copyTodaysSpiritualJourneyPhrase = stringResource(R.string.todays_spiritual_journey_phrase)
    val copyRead1 = stringResource(R.string.read)
    val kind = homeSpiritKind(item)
    val arabic = homeSpiritArabic(item)
    val preview = homeSpiritPreview(item)
    TodayCard(onOpen, "Bugünün manevi yolculuğu, devamını oku", Lavender) {
        Text(copyTodaysSpiritualJourneyPhrase, color = Ink, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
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
        Text(copyRead1, color = Clay, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun TodayDailyCard(item: DailyItem, onOpenList: () -> Unit, onOpenDetail: () -> Unit) {
    val copyTodaysReadings = stringResource(R.string.todays_readings)
    val copyRead1 = stringResource(R.string.read)
    val preview = item.summary.ifBlank { item.body }
    Column(
        Modifier.fillMaxWidth().clip(shape).background(Card).border(1.dp, Border, shape).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpenList)
                .semantics { role = Role.Button; contentDescription = copyTodaysReadings },
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.daily_reading), color = Ink, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = Muted, modifier = Modifier.size(22.dp))
            }
            Text(dailyCategoryLabel(item.category), color = Plum, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Text(item.title, color = Ink, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
            if (preview.isNotBlank()) {
                Text(preview, color = Muted, fontSize = 15.sp, lineHeight = 22.sp, maxLines = 3, overflow = TextOverflow.Ellipsis)
            }
        }
        Text(
            stringResource(R.string.read),
            color = Clay,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier
                .heightIn(min = 48.dp)
                .clickable(onClick = onOpenDetail)
                .semantics { role = Role.Button; contentDescription = copyRead1 }
                .padding(top = 4.dp),
        )
    }
}

@Composable
fun TodayJournalCard(preview: String?, onWrite: () -> Unit, onOpen: (() -> Unit)?, onOpenJournal: () -> Unit) {
    val copyMyJournal = stringResource(R.string.my_journal)
    val copyLatestMemory1 = stringResource(R.string.latest_memory)
    val copyWriteAboutDay2 = stringResource(R.string.write_about_day)
    Column(
        Modifier.fillMaxWidth().clip(shape).background(Card).border(1.dp, Border, shape).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clickable(onClick = onOpenJournal)
                .semantics { role = Role.Button; contentDescription = copyMyJournal },
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(R.string.my_journal), color = Ink, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = Muted, modifier = Modifier.size(22.dp))
        }
        Text(stringResource(R.string.how_feeling_today), color = Muted, fontSize = 15.sp, lineHeight = 22.sp)
        if (!preview.isNullOrBlank() && onOpen != null) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpen)
                    .semantics { role = Role.Button; contentDescription = copyLatestMemory1 },
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(stringResource(R.string.latest_memory), color = Plum, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Text(preview, color = Ink, fontSize = 15.sp, lineHeight = 22.sp, maxLines = 3, overflow = TextOverflow.Ellipsis)
            }
        }
        Text(
            stringResource(R.string.write_about_day),
            color = Clay,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier
                .heightIn(min = 48.dp)
                .clickable(onClick = onWrite)
                .semantics { role = Role.Button; contentDescription = copyWriteAboutDay2 }
                .padding(top = 8.dp),
        )
    }
}

@Composable
fun TodayNameCard(babyName: String?, weekLine: String?, onOpen: () -> Unit) {
    val copyMyBaby = stringResource(R.string.my_baby)
    val copyWouldLikeGiveBabyName1 = stringResource(R.string.would_like_give_baby_name)
    val copyExploreNames2 = stringResource(R.string.explore_names)
    val copyChangeName3 = stringResource(R.string.change_name)
    val named = babyName?.trim().orEmpty()
    TodayCard(onOpen, if (named.isEmpty()) "İsim keşfet" else "İsmi değiştir") {
        Text(copyMyBaby, color = Ink, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
        if (named.isEmpty()) {
            Text(copyWouldLikeGiveBabyName1, color = Muted, fontSize = 15.sp, lineHeight = 22.sp)
            Text(copyExploreNames2, color = Clay, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        } else {
            Text("Bebeğim $named 💗", color = Ink, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
            weekLine?.let { Text(it, color = Muted, fontSize = 15.sp) }
            Text(copyChangeName3, color = Clay, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
fun TodayBirthCard(onOpen: () -> Unit) {
    val copyWhilePrepareBirth = stringResource(R.string.while_prepare_birth)
    val copySetAsideFewMinutesFeelGood1 = stringResource(R.string.set_aside_few_minutes_feel_good)
    val copyBirthPreparation2 = stringResource(R.string.birth_preparation)
    TodayCard(onOpen, "Doğuma hazırlık") {
        Text(copyWhilePrepareBirth, color = Ink, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
        Text(
            copySetAsideFewMinutesFeelGood1,
            color = Muted,
            fontSize = 15.sp,
            lineHeight = 22.sp,
        )
        Text(copyBirthPreparation2, color = Clay, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun TodayRetry(onRetry: () -> Unit) {
    val copyCommonRetry = stringResource(R.string.common_retry)
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(stringResource(R.string.cannot_loaded_right_now), color = Muted, fontSize = 15.sp)
        Text(
            stringResource(R.string.common_retry),
            color = Clay,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier
                .heightIn(min = 48.dp)
                .clickable(onClick = onRetry)
                .semantics { role = Role.Button; contentDescription = copyCommonRetry }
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
