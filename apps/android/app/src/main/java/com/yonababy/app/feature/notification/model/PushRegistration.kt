package com.yonababy.app.feature.notification.model

import com.google.firebase.messaging.FirebaseMessaging
import com.yonababy.app.session.SessionRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

fun choiceAfterOpeningOsSettings(choice: String?): String = if (choice == "allow") "allow" else "asked"

fun resumeRegistersDevice(openedSettings: Boolean, enabled: Boolean): Boolean = openedSettings && enabled

fun registerPushToken(scope: CoroutineScope, session: SessionRepository, onError: (String) -> Unit = {}) {
    val pending = try {
        FirebaseMessaging.getInstance().token
    } catch (_: Exception) {
        onError("Bildirim jetonu alınamadı.")
        return
    }
    pending.addOnCompleteListener { task ->
        val token = task.result?.takeIf { task.isSuccessful && !it.isNullOrBlank() }
        if (token == null) {
            onError("Bildirim jetonu alınamadı.")
            return@addOnCompleteListener
        }
        scope.launch {
            session.storePushToken(token)
            try {
                session.registerStoredPushToken()
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                onError(error.message?.takeIf { it.isNotBlank() } ?: "Cihaz kaydı yapılamadı.")
            }
        }
    }
}
