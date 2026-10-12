package com.yonababy.app.feature.home.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeDiscoveryTest {
    @Test
    fun previewSkipsTextThatRepeatsTheTitle() {
        assertEquals("Kısa bir not", homeDiscoveryPreview("Başlık", "Kısa bir not", "Uzun gövde"))
        assertEquals("Uzun gövde", homeDiscoveryPreview("Başlık", "Başlık", "Uzun gövde"))
        assertEquals("", homeDiscoveryPreview("Başlık", " Başlık ", "Başlık"))
        assertTrue(homeDiscoveryPreview("Başlık", "Bu cümle ekranda iki satırda kesilir ama modelde durur.", "").contains("kesilir"))
    }

    @Test
    fun weekStaysHiddenWhenMissing() {
        assertNull(homeDiscoveryWeek(null))
        assertNull(homeDiscoveryWeek(-1))
        assertEquals(12, homeDiscoveryWeek(12))
        assertEquals(0, homeDiscoveryWeek(0))
    }
}
