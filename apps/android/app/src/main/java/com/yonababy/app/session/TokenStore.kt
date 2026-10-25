package com.yonababy.app.session

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKeys

data class StoredTokens(
    val accessToken: String?,
    val refreshToken: String,
)

interface TokenStore {
    fun read(): StoredTokens?
    fun save(accessToken: String, refreshToken: String)
    fun clear()
}

class EncryptedTokenStore(context: Context) : TokenStore {
    private val prefs = EncryptedSharedPreferences.create(
        "yonababy.session",
        MasterKeys.getOrCreate(MasterKeys.AES256_GCM_SPEC),
        context,
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
    )

    override fun read(): StoredTokens? {
        val refresh = prefs.getString(REFRESH, null) ?: return null
        return StoredTokens(prefs.getString(ACCESS, null), refresh)
    }

    override fun save(accessToken: String, refreshToken: String) {
        prefs.edit().putString(ACCESS, accessToken).putString(REFRESH, refreshToken).apply()
    }

    override fun clear() {
        prefs.edit().clear().commit()
    }

    private companion object {
        const val ACCESS = "accessToken"
        const val REFRESH = "refreshToken"
    }
}
