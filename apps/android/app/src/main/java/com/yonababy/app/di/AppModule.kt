package com.yonababy.app.di

import android.content.Context
import com.yonababy.app.BuildConfig
import com.yonababy.app.api.YonababyApi
import com.yonababy.app.api.apiBaseUrl
import com.yonababy.app.api.runningOnEmulator
import com.yonababy.app.session.EncryptedTokenStore
import com.yonababy.app.session.TokenStore
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {
    @Provides
    @Singleton
    fun api(): YonababyApi = YonababyApi(
        apiBaseUrl(BuildConfig.API_BASE_URL, runningOnEmulator()),
        logTraffic = BuildConfig.DEBUG,
    )

    @Provides
    @Singleton
    fun tokenStore(@ApplicationContext context: Context): TokenStore = EncryptedTokenStore(context)
}
