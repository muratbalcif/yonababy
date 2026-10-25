package com.yonababy.app.feature.auth.model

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
    "network" -> "Bağlantı kurulamadı. Yeniden dene."
    "conflict" -> "Bu e-posta mevcut bir hesapla otomatik birleştirilmedi."
    "invalid" -> "Google kimliği doğrulanamadı."
    "unconfigured" -> googleUnconfigured
    else -> "Google ile giriş tamamlanamadı."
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
                503 to "Parola sıfırlama e-postası yapılandırılmadı."

            override suspend fun sendEmailVerification(): Pair<Int, String> =
                400 to "Doğrulama e-postası gönderilemedi."

            override suspend fun google(): GoogleSignResult = GoogleSignResult.Failed("unconfigured")

            override fun signOut() = Unit
        }
    }
}
