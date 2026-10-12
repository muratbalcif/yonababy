package com.yonababy.app.feature.guide.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GuideReadingTest {
    @Test
    fun titleHeadingIsShownOnce() {
        val body = """
            ## İlk gebelik izleminde neler olur?

            İlk görüşme bütüncül bir değerlendirmedir.

            ## Kontrolde neler konuşulabilir?

            Boy ve kilo ölçülebilir.
        """.trimIndent()
        val blocks = guideBlocks("İlk gebelik izleminde neler olur?", body)
        assertTrue(blocks.none { it is GuideBlock.Heading && (it as GuideBlock.Heading).text.contains("İlk gebelik") })
        assertEquals("Kontrolde neler konuşulabilir?", (blocks[1] as GuideBlock.Heading).text)
        assertEquals("İlk görüşme bütüncül bir değerlendirmedir.", (blocks[0] as GuideBlock.Paragraph).text)
    }

    @Test
    fun differentHeadingStays() {
        val blocks = guideBlocks("Başka başlık", "## Zaman\n\nİkinci izlem 18 ile 24. haftadadır.")
        assertEquals(2, (blocks[0] as GuideBlock.Heading).level)
        assertEquals("Zaman", (blocks[0] as GuideBlock.Heading).text)
    }

    @Test
    fun dateUsesTurkishMonth() {
        assertEquals("12 Ekim 2026", guidePublishedLabel("2026-10-12"))
        assertEquals("12 Ekim 2026", guidePublishedLabel("2026-10-12T08:30:00Z"))
        assertNull(guidePublishedLabel(null))
        assertNull(guidePublishedLabel("2026-13-01"))
    }

    @Test
    fun listsAndCalloutKeepRealHeadings() {
        val body = """
            ## Bilmen gerekenler

            İlk izlem ilk 14 haftada ele alınır.

            ## Doktoruna sorabileceğin sorular

            - Eski tetkiklerini götür.
            - İlaç listesini yanında bulundur.

            1. Randevu tarihini sor.
            2. Raporu sakla.

            > Kısa bir not
        """.trimIndent()
        val blocks = guideBlocks("Yazı", body)
        assertTrue(blocks[0] is GuideBlock.Callout)
        assertEquals("İlk izlem ilk 14 haftada ele alınır.", (blocks[0] as GuideBlock.Callout).text)
        assertEquals("Doktoruna sorabileceğin sorular", (blocks[1] as GuideBlock.Heading).text)
        assertEquals(listOf("Eski tetkiklerini götür.", "İlaç listesini yanında bulundur."), (blocks[2] as GuideBlock.Bullets).items)
        assertEquals(listOf("Randevu tarihini sor.", "Raporu sakla."), (blocks[3] as GuideBlock.Numbers).items)
        assertEquals("Kısa bir not", (blocks[4] as GuideBlock.Callout).text)
    }

    @Test
    fun disclaimerLeavesTheBodyOnce() {
        val body = "Metin durur.\n\nBu yazı genel bilgilendirme amaçlıdır; kişisel muayene, tanı veya tedavinin yerine geçmez."
        val blocks = guideBlocks("Yazı", body)
        assertEquals(1, blocks.size)
        assertFalse((blocks[0] as GuideBlock.Paragraph).text.contains("yerine geçmez"))
    }

    @Test
    fun longNoticeStaysInTheArticle() {
        val body = "## Genel bilgilendirme\n\nBu yazı genel bilgilendirmedir. Tanı koymaz ve acil belirti için 112’yi arayın. Rehber her gebenin kendi koşullarında değerlendirilmesi gerektiğini belirtir."
        val blocks = guideBlocks("Yazı", body)
        assertTrue(blocks.any { it is GuideBlock.Heading })
        assertTrue(blocks.any { it is GuideBlock.Paragraph && (it as GuideBlock.Paragraph).text.contains("112") })
    }

    @Test
    fun htmlTagsAreNotShown() {
        val blocks = guideBlocks("Yazı", "<h2>Kontrol</h2><p>Merhaba <strong>anne</strong> ve <a href=\"https://example.com/rehber\">rehber</a>.</p>")
        assertEquals("Kontrol", (blocks[0] as GuideBlock.Heading).text)
        val paragraph = (blocks[1] as GuideBlock.Paragraph).text
        assertFalse(paragraph.contains("<"))
        val pieces = guidePieces(paragraph)
        assertTrue(pieces.any { it.bold && it.text == "anne" })
        assertTrue(pieces.any { it.url == "https://example.com/rehber" && it.text == "rehber" })
    }

    @Test
    fun sourceFieldsStayEmptyWhenMissing() {
        assertNull(guidePageRange(0, 0))
        assertNull(guidePageRange(8, 3))
        assertEquals(1..13, guidePageRange(1, 13))
        assertNull(guideHttpUrl("not-a-url"))
        assertEquals("https://example.com/a", guideHttpUrl(" https://example.com/a "))
    }
}
