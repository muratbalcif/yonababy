package com.yonababy.app.feature.home.page

import androidx.compose.ui.res.stringResource
import com.yonababy.app.R
import com.yonababy.core.designsystem.theme.SectionTitle
import com.yonababy.core.designsystem.theme.CardTitle
import com.yonababy.core.designsystem.theme.Body
import com.yonababy.core.designsystem.theme.BodySmall

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Create
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yonababy.app.feature.ads.page.CountedCard
import com.yonababy.app.feature.ads.page.CardCounter
import com.yonababy.app.feature.home.model.daysUntil
import com.yonababy.app.feature.home.model.homeDevelopmentFailed
import com.yonababy.app.feature.home.model.homeGreeting
import com.yonababy.app.feature.home.model.homeHello
import com.yonababy.app.feature.home.model.homeKindness
import com.yonababy.app.feature.home.model.homeWeekLine
import com.yonababy.app.feature.home.model.homeWeekSpan
import com.yonababy.app.feature.home.model.showBirthOnHome
import com.yonababy.app.feature.reminder.model.reminderTypeLabel
import com.yonababy.app.feature.home.state.HomeDash
import com.yonababy.app.feature.birth.page.PostpartumHome
import com.yonababy.app.feature.journal.model.JournalEntry
import com.yonababy.app.feature.pregnancy.model.approachingBirth
import com.yonababy.app.feature.pregnancy.model.formatDueCompact
import com.yonababy.app.feature.pregnancy.model.formatIsoDateTr
import com.yonababy.app.feature.pregnancy.model.homeCopy
import com.yonababy.app.feature.spirit.model.birthHasContent
import com.yonababy.app.state.UiState
import com.yonababy.app.ui.Border
import com.yonababy.app.ui.ErrorRed
import com.yonababy.app.ui.Page
import com.yonababy.app.ui.Fuchsia
import com.yonababy.app.ui.TextPrimary
import com.yonababy.app.ui.TextSecondary
import com.yonababy.app.ui.White
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.Locale

