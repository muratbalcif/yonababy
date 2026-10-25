package com.yonababy.app

import com.yonababy.app.feature.pregnancy.model.WeekFruit
import org.junit.Assert.*
import org.junit.Test

class WeekFruitTest {
    @Test fun usesTheProvidedWeeksWithoutFillingGaps() {
        assertEquals(listOf(4,5,6,7,8,9,10,11,12,13,14,15,16,17,19,20,22,23,24,35,36,40),
            (0..41).filter { WeekFruit.forWeek(it) != null })
    }
    @Test fun usesTheFirstNamedAlternativeAndDistinctAssets() {
        assertEquals("Haşhaş tohumu", WeekFruit.forWeek(4)?.name)
        assertEquals("Yaban mersini", WeekFruit.forWeek(7)?.name)
        assertEquals("Misket limonu", WeekFruit.forWeek(12)?.name)
        assertEquals("Nar", WeekFruit.forWeek(17)?.name)
        val fruit = (0..41).mapNotNull { WeekFruit.forWeek(it) }
        assertEquals(22, fruit.map { it.assetName }.toSet().size)
    }
    @Test fun selectionNeverReusesAnotherWeeksFruit() {
        assertEquals("Avokado", WeekFruit.forWeek(16)?.name)
        assertNull(WeekFruit.forWeek(18))
        assertEquals("Mango", WeekFruit.forWeek(19)?.name)
        assertEquals("Karpuz", WeekFruit.forWeek(40)?.name)
        assertNull(WeekFruit.forWeek(-1))
        assertNull(WeekFruit.forWeek(42))
    }
}
