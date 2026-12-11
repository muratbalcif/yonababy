package com.yonababy.app.feature.home.page

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.yonababy.app.R
import com.yonababy.app.feature.ads.model.nativeAfterShown
import com.yonababy.app.feature.ads.page.LocalAdsSettings
import com.yonababy.app.feature.ads.page.NativeAd
import com.yonababy.app.feature.birth.page.PostpartumHome
import com.yonababy.app.feature.home.model.homeDevelopmentFailed
import com.yonababy.app.feature.home.model.homeGreeting
import com.yonababy.app.feature.home.model.homeGuideCards
import com.yonababy.app.feature.home.model.homeHello
import com.yonababy.app.feature.home.state.HomeDash
import com.yonababy.app.feature.journal.model.JournalEntry
import com.yonababy.app.feature.pregnancy.model.formatIsoDateTr
import com.yonababy.app.feature.pregnancy.model.homeCopy
import com.yonababy.app.state.UiState
import com.yonababy.app.ui.ErrorRed
import com.yonababy.core.designsystem.color.HomeBackground
import com.yonababy.core.designsystem.color.HomeBag
import com.yonababy.core.designsystem.color.HomeCalendar
import com.yonababy.core.designsystem.color.HomeHealth
import com.yonababy.core.designsystem.color.HomeSpirit
import com.yonababy.core.designsystem.color.HomeSurfaceBlue
import com.yonababy.core.designsystem.color.HomeSurfaceGreen
import com.yonababy.core.designsystem.color.HomeSurfaceLavender
import com.yonababy.core.designsystem.color.HomeSurfacePink
import com.yonababy.core.designsystem.color.HomeText
import com.yonababy.core.designsystem.theme.Body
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
    onSaveGuide: (String) -> Unit = {},
) {
    val spiritOn = state.preferences.spirit
    val pregnancy = state.pregnancy
    val born = pregnancy?.status == "born"
    val hour = ZonedDateTime.now(ZoneId.of("Europe/Istanbul")).hour
    val name = state.displayName?.trim()?.takeIf { it.isNotEmpty() && it != "Misafir" } ?: stringResource(R.string.home_mother)
    val daily = state.dailyItem?.takeIf { it.title.isNotBlank() }
    val week = pregnancy?.week?.takeIf { !born && pregnancy.day != null }
    val development = state.homeArticle?.let { it.summary.ifBlank { it.babyDevelopment } }?.takeIf { it.isNotBlank() }
    val articles = homeGuideCards(guideCards)
    val ads = LocalAdsSettings.current
    val journal = QuickAction(stringResource(R.string.home_menu_journal), R.drawable.ic_home_journal, HomeHealth, HomeSurfacePink, onOpenJournal)
    val actions = buildList {
        add(QuickAction(stringResource(R.string.prenatal_home), R.drawable.ic_home_calendar, HomeCalendar, HomeSurfaceLavender, onPrenatal))
        add(QuickAction(stringResource(R.string.home_health), R.drawable.ic_home_mother, HomeHealth, HomeSurfacePink, onReminders))
        add(QuickAction(stringResource(R.string.hospital_bag_title), R.drawable.ic_home_bag, HomeBag, HomeSurfaceBlue, onHospitalBag))
        if (spiritOn) add(QuickAction(stringResource(R.string.spiritual_journey_label), R.drawable.ic_home_dua, HomeSpirit, HomeSurfaceGreen, onSpirit))
        else add(journal)
    }
    val shortcuts = buildList {
        if (spiritOn) add(journal)
        add(QuickAction(stringResource(R.string.home_menu_names), R.drawable.ic_heart, HomeCalendar, HomeSurfaceLavender, onBabyName))
        add(QuickAction(stringResource(R.string.community), R.drawable.ic_home_community, HomeBag, HomeSurfaceBlue, onForum))
    }

    LazyColumn(
        Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(HomeSurfacePink, HomeBackground, HomeBackground))),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        // Reklam sırası yalnız hızlı erişimden sonraki içerikte sayılır; gebelik kartı ve eylemler reklamsız kalır.
        var shown = 0
        fun content(key: String, block: @Composable () -> Unit) {
            shown += 1
            val adHere = nativeAfterShown(shown, "home", ads)
            item(key) {
                Column {
                    block()
                    if (adHere) HomeAdContainer()
                }
            }
        }
        item("header") {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                HomeHeader(dash.unread, onNotifications, onProfile)
                PersonalizedGreeting(homeHello(homeGreeting(hour), name))
            }
        }
        item("journey") {
            when {
                pregnancy != null && born -> PostpartumHome(pregnancy, onOpenStory, onCorrectBirth, onUndoBirth)
                week != null -> PregnancyHeroCard(
                    week = week,
                    day = pregnancy.day ?: 0,
                    trimester = pregnancy.trimester,
                    dueDate = formatIsoDateTr(pregnancy.dueDate),
                    daysRemaining = pregnancy.daysRemaining,
                    onOpen = onBabyDevelop,
                )
                state.busy && pregnancy == null -> HomeSkeleton(260.dp)
                else -> TodayDatePrompt(homeCopy(pregnancy).note, onEditDate)
            }
        }
        item("actions") { QuickActionsSection(actions) }
        if (week != null && state.preferences.growth) {
            when {
                development != null -> content("weekly") { WeeklyDevelopmentCard(week, development, onBabyDevelop) }
                state.homeNote == null -> item("weekly") { HomeSkeleton(140.dp) }
                homeDevelopmentFailed(state.homeNote) -> item("weekly") { TodayRetry(onRetryDevelopment) }
                else -> content("weekly") { WeeklyDevelopmentCard(week, stringResource(R.string.home_growth_missing), onBabyDevelop) }
            }
        }
        if (articles.isNotEmpty()) {
            content("articles") { PersonalizedArticlesSection(articles, onOpenGuide, onSaveGuide) }
        }
        content("daily") {
            DailyEngagementSection(
                daily?.title?.trim(), state.dailyNotice != null, dash.visit, shortcuts,
                onDaily, onRetryDaily, onReminders,
            )
        }
        if (state.notice != null || state.error != null) {
            item("notice") {
                state.notice?.let { Text(it, style = Body, color = HomeText) }
                state.error?.let { Text(it, style = Body, color = ErrorRed) }
            }
        }
    }
}

/** Reklam yüklenmezse NativeAd hiç yer kaplamaz; etiket ve ayrı kart zemini ad_native düzenindedir. */
@Composable
private fun HomeAdContainer() = NativeAd("home")
