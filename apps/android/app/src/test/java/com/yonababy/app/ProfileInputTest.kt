package com.yonababy.app

import com.yonababy.app.ui.displayNameError
import com.yonababy.app.ui.emailVerificationLabel
import com.yonababy.app.ui.joinProfileName
import com.yonababy.app.ui.pregnancyDateError
import com.yonababy.app.ui.profileNameError
import com.yonababy.app.ui.splitProfileName
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ProfileInputTest {
    @Test
    fun displayNameAllowsABlankValueAndRejectsALongValue() {
        assertNull(displayNameError("  "))
        assertNull(displayNameError("Ayşe"))
        assertEquals(
            "Görünen ad en fazla 80 karakter olabilir.",
            displayNameError("a".repeat(81)),
        )
    }

    @Test
    fun givenAndFamilyNamesShareOneDisplayName() {
        assertEquals("Ayşe" to "Yılmaz", splitProfileName("Ayşe Yılmaz"))
        assertEquals("Ayşe Nur" to "Yılmaz", splitProfileName("Ayşe Nur Yılmaz"))
        assertEquals("" to "", splitProfileName(null))
        assertEquals("Ayşe Yılmaz", joinProfileName(" Ayşe ", " Yılmaz "))
        assertEquals(
            "Ad ve soyad birlikte en fazla 80 karakter olabilir.",
            profileNameError("a".repeat(70), "b".repeat(20)),
        )
        assertNull(emailVerificationLabel(null))
        assertEquals("E-posta doğrulandı.", emailVerificationLabel(true))
    }

    @Test
    fun pregnancyDateRequiresARealCalendarDay() {
        assertNull(pregnancyDateError("2026-03-01"))
        assertEquals("Bu tarih geçerli değil.", pregnancyDateError("2026-02-31"))
        assertEquals("Bu tarih geçerli değil.", pregnancyDateError("01.03.2026"))
    }
}
