package com.yonababy.app.session

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKeys

data class StoredTokens(
    val accessToken: String?,
    val refreshToken: String,
    val sessionId: String = java.util.UUID.randomUUID().toString(),
)

interface TokenStore {
    fun read(): StoredTokens?
    fun save(accessToken: String, refreshToken: String)
    fun clear()
    fun rotate(expected: StoredTokens, accessToken: String, refreshToken: String): Boolean
    fun clearIfSession(sessionId: String): Boolean = synchronized(this) {
        if (read()?.sessionId != sessionId) false else { clear(); true }
    }
}

class EncryptedTokenStore(context: Context) : TokenStore {
    private val prefs = EncryptedSharedPreferences.create(
        "yonababy.session",
        MasterKeys.getOrCreate(MasterKeys.AES256_GCM_SPEC),
        context,
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
    )

    @Synchronized
    override fun read(): StoredTokens? {
        val refresh = prefs.getString(REFRESH, null) ?: return null
        return StoredTokens(prefs.getString(ACCESS, null), refresh, prefs.getString(SESSION, null) ?: refresh)
    }

    @Synchronized
    override fun save(accessToken: String, refreshToken: String) {
        write(StoredTokens(accessToken, refreshToken))
    }

    @Synchronized
    override fun rotate(expected: StoredTokens, accessToken: String, refreshToken: String): Boolean {
        if (read() != expected) return false
        write(expected.copy(accessToken = accessToken, refreshToken = refreshToken))
        return true
    }

    private fun write(tokens: StoredTokens) {
        prefs.edit().putString(ACCESS, tokens.accessToken).putString(REFRESH, tokens.refreshToken)
            .putString(SESSION, tokens.sessionId).apply()
    }

    @Synchronized
    override fun clear() {
        prefs.edit().clear().commit()
    }

    private companion object {
        const val SESSION = "sessionId"
        const val ACCESS = "accessToken"
        const val REFRESH = "refreshToken"
    }
}
