package com.yonababy.app

import com.yonababy.app.feature.profile.model.canRequestDeletion
import com.yonababy.app.feature.profile.model.deletionStatusLabel
import com.yonababy.app.feature.profile.model.displayNameError
import com.yonababy.app.feature.profile.model.emailVerificationLabel
import com.yonababy.app.feature.profile.model.joinProfileName
import com.yonababy.app.feature.profile.model.pregnancyDateError
import com.yonababy.app.feature.profile.model.profileNameError
import com.yonababy.app.feature.profile.model.showsSignOut
import com.yonababy.app.feature.profile.model.splitProfileName
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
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
        assertEquals("E-posta henüz doğrulanmamış.", emailVerificationLabel(false))
    }

    @Test
    fun deletionCanBeRequestedOnlyWithoutAnOpenRequest() {
        assertEquals("Silme talebi bekliyor.", deletionStatusLabel("pending"))
        listOf(null, "rejected", "cancelled").forEach { assertTrue(canRequestDeletion(it)) }
        listOf("pending", "in_progress", "completed").forEach { assertFalse(canRequestDeletion(it)) }
    }

    @Test
    fun signOutStaysHiddenUntilTheAccountIsSignedIn() {
        assertFalse(showsSignOut("guest"))
        assertFalse(showsSignOut(null))
        assertFalse(showsSignOut(" "))
        assertTrue(showsSignOut("active"))
    }

    @Test
    fun pregnancyDateRequiresARealCalendarDay() {
        assertNull(pregnancyDateError("2026-03-01"))
        assertEquals("Bu tarih geçerli değil.", pregnancyDateError("2026-02-31"))
        assertEquals("Bu tarih geçerli değil.", pregnancyDateError("01.03.2026"))
    }
}
