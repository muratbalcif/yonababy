package com.yonababy.app.feature.settings.model

fun privacyPolicyHttpsUrl(raw: String): String? {
    val value = raw.trim()
    return if (value.startsWith("https://")) value else null
}
