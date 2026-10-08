package com.yonababy.app.di

import android.content.Context
import com.yonababy.app.BuildConfig
import com.yonababy.app.api.YonababyApi
import com.yonababy.app.api.apiBaseUrl
import com.yonababy.app.api.runningOnEmulator
import com.yonababy.app.logging.AndroidAppLogger
import com.yonababy.app.logging.AppLogger
import com.yonababy.app.logging.AppLogs
import com.yonababy.app.logging.NetworkLoggingInterceptor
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
    fun logger(): AppLogger {
        val created = AndroidAppLogger(verbose = BuildConfig.DEBUG)
        AppLogs.current = created
        return created
    }

    @Provides
    @Singleton
    fun api(logger: AppLogger): YonababyApi = YonababyApi(
        apiBaseUrl(BuildConfig.API_BASE_URL, runningOnEmulator()),
        NetworkLoggingInterceptor(logger, verboseBodies = BuildConfig.DEBUG),
    )

    @Provides
    @Singleton
    fun tokenStore(@ApplicationContext context: Context): TokenStore = EncryptedTokenStore(context)
}
