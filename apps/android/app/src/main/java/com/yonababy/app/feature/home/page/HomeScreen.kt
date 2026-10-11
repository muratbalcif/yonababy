package com.yonababy.app.feature.home.page

import androidx.compose.ui.res.stringResource
import com.yonababy.app.R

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
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.material.icons.outlined.Create
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yonababy.app.feature.ads.page.CountedCard
import com.yonababy.app.feature.ads.page.CardCounter
import com.yonababy.app.feature.daily.model.dailyCategoryLabel
import com.yonababy.app.feature.home.model.daysUntil
import com.yonababy.app.feature.home.model.homeDevelopmentFailed
import com.yonababy.app.feature.home.model.homeGreeting
import com.yonababy.app.feature.home.model.homeHello
import com.yonababy.app.feature.home.model.homeJournalLine
import com.yonababy.app.feature.home.model.homeSpiritPreview
import com.yonababy.app.feature.home.model.homeWeekLine
import com.yonababy.app.feature.home.model.homeWeekSpan
import com.yonababy.app.feature.home.model.showBirthOnHome
import com.yonababy.app.feature.reminder.model.reminderTypeLabel
import com.yonababy.app.feature.home.state.HomeDash
import com.yonababy.app.feature.birth.page.PostpartumHome
import com.yonababy.app.feature.journal.model.JournalEntry
import com.yonababy.app.feature.pregnancy.model.approachingBirth
import com.yonababy.app.feature.pregnancy.model.formatIsoDateTr
import com.yonababy.app.feature.pregnancy.model.homeCopy
import com.yonababy.app.feature.spirit.model.birthHasContent
import com.yonababy.app.state.UiState
import com.yonababy.app.ui.Border
import com.yonababy.app.ui.ErrorRed
import com.yonababy.app.ui.FuchsiaWash
import com.yonababy.app.ui.Lavender
import com.yonababy.app.ui.Page
import com.yonababy.app.ui.SageWash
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
    onDaily: () -> Unit,
    onOpenDailyList: () -> Unit,
    onRetryDaily: () -> Unit,
    onRetryJournal: () -> Unit,
    onRetrySpirit: () -> Unit,
    onRetryBirth: () -> Unit,
    onAskBirth: () -> Unit,
    onCorrectBirth: () -> Unit,
    onUndoBirth: () -> Unit,
    onOpenStory: () -> Unit,
    onProfile: () -> Unit,
    onReminders: () -> Unit,
    onOpenReading: (String) -> Unit,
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
    val journey = dash.spirit
    val moments = if (!spiritOn || journey == null) emptyList() else homeMoments(journey, onSpiritItem, onSpirit)
    val daily = state.dailyItem
    val readings = state.dailyReadings

    LazyColumn(
        Modifier.fillMaxSize().background(Page),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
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
                val day = pregnancy.day
                CountedCard(cards, "home") {
                    HomeHeroCard(
                        week,
                        weekLine,
                        state.homeArticle?.summary.orEmpty(),
                        homeWeekSpan(week),
                        "Tahmini doğum ${formatIsoDateTr(pregnancy.dueDate)}",
                        onOpenWeek,
                        onEditDate,
                    )
                }

                QuietBirthAction(onAskBirth)
            }
        }
        if (state.preferences.growth && pregnancy?.week != null && !born) {
            item {
                val article = state.homeArticle
                val waiting = state.busy && article == null && state.homeNote == null
                when {
                    waiting -> CountedCard(cards, "home") { TodaySkeleton(140.dp) }
                    article != null -> {
                        val week = pregnancy.week
                        CountedCard(cards, "home") { HomeGrowthCard(week, article, onOpenWeek) }
                    }
                    homeDevelopmentFailed(state.homeNote) -> CountedCard(cards, "home") { TodayRetry(onRetryDevelopment) }
                    else -> CountedCard(cards, "home") { TodayQuiet("Bu haftaya ait gelişim bilgisi şu anda bulunmuyor.") }
                }
            }
        }
        if (spiritOn) {
            item {
                when {
                    dash.spiritLoading && moments.isEmpty() -> CountedCard(cards, "home") { TodaySkeleton(160.dp) }
                    dash.spiritError && moments.isEmpty() -> CountedCard(cards, "home") { TodayRetry { onRetrySpirit() } }
                    moments.isEmpty() -> CountedCard(cards, "home") { TodayQuiet("Bugün için yayımlanmış bir manevi içerik yok.") }
                    else -> CountedCard(cards, "home") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            HomeSectionTitle("Bugünün İçeriği", "Tümünü Gör", onSpirit)
                            moments.forEach { moment ->
                                HomeMomentRow(moment.title, moment.body, moment.wash, moment.open)
                            }
                        }
                    }
                }
            }
        }
        item {
            when {
                state.dailyDate == null && state.dailyNotice == null && daily == null ->
                    CountedCard(cards, "home") { TodaySkeleton(120.dp) }
                daily == null && state.dailyNotice != null ->
                    CountedCard(cards, "home") { TodayRetry(onRetryDaily) }
                daily != null -> CountedCard(cards, "home") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        HomeSectionTitle("Bugün Senin İçin", "Tümünü Gör", onOpenDailyList)
                        HomeMessageCard(dailyCategoryLabel(daily.category), daily.title, daily.summary, onDaily)
                    }
                }
            }
        }
        item {
            val shortcuts = buildList {
                if (spiritOn) add(HomeShortcut("Manevi Yolculuk", Icons.Outlined.FavoriteBorder, onSpirit))
                add(HomeShortcut("Günlük içerik", Icons.AutoMirrored.Outlined.List, onOpenDailyList))
                add(HomeShortcut("Anı defteri", Icons.Outlined.Create, onOpenJournal))
                add(HomeShortcut("Bebek isimleri", Icons.Outlined.Star, onBabyName))
            }
            HomeShortcuts(shortcuts)
        }
        if (readings.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    HomeSectionTitle("Sana Özel", null, null)
                    HomeReadingRow(readings, onOpenReading)
                }
            }
        }
        dash.visit?.let { visit ->
            item { HomeVisitCard(visit, onReminders) }
        }
        item {
            when {
                dash.journalLoading && dash.latestJournal == null -> CountedCard(cards, "home") { TodaySkeleton(120.dp) }
                dash.journalError && dash.latestJournal == null -> CountedCard(cards, "home") { TodayRetry { onRetryJournal() } }
                else -> CountedCard(cards, "home") {
                    TodayJournalCard(
                        homeJournalLine(dash.latestJournal),
                        onJournal,
                        dash.latestJournal?.let { entry -> { onOpenLatest(entry) } },
                        onOpenJournal,
                    )
                }
            }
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
        item {
            state.notice?.let { Text(it, color = TextPrimary, fontSize = 15.sp) }
            state.error?.let { Text(it, color = ErrorRed, fontSize = 15.sp) }
        }
    }
}

