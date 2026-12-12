package com.yonababy.app.feature.journal

import android.graphics.Bitmap
import android.graphics.Color
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.yonababy.app.R
import com.yonababy.app.feature.journal.model.JournalEntry
import com.yonababy.app.feature.journal.model.journalMoodLabel
import com.yonababy.app.feature.journal.page.JournalScreen
import com.yonababy.app.feature.journal.presentation.JournalEvent
import com.yonababy.app.feature.journal.state.JournalUi
import com.yonababy.app.ui.YonababyTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.File

class JournalScreenTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val state = mutableStateOf(JournalUi())
    private val events = mutableListOf<JournalEvent>()
    private val first = entry("a", "İlk ultrason", "Kalp atışını ilk kez duyduk. Odadaki herkes sustu, ben ağladım.", "2026-12-10", "happy", "note")
    private val photo = ByteArrayOutputStream().also {
        Bitmap.createBitmap(600, 400, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.MAGENTA) }.compress(Bitmap.CompressFormat.JPEG, 80, it)
    }.toByteArray()

    private fun text(id: Int) = compose.activity.getString(id)

    @Test
    fun listOpensAnEntryAndOffersANewOne() {
        show(411, 1f)
        compose.onNodeWithText(text(R.string.do_not_have_memory_yet)).assertIsDisplayed()
        capture("journal-empty")
        val items = listOf(
            first,
            entry("b", "Bebeğime mektup", "Sevgili bebeğim, bugün senin için bir hırka ördüm.", "2026-12-03", null, "letter"),
            entry("c", "Yorgun", "", "2026-11-20", "tired", "feeling"),
        )
        state.value = JournalUi(items = items, hasMore = true, thumbs = mapOf("a" to photo))
        capture("journal-list")
        compose.onNodeWithText("İlk ultrason").performClick()
        compose.onNodeWithText(text(R.string.add_new_memory)).performClick()
        assertEquals(listOf(JournalEvent.Open(first), JournalEvent.StartCreate), events)
        state.value = JournalUi(items = items, bookPreview = true)
        capture("journal-book")
    }

    @Test
    fun detailKeepsBackEditAndDelete() {
        state.value = JournalUi(selected = first, photos = listOf(photo))
        show(411, 1f)
        capture("journal-detail")
        compose.onNodeWithContentDescription(text(R.string.common_back)).performClick()
        compose.onNodeWithText(text(R.string.common_edit)).performScrollTo().performClick()
        compose.onNodeWithText(text(R.string.common_delete)).performScrollTo().performClick()
        assertEquals(listOf(JournalEvent.BackToList, JournalEvent.StartEdit, JournalEvent.AskDelete), events)
    }

    @Test
    fun narrowEditorWithLargeTextReachesMoodInspirationAndPhoto() {
        state.value = JournalUi(editing = true)
        show(320, 1.5f)
        capture("journal-editor-large")
        val mood = journalMoodLabel("happy")!!
        compose.onNodeWithContentDescription(mood).performScrollTo().performClick().assertIsSelected()
        capture("journal-editor-large-mood")
        compose.onNodeWithText(text(R.string.journal_inspiration_title)).performScrollTo().performClick()
        compose.onNodeWithText(text(R.string.journal_inspiration_insert)).performScrollTo().assertIsDisplayed()
        capture("journal-editor-large-inspiration")
        compose.onNodeWithText(text(R.string.choose_photo_ultrasound)).performScrollTo().performClick()
        assertEquals(listOf(JournalEvent.ChoosePhoto), events)
    }

    @Test
    fun editorFitsANormalScreen() {
        state.value = JournalUi(editing = true, selected = first)
        show(411, 1f)
        capture("journal-editor")
        compose.onNodeWithText(text(R.string.choose_photo_ultrasound)).performScrollTo()
        capture("journal-editor-end")
    }

    private fun entry(id: String, title: String, body: String, date: String, mood: String?, type: String) =
        JournalEntry(id, title, title, body, body, date, 12, 2, mood, type, "", "")

    private fun show(width: Int, fontScale: Float) {
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                YonababyTheme {
                    Box(Modifier.width(width.dp).testTag("page")) {
                        JournalScreen(state.value, guest = true, babyName = null, userId = "u", onBack = {}, onEvent = { events += it })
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
