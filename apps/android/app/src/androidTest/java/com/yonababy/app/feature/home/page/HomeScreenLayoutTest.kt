package com.yonababy.app.feature.home.page

import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.yonababy.app.R
import com.yonababy.app.feature.daily.model.DailyItem
import com.yonababy.app.feature.guide.model.GuideCard
import com.yonababy.app.feature.home.state.HomeDash
import com.yonababy.app.feature.pregnancy.model.PregnancySnapshot
import com.yonababy.app.feature.pregnancy.model.WeekContent
import com.yonababy.app.state.UiState
import com.yonababy.app.ui.AppBottomBar
import com.yonababy.app.ui.MainTab
import com.yonababy.app.ui.YonababyTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.io.File

class HomeScreenLayoutTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val opened = mutableListOf<String>()
    private fun text(id: Int, vararg args: Any) = compose.activity.getString(id, *args)

    private val active = UiState(
        userId = "u",
        pregnancy = PregnancySnapshot("2026-09-03", "2027-06-10", 14, 1, null, daysRemaining = 181, trimester = 2),
        homeNote = "not",
        homeArticle = WeekContent("", "Örnek haftalık özet metni burada en fazla iki satır görünür ve sonrası üç nokta ile kısalır.", "", "", "", emptyList()),
        dailyItem = DailyItem("d", "Örnek günlük öneri başlığı", "", "", "", "", emptyList()),
    )

    @Test
    fun heroShowsStoredPregnancyAndOpensTheWeek() {
        show(active, 411, 1f)
        compose.onNodeWithText(text(R.string.home_percent, 35)).assertExists()
        compose.onNodeWithText(text(R.string.home_progress_note)).assertExists()
        capture("home-411")
        compose.onNodeWithText(text(R.string.home_journey_title)).performClick()
        assertEquals(listOf("week"), opened)
        scrollTo(text(R.string.home_menu_names))
        capture("home-411-end")
    }

    @Test
    fun narrowScreenWithLargeTextKeepsEveryAction() {
        show(active, 320, 1.5f)
        capture("home-320-large")
        for (id in listOf(R.string.prenatal_home, R.string.home_health, R.string.hospital_bag_title, R.string.spiritual_journey_label)) {
            scrollTo(text(id))
            compose.onNodeWithText(text(id)).assertIsDisplayed()
        }
        capture("home-320-large-actions")
        scrollTo(text(R.string.home_menu_names))
        capture("home-320-large-end")
    }

    @Test
    fun bornPregnancyHidesTheHeroAndWeeklyCard() {
        show(active.copy(pregnancy = active.pregnancy?.copy(status = "born", birthDate = "2026-12-01")), 360, 1f)
        compose.onNodeWithText(text(R.string.home_progress_label)).assertDoesNotExist()
        compose.onNodeWithText(text(R.string.home_weekly_title)).assertDoesNotExist()
        capture("home-born")
    }

    private fun scrollTo(label: String) {
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText(label))
    }

    private fun show(state: UiState, width: Int, fontScale: Float) {
        val cards = listOf("tahlil", "beslenme", "anne").map {
            GuideCard(it, "Gebelikte örnek $it yazısı neden önemlidir?", categorySlug = it, readingMinutes = 3)
        }
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                YonababyTheme {
                    Column(Modifier.width(width.dp).testTag("page")) {
                        Box(Modifier.weight(1f)) { Screen(state, cards) }
                        AppBottomBar(MainTab.Home) {}
                    }
                }
            }
        }
        compose.waitForIdle()
    }

    private fun capture(name: String) {
        val folder = compose.activity.getExternalFilesDir(null)
        File(folder, "$name.png").outputStream().use {
            compose.onNodeWithTag("page").captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }

    @androidx.compose.runtime.Composable
    private fun Screen(state: UiState, cards: List<GuideCard>) = HomeScreen(
        state, HomeDash(unread = 2),
        onOpenWeek = {}, onEditDate = {}, onRegister = {}, onAskClose = {}, onClose = {}, onCancelClose = {}, onRelease = {},
        onSpirit = {}, onBirth = {}, onSpiritDaily = {}, onSpiritPrayers = {}, onJournal = {}, onOpenJournal = {}, onOpenLatest = {},
        onSpiritItem = {}, onRetryDevelopment = {}, onNotifications = {}, onBabyName = {}, onForum = {}, onDaily = {},
        onOpenDailyList = {}, onRetryDaily = {}, onRetryJournal = {}, onRetrySpirit = {}, onRetryBirth = {}, onCorrectBirth = {},
        onUndoBirth = {}, onOpenStory = {}, onProfile = {}, onReminders = {}, onOpenReading = {},
        onBabyDevelop = { opened += "week" }, onHospitalBag = {}, onPrenatal = {}, guideCards = cards,
    )
}
