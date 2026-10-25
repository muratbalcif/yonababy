package com.yonababy.app.feature.notification.model

private val fcmTokenPattern = Regex("^[A-Za-z0-9_:-]{80,4096}$")

fun isFcmRegistrationToken(value: String): Boolean {
    val token = value.trim()
    return token.contains(':') && fcmTokenPattern.matches(token)
}
