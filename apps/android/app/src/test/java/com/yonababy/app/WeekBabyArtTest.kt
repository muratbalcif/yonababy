package com.yonababy.app

import com.yonababy.app.feature.pregnancy.weekBabyAsset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WeekBabyArtTest {
    @Test
    fun developmentDrawingsCoverWeeksTwoThroughFortyOne() {
        assertNull(weekBabyAsset(0))
        assertNull(weekBabyAsset(1))
        assertEquals("week_baby_2", weekBabyAsset(2))
        assertEquals("week_baby_35", weekBabyAsset(35))
        assertEquals("week_baby_41", weekBabyAsset(41))
        assertNull(weekBabyAsset(42))
    }
}
