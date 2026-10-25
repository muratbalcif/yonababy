package com.yonababy.app.feature.home.page

import com.yonababy.core.watchface.localization.localized

import android.annotation.SuppressLint
import androidx.compose.ui.res.stringResource
import com.yonababy.app.R
import com.yonababy.core.designsystem.theme.ArabicBody
import com.yonababy.core.designsystem.theme.SectionTitle
import com.yonababy.core.designsystem.theme.CardTitle
import com.yonababy.core.designsystem.theme.BodyLarge
import com.yonababy.core.designsystem.theme.Body
import com.yonababy.core.designsystem.theme.BodySmall
import com.yonababy.core.designsystem.theme.ButtonLabel
import com.yonababy.core.designsystem.theme.Caption
import com.yonababy.core.designsystem.theme.BadgeLabel
import com.yonababy.core.designsystem.theme.WeekNumber

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.ui.graphics.vector.ImageVector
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.yonababy.app.feature.daily.model.DailyItem
import com.yonababy.app.feature.daily.model.dailyCategoryLabel
import com.yonababy.app.feature.home.model.homeDiscoveryPreview
import com.yonababy.app.feature.home.model.homeDiscoveryWeek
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
import com.yonababy.core.designsystem.color.WatchInk
import com.yonababy.core.designsystem.color.WatchMuted

private val Ink = TextPrimary
private val DiscoveryWash = Color(0xFFFAF1F6)
private val Muted = TextSecondary
private val Clay = DeepFuchsia
private val Plum = Spiritual
private val Card = White
private val shape = RoundedCornerShape(24.dp)
val tile = RoundedCornerShape(20.dp)
@SuppressLint("UnusedBoxWithConstraintsScope")
@Composable
fun TodayHero(
    week: Int,
    day: Int,
    trimester: Int?,
    dueDate: String,
    daysRemaining: Int?,
    progress: Float,
    onBabyDevelop: () -> Unit,
    onRecordBirth: () -> Unit,
) {
    val art = weekBabyDrawable(week)
    val progressNote = stringResource(R.string.home_progress_note)
    val explore = stringResource(R.string.home_week_explore)
    val artLabel = stringResource(R.string.week_art, week)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(White)
            .border(1.dp, Border, shape)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.Favorite, contentDescription = null, tint = Fuchsia, modifier = Modifier.size(16.dp))
            Text(
                stringResource(R.string.home_journey_title), style = SectionTitle,
                color = WatchInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(start = 6.dp),
            )
            if (trimester != null && trimester in 1..3) {
                Text(
                    stringResource(R.string.trimester_chip, trimester), style = BadgeLabel,
                    color = Fuchsia,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val artSize = if (maxWidth < 300.dp) 110.dp else 116.dp
            if (maxWidth < artSize + 96.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    WeekFacts(week, day, dueDate)
                    WeekArt(art, artSize, artLabel)
                }
            } else {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) { WeekFacts(week, day, dueDate) }
                    WeekArt(art, artSize, artLabel)
                }
            }
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.home_progress_label), style = Caption,
                color = WatchMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (daysRemaining != null) {
                Text(
                    stringResource(R.string.home_days_short, daysRemaining), style = ButtonLabel,
                    color = WatchInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        LinearProgressIndicator(
            progress = { progress.coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(6.dp))
                .semantics { contentDescription = progressNote },
            color = Fuchsia,
            trackColor = FuchsiaWash,
        )
        Text(
            progressNote, style = Caption,
            color = WatchMuted,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(FuchsiaWash)
                .clickable(onClick = onBabyDevelop)
                .semantics { role = Role.Button; contentDescription = explore }
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Outlined.FavoriteBorder, contentDescription = null, tint = Fuchsia, modifier = Modifier.size(18.dp))
            Text(
                explore, style = ButtonLabel,
                color = Fuchsia,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
            )
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = Fuchsia)
        }
        Text(
            localized("have_given_birth"),
            style = BadgeLabel,
            color = Fuchsia,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(14.dp))
                .clickable(onClick = onRecordBirth)
                .semantics { role = Role.Button; contentDescription = localized("have_given_birth") }
                .padding(horizontal = 12.dp, vertical = 12.dp),
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun WeekFacts(week: Int, day: Int, dueDate: String) {
    Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            localized("loc_hometoday__2", week), style = WeekNumber,
            color = WatchInk,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            stringResource(R.string.home_week_unit), style = CardTitle,
            color = WatchInk,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(bottom = 6.dp),
        )
    }
    if (day > 0) {
        Text(
            stringResource(R.string.home_plus_days, day), style = BodySmall,
            color = WatchMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
    if (dueDate.isNotBlank()) {
        Text(
            stringResource(R.string.home_due_line, dueDate), style = BodySmall,
            color = WatchInk,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 2.dp),
        )
    }
}

