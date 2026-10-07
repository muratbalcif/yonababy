package com.yonababy.app.feature.notification.model

import com.google.firebase.messaging.FirebaseMessaging
import com.yonababy.app.session.SessionRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

fun choiceAfterOpeningOsSettings(choice: String?): String = if (choice == "allow") "allow" else "asked"

fun resumeRegistersDevice(openedSettings: Boolean, enabled: Boolean): Boolean = openedSettings && enabled

fun registerPushToken(
    scope: CoroutineScope,
    session: SessionRepository,
    onSaved: () -> Unit = {},
    onError: (String) -> Unit = {},
) {
    readFcmToken(refresh = true, onError = onError) { token ->
        scope.launch {
            try {
                if (session.registerStoredPushToken(token)) {
                    onSaved()
                } else {
                    onError("Cihaz kaydı yapılamadı.")
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                onError(error.message?.takeIf { it.isNotBlank() } ?: "Cihaz kaydı yapılamadı.")
            }
        }
    }
}

private fun readFcmToken(refresh: Boolean, onError: (String) -> Unit, onToken: (String) -> Unit) {
    val pending = try {
        FirebaseMessaging.getInstance().token
    } catch (_: Exception) {
        onError("Bildirim jetonu alınamadı.")
        return
    }
    pending.addOnCompleteListener { task ->
        val token = task.result?.trim()?.takeIf { task.isSuccessful && isFcmRegistrationToken(it) }
        if (token != null) {
            onToken(token)
            return@addOnCompleteListener
        }
        if (!refresh) {
            onError("Bildirim jetonu alınamadı.")
            return@addOnCompleteListener
        }
        FirebaseMessaging.getInstance().deleteToken().addOnCompleteListener {
            readFcmToken(refresh = false, onError = onError, onToken = onToken)
        }
    }
}
