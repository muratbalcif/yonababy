package com.yonababy.app

import com.yonababy.app.feature.pregnancy.model.PregnancySnapshot
import com.yonababy.app.feature.pregnancy.model.WeekContent
import com.yonababy.app.feature.pregnancy.model.WeekFailure
import com.yonababy.app.feature.pregnancy.model.WeekPayload
import com.yonababy.app.feature.pregnancy.model.WeekSizeView
import com.yonababy.app.feature.pregnancy.model.homeCopy
import com.yonababy.app.feature.pregnancy.model.progressPercent
import com.yonababy.app.feature.pregnancy.model.noteCopy
import com.yonababy.app.feature.pregnancy.model.optionalWeightGrams
import com.yonababy.app.feature.pregnancy.model.rememberedWeek
import com.yonababy.app.feature.pregnancy.model.sizeCard
import com.yonababy.app.feature.pregnancy.model.sourceLink
import com.yonababy.app.feature.pregnancy.model.weekParagraphs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WeekPresentationTest {
    @Test
    fun showsComparisonLengthAndWeightFromTheApiSize() {
        val card = sizeCard(page(size(weight = 300.0), timing = "current"))
        assertEquals("Bebeğin bu hafta test-nesne büyüklüğünde.", card?.comparisonLine)
        assertEquals("Yaklaşık boy: 16,5 cm", card?.lengthLine)
        assertEquals("Yaklaşık ağırlık: 300 g", card?.weightLine)
        assertEquals("Ölçüm türü: baş-topuk uzunluğu. Baş-popo uzunluğu değildir.", card?.measurementLine)
    }

    @Test
    fun paragraphsKeepSentencesAndDropABlankNote() {
        assertEquals(
            listOf("İlk cümle. İkinci cümle.", "Yeni paragraf."),
            weekParagraphs("İlk cümle. İkinci cümle.\n\nYeni paragraf."),
        )
        assertEquals(emptyList<String>(), weekParagraphs("  "))
        assertEquals("https://yonababy.com/kaynak", sourceLink(" https://yonababy.com/kaynak "))
        assertNull(sourceLink("nota link"))
    }

    @Test
    fun hidesOnlyTheWeightWhenItIsMissing() {
        val card = sizeCard(page(size(weight = null), timing = "past"))
        assertEquals("Yaklaşık boy: 2,5 cm", card?.lengthLine)
        assertNull(card?.weightLine)
    }

    @Test
    fun hidesTheCardWhenSizeIsNullOrTimingIsUnknown() {
        assertNull(sizeCard(page(null, "current")))
        assertNull(sizeCard(page(size(weight = 300.0), "unknown")))
    }

    @Test
    fun keepsTheNoteMessageIndependentFromTheSizeCard() {
        val failed = page(size(weight = 300.0), "current")
        assertEquals("Bebeğin bu hafta test-nesne büyüklüğünde.", sizeCard(failed)?.comparisonLine)
        assertEquals(
            "Bu hafta için yayımlanmış bir gelişim notu yok. Kaynağı olmayan metin gösterilmez.",
            noteCopy(content = null, failure = null),
        )
        assertEquals(
            "Gelişim notu alınamadı.",
            noteCopy(
                WeekContent("Başlık", "Özet", "Bebek", "Anne", "", listOf(com.yonababy.app.feature.pregnancy.model.WeekSource("Kaynak", null, null))),
                WeekFailure.Error,
            ),
        )
    }

    @Test
    fun reusesALoadedWeekUntilARetryAsksForTheNetwork() {
        val page = page(size(weight = 300.0), timing = "current")
        val held = mapOf(page.week to page)
        assertEquals(page, rememberedWeek(held, page.week, force = false))
        assertNull(rememberedWeek(held, page.week, force = true))
        assertNull(rememberedWeek(held, page.week + 1, force = false))
    }

    @Test
    fun homeCopyUsesTheServerWeekWithoutRecalculatingIt() {
        val copy = homeCopy(PregnancySnapshot("2026-06-16", "2027-03-23", 15, 4, null))
        assertEquals("15. hafta, 4. gün", copy.title)
        assertEquals("Tahmini doğum 23 Mart 2027", copy.note)
        assertEquals("Tarihini eklediğinde", homeCopy(null).title)
    }

    @Test
    fun progressUsesTheServerWeekAndDayOnTheSharedScale() {
        assertEquals(0, progressPercent(0, 0))
        assertEquals(37, progressPercent(15, 4))
        assertEquals(100, progressPercent(41, 6))
    }

    @Test
    fun invalidWeightDropsOnlyTheWeight() {
        assertNull(optionalWeightGrams("lb", 1.0))
        assertNull(optionalWeightGrams("g", 0.0))
        val card = sizeCard(page(size(weight = null), timing = "current"))
        assertEquals("Yaklaşık boy: 2,5 cm", card?.lengthLine)
        assertNull(card?.weightLine)
    }

    private fun page(size: WeekSizeView?, timing: String) = WeekPayload(15, 15, timing, null, size)

    private fun size(weight: Double?) = WeekSizeView(
        comparisonName = "test-nesne",
        lengthCm = if (weight == null) 2.5 else 16.5,
        measurementType = if (weight == null) "crown_rump" else "crown_heel",
        weightGrams = weight,
        imageKey = "test-yok",
        sourceName = "Test ortami kaydi",
    )
}