@Composable
private fun WeekArt(art: Int?, size: Dp, label: String) {
    Box(
        Modifier.size(size).clip(RoundedCornerShape(16.dp)).background(FuchsiaWash),
        contentAlignment = Alignment.Center,
    ) {
        if (art != null) {
            Image(
                painterResource(art),
                contentDescription = label,
                modifier = Modifier.size(size),
                contentScale = ContentScale.FillBounds,
            )
        }
    }
}
@Composable
fun TodayDatePrompt(message: String, onEditDate: () -> Unit) {
    val copyAddPregnancyDate = stringResource(R.string.add_pregnancy_date)
    Column(
        Modifier.fillMaxWidth().clip(shape).background(Card).border(1.dp, Border, shape).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(message, style = BodyLarge, color = Ink)
        Text(
            stringResource(R.string.add_pregnancy_date), style = CardTitle,
            color = Clay,
            modifier = Modifier
                .heightIn(min = 48.dp)
                .clickable(onClick = onEditDate)
                .semantics { role = Role.Button; contentDescription = copyAddPregnancyDate }
                .padding(top = 8.dp),
        )
    }
}

@SuppressLint("UnusedBoxWithConstraintsScope")
@Composable
fun TodayBabyCard(week: Int, article: WeekContent, onOpen: () -> Unit) {
    val title = stringResource(R.string.baby_this_week)
    val explore = stringResource(R.string.home_week_explore)
    val preview = article.summary.ifBlank { article.babyDevelopment }
    val art = weekBabyDrawable(week)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(White)
            .border(1.dp, Border, shape)
            .clickable(onClick = onOpen)
            .semantics { role = Role.Button; contentDescription = localized("loc_hometoday_", title, explore) }
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val artSize = if (maxWidth < 340.dp) 96.dp else 112.dp
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        title, style = SectionTitle,
                        color = WatchInk,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (preview.isNotBlank()) {
                        Text(
                            preview, style = Body,
                            color = WatchMuted,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (art != null) {
                    Image(
                        painterResource(art),
                        contentDescription = stringResource(R.string.week_art, week),
                        modifier = Modifier.size(artSize),
                        contentScale = ContentScale.Fit,
                    )
                }
            }
        }
        Text(
            explore, style = ButtonLabel,
            color = Fuchsia,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun TodayQuiet(text: String) {
    Text(text, style = Body, color = Muted)
}

@Composable
fun TodaySpiritCard(item: SpiritItem, onOpen: () -> Unit) {
    val copyTodaysSpiritualJourneyPhrase = stringResource(R.string.todays_spiritual_journey_phrase)
    val copyRead1 = stringResource(R.string.read)
    val kind = homeSpiritKind(item)
    val arabic = homeSpiritArabic(item)
    val preview = homeSpiritPreview(item)
    TodayCard(onOpen, localized("loc_hometoday_bugunun_manevi_yolculugu_devamini_oku"), Lavender) {
        Text(copyTodaysSpiritualJourneyPhrase, style = SectionTitle, color = Ink)
        Text(kind, style = BadgeLabel, color = Plum)
        if ((kind == "Bir Ayet" || kind == "Bir Dua") && arabic.isNotBlank()) {
            Text(
                arabic,
                style = ArabicBody,
                color = Ink,
                textAlign = TextAlign.End,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (preview.isNotBlank()) {
            Text(preview, style = Body, color = Muted, maxLines = 3, overflow = TextOverflow.Ellipsis)
        }
        Text(copyRead1, style = ButtonLabel, color = Clay)
    }
}

@Composable
fun TodayDailyCard(item: DailyItem, week: Int?, onOpen: () -> Unit) {
    val title = item.title.trim()
    if (title.isEmpty()) return
    val explore = stringResource(R.string.home_discovery_open) + " →"
    val preview = homeDiscoveryPreview(title, item.summary, item.body)
    val category = item.category.trim().takeIf { it.isNotEmpty() }?.let { dailyCategoryLabel(it) }
    val shownWeek = homeDiscoveryWeek(week)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(DiscoveryWash)
            .clickable(onClick = onOpen)
            .semantics { role = Role.Button; contentDescription = localized("loc_hometoday_", title, explore) }
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (category != null) {
            Text(category, style = BadgeLabel, color = Fuchsia, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (shownWeek != null) {
            Text(
                stringResource(R.string.week_chip, shownWeek),
                style = BodySmall,
                color = WatchMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(title, style = CardTitle, color = WatchInk, maxLines = 2, overflow = TextOverflow.Ellipsis)
        if (preview.isNotEmpty()) {
            Text(preview, style = BodySmall, color = WatchMuted, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        Text(explore, style = ButtonLabel, color = Fuchsia, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

data class TodayAction(
    val title: String,
    val note: String,
    val icon: ImageVector,
    val onClick: () -> Unit,
)

@Composable
fun TodayActions(items: List<TodayAction>) {
     Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items.chunked(2).forEach { row ->
            Row(
                Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                row.forEach { item ->
                    Column(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(tile)
                            .background(White)
                            .border(1.dp, Border, tile)
                            .clickable(onClick = item.onClick)
                            .semantics { role = Role.Button; contentDescription = localized("loc_hometoday_", item.title, item.note) }
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                Modifier.size(32.dp).clip(CircleShape).background(FuchsiaWash),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(item.icon, contentDescription = null, tint = Fuchsia, modifier = Modifier.size(18.dp))
                            }
                            Box(Modifier.weight(1f))
                            Icon(
                                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = null,
                                tint = WatchMuted,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                        Text(
                            item.title, style = CardTitle,
                            color = WatchInk,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            item.note, style = Caption,
                            color = WatchMuted,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (row.size == 1) Box(Modifier.weight(1f))
            }
        }
    }
}

@Composable
fun TodayKindness(text: String, onOpen: () -> Unit) {
    val title = stringResource(R.string.home_kindness_title)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(White)
            .border(1.dp, Border, tile)
            .clickable(onClick = onOpen)
            .semantics { role = Role.Button; contentDescription = localized("loc_hometoday_", title, text) }
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Outlined.FavoriteBorder, contentDescription = null, tint = Fuchsia, modifier = Modifier.size(20.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                title, style = CardTitle,
                color = WatchInk,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text, style = BodySmall,
                color = WatchMuted,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }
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
            Text(stringResource(R.string.my_journal), style = CardTitle, color = Ink)
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = Muted, modifier = Modifier.size(22.dp))
        }
        Text(stringResource(R.string.how_feeling_today), style = Body, color = Muted)
        if (!preview.isNullOrBlank() && onOpen != null) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpen)
                    .semantics { role = Role.Button; contentDescription = copyLatestMemory1 },
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(stringResource(R.string.latest_memory), style = BadgeLabel, color = Plum)
                Text(preview, style = Body, color = Ink, maxLines = 3, overflow = TextOverflow.Ellipsis)
            }
        }
        Text(
            stringResource(R.string.write_about_day), style = ButtonLabel,
            color = Clay,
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
    TodayCard(onOpen, if (named.isEmpty()) localized("explore_names") else localized("change_name")) {
        Text(copyMyBaby, style = CardTitle, color = Ink)
        if (named.isEmpty()) {
            Text(copyWouldLikeGiveBabyName1, style = Body, color = Muted)
            Text(copyExploreNames2, style = ButtonLabel, color = Clay)
        } else {
            Text(stringResource(R.string.loc_hometoday_bebegim, named), style = SectionTitle, color = Ink)
            weekLine?.let { Text(it, style = Body, color = Muted) }
            Text(copyChangeName3, style = ButtonLabel, color = Clay)
        }
    }
}

@Composable
fun TodayBirthCard(onOpen: () -> Unit) {
    val copyWhilePrepareBirth = stringResource(R.string.while_prepare_birth)
    val copySetAsideFewMinutesFeelGood1 = stringResource(R.string.set_aside_few_minutes_feel_good)
    val copyBirthPreparation2 = stringResource(R.string.birth_preparation)
    TodayCard(onOpen, localized("loc_hometoday_doguma_hazirlik")) {
        Text(copyWhilePrepareBirth, style = CardTitle, color = Ink)
        Text(
            copySetAsideFewMinutesFeelGood1, style = Body,
            color = Muted,
        )
        Text(copyBirthPreparation2, style = ButtonLabel, color = Clay)
    }
}

@Composable
fun TodayRetry(onRetry: () -> Unit) {
    val copyCommonRetry = stringResource(R.string.common_retry)
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(stringResource(R.string.cannot_loaded_right_now), style = Body, color = Muted)
        Text(
            stringResource(R.string.common_retry), style = ButtonLabel,
            color = Clay,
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
