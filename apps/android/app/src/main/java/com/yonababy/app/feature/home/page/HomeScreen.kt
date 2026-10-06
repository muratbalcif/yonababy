package com.yonababy.app.feature.home.page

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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yonababy.app.feature.home.model.homeDevelopmentFailed
import com.yonababy.app.feature.home.model.homeGreeting
import com.yonababy.app.feature.home.model.homeHello
import com.yonababy.app.feature.home.model.homeJournalLine
import com.yonababy.app.feature.home.model.homeSpiritPick
import com.yonababy.app.feature.home.model.homeWeekLine
import com.yonababy.app.feature.home.model.showBirthOnHome
import com.yonababy.app.feature.home.viewmodel.HomeViewModel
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
    homeModel: HomeViewModel,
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
    onOpenLatest: (JournalEntry) -> Unit,
    onSpiritItem: (String) -> Unit,
    onRetryDevelopment: () -> Unit,
    onNotifications: () -> Unit,
    onBabyName: () -> Unit,
) {
    val dash by homeModel.state.collectAsState()
    val spiritOn = state.preferences.spirit
    val birthOn = spiritOn && approachingBirth(state.pregnancy?.trimester)
    LaunchedEffect(state.userId) { homeModel.loadJournal() }
    LaunchedEffect(state.userId, spiritOn) { homeModel.loadSpirit(spiritOn) }
    LaunchedEffect(state.userId, birthOn) { homeModel.loadBirth(birthOn) }
    val hour = ZonedDateTime.now(ZoneId.of("Europe/Istanbul")).hour
    val pregnancy = state.pregnancy
    val weekLine = homeWeekLine(pregnancy?.week, pregnancy?.day)
    val copy = homeCopy(pregnancy)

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
                Icon(Icons.Outlined.Notifications, contentDescription = "Bildirimler", tint = TextSecondary)
            }
        }
        if (weekLine == null) {
            if (state.busy && pregnancy == null) {
                TodaySkeleton(120.dp)
            } else {
                TodayDatePrompt(copy.note, onEditDate)
            }
        } else {
            TodayHero(
                pregnancy?.week ?: 0,
                weekLine,
                "Tahmini doğum ${formatIsoDateTr(pregnancy?.dueDate.orEmpty())}",
                onEditDate,
            )
        }
        if (pregnancy != null) {
            TodayNameCard(pregnancy.babyName, weekLine, onBabyName)
        }
        if (state.preferences.growth && pregnancy?.week != null) {
            val article = state.homeArticle
            val waiting = state.busy && article == null && state.homeNote == null
            when {
                waiting -> TodaySkeleton(140.dp)
                article != null -> TodayBabyCard(article, onOpenWeek)
                homeDevelopmentFailed(state.homeNote) -> TodayRetry(onRetryDevelopment)
                else -> TodayQuiet("Bu haftaya ait gelişim bilgisi şu anda bulunmuyor.")
            }
        }
        if (spiritOn) {
            val picked = homeSpiritPick(dash.spirit)
            when {
                dash.spiritLoading && picked == null -> TodaySkeleton(160.dp)
                dash.spiritError && picked == null -> TodayRetry { homeModel.loadSpirit(true) }
                picked == null -> TodayQuiet("Bugün için yayımlanmış bir manevi içerik yok.")
                else -> TodaySpiritCard(picked) { onSpiritItem(picked.id) }
            }
        }
        when {
            dash.journalLoading && dash.latestJournal == null -> TodaySkeleton(120.dp)
            dash.journalError && dash.latestJournal == null -> TodayRetry { homeModel.loadJournal() }
            else -> TodayJournalCard(
                homeJournalLine(dash.latestJournal),
                onJournal,
                dash.latestJournal?.let { entry -> { onOpenLatest(entry) } },
            )
        }
        if (birthOn) {
            val ready = showBirthOnHome(true, pregnancy?.trimester, birthHasContent(dash.birth))
            when {
                dash.birthLoading && !ready -> TodaySkeleton(110.dp)
                dash.birthError && !ready -> TodayRetry { homeModel.loadBirth(true) }
                ready -> TodayBirthCard(onBirth)
            }
        }
        state.notice?.let { Text(it, color = TextPrimary, fontSize = 15.sp) }
        state.error?.let { Text(it, color = ErrorRed, fontSize = 15.sp) }
    }
}
