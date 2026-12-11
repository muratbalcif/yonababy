package com.yonababy.app

import com.yonababy.app.feature.spirit.model.SpiritSource
import com.yonababy.app.feature.spirit.model.publishedSpiritText
import com.yonababy.app.feature.spirit.model.SpiritItem
import com.yonababy.app.feature.spirit.model.spiritItemOrNull
import com.yonababy.app.feature.spirit.model.spiritShareText
import com.yonababy.app.feature.spirit.model.spiritFavoriteMessage
import com.yonababy.app.feature.spirit.model.spiritLibrary
import com.yonababy.app.feature.spirit.model.previewSpiritText
import com.yonababy.app.feature.spirit.model.spiritCalmNotice
import com.yonababy.app.feature.spirit.model.journeyDoneCount
import com.yonababy.app.feature.spirit.model.journeyFinished
import com.yonababy.app.feature.spirit.model.journeyStepKinds
import com.yonababy.app.feature.spirit.model.spiritHomeMoments
import com.yonababy.app.feature.spirit.model.spiritArabicPreview
import com.yonababy.app.feature.spirit.model.spiritMoments
import com.yonababy.app.feature.spirit.model.spiritOfferItems
import com.yonababy.app.feature.spirit.model.QuranVerse
import com.yonababy.app.feature.spirit.model.spiritCardArabic
import com.yonababy.app.feature.spirit.model.spiritCardPreview
import com.yonababy.app.feature.spirit.model.spiritQuranReference
import com.yonababy.app.feature.spirit.model.spiritVerseMissing
import com.yonababy.app.feature.spirit.model.spiritVerseReference
import com.yonababy.app.feature.spirit.model.spiritVerseUnavailable
import com.yonababy.app.feature.spirit.model.spiritWeekPill
import com.yonababy.app.feature.spirit.model.SpiritJourney
import com.yonababy.app.feature.spirit.model.spiritOfferRoute
import com.yonababy.app.feature.spirit.model.spiritWeekBoard
import com.yonababy.app.feature.spirit.model.spiritLoadMessage
import com.yonababy.app.feature.spirit.model.birthHasContent
import com.yonababy.app.feature.spirit.model.birthPreparationEmpty
import com.yonababy.app.feature.spirit.model.birthPreparationError
import com.yonababy.app.feature.spirit.model.birthVerse
import com.yonababy.app.feature.spirit.model.replaceSpiritMoment
import com.yonababy.app.feature.spirit.model.spiritRefreshBusy
import com.yonababy.app.feature.spirit.model.spiritRefreshExclude
import com.yonababy.app.feature.spirit.model.spiritRefreshRole
import com.yonababy.app.feature.spirit.model.unpublishedSpirit
import com.yonababy.app.session.parseJourneyDone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SpiritLibraryTest {
    @Test
    fun offlineSpiritLoadKeepsTheServerMessageWhenTheStatusIsKnown() {
        assertEquals(
            "Bağlantı kurulamadı. Daha önce görüntülediğin içerikler kullanılabilir.",
            spiritLoadMessage(null, "detay"),
        )
        assertEquals("Katalog yok.", spiritLoadMessage(404, "Katalog yok."))
        assertEquals("Bağlantı yok. Favori kaydedilemedi.", spiritFavoriteMessage(null, null))
    }

    @Test
    fun closedPreferenceShowsNoSpiritualSections() {
        val library = spiritLibrary(false)
        assertTrue(library.closed)
        assertTrue(library.hub.isEmpty())
        assertTrue(library.categories.isEmpty())
        assertEquals("Manevi içerikler kapalı.", library.note)
    }

    @Test
    fun openLibraryNamesScreensWithoutAPublishedBody() {
        val library = spiritLibrary(true)
        assertEquals(
            listOf("Haftanın duası", "İlham verici yazı", "Kur'an'dan bir ayet", "Günün zikri"),
            library.hub.map { it.title },
        )
        assertTrue(library.categories.isEmpty())
        assertEquals(unpublishedSpirit, library.note)
        library.hub.forEach { assertNull(publishedSpiritText(it.id)) }
    }

    @Test
    fun weekBoardPrefersThePregnancyRangeThenGeneralItems() {
        val source = SpiritSource("Kaynak", "https://example.com/kaynak", null)
        val week = SpiritItem("1", "dua", "Haftalık", "", "Metin", listOf(source), weekStart = 20, weekEnd = 22)
        val other = SpiritItem("2", "dua", "Başka hafta", "", "Metin", listOf(source), weekStart = 4, weekEnd = 6)
        val general = SpiritItem("3", "editorial", "Genel", "", "Metin", listOf(source))
        val matched = spiritWeekBoard(listOf(week, other, general), 21)
        assertTrue(matched.matched)
        assertEquals(listOf("1"), matched.items.map { it.id })
        val fallback = spiritWeekBoard(listOf(other, general), 21)
        assertTrue(!fallback.matched)
        assertEquals(listOf("3"), fallback.items.map { it.id })
    }

    @Test
    fun offerUsesGeneralItemsWhenTheWeekMatchHasAnotherType() {
        val source = SpiritSource("Kaynak", "https://example.com/kaynak", null)
        val weekDua = SpiritItem("1", "dua", "Haftalık dua", "", "Metin", listOf(source), weekStart = 7, weekEnd = 7)
        val generalVerse = SpiritItem("2", "ayet", "Genel ayet", "", "Metin", listOf(source))
        assertEquals(listOf("1"), spiritOfferItems(listOf(weekDua, generalVerse), 7, "dua").map { it.id })
        assertEquals(listOf("2"), spiritOfferItems(listOf(weekDua, generalVerse), 7, "ayet").map { it.id })
        assertEquals("item:1", spiritOfferRoute("dua", listOf(weekDua)))
        assertEquals("place:verse", spiritOfferRoute("verse", listOf(generalVerse, generalVerse.copy(id = "4"))))
        assertEquals("dhikr", spiritOfferRoute("dhikr", emptyList()))
    }

    @Test
    fun spiritItemRequiresAKnownTypeAndASource() {
        val source = SpiritSource("Kur'an", "https://quran.com/94/5", "Quran.com")
        assertEquals("ayet", spiritItemOrNull("1", "ayet", "İnşirah", "", "metin", listOf(source))?.type)
        assertNull(spiritItemOrNull("1", "week_development", "Not", "", "metin", listOf(source)))
        assertNull(spiritItemOrNull("1", "ayet", "İnşirah", "", "metin", listOf(SpiritSource(" ", null, null))))
        assertNull(spiritItemOrNull("1", "draft", "İnşirah", "", "metin", listOf(source)))
    }

    @Test
    fun shareTextKeepsTheMealSourceAndTheCitation() {
        val item = SpiritItem(
            "1",
            "ayet",
            "İnşirah",
            "",
            "Meal metni",
            listOf(SpiritSource("Kur'an", "https://quran.com/94/5", "Quran.com")),
            arabicText = "بِسْمِ",
            mealSource = "Diyanet İşleri Başkanlığı meali",
            surahName = "İnşirah",
            ayahNumber = 5,
        )
        val shared = spiritShareText(item)
        assertTrue(shared.contains("Meal kaynağı: Diyanet İşleri Başkanlığı meali"))
        assertTrue(shared.contains("https://quran.com/94/5"))
        assertTrue(shared.contains("tek yorum değildir"))
    }

    @Test
    fun previewKeepsAShortTextAndCutsOnAWordOrSentence() {
        assertEquals("Kısa dua", previewSpiritText("Kısa dua"))
        val sentence = "Rabbim, bana ve bebeğime sağlık nasip et. Bu cümle sınırın içinde kalır ve devamındaki kelimeler görünmez."
        assertEquals("Rabbim, bana ve bebeğime sağlık nasip et.", previewSpiritText(sentence, 48))
        val words = "Bugün kendime ve bebeğime sakin bir alan açıyorum burada"
        assertEquals("Bugün kendime ve…", previewSpiritText(words, 20))
        assertEquals("7. Hafta · 3. Gün", spiritWeekPill(7, 3))
        assertNull(spiritWeekPill(null, 3))
        assertEquals("Daha sonra tekrar bak.", spiritCalmNotice("Network request failed"))
    }

    @Test
    fun momentsFollowTheJourneyRolesAndSkipAMissingIntention() {
        val source = SpiritSource("Kaynak", "https://example.com/kaynak", null)
        val intention = SpiritItem("i", "editorial", "Niyet", "", "Kendime alan açıyorum.", listOf(source))
        val prayer = SpiritItem("p", "dua", "Dua", "", "Rabbim sağlık nasip et.", listOf(source))
        val verse = SpiritItem("v", "ayet", "Ayet", "", "Her zorlukla birlikte bir kolaylık vardır.", listOf(source), surahName = "İnşirah", surahNumber = 94, ayahNumber = 6)
        val journey = SpiritJourney("2026-10-06", 7, intention, prayer, verse, null, null, "Not", null)
        assertEquals(listOf("intention", "prayer", "verse"), spiritMoments(journey).map { it.kind })
        assertEquals(listOf("prayer", "verse"), spiritMoments(journey.copy(intention = null)).map { it.kind })
        assertEquals("İnşirah, 94/6", spiritVerseReference(verse))
        val dhikr = SpiritItem("d", "zikir", "Zikir", "", "Subhanallah", listOf(source))
        assertEquals(listOf("intention", "verse", "prayer", "dhikr"), spiritHomeMoments(journey.copy(dhikr = dhikr)).map { it.first })
        assertNull(spiritHomeMoments(journey.copy(intention = null)).first().second)
    }

    @Test
    fun longArabicIsCutOnlyBetweenWords() {
        val source = SpiritSource("Kur'an", "https://quran.com/94/5", null)
        val words = List(40) { "مَعَ الْعُسْرِ" }.joinToString(" ")
        val item = SpiritItem("v", "ayet", "Ayet", "", "Meal", listOf(source), arabicText = words)
        val shown = spiritArabicPreview(item)!!
        assertTrue(shown.endsWith("…") && shown.length <= 81)
        assertTrue(words.startsWith(shown.dropLast(1) + " "))
    }

    @Test
    fun quranVersePreviewShowsArabicAndTranslationWithoutCuttingTheWord() {
        val source = SpiritSource("Kur'an", "https://quran.com/94/5", "Quran Foundation")
        val verse = QuranVerse("94:5", 94, 5, "İnşirah", "فَإِنَّ مَعَ الْعُسْرِ يُسْرًا", "Şüphesiz güçlükle beraber bir kolaylık vardır.", "Elmalılı", "quran-foundation")
        val item = SpiritItem("v", "ayet", "Bir Ayet", "", "Kısa not", listOf(source), quranVerse = verse)
        val missing = SpiritItem("m", "ayet", "Bir Ayet", "", "", listOf(source))
        assertEquals(verse.arabicText, spiritCardArabic(item))
        assertEquals(verse.translationText, spiritCardPreview(item))
        assertEquals("İnşirah Suresi · 5. Ayet", spiritQuranReference(verse.chapterName, verse.verseNumber))
        assertTrue(spiritVerseUnavailable(missing))
        assertEquals("Bu içerik şu anda görüntülenemiyor.", spiritVerseMissing)
        assertTrue(!spiritVerseUnavailable(item))
    }

    @Test
    fun birthPreparationShowsOnlyTheFourPublishedStops() {
        val source = SpiritSource("Kaynak", "https://example.com/kaynak", null)
        val prayer = SpiritItem("p", "dua", "Bir Dua", "Kısa dua", "Metin", listOf(source))
        val verse = SpiritItem("v", "ayet", "Bir Ayet", "", "Meal", listOf(source), arabicText = "بِسْمِ", surahName = "İnşirah", ayahNumber = 5)
        val reflection = SpiritItem("r", "editorial", "Yazı", "", "Metin", listOf(source))
        val empty = SpiritJourney("", null, null, null, reflection, null, null, "", null)
        val ready = empty.copy(prayer = prayer, reading = verse, dhikr = prayer.copy(id = "z", type = "zikir"), intention = prayer.copy(id = "n", type = "editorial"))
        assertEquals(false, birthHasContent(null))
        assertEquals(false, birthHasContent(empty))
        assertEquals(verse.id, birthVerse(ready)?.id)
        assertEquals(true, birthHasContent(ready))
        assertEquals("Şu anda yayımlanmış bir içerik bulunmuyor.", birthPreparationEmpty)
        assertEquals("İçerik yüklenirken bir sorun oluştu.", birthPreparationError)
    }

    @Test
    fun refreshChangesOnlyTheSelectedCardAndSkipsTheCurrentId() {
        val source = SpiritSource("Kaynak", "https://example.com/kaynak", null)
        val prayer = SpiritItem("p1", "dua", "Dua", "", "Birinci dua", listOf(source))
        val next = prayer.copy(id = "p2", body = "İkinci dua")
        val verse = SpiritItem("v1", "ayet", "Ayet", "", "Meal", listOf(source))
        val journey = SpiritJourney("2026-10-07", 8, null, prayer, verse, null, null, "Not", null)
        val updated = replaceSpiritMoment(journey, "prayer", next)
        assertEquals("p2", updated.prayer?.id)
        assertEquals("v1", updated.reading?.id)
        assertEquals(listOf("p1"), updated.shownPrayer)
        assertNull(updated.shownReading)
        assertEquals("reading", spiritRefreshRole("verse"))
        assertEquals("intention", spiritRefreshRole("intention"))
        assertEquals("reflection", spiritRefreshRole("reflection"))
        assertNull(spiritRefreshRole("dhikr"))
        assertTrue(spiritRefreshBusy(setOf("prayer"), "prayer"))
        assertTrue(!spiritRefreshBusy(setOf("prayer"), "verse"))
        val shown = (1..20).map { "id-$it" }
        val exclude = spiritRefreshExclude("current", shown)
        assertEquals(12, exclude.size)
        assertEquals("current", exclude.last())
        val empty = SpiritJourney("2026-10-09", 20, null, prayer, verse, null, null, "Not", null)
        val intention = SpiritItem("n1", "editorial", "Niyet", "", "Bugünkü niyet", listOf(source))
        val placed = replaceSpiritMoment(empty, "intention", intention)
        assertEquals("n1", placed.intention?.id)
        assertEquals("p1", placed.prayer?.id)
        val nextIntention = intention.copy(id = "n2", body = "Başka niyet")
        val changed = replaceSpiritMoment(placed, "intention", nextIntention)
        assertEquals("n2", changed.intention?.id)
        assertEquals(listOf("n1"), changed.shownIntention)
    }

    @Test
    fun journeyStepsCountOnlyTheStopsThatExist() {
        val source = SpiritSource("Kaynak", "https://example.com/kaynak", null)
        val prayer = SpiritItem("p", "dua", "Dua", "", "Metin", listOf(source))
        val verse = SpiritItem("v", "ayet", "Ayet", "", "Meal", listOf(source))
        val journey = SpiritJourney("2026-10-07", 22, null, prayer, verse, null, null, "Not", null)
        val steps = journeyStepKinds(journey)
        assertEquals(listOf("prayer", "verse", "step"), steps)
        assertEquals(1, journeyDoneCount(steps, setOf("prayer")))
        assertEquals(false, journeyFinished(steps, setOf("prayer")))
        assertEquals(true, journeyFinished(steps, steps.toSet()))
        assertEquals(setOf("prayer", "step"), parseJourneyDone("prayer,nope,step"))
    }
}
