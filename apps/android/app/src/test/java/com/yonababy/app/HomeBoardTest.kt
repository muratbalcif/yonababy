package com.yonababy.app

import com.yonababy.app.feature.home.model.daysUntil
import com.yonababy.app.feature.home.model.homeBoard
import com.yonababy.app.feature.home.model.homeDevelopmentFailed
import com.yonababy.app.feature.home.model.homeGreeting
import com.yonababy.app.feature.home.model.homeShowsCard
import com.yonababy.app.feature.home.model.homeHello
import com.yonababy.app.feature.daily.model.DailyItem
import com.yonababy.app.feature.home.model.homeJournalLine
import com.yonababy.app.feature.home.model.homeKindness
import com.yonababy.app.feature.home.model.homeMonth
import com.yonababy.app.feature.home.model.homeSpiritArabic
import com.yonababy.app.feature.home.model.homeSpiritKind
import com.yonababy.app.feature.home.model.homeSpiritPick
import com.yonababy.app.feature.home.model.homeSpiritPreview
import com.yonababy.app.feature.home.model.homeUnreadBadge
import com.yonababy.app.feature.home.model.homeWeekLine
import com.yonababy.app.feature.pregnancy.model.formatDueCompact
import com.yonababy.app.feature.home.model.homeActionColumns
import com.yonababy.app.feature.home.model.homeWeekSpan
import com.yonababy.app.feature.home.model.showBirthOnHome
import com.yonababy.app.feature.journal.model.JournalEntry
import com.yonababy.app.feature.pregnancy.model.PregnancySnapshot
import com.yonababy.app.feature.spirit.model.QuranVerse
import com.yonababy.app.feature.spirit.model.SpiritItem
import com.yonababy.app.feature.spirit.model.SpiritJourney
import com.yonababy.app.feature.reminder.model.ReminderPlan
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

class HomeBoardTest {
    private fun reading(id: String, title: String, summary: String, body: String) = DailyItem(
        id,
        title,
        summary,
        body,
        "care",
        "2026-10-11",
        emptyList(),
    )

    private val zone = ZoneId.of("Europe/Istanbul")
    private val now = ZonedDateTime.of(2026, 10, 4, 9, 0, 0, 0, zone)

    @Test
    fun homeKeepsTheFiveCardsAndDropsTheRest() {
        listOf("pregnancy", "development", "spirit", "journal", "birth", "name").forEach {
            assertEquals(true, homeShowsCard(it))
        }
        listOf("ritual", "appointment", "task", "community", "personalized").forEach {
            assertEquals(false, homeShowsCard(it))
        }
    }

    @Test
    fun greetingFollowsTheHour() {
        assertEquals("Günaydın", homeGreeting(8))
        assertEquals("İyi günler", homeGreeting(14))
        assertEquals("İyi akşamlar", homeGreeting(19))
        assertEquals("İyi geceler", homeGreeting(23))
    }

    @Test
    fun monthUsesRecordedDays() {
        assertEquals(1, homeMonth(0))
        assertEquals(6, homeMonth(154))
        assertNull(homeMonth(null))
    }

    @Test
    fun boardSplitsRitualsVisitsAndTasks() {
        val board = homeBoard(
            listOf(
                plan("water", "Su", "daily"),
                plan("walk", "Yürüyüş", "daily"),
                plan("ultrasound", "Detaylı ultrason", "once", onceDate = "2026-10-09", time = "16:30"),
                plan("custom", "Hastane çantası", "once", onceDate = "2026-10-06", time = "10:00"),
                plan("custom", "Uzak iş", "once", onceDate = "2026-12-01", time = "10:00"),
            ),
            now,
        )
        assertEquals(listOf("Su", "Yürüyüş"), board.rituals.map { it.title })
        assertEquals("Detaylı ultrason", board.visit?.plan?.title)
        assertEquals("2026-10-09", board.visit?.slot?.date)
        assertEquals(listOf("Hastane çantası"), board.tasks.map { it.plan.title })
        assertEquals(5, daysUntil(LocalDate.of(2026, 10, 4), "2026-10-09"))
    }

    @Test
    fun greetingUsesANameWhenOneExists() {
        assertEquals("Günaydın, Ayşe", homeHello("Günaydın", "Ayşe"))
        assertEquals("Günaydın", homeHello("Günaydın", null))
        assertEquals("Günaydın", homeHello("Günaydın", "Misafir"))
        assertEquals("Günaydın", homeHello("Günaydın", "  "))
    }

    @Test
    fun kindnessSkipsTheFeaturedReadingAndBlankText() {
        val featured = reading("today", "Bugün", "Kısa not", "")
        val other = reading("walk", "Kısa yürüyüş", "", "Yayımlanmış bir mola notu")
        val blank = reading("empty", "Boş", "", "")
        assertEquals("walk", homeKindness(listOf(featured, other), "today")?.id)
        assertNull(homeKindness(listOf(featured, blank), "today"))
        assertEquals("walk", homeKindness(listOf(other), null)?.id)
    }

