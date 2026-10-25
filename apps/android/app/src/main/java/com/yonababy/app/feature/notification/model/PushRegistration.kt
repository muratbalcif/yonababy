package com.yonababy.app.feature.notification.model

import com.google.firebase.messaging.FirebaseMessaging
import com.yonababy.app.api.ApiException
import com.yonababy.app.logging.CrashSignals
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

fun choiceAfterOpeningOsSettings(choice: String?): String = if (choice == "allow") "allow" else "asked"

fun resumeRegistersDevice(openedSettings: Boolean, enabled: Boolean): Boolean = openedSettings && enabled

fun registerPushToken(
    scope: CoroutineScope,
    register: suspend (String?) -> Boolean,
    onSaved: () -> Unit = {},
    onError: (String) -> Unit = {},
) {
    readFcmToken(onError = onError) { token ->
        scope.launch {
            try {
                if (register(token)) {
                    onSaved()
                } else {
                    onError("Cihaz kaydı yapılamadı.")
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                if (error !is ApiException && error !is IOException) CrashSignals.sync("push")
                onError(error.message?.takeIf { it.isNotBlank() } ?: "Cihaz kaydı yapılamadı.")
            }
        }
    }
}

private fun readFcmToken(onError: (String) -> Unit, onToken: (String) -> Unit) {
    val messaging = try {
        FirebaseMessaging.getInstance()
    } catch (_: Exception) {
        onError("Bildirim jetonu alınamadı.")
        return
    }
    val pending = try {
        messaging.token
    } catch (_: Exception) {
        onError("Bildirim jetonu alınamadı.")
        return
    }
    pending.addOnCompleteListener { task ->
        // Task.result throws RuntimeExecutionException when FCM is unavailable.
        // Always check success before accessing the result.
        val token = if (task.isSuccessful) {
            task.result?.trim()?.takeIf(::isFcmRegistrationToken)
        } else {
            null
        }
        if (token != null) {
            onToken(token)
            return@addOnCompleteListener
        }
        // Network/Play Services errors are transient. Deleting the cached FCM
        // token on failure can worsen recovery; allow the next registration to retry.
        onError("Bildirim jetonu alınamadı. Bağlantı sağlandığında yeniden denenecek.")
    }
}
