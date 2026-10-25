package com.yonababy.app.feature.auth.presentation

import com.yonababy.app.api.ApiException
import com.yonababy.app.api.AuthSession
import com.yonababy.app.feature.auth.model.CredentialGateway
import com.yonababy.app.feature.auth.model.CredentialProof
import com.yonababy.app.feature.auth.model.GoogleSignResult
import com.yonababy.app.feature.auth.model.googleFlowMessage
import com.yonababy.app.session.SessionManager

sealed class EmailOutcome {
    data class Session(val session: AuthSession, val notice: String?) : EmailOutcome()
    data class NeedRegistration(val idToken: String, val email: String) : EmailOutcome()
}

sealed class GoogleOutcome {
    data object Cancelled : GoogleOutcome()
    data class Failed(val message: String) : GoogleOutcome()
    data class Session(val session: AuthSession, val isNewUser: Boolean) : GoogleOutcome()
    data class NeedRegistration(val idToken: String, val email: String) : GoogleOutcome()
}

class CredentialFlows(
    private val sessions: SessionManager,
    private val credentials: CredentialGateway,
) {
    suspend fun emailLogin(email: String, password: String): EmailOutcome = when (val proof = credentials.emailSignIn(email, password)) {
        is CredentialProof.Token -> exchangeOrLegacy(proof, email, password)
        CredentialProof.Missing, CredentialProof.Rejected -> legacy(email, password)
        is CredentialProof.Failed -> throw failure(proof.kind)
    }

    suspend fun emailRegister(email: String, password: String, displayName: String, upgrade: Boolean): EmailOutcome =
        when (val proof = credentials.emailRegister(email, password)) {
            is CredentialProof.Token -> finishNewEmail(proof, displayName, upgrade)
            is CredentialProof.Failed -> if (proof.kind == "conflict") emailLogin(email, password) else throw failure(proof.kind)
            CredentialProof.Missing, CredentialProof.Rejected -> throw failure("invalid")
        }

    suspend fun google(displayName: String?, upgrade: Boolean): GoogleOutcome = when (val result = credentials.google()) {
        GoogleSignResult.Cancelled -> GoogleOutcome.Cancelled
        is GoogleSignResult.Failed -> {
            val message = googleFlowMessage(result.kind) ?: return GoogleOutcome.Cancelled
            GoogleOutcome.Failed(message)
        }
        is GoogleSignResult.Ready -> openGoogle(result, displayName, upgrade)
    }

    suspend fun complete(idToken: String, displayName: String, upgrade: Boolean): AuthSession =
        if (upgrade) sessions.upgradeIdentity(idToken, displayName) else sessions.exchangeIdentity(idToken, displayName)

    suspend fun reset(email: String): Pair<Int, String> = credentials.sendPasswordReset(email)

    suspend fun verify(): Pair<Int, String> = credentials.sendEmailVerification()

    suspend fun linkGoogle(): GoogleOutcome = when (val result = credentials.google()) {
        GoogleSignResult.Cancelled -> GoogleOutcome.Cancelled
        is GoogleSignResult.Failed -> {
            val message = googleFlowMessage(result.kind) ?: return GoogleOutcome.Cancelled
            GoogleOutcome.Failed(message)
        }
        is GoogleSignResult.Ready -> try {
            GoogleOutcome.Session(sessions.linkIdentity(result.idToken), false)
        } catch (error: ApiException) {
            GoogleOutcome.Failed(error.message ?: "Hesaplar birleştirilmedi.")
        }
    }

    private suspend fun finishNewEmail(proof: CredentialProof.Token, displayName: String, upgrade: Boolean): EmailOutcome {
        val session = if (upgrade) {
            sessions.upgradeIdentity(proof.idToken, displayName)
        } else {
            sessions.exchangeIdentity(proof.idToken, displayName)
        }
        val notice = verificationNotice()
        return EmailOutcome.Session(session, notice)
    }

    private suspend fun exchangeOrLegacy(proof: CredentialProof.Token, email: String, password: String): EmailOutcome = try {
        EmailOutcome.Session(sessions.exchangeIdentity(proof.idToken, null), null)
    } catch (error: ApiException) {
        when (error.code) {
            "registration_required" -> EmailOutcome.NeedRegistration(proof.idToken, email)
            "google_account_not_linked" -> {
                val session = sessions.login(email, password)
                val linked = runCatching { sessions.linkIdentity(proof.idToken) }.isSuccess
                val notice = if (linked) {
                    "Hesap bağlandı."
                } else {
                    verificationNotice() ?: "Bu e-posta mevcut hesapta. Doğrulama e-postasını açıp yeniden giriş yap."
                }
                EmailOutcome.Session(session, notice)
            }
            else -> if (error.status == 401) {
                throw ApiException(400, error.message ?: "Kimlik doğrulanamadı.", error.code)
            } else {
                throw error
            }
        }
    }

    private suspend fun legacy(email: String, password: String): EmailOutcome {
        val session = sessions.login(email, password)
        return EmailOutcome.Session(session, adopt(email, password))
    }

    private suspend fun adopt(email: String, password: String): String? = when (val created = credentials.emailRegister(email, password)) {
        is CredentialProof.Token -> verificationNotice() ?: "Doğrulama e-postası gönderilemedi."
        is CredentialProof.Failed -> if (created.kind == "conflict") linkExisting(email, password) else null
        else -> null
    }

    private suspend fun linkExisting(email: String, password: String): String? = when (val signed = credentials.emailSignIn(email, password)) {
        is CredentialProof.Token -> if (runCatching { sessions.linkIdentity(signed.idToken) }.isSuccess) {
            null
        } else {
            verificationNotice() ?: "Hesap bağlanamadı."
        }
        else -> null
    }

    private suspend fun openGoogle(result: GoogleSignResult.Ready, displayName: String?, upgrade: Boolean): GoogleOutcome {
        if (upgrade && displayName.isNullOrBlank()) {
            return GoogleOutcome.NeedRegistration(result.idToken, result.email)
        }
        return try {
            val session = if (upgrade) {
                sessions.upgradeIdentity(result.idToken, displayName.orEmpty())
            } else {
                sessions.exchangeIdentity(result.idToken, displayName?.ifBlank { null })
            }
            GoogleOutcome.Session(session, result.isNewUser)
        } catch (error: ApiException) {
            if (error.code == "registration_required") {
                GoogleOutcome.NeedRegistration(result.idToken, result.email)
            } else if (error.code == "google_account_not_linked" || error.code == "upgrade_rejected" || error.code == "invalid_firebase_token" || error.status == 503) {
                GoogleOutcome.Failed(error.message ?: "Google ile giriş tamamlanamadı.")
            } else {
                throw error
            }
        }
    }

    private suspend fun verificationNotice(): String? {
        val sent = runCatching { credentials.sendEmailVerification() }.getOrNull()
        return if (sent?.first == 200) sent.second else sent?.second
    }

    private fun failure(kind: String): ApiException = when (kind) {
        "network" -> ApiException(null, "Bağlantı kurulamadı.")
        "weak" -> ApiException(400, "Parola en az 12 karakter olmalı ve harf ile rakam içermelidir.")
        "conflict" -> ApiException(409, "Bu e-posta mevcut bir hesapla otomatik birleştirilmedi.", "google_account_not_linked")
        "unconfigured" -> ApiException(503, googleFlowMessage("unconfigured") ?: "Google girişi yapılandırılmadı.")
        else -> ApiException(400, "Kimlik doğrulanamadı.", "invalid_firebase_token")
    }
}
