package com.yonababy.app.feature.notification.data

import com.yonababy.app.api.DeviceBody
import com.yonababy.app.feature.notification.data.api.NotificationApi
import com.yonababy.app.feature.notification.model.isFcmRegistrationToken
import com.yonababy.app.network.networkCall
import com.yonababy.app.session.LocalCache
import com.yonababy.app.session.TokenStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

fun interface DeviceLogout {
    suspend fun remove()
}

@Singleton
class PushDeviceRegistration @Inject constructor(
    private val api: NotificationApi,
    private val cache: LocalCache,
    private val tokens: TokenStore,
) : DeviceLogout {
    suspend fun register(fresh: String? = null): Boolean {
        val token = (fresh ?: cache.readPushToken())?.trim()?.takeIf { isFcmRegistrationToken(it) } ?: return false
        if (tokens.read() == null) {
            return false
        }
        cache.savePushToken(token)
        val id = withContext(Dispatchers.IO) {
            networkCall { api.registerDevice(DeviceBody(cache.readInstallationId(), token, "ANDROID")) }.id
        }
        if (id.isNullOrBlank()) {
            return false
        }
        cache.savePushDeviceId(id)
        return true
    }

    override suspend fun remove() {
        val id = cache.readPushDeviceId() ?: return
        if (tokens.read()?.accessToken == null) {
            return
        }
        withContext(Dispatchers.IO) {
            networkCall { api.removeDevice(id) }
        }
        cache.clearPushDeviceId()
    }

    fun storeToken(token: String) {
        cache.savePushToken(token)
    }
}
