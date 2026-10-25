package com.yonababy.app.network

import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SessionEvents @Inject constructor() {
    @Volatile
    var onExpired: (() -> Unit)? = null

    fun expired() {
        onExpired?.invoke()
    }
}
