package com.yonababy.app.session

interface SessionCache {
    fun clearUser(userId: String)
    fun sealSession(userId: String) = Unit
    fun markEntered() = Unit
    fun hasEntered(): Boolean = false
}
