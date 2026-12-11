package com.yonababy.app.feature.spirit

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
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.yonababy.app.R
import com.yonababy.app.feature.dhikr.model.DhikrSession
import com.yonababy.app.feature.spirit.model.QuranVerse
import com.yonababy.app.feature.spirit.model.SpiritItem
import com.yonababy.app.feature.spirit.model.SpiritJourney
import com.yonababy.app.feature.spirit.model.SpiritSource
import com.yonababy.app.feature.spirit.page.SpiritScreen
import com.yonababy.app.feature.spirit.presentation.SpiritActions
import com.yonababy.app.feature.spirit.state.SpiritUi
import com.yonababy.app.ui.AppBottomBar
import com.yonababy.app.ui.MainTab
import com.yonababy.app.ui.YonababyTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.io.File

class SpiritScreenTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val refreshed = mutableListOf<String>()
    private val saved = mutableListOf<String>()
    private var counter = 0
    private fun text(id: Int, vararg args: Any) = compose.activity.getString(id, *args)

    @Test
    fun cardsRefreshSaveAndOpenTheirOwnContent() {
        show(411, 1f)
        capture("spirit-411")
        compose.onNodeWithContentDescription(text(R.string.loc_spiritlibrary_duayi_yenile)).performScrollTo().performClick()
        compose.onAllNodesWithContentDescription(text(R.string.common_save)).onFirst().performScrollTo().performClick()
        assertEquals(listOf("prayer"), refreshed)
        assertEquals(listOf("intention-id"), saved)
        compose.onNodeWithText(text(R.string.reading_settings)).performScrollTo()
        capture("spirit-411-end")
        compose.onNodeWithText(text(R.string.dhikr_day)).performScrollTo().performClick()
        assertEquals(1, counter)
        compose.onNodeWithText(text(R.string.loc_spiritjourney_bugunun_ayeti)).performScrollTo().performClick()
        compose.onNodeWithText("Örnek meal metni", substring = true).assertExists()
        capture("spirit-verse")
        compose.onNodeWithContentDescription(text(R.string.reading_settings)).performClick()
        compose.onNodeWithText(text(R.string.loc_spiritpages_koyu)).performClick()
        capture("spirit-reading")
        compose.onNodeWithContentDescription(text(R.string.common_back)).performClick()
        compose.onAllNodesWithText(text(R.string.guide_share)).onFirst().performScrollTo()
        capture("spirit-verse-dark")
    }

    @Test
    fun narrowScreenWithLargeTextReachesTheLibrary() {
        show(320, 1.5f, born = true)
        capture("spirit-320")
        compose.onNodeWithText(text(R.string.loc_spiritjourney_bugunun_duasi)).performScrollTo()
        capture("spirit-320-mid")
        compose.onNodeWithText(text(R.string.reading_settings)).performScrollTo()
        capture("spirit-320-end")
    }

    private fun item(id: String, type: String, body: String, title: String = "Örnek başlık") =
        SpiritItem("$id-id", type, title, "", body, listOf(SpiritSource("Örnek kaynak", null, null)))

    private fun show(width: Int, fontScale: Float, born: Boolean = false) {
        // Harekeli, uzun bir metin: yalnız biçim denenir, örnek başlıkla verilir.
        val arabic = "وَإِذَا سَأَلَكَ عِبَادِي عَنِّي فَإِنِّي قَرِيبٌ أُجِيبُ دَعْوَةَ الدَّاعِ إِذَا دَعَانِ فَلْيَسْتَجِيبُوا لِي وَلْيُؤْمِنُوا بِي لَعَلَّهُمْ يَرْشُدُونَ"
        val verse = item("verse", "ayet", "Örnek meal metni burada durur ve iki satırdan uzun olduğunda kartta kısalır, tamamı okuma ekranında açılır.")
            .copy(quranVerse = QuranVerse("2:186", 2, 186, "Bakara", arabic, "Örnek meal metni burada durur ve iki satırdan uzun olduğunda kartta kısalır, tamamı okuma ekranında açılır.", "Örnek", "quran-foundation"))
        val journey = SpiritJourney(
            "2026-12-11", 14,
            item("intention", "editorial", "Örnek niyet cümlesi burada en fazla üç satır görünür."),
            item("prayer", "dua", "Örnek dua cümlesi kartta kısa durur. İkinci örnek cümle devam eder ve biraz daha uzun olduğu için üçüncü satıra geçer."),
            verse,
            item("reflection", "hadis", "Örnek düşünce metni kartta üç satıra kadar görünür ve sonra kısalır."),
            item("dhikr", "zikir", "Örnek zikir açıklaması.", "Örnek zikir"),
            "", null,
        )
        val actions = object : SpiritActions {
            override fun open(enabled: Boolean, userId: String) = Unit
            override fun reload() = Unit
            override fun openItem(id: String) = Unit
            override fun consumeStart() = Unit
            override fun loadBirth() = Unit
            override fun toggleFavorite(id: String) { saved += id }
            override fun saveBabyNote(body: String) = Unit
            override fun refreshMoment(kind: String) { refreshed += kind }
            override fun markStep(kind: String) = Unit
            override fun selectTheme(slug: String?) = Unit
        }
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                YonababyTheme {
                    Column(Modifier.width(width.dp).testTag("page")) {
                        Box(Modifier.weight(1f)) {
                            SpiritScreen(
                                SpiritUi(journey = journey, favorites = listOf(journey.prayer!!)), actions, true, 14, 1,
                                onBack = {}, onCounter = { counter += 1 }, born = born, unread = 2,
                                session = DhikrSession("Subhanallah", 12, 33, true, 0, false),
                            )
                        }
                        AppBottomBar(MainTab.Content) {}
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
