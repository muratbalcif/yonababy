package com.yonababy.app.api

import android.os.Build

fun apiBaseUrl(configured: String, emulator: Boolean): String {
    if (!emulator) {
        return configured
    }
    return configured
        .replace("://127.0.0.1", "://10.0.2.2")
        .replace("://localhost", "://10.0.2.2")
}

fun runningOnEmulator(): Boolean {
    return Build.FINGERPRINT.startsWith("generic")
        || Build.MODEL.contains("sdk_gphone")
        || Build.HARDWARE.contains("ranchu")
        || Build.HARDWARE.contains("goldfish")
}