@Suppress("UNUSED_PARAMETER")
@Composable
fun HomeScreen(
    state: UiState,
    dash: HomeDash,
    onOpenWeek: () -> Unit,
    onEditDate: () -> Unit,
    onRegister: () -> Unit,
    onAskClose: () -> Unit,
    onClose: () -> Unit,
    onCancelClose: () -> Unit,
    onRelease: () -> Unit,
    onSpirit: () -> Unit,
    onBirth: () -> Unit,
    onSpiritDaily: () -> Unit,
    onSpiritPrayers: () -> Unit,
    onJournal: () -> Unit,
    onOpenJournal: () -> Unit,
    onOpenLatest: (JournalEntry) -> Unit,
    onSpiritItem: (String) -> Unit,
    onRetryDevelopment: () -> Unit,
    onNotifications: () -> Unit,
    onBabyName: () -> Unit,
    onForum: () -> Unit,
    onDaily: () -> Unit,
    onOpenDailyList: () -> Unit,
    onRetryDaily: () -> Unit,
    onRetryJournal: () -> Unit,
    onRetrySpirit: () -> Unit,
    onRetryBirth: () -> Unit,
    onCorrectBirth: () -> Unit,
    onUndoBirth: () -> Unit,
    onOpenStory: () -> Unit,
    onProfile: () -> Unit,
    onReminders: () -> Unit,
    onOpenReading: (String) -> Unit,
    onBabyDevelop: () -> Unit,
    onHospitalBag: () -> Unit,
    onPrenatal: () -> Unit,
    guideCards: List<com.yonababy.app.feature.guide.model.GuideCard> = emptyList(),
    onOpenGuide: (String?) -> Unit = {},
) {
    val spiritOn = state.preferences.spirit
    val pregnancy = state.pregnancy
    val born = pregnancy?.status == "born"
    val birthOn = spiritOn && !born && approachingBirth(pregnancy?.trimester)
    val hour = ZonedDateTime.now(ZoneId.of("Europe/Istanbul")).hour
    val weekLine = if (born) null else homeWeekLine(pregnancy?.week, pregnancy?.day)
    val copy = homeCopy(pregnancy)
    val cards = CardCounter()
    val hello = homeHello(homeGreeting(hour), state.displayName)
    val initial = homeMark(state.displayName, state.role)
    val daily = state.dailyItem
    val kindness = homeKindness(state.dailyReadings, daily?.id)
    val writeTitle = stringResource(R.string.journal_write_today)
    val writeNote = stringResource(R.string.home_write_note)
    val spiritLabel = stringResource(R.string.spiritual_journey_label)
    val spiritNote = stringResource(R.string.home_spirit_note)
    val communityLabel = stringResource(R.string.community)
    val communityNote = stringResource(R.string.home_community_note)
    val namesLabel = stringResource(R.string.home_menu_names)
    val namesNote = stringResource(R.string.home_names_note)
    val bagLabel = stringResource(R.string.hospital_bag_title)
    val bagNote = stringResource(R.string.hospital_bag_note_home)
    val prenatalLabel = stringResource(R.string.prenatal_home)
    val prenatalNote = stringResource(R.string.prenatal_home_note)
    val actions = buildList {
        add(TodayAction(prenatalLabel, prenatalNote, Icons.Outlined.DateRange, onPrenatal))
        add(TodayAction(bagLabel, bagNote, Icons.AutoMirrored.Outlined.List, onHospitalBag))
        add(TodayAction(writeTitle, writeNote, Icons.Outlined.Create, onJournal))
        if (spiritOn) add(TodayAction(spiritLabel, spiritNote, Icons.Outlined.FavoriteBorder, onSpirit))
        add(TodayAction(communityLabel, communityNote, Icons.Outlined.Person, onForum))
        add(TodayAction(namesLabel, namesNote, Icons.Outlined.Star, onBabyName))
    }

    LazyColumn(
        Modifier.fillMaxSize().background(Page),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        item {
            HomeMast(hello, initial, dash.unread, onNotifications, onProfile)
        }
        item {
            if (pregnancy != null && born) {
                CountedCard(cards, "home") { PostpartumHome(pregnancy, onOpenStory, onCorrectBirth, onUndoBirth) }
            } else if (weekLine == null || pregnancy?.week == null || pregnancy.day == null) {
                if (state.busy && pregnancy == null) {
                    CountedCard(cards, "home") { TodaySkeleton(120.dp) }
                } else {
                    CountedCard(cards, "home") { TodayDatePrompt(copy.note, onEditDate) }
                }
            } else {
                val week = pregnancy.week
                CountedCard(cards, "home") {
                    TodayHero(
                        week = week,
                        day = pregnancy.day,
                        trimester = pregnancy.trimester,
                        dueDate = formatDueCompact(
                            pregnancy.dueDate,
                            LocalDate.now(ZoneId.of("Europe/Istanbul")).year,
                        ),
                        daysRemaining = pregnancy.daysRemaining,
                        progress = homeWeekSpan(week).progress,
                        onBabyDevelop = onBabyDevelop,
                    )
                }
            }
        }
       /* if (state.preferences.growth && pregnancy?.week != null && !born) {
            item {
                val article = state.homeArticle
                val waiting = state.busy && article == null && state.homeNote == null
                when {
                    waiting -> CountedCard(cards, "home") { TodaySkeleton(140.dp) }
                    article != null -> CountedCard(cards, "home") { TodayBabyCard(pregnancy.week, article, onOpenWeek) }
                    homeDevelopmentFailed(state.homeNote) -> CountedCard(cards, "home") { TodayRetry(onRetryDevelopment) }
                    else -> CountedCard(cards, "home") { TodayQuiet(stringResource(R.string.home_growth_missing)) }
                }
            }
        }*/
        item {
            val waiting = state.dailyDate == null && state.dailyNotice == null && daily == null
            val failed = daily == null && state.dailyNotice != null
            if (waiting || failed || daily != null) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    HomeSectionTitle(
                        stringResource(R.string.home_discovery_title),
                        stringResource(R.string.home_today_see_all),
                        onOpenDailyList,
                    )
                    when {
                        waiting -> CountedCard(cards, "home") { TodaySkeleton(120.dp) }
                        failed -> CountedCard(cards, "home") { TodayRetry(onRetryDaily) }
                        daily != null -> CountedCard(cards, "home") { TodayDailyCard(daily, onDaily) }
                    }
                }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.guide_home_title), style = SectionTitle, color = TextPrimary)
                if (guideCards.isEmpty()) {
                    TextButton(onClick = { onOpenGuide(null) }, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text(stringResource(R.string.guide_open), color = Fuchsia)
                    }
                } else {
                    guideCards.take(3).forEach { card ->
                        TextButton(onClick = { onOpenGuide(card.slug) }, modifier = Modifier.heightIn(min = 48.dp)) {
                            Text(card.titleTr, color = TextPrimary)
                        }
                    }
                }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    stringResource(R.string.home_actions_title), style = SectionTitle,
                    color = TextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                CountedCard(cards, "home") { TodayActions(actions) }
            }
        }
        dash.visit?.let { visit ->
            item { HomeVisitCard(visit, onReminders) }
        }
        if (birthOn) {
            item {
                val ready = showBirthOnHome(true, pregnancy?.trimester, birthHasContent(dash.birth))
                when {
                    dash.birthLoading && !ready -> CountedCard(cards, "home") { TodaySkeleton(110.dp) }
                    dash.birthError && !ready -> CountedCard(cards, "home") { TodayRetry { onRetryBirth() } }
                    ready -> CountedCard(cards, "home") { TodayBirthCard(onBirth) }
                }
            }
        }
        kindness?.let { reading ->
            val text = reading.summary.ifBlank { reading.body }
            item {
                TodayKindness(text) { onOpenReading(reading.id) }
            }
        }
        item {
            state.notice?.let { Text(it, style = Body, color = TextPrimary) }
            state.error?.let { Text(it, style = Body, color = ErrorRed) }
        }
    }
}

private fun homeMark(name: String?, role: String): String {
    if (role == "guest") return ""
    val clean = name?.trim().orEmpty()
    if (clean.isEmpty() || clean == "Misafir") return ""
    return clean.first().toString().uppercase(Locale.forLanguageTag("tr"))
}

@Composable
private fun HomeVisitCard(visit: com.yonababy.app.feature.home.model.HomeVisit, onOpen: () -> Unit) {
    val today = LocalDate.now(ZoneId.of("Europe/Istanbul"))
    val left = daysUntil(today, visit.slot.date)?.coerceAtLeast(0)
    val whenLine = formatIsoDateTr(visit.slot.date) + " " + visit.slot.time
    val title = stringResource(R.string.home_visit_title)
    val remain = when (left) {
        null -> whenLine
        0 -> stringResource(R.string.home_visit_today, whenLine)
        else -> stringResource(R.string.home_visit_days, left, whenLine)
    }
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(White)
            .border(1.dp, Border, RoundedCornerShape(20.dp))
            .clickable(onClick = onOpen)
            .semantics { role = Role.Button; contentDescription = "$title. ${visit.plan.title}. $remain" }
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(title, style = SectionTitle, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(reminderTypeLabel(visit.plan.type), style = BodySmall, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(visit.plan.title, style = CardTitle, color = TextPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Text(remain, style = BodySmall, color = TextSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

