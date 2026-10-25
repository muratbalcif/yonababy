package com.yonababy.app

import com.yonababy.app.api.apiBaseUrl
import com.yonababy.app.feature.auth.model.accountAction
import com.yonababy.app.feature.auth.model.googleFlowMessage
import com.yonababy.app.feature.auth.model.authFailureMessage
import com.yonababy.app.feature.auth.model.closeFailureMessage
import com.yonababy.app.feature.auth.model.credentialFieldErrors
import com.yonababy.app.feature.auth.model.registrationFieldErrors
import com.yonababy.app.feature.auth.model.passwordChangeError
import com.yonababy.app.feature.auth.model.shouldSendClose
import com.yonababy.app.feature.pregnancy.model.WeekFailure
import com.yonababy.app.feature.pregnancy.model.WeekSource
import com.yonababy.app.feature.pregnancy.model.failureNote
import com.yonababy.app.feature.pregnancy.model.sourcedNote
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class IdentityRulesTest {
    @Test
    fun emulatorReachesTheHostApiWhileAPhoneKeepsLocalhost() {
        assertEquals("http://10.0.2.2:3001", apiBaseUrl("http://127.0.0.1:3001", emulator = true))
        assertEquals("http://127.0.0.1:3001", apiBaseUrl("http://127.0.0.1:3001", emulator = false))
    }

    @Test
    fun rejectsWeakCredentialsAndAcceptsAStrongPair() {
        val weak = credentialFieldErrors("ada", "kisa")
        assertEquals("Geçerli bir e-posta yaz.", weak.email)
        assertEquals("Parola en az 12 karakter olmalı ve harf ile rakam içermelidir.", weak.password)
        val strong = credentialFieldErrors("Ada@Example.com", "guvenliParola12")
        assertNull(strong.email)
        assertNull(strong.password)
        assertEquals("Mevcut parolayı yaz.", passwordChangeError("", "guvenliParola12", "guvenliParola12"))
        assertEquals("Yeni parolalar aynı değil.", passwordChangeError("EskiParola123", "guvenliParola12", "baskaParola12"))
        assertNull(passwordChangeError("EskiParola123", "guvenliParola12", "guvenliParola12"))
    }

    @Test
    fun registrationRequiresGivenAndFamilyNames() {
        val missing = registrationFieldErrors(" ", "", "Ada@Example.com", "guvenliParola12", "")
        assertEquals("Adını yaz.", missing.given)
        assertEquals("Soyadını yaz.", missing.family)
        assertEquals("Parolayı yeniden yaz.", missing.passwordAgain)
        val mismatch = registrationFieldErrors("Ayşe", "Yılmaz", "Ada@Example.com", "guvenliParola12", "baskaParola12")
        assertEquals("Parolalar aynı değil.", mismatch.passwordAgain)
        val kept = registrationFieldErrors(" Ayşe ", " Yılmaz ", "Ada@Example.com", "guvenliParola12", "guvenliParola12")
        assertNull(kept.given)
        assertNull(kept.family)
        assertNull(kept.email)
        assertNull(kept.password)
        assertNull(kept.passwordAgain)
    }

    @Test
    fun upgradesAGuestAndCreatesAFreshAccountOtherwise() {
        assertEquals("upgrade", accountAction("guest", true))
        assertEquals("create", accountAction("guest", false))
        assertEquals("create", accountAction("active", true))
    }

    @Test
    fun googleCancelIsNotAnErrorAndOtherFailuresStaySpecific() {
        assertNull(googleFlowMessage("cancelled"))
        assertEquals("Bağlantı kurulamadı. Yeniden dene.", googleFlowMessage("network"))
        assertEquals("Bu e-posta mevcut bir hesapla otomatik birleştirilmedi.", googleFlowMessage("conflict"))
        assertEquals("Google kimliği doğrulanamadı.", googleFlowMessage("invalid"))
        assertEquals("Google ile giriş tamamlanamadı.", googleFlowMessage("unavailable"))
    }

    @Test
    fun separatesConnectionAuthAndServerFailures() {
        assertEquals("Bağlantı kurulamadı. Yeniden dene.", authFailureMessage(null, "yok"))
        assertEquals("İşlem tamamlanamadı. Biraz sonra yeniden dene.", authFailureMessage(503, "patladı"))
        assertEquals("E-posta veya parola hatalı.", authFailureMessage(401, "E-posta veya parola hatalı."))
        assertEquals("Bağlantı yok. Gebelik kaydı açık kaldı.", closeFailureMessage(null, "yok"))
        assertTrue(shouldSendClose(confirmed = true, pending = false))
        assertFalse(shouldSendClose(confirmed = true, pending = true))
    }

    @Test
    fun cachedWeekNoteKeepsTheSavedSummaryBesideTheFailure() {
        assertEquals("Bağlantı yok. Son kaydedilen not gösteriliyor.", failureNote(WeekFailure.Offline, true))
        assertEquals("Bağlantı yok. Bu haftanın notu için bağlantı gerekir.", failureNote(WeekFailure.Offline, false))
        assertEquals("Gelişim notu alınamadı. Son kaydedilen not gösteriliyor.", failureNote(WeekFailure.Error, true))
    }

    @Test
    fun dropsAWeekNoteThatHasNoSource() {
        assertNull(sourcedNote("Başlık", "Özet", "Bebek", "Anne", "Not", emptyList()))
        val kept = sourcedNote("Başlık", "Özet", "Bebek", "Anne", "Not", listOf(WeekSource("Kaynak", "https://ornek", "Kurum")))
        assertEquals("Kaynak", kept?.sources?.single()?.title)
    }
}