private data class HomeMoment(val title: String, val body: String, val wash: androidx.compose.ui.graphics.Color, val open: () -> Unit)

private fun homeMoments(
    journey: com.yonababy.app.feature.spirit.model.SpiritJourney,
    onItem: (String) -> Unit,
    onHub: () -> Unit,
): List<HomeMoment> {
    val rows = mutableListOf<HomeMoment>()
    journey.reading?.let { item ->
        rows += HomeMoment("Bugünün Ayeti", homeSpiritPreview(item), Lavender, { onItem(item.id) })
    }
    journey.prayer?.let { item ->
        rows += HomeMoment("Bugünün Duası", homeSpiritPreview(item), FuchsiaWash, { onItem(item.id) })
    }
    journey.reflection?.let { item ->
        rows += HomeMoment("Bugün Düşün", homeSpiritPreview(item), SageWash, { onItem(item.id) })
    }
    journey.intention?.let { item ->
        rows += HomeMoment("Bugünün Niyeti", homeSpiritPreview(item), FuchsiaWash, { onItem(item.id) })
    }
    val prompt = journey.prompt.trim()
    if (prompt.isNotEmpty() && prompt != "Bugün sana söylemek istediğim...") {
        rows += HomeMoment("Küçük Bir Adım", prompt, SageWash, onHub)
    }
    return rows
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
    val remain = when (left) {
        null -> whenLine
        0 -> "Bugün · $whenLine"
        else -> "$left gün · $whenLine"
    }
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(White)
            .border(1.dp, Border, RoundedCornerShape(20.dp))
            .clickable(onClick = onOpen)
            .semantics { role = Role.Button }
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text("Kontrol", color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        Text(reminderTypeLabel(visit.plan.type), color = TextSecondary, fontSize = 13.sp)
        Text(visit.plan.title, color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        Text(remain, color = TextSecondary, fontSize = 14.sp)
    }
}

@Composable
private fun QuietBirthAction(onAskBirth: () -> Unit) {
    TextButton(onClick = onAskBirth, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.have_given_birth), color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
    }
}
