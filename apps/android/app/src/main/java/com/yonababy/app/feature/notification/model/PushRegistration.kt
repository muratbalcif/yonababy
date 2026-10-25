package com.yonababy.app.feature.notification.model

import com.yonababy.core.watchface.localization.localized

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
                    onError(localized("loc_pushregistration_cihaz_kaydi_yapilamadi"))
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                if (error !is ApiException && error !is IOException) CrashSignals.sync("push")
                onError(error.message?.takeIf { it.isNotBlank() } ?: localized("loc_pushregistration_cihaz_kaydi_yapilamadi"))
            }
        }
    }
}

private fun readFcmToken(onError: (String) -> Unit, onToken: (String) -> Unit) {
    val messaging = try {
        FirebaseMessaging.getInstance()
    } catch (_: Exception) {
        onError(localized("loc_pushregistration_bildirim_jetonu_alinamadi"))
        return
    }
    val pending = try {
        messaging.token
    } catch (_: Exception) {
        onError(localized("loc_pushregistration_bildirim_jetonu_alinamadi"))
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
        onError(localized("loc_pushregistration_bildirim_jetonu_alinamadi_baglanti_saglandiginda_yeniden_denenece"))
    }
}
