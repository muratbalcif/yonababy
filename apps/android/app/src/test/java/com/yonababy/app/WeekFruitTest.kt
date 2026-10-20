package com.yonababy.app

import com.yonababy.app.feature.pregnancy.model.WeekFruit
import org.junit.Assert.*
import org.junit.Test

class WeekFruitTest {
    @Test fun coversEveryWeekFromTheFirstComparison() {
        assertEquals((4..41).toList(),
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
    @Test fun missingWeeksKeepTheLastFruitUntilTheNextMapping() {
        assertEquals("Avokado", WeekFruit.forWeek(16)?.name)
        assertEquals("Nar", WeekFruit.forWeek(18)?.name)
        assertEquals("Mango", WeekFruit.forWeek(19)?.name)
        assertEquals("Karpuz", WeekFruit.forWeek(40)?.name)
        for ((week, name) in listOf(21 to "Muz", 25 to "Kavun", 34 to "Kavun", 35 to "Ananas", 37 to "Papaya", 39 to "Papaya", 41 to "Karpuz")) {
            assertEquals(name, WeekFruit.forWeek(week)?.name)
        }
        assertNull(WeekFruit.forWeek(3))
        assertNull(WeekFruit.forWeek(-1))
        assertNull(WeekFruit.forWeek(42))
    }
}
