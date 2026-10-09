package com.yonababy.app.feature.auth.data

import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.GoogleAuthProvider
import com.yonababy.app.BuildConfig
import com.yonababy.app.feature.auth.model.CredentialGateway
import com.yonababy.app.feature.auth.model.CredentialProof
import com.yonababy.app.feature.auth.model.GoogleSignResult
import com.yonababy.app.feature.auth.model.PASSWORD_RESET_ACCEPTED
import com.yonababy.app.feature.auth.model.emailVerificationOutcome
import com.yonababy.app.feature.auth.model.passwordResetOutcome
import com.yonababy.app.logging.AppLogger
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.suspendCancellableCoroutine

@Singleton
class CredentialGatewayImpl @Inject constructor(
    private val foreground: ForegroundActivity,
    private val logger: AppLogger,
) : CredentialGateway {
    override suspend fun emailSignIn(email: String, password: String): CredentialProof = try {
        proof(auth().signInWithEmailAndPassword(email, password).await(), newUser = false)
    } catch (error: Exception) {
        when (error) {
            is FirebaseAuthInvalidUserException -> CredentialProof.Missing
            is FirebaseAuthInvalidCredentialsException -> CredentialProof.Rejected
            else -> CredentialProof.Failed(failureKind(error))
        }
    }

    override suspend fun emailRegister(email: String, password: String): CredentialProof = try {
        proof(auth().createUserWithEmailAndPassword(email, password).await(), newUser = true)
    } catch (error: Exception) {
        CredentialProof.Failed(failureKind(error))
    }

    override suspend fun sendPasswordReset(email: String): Pair<Int, String> = try {
        auth().sendPasswordResetEmail(email).await()
        200 to PASSWORD_RESET_ACCEPTED
    } catch (error: Exception) {
        val code = firebaseErrorCode(error)
        logger.warn("auth", "Parola sıfırlama e-postası gönderilemedi: $code")
        passwordResetOutcome(code)
    }

    override suspend fun sendEmailVerification(): Pair<Int, String> {
        val user = runCatching { auth().currentUser }.getOrNull()
        if (user == null) {
            logger.warn("auth", "Doğrulama e-postası gönderilemedi: MISSING_USER")
            return emailVerificationOutcome("MISSING_USER")
        }
        return try {
            user.sendEmailVerification().await()
            200 to "Doğrulama e-postası gönderildi."
        } catch (error: Exception) {
            val code = firebaseErrorCode(error)
            logger.warn("auth", "Doğrulama e-postası gönderilemedi: $code")
            emailVerificationOutcome(code)
        }
    }

    override suspend fun google(): GoogleSignResult {
        val clientId = BuildConfig.GOOGLE_WEB_CLIENT_ID
        if (clientId.isBlank()) {
            return GoogleSignResult.Failed("unconfigured")
        }
        val activity = foreground.current ?: return GoogleSignResult.Failed("unavailable")
        return try {
            val option = GetSignInWithGoogleOption.Builder(clientId).build()
            val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
            val response = CredentialManager.create(activity).getCredential(activity, request)
            val google = GoogleIdTokenCredential.createFrom(response.credential.data)
            val signed = auth().signInWithCredential(GoogleAuthProvider.getCredential(google.idToken, null)).await()
            val token = signed.user?.getIdToken(true)?.await()?.token
            if (token.isNullOrBlank()) {
                GoogleSignResult.Failed("invalid")
            } else {
                GoogleSignResult.Ready(
                    token,
                    signed.user?.email.orEmpty(),
                    signed.additionalUserInfo?.isNewUser == true,
                )
            }
        } catch (_: GetCredentialCancellationException) {
            GoogleSignResult.Cancelled
        } catch (_: NoCredentialException) {
            GoogleSignResult.Cancelled
        } catch (error: Exception) {
            GoogleSignResult.Failed(failureKind(error))
        }
    }

    override fun signOut() {
        runCatching { auth().signOut() }
    }

    private fun auth(): FirebaseAuth = FirebaseAuth.getInstance()

    private suspend fun proof(result: com.google.firebase.auth.AuthResult, newUser: Boolean): CredentialProof {
        val token = result.user?.getIdToken(true)?.await()?.token
        if (token.isNullOrBlank()) {
            return CredentialProof.Failed("invalid")
        }
        return CredentialProof.Token(
            token,
            result.user?.email.orEmpty(),
            newUser || result.additionalUserInfo?.isNewUser == true,
            result.user?.isEmailVerified == true,
        )
    }

    private fun firebaseErrorCode(error: Exception): String = when (error) {
        is FirebaseAuthException -> error.errorCode.ifBlank { "UNKNOWN" }
        is FirebaseNetworkException, is IOException -> "ERROR_NETWORK_REQUEST_FAILED"
        else -> "UNKNOWN"
    }

    private fun failureKind(error: Exception): String = when (error) {
        is FirebaseAuthUserCollisionException -> "conflict"
        is FirebaseAuthWeakPasswordException -> "weak"
        is FirebaseAuthInvalidCredentialsException -> "invalid"
        is FirebaseNetworkException, is IOException -> "network"
        else -> if (error.message?.contains("network", ignoreCase = true) == true) "network" else "invalid"
    }

}

private suspend fun <T> com.google.android.gms.tasks.Task<T>.await(): T = suspendCancellableCoroutine { continuation ->
    addOnCompleteListener { task ->
        val error = task.exception
        if (task.isSuccessful && error == null) {
            continuation.resume(task.result)
        } else {
            continuation.resumeWithException(error ?: IllegalStateException("Firebase görevi tamamlanamadı"))
        }
    }
}
