package com.yonababy.app.feature.auth.model

import com.yonababy.core.watchface.localization.localized

sealed class CredentialProof {
    data class Token(
        val idToken: String,
        val email: String,
        val isNewUser: Boolean,
        val emailVerified: Boolean,
    ) : CredentialProof()

    data object Missing : CredentialProof()
    data object Rejected : CredentialProof()
    data class Failed(val kind: String) : CredentialProof()
}

sealed class GoogleSignResult {
    data class Ready(val idToken: String, val email: String, val isNewUser: Boolean) : GoogleSignResult()
    data object Cancelled : GoogleSignResult()
    data class Failed(val kind: String) : GoogleSignResult()
}

fun googleFlowMessage(kind: String): String? = when (kind) {
    "cancelled" -> null
    "network" -> localized("loc_identityrules_baglanti_kurulamadi_yeniden_dene")
    "conflict" -> localized("loc_credentialgateway_bu_e_posta_mevcut_bir_hesapla_otomatik_birlestirilmedi")
    "invalid" -> localized("loc_credentialgateway_google_kimligi_dogrulanamadi")
    "unconfigured" -> googleUnconfigured
    else -> localized("loc_appviewmodel_google_ile_giris_tamamlanamadi")
}

interface CredentialGateway {
    suspend fun emailSignIn(email: String, password: String): CredentialProof

    suspend fun emailRegister(email: String, password: String): CredentialProof

    suspend fun sendPasswordReset(email: String): Pair<Int, String>

    suspend fun sendEmailVerification(): Pair<Int, String>

    suspend fun google(): GoogleSignResult

    fun signOut()

    companion object {
        val Unavailable: CredentialGateway = object : CredentialGateway {
            override suspend fun emailSignIn(email: String, password: String): CredentialProof = CredentialProof.Missing

            override suspend fun emailRegister(email: String, password: String): CredentialProof = CredentialProof.Failed("unconfigured")

            override suspend fun sendPasswordReset(email: String): Pair<Int, String> =
                503 to localized("loc_credentialgateway_parola_sifirlama_e_postasi_yapilandirilmadi")

            override suspend fun sendEmailVerification(): Pair<Int, String> =
                400 to localized("loc_credentialgateway_dogrulama_e_postasi_gonderilemedi")

            override suspend fun google(): GoogleSignResult = GoogleSignResult.Failed("unconfigured")

            override fun signOut() = Unit
        }
    }
}
