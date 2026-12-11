package com.yonababy.app.feature.pregnancy

import androidx.compose.ui.test.onNodeWithContentDescription
import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.yonababy.app.R
import com.yonababy.app.feature.guide.model.GuideCard
import com.yonababy.app.feature.journal.state.WeekMemoryUi
import com.yonababy.app.feature.pregnancy.model.PregnancyUiAction
import com.yonababy.app.feature.pregnancy.model.WeekContent
import com.yonababy.app.feature.pregnancy.model.WeekPayload
import com.yonababy.app.feature.pregnancy.model.WeekSizeView
import com.yonababy.app.feature.pregnancy.page.BabyDevelopmentScreen
import com.yonababy.app.navigation.pregnancyState
import com.yonababy.app.state.UiState
import com.yonababy.app.state.WeekUi
import com.yonababy.app.ui.AppBottomBar
import com.yonababy.app.ui.MainTab
import com.yonababy.app.ui.Route
import com.yonababy.app.ui.YonababyTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.io.File

class BabyDevelopmentScreenTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val week = mutableIntStateOf(14)
    private fun text(id: Int, vararg args: Any) = compose.activity.getString(id, *args)

    @Test
    fun changingTheWeekKeepsTheTabAndOffersTheWayBack() {
        show(411, 1f)
        capture("baby-411")
        compose.onNodeWithText(text(R.string.week_tip_title)).performScrollTo()
        capture("baby-411-rows")
        compose.onNodeWithText(text(R.string.week_tab_mine)).performClick()
        compose.onNodeWithText(text(R.string.week_mother_heading)).performScrollTo()
        capture("baby-411-mother")
        // Hafta şeridi kendi içinde kayar; önce sayfanın başına dönülür.
        compose.onNodeWithContentDescription(text(R.string.common_share)).performScrollTo()
        compose.onNodeWithContentDescription(text(R.string.week_chip, 15)).performScrollTo().performClick()
        compose.waitForIdle()
        assertEquals(15, week.intValue)
        compose.onNodeWithText(text(R.string.baby_world_title)).performScrollTo()
        capture("baby-411-world")
        compose.onNodeWithText(text(R.string.week_tab_mine)).assertIsSelected()
        compose.onNodeWithText(text(R.string.week_return_mine)).performScrollTo()
        capture("baby-411-end")
        compose.onNodeWithText(text(R.string.week_return_mine)).performClick()
        compose.waitForIdle()
        assertEquals(14, week.intValue)
        compose.onNodeWithText(text(R.string.week_return_mine)).assertDoesNotExist()
    }

    @Test
    fun narrowScreenWithLargeTextStillReachesTheEnd() {
        show(320, 1.5f)
        capture("baby-320-large")
        compose.onNodeWithText(text(R.string.week_articles_title)).performScrollTo()
        capture("baby-320-large-end")
    }

    private fun show(width: Int, fontScale: Float) {
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                YonababyTheme {
                    Column(Modifier.width(width.dp).testTag("page")) {
                        Box(Modifier.weight(1f)) {
                            val shown = week.intValue
                            val payload = WeekPayload(
                                shown, 14, "current",
                                WeekContent(
                                    "Başlık", "Örnek özet cümlesi.",
                                    "Örnek beyin cümlesi burada. Örnek kalp cümlesi biraz daha uzun durur ve birkaç satıra yayılarak kısaltmanın nasıl göründüğünü gösterir, ardından devam eder ve biter. Örnek kemik cümlesi. Örnek hareket cümlesi. Örnek duyu cümlesi.",
                                    "Örnek genel cümle. Örnek dinlenme cümlesi. Örnek beslenme cümlesi.", "Örnek ek açıklama.", emptyList(),
                                ),
                                WeekSizeView("Örnek", 8.7, "crown_rump", 43.0, null, "Örnek kaynak"),
                            )
                            val state = pregnancyState(UiState(route = Route.Week(shown), week = WeekUi(shown, loading = false, failure = null, payload = payload)))!!
                            val cards = listOf("anne", "beslenme").map { GuideCard(it, "Örnek $it yazısı başlığı", categorySlug = it, categoryTitleTr = "Kategori", readingMinutes = 4) }
                            BabyDevelopmentScreen(
                                state = state, babyName = null, memories = WeekMemoryUi(), articles = cards,
                                onAction = { action ->
                                    when (action) {
                                        PregnancyUiAction.Next -> week.intValue++
                                        PregnancyUiAction.Previous -> week.intValue--
                                        is PregnancyUiAction.OpenCurrent -> week.intValue = action.week
                                        PregnancyUiAction.Retry -> Unit
                                    }
                                },
                                onEffect = {}, onChooseName = {}, onAddMemory = {}, onOpenMemory = {}, onOpenMemories = {},
                                onRetryMemories = {}, onOpenJournal = {}, onOpenGuide = {}, onSaveGuide = {},
                            )
                        }
                        AppBottomBar(MainTab.Pregnancy) {}
                    }
                }
            }
        }
        compose.waitForIdle()
    }

    private fun capture(name: String) {
        compose.waitForIdle()
        File(compose.activity.getExternalFilesDir(null), "$name.png").outputStream().use {
            compose.onNodeWithTag("page").captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }
}
