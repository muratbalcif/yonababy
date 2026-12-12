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
    val pregnancy = state.pregnancy
    val born = pregnancy?.status == "born"
    val hour = ZonedDateTime.now(ZoneId.of("Europe/Istanbul")).hour
    val name = state.displayName?.trim()?.takeIf { it.isNotEmpty() && it != "Misafir" } ?: stringResource(R.string.home_mother)
    val daily = state.dailyItem?.takeIf { it.title.isNotBlank() }
    val week = pregnancy?.week?.takeIf { !born && pregnancy.day != null }
    val development = state.homeArticle?.let { it.summary.ifBlank { it.babyDevelopment } }?.takeIf { it.isNotBlank() }
    val articles = homeGuideCards(guideCards)
    val ads = LocalAdsSettings.current
    // Manevi ve Topluluk alt menüde, isimler Bebeğim ekranında durduğu için burada tekrarlanmaz.
    val actions = buildList {
        add(QuickAction(stringResource(R.string.prenatal_home), R.drawable.ic_home_calendar, HomeCalendar, HomeSurfaceLavender, onPrenatal))
        add(QuickAction(stringResource(R.string.home_health), R.drawable.ic_home_mother, HomeHealth, HomeSurfacePink, onReminders))
        add(
            if (week != null) QuickAction(stringResource(R.string.hospital_bag_title), R.drawable.ic_home_bag, HomeBag, HomeSurfaceBlue, onHospitalBag)
            else QuickAction(stringResource(R.string.home_menu_names), R.drawable.ic_heart, HomeBag, HomeSurfaceBlue, onBabyName),
        )
        add(QuickAction(stringResource(R.string.home_menu_journal), R.drawable.ic_home_journal, HomeSpirit, HomeSurfaceGreen, onOpenJournal))
    }

    LazyColumn(
        Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(HomeSurfacePink, HomeBackground, HomeBackground))),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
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
        item("today") {
            DailyEngagementSection(
                week = week?.takeIf { state.preferences.growth },
                weekText = development ?: stringResource(R.string.home_growth_missing).takeIf { state.homeNote != null },
                weekFailed = development == null && homeDevelopmentFailed(state.homeNote),
                dailyTitle = daily?.title?.trim(),
                dailyFailed = state.dailyNotice != null,
                visit = dash.visit,
                onWeek = onBabyDevelop,
                onRetryWeek = onRetryDevelopment,
                onDaily = onDaily,
                onRetryDaily = onRetryDaily,
                onVisit = onReminders,
            )
        }
        // Sunucudaki yerleşim 1 ise reklam yazılardan önce, daha büyükse sonra durur; 0 kapatır.
        if (nativeAfterShown(1, "home", ads)) item("ad") { HomeAdContainer() }
        if (articles.isNotEmpty()) {
            item("articles") { PersonalizedArticlesSection(articles, onOpenGuide, onSaveGuide) }
        }
        if (ads.homeNativePosition > 1) item("ad") { HomeAdContainer() }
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
