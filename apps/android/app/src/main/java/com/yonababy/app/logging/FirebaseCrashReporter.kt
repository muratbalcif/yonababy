package com.yonababy.app.logging

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.yonababy.app.BuildConfig
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FirebaseCrashReporter @Inject constructor(
    @ApplicationContext private val context: Context,
) : CrashReporter {
    private val crashlytics = FirebaseCrashlytics.getInstance()

    fun install() {
        CrashSignals.reporter = this
        setCustomKey("app_version", BuildConfig.VERSION_NAME)
        setCustomKey("build_number", BuildConfig.VERSION_CODE.toString())
        setCustomKey("platform", "android")
        setCustomKey("environment", if (BuildConfig.DEBUG) "debug" else "release")
        setCustomKey("network_status", CrashReportPolicy.network(null))
        watchNetwork()
    }

    override fun log(message: String) {
        CrashReportPolicy.logLine(message)?.let(crashlytics::log)
    }

    override fun recordException(error: Throwable) {
        val message = error.message.orEmpty()
        val safe = if (CrashReportPolicy.logLine(message) == null && message.isNotBlank()) {
            IllegalStateException(error.javaClass.simpleName.ifBlank { "error" })
        } else {
            error
        }
        crashlytics.recordException(safe)
    }

    override fun setCustomKey(key: String, value: String) {
        if (key !in CrashReportPolicy.keys) return
        val clean = value.trim().take(40)
        if (clean.any { it.isISOControl() }) return
        crashlytics.setCustomKey(key, clean)
    }

    override fun setUserId(id: String) {
        if (!CrashReportPolicy.acceptableUserId(id)) return
        crashlytics.setUserId(id)
    }

    override fun clearUserId() {
        crashlytics.setUserId("")
    }

    private fun watchNetwork() {
        val manager = context.getSystemService(ConnectivityManager::class.java) ?: return
        val request = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()
        runCatching {
            manager.registerNetworkCallback(request, object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    setCustomKey("network_status", CrashReportPolicy.network(true))
                }

                override fun onLost(network: Network) {
                    setCustomKey("network_status", CrashReportPolicy.network(false))
                }
            })
        }
    }
}
