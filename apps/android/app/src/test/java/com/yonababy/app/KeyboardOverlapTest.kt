package com.yonababy.app

import com.yonababy.app.ui.keyboardOverlap
import org.junit.Assert.assertEquals
import org.junit.Test

class KeyboardOverlapTest {
    @Test
    fun closedKeyboardAddsNothing() {
        assertEquals(0, keyboardOverlap(0, 240))
    }

    @Test
    fun overlapIsThePartAboveTheBar() {
        assertEquals(600, keyboardOverlap(840, 240))
    }

    @Test
    fun barTallerThanTheKeyboardAddsNothing() {
        assertEquals(0, keyboardOverlap(100, 240))
    }
}
