package com.yonababy.app.feature.home.page

import androidx.compose.ui.res.stringResource
import com.yonababy.app.R

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yonababy.app.feature.ads.page.CountedCard
import com.yonababy.app.feature.ads.page.CardCounter
import com.yonababy.app.feature.home.model.homeDevelopmentFailed
import com.yonababy.app.feature.home.model.homeGreeting
import com.yonababy.app.feature.home.model.homeHello
import com.yonababy.app.feature.home.model.homeJournalLine
import com.yonababy.app.feature.home.model.homeSpiritPick
import com.yonababy.app.feature.home.model.homeWeekLine
import com.yonababy.app.feature.home.model.showBirthOnHome
import com.yonababy.app.feature.home.state.HomeDash
import com.yonababy.app.feature.birth.page.PostpartumHome
import com.yonababy.app.feature.journal.model.JournalEntry
import com.yonababy.app.feature.pregnancy.model.approachingBirth
import com.yonababy.app.feature.pregnancy.model.formatIsoDateTr
import com.yonababy.app.feature.pregnancy.model.homeCopy
import com.yonababy.app.feature.spirit.model.birthHasContent
import com.yonababy.app.state.UiState
import com.yonababy.app.ui.ErrorRed
import com.yonababy.app.ui.Page
import com.yonababy.app.ui.TextPrimary
import com.yonababy.app.ui.TextSecondary
import java.time.ZoneId
import java.time.ZonedDateTime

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
) {
    val spiritOn = state.preferences.spirit
    val pregnancy = state.pregnancy
    val born = pregnancy?.status == "born"
    val birthOn = spiritOn && !born && approachingBirth(pregnancy?.trimester)
    val hour = ZonedDateTime.now(ZoneId.of("Europe/Istanbul")).hour
    val weekLine = if (born) null else homeWeekLine(pregnancy?.week, pregnancy?.day)
    val copy = homeCopy(pregnancy)
    val cards = CardCounter()

    Column(
        Modifier.fillMaxSize().background(Page).verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    homeHello(homeGreeting(hour), state.displayName),
                    color = TextPrimary,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                weekLine?.let { Text(it, color = TextSecondary, fontSize = 16.sp) }
            }
            IconButton(onClick = onNotifications) {
                Icon(Icons.Outlined.Notifications, contentDescription = stringResource(R.string.notifications), tint = TextSecondary)
            }
        }
        if (pregnancy != null && born) {
            CountedCard(cards, "home") { PostpartumHome(pregnancy, onOpenStory, onCorrectBirth, onUndoBirth) }
        } else if (weekLine == null) {
            if (state.busy && pregnancy == null) {
                CountedCard(cards, "home") { TodaySkeleton(120.dp) }
            } else {
                CountedCard(cards, "home") { TodayDatePrompt(copy.note, onEditDate) }
            }
        } else {
            CountedCard(cards, "home") {
                TodayHero(
                    pregnancy?.week ?: 0,
                    weekLine,
                    "Tahmini doğum ${formatIsoDateTr(pregnancy?.dueDate.orEmpty())}",
                    onEditDate,
                )
            }
            if (pregnancy != null) {
                CountedCard(cards, "home") { QuietBirthAction(onAskBirth) }
            }
        }
        if (pregnancy != null) {
            CountedCard(cards, "home") { TodayNameCard(pregnancy.babyName, weekLine, onBabyName) }
        }

        if (state.preferences.growth && pregnancy?.week != null) {
            val article = state.homeArticle
            val waiting = state.busy && article == null && state.homeNote == null
            when {
                waiting -> CountedCard(cards, "home") { TodaySkeleton(140.dp) }
                article != null -> CountedCard(cards, "home") { TodayBabyCard(article, onOpenWeek) }
                homeDevelopmentFailed(state.homeNote) -> CountedCard(cards, "home") { TodayRetry(onRetryDevelopment) }
                else -> CountedCard(cards, "home") { TodayQuiet("Bu haftaya ait gelişim bilgisi şu anda bulunmuyor.") }
            }
        }

        if (spiritOn) {
            val picked = homeSpiritPick(dash.spirit)
            when {
                dash.spiritLoading && picked == null -> CountedCard(cards, "home") { TodaySkeleton(160.dp) }
                dash.spiritError && picked == null -> CountedCard(cards, "home") { TodayRetry { onRetrySpirit() } }
                picked == null -> CountedCard(cards, "home") { TodayQuiet("Bugün için yayımlanmış bir manevi içerik yok.") }
                else -> CountedCard(cards, "home") { TodaySpiritCard(picked) { onSpiritItem(picked.id) } }
            }
        }
        val daily = state.dailyItem
        when {
            state.dailyDate == null && state.dailyNotice == null && daily == null ->
                CountedCard(cards, "home") { TodaySkeleton(140.dp) }
            daily == null && state.dailyNotice != null ->
                CountedCard(cards, "home") { TodayRetry(onRetryDaily) }
            daily == null ->
                CountedCard(cards, "home") { TodayQuiet("Bugün için yayımlanmış bir günlük içerik yok.") }
            else -> CountedCard(cards, "home") { TodayDailyCard(daily, onOpenDailyList, onDaily) }
        }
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
        if (birthOn) {
            val ready = showBirthOnHome(true, pregnancy?.trimester, birthHasContent(dash.birth))
            when {
                dash.birthLoading && !ready -> CountedCard(cards, "home") { TodaySkeleton(110.dp) }
                dash.birthError && !ready -> CountedCard(cards, "home") { TodayRetry { onRetryBirth() } }
                ready -> CountedCard(cards, "home") { TodayBirthCard(onBirth) }
            }
        }
        state.notice?.let { Text(it, color = TextPrimary, fontSize = 15.sp) }
        state.error?.let { Text(it, color = ErrorRed, fontSize = 15.sp) }
    }
}

@Composable
private fun QuietBirthAction(onAskBirth: () -> Unit) {
    TextButton(onClick = onAskBirth, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.have_given_birth), color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
    }
}
