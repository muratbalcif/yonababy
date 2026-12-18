package com.yonababy.app

import com.yonababy.app.feature.babyname.model.babyNamePageSize
import com.yonababy.app.feature.babyname.model.BabyNameCard
import com.yonababy.app.feature.babyname.model.ownBabyName
import com.yonababy.app.feature.babyname.model.toggleBabyTrait
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BabyNameRulesTest {
    @Test
    fun atMostThreeTraitsCanBeSelected() {
        assertEquals(listOf("strong"), toggleBabyTrait(emptyList(), "strong"))
        assertEquals(listOf("strong", "brave", "wise"), toggleBabyTrait(listOf("strong", "brave"), "wise"))
        assertNull(toggleBabyTrait(listOf("strong", "brave", "wise"), "free"))
        assertEquals(listOf("brave", "wise"), toggleBabyTrait(listOf("strong", "brave", "wise"), "strong"))
    }

    @Test
    fun firstPageAsksForTwentyNames() {
        assertEquals(20, babyNamePageSize)
    }

    @Test
    fun ownNameIsOfferedOnlyWhenItIsValidAndNotListed() {
        val listed = listOf(BabyNameCard("1", "Işıl", "female", null, null, emptyList(), false))
        assertEquals("Ayla Su", ownBabyName("  Ayla  Su ", listed))
        assertNull(ownBabyName("ışıl", listed))
        assertNull(ownBabyName("A", listed))
        assertNull(ownBabyName("Ada1", listed))
    }
}