    @Test
    fun weekLineUsesTheRecordedWeekAndKeepsTheDueDate() {
        val profile = PregnancySnapshot("2026-08-18", "2027-05-20", 7, 5, null, trimester = 1)
        assertEquals("7 hafta + 5 gün", homeWeekLine(profile.week, profile.day))
        assertEquals("12. hafta", homeWeekLine(12, 0))
        assertEquals("2027-05-20", profile.dueDate)
        assertEquals(null, homeWeekLine(null, 3))
        val early = homeWeekSpan(16)
        assertEquals(0.4f, early.progress)
        assertEquals(24, early.left)
        val late = homeWeekSpan(41)
        assertEquals(1f, late.progress)
        assertEquals(0, late.left)
        assertEquals("10 Aralık", formatDueCompact("2026-12-10", 2026))
        assertEquals("20 Mayıs 2027", formatDueCompact("2027-05-20", 2026))
        assertNull(homeUnreadBadge(0))
        assertNull(homeUnreadBadge(-1))
        assertEquals("3", homeUnreadBadge(3))
        assertEquals("9", homeUnreadBadge(9))
        assertEquals("9+", homeUnreadBadge(10))
    }

    @Test
    fun developmentFailureIsSeparateFromAMissingNote() {
        assertEquals(true, homeDevelopmentFailed("Bağlantı yok. Bu haftanın notu için bağlantı gerekir."))
        assertEquals(true, homeDevelopmentFailed("Gelişim notu alınamadı."))
        assertEquals(false, homeDevelopmentFailed("Bu hafta için yayımlanmış bir gelişim notu yok. Kaynağı olmayan metin gösterilmez."))
    }

    @Test
    fun journalPreviewUsesTheShortLine() {
        val entry = journal("Son satır", "Çok uzun bir gövde burada durmaz.")
        assertEquals("Son satır", homeJournalLine(entry))
        assertEquals("Kısa not", homeJournalLine(journal("", "Kısa not")))
        assertEquals(null, homeJournalLine(journal("", "  ")))
        assertEquals(null, homeJournalLine(null))
    }

    @Test
    fun spiritCardUsesThePrayerMeaning() {
        val verse = QuranVerse("94:5", 94, 5, "İnşirah", "فَإِنَّ مَعَ الْعُسْرِ", "Zorlukla beraber kolaylık vardır.", "Meal", "quran")
        val prayer = spirit("dua", "Kısa özet", null).copy(
            body = "Allah'ım, bu günü hayırla aç.",
            arabicText = "اللَّهُمَّ",
        )
        val journey = SpiritJourney("2026-10-06", 7, null, prayer, spirit("ayet", "İnşirah", verse), null, null, "", null)
        val picked = homeSpiritPick(journey)
        assertEquals("dua", picked?.type)
        assertEquals("Bir Dua", homeSpiritKind(picked!!))
        assertEquals("اللَّهُمَّ", homeSpiritArabic(picked))
        assertEquals("Allah'ım, bu günü hayırla aç.", homeSpiritPreview(picked))
        val verseOnly = homeSpiritPick(SpiritJourney("2026-10-06", 7, null, null, spirit("ayet", "İnşirah", verse), null, null, "", null))
        assertEquals("ayet", verseOnly?.type)
        assertEquals("Zorlukla beraber kolaylık vardır.", homeSpiritPreview(verseOnly!!))
        assertEquals("Bir Zikir", homeSpiritKind(spirit("zikir", "Kısa zikir", null)))
        assertEquals(null, homeSpiritPick(SpiritJourney("2026-10-06", 7, null, null, null, null, null, "", null)))
    }

    @Test
    fun birthCardFollowsTheThirdTrimesterAndPublishedStops() {
        assertEquals(false, showBirthOnHome(true, 1, true))
        assertEquals(false, showBirthOnHome(true, 2, true))
        assertEquals(false, showBirthOnHome(true, 3, false))
        assertEquals(false, showBirthOnHome(false, 3, true))
        assertEquals(true, showBirthOnHome(true, 3, true))
    }

    private fun journal(preview: String, body: String) = JournalEntry(
        "id",
        null,
        "başlık",
        body,
        preview,
        "2026-10-06",
        7,
        5,
        null,
        "note",
        "",
        "",
    )

    private fun spirit(type: String, summary: String, verse: QuranVerse?) = SpiritItem(
        id = type,
        type = type,
        title = summary,
        summary = summary,
        body = summary,
        sources = emptyList(),
        quranVerse = verse,
    )

    private fun plan(
        type: String,
        title: String,
        recurrence: String,
        onceDate: String? = null,
        time: String = "09:00",
    ) = ReminderPlan(
        id = title,
        title = title,
        description = null,
        type = type,
        time = time,
        recurrenceType = recurrence,
        recurrenceDays = emptyList(),
        onceDate = onceDate,
        startDate = null,
        endDate = null,
        isEnabled = true,
    )

    @Test
    fun quickActionsFallToTwoColumnsWhenTextWouldNotFit() {
        assertEquals(4, homeActionColumns(379f, 1f, 4))
        assertEquals(4, homeActionColumns(328f, 1f, 4))
        assertEquals(2, homeActionColumns(288f, 1.5f, 4))
        assertEquals(3, homeActionColumns(288f, 1f, 3))
    }
}
