package com.yonababy.app.di

import android.content.Context
import com.yonababy.app.BuildConfig
import com.yonababy.app.api.EmptyBodyConverter
import com.yonababy.app.api.apiBaseUrl
import com.yonababy.app.api.apiGson
import com.yonababy.app.api.runningOnEmulator
import com.yonababy.app.feature.auth.data.api.AuthApi
import com.yonababy.app.feature.birth.data.PlayStoryCheckout
import com.yonababy.app.feature.birth.data.StoryBookApi
import com.yonababy.app.feature.birth.data.StoryBookRepository
import com.yonababy.app.feature.birth.data.StoryBookRepositoryImpl
import com.yonababy.app.feature.birth.data.StoryCheckout
import com.yonababy.app.feature.babyname.data.api.BabyNameApi
import com.yonababy.app.feature.couple.data.api.CoupleApi
import com.yonababy.app.feature.daily.data.api.DailyApi
import com.yonababy.app.feature.forum.data.remote.ForumApi
import com.yonababy.app.feature.guide.data.api.GuideApi
import com.yonababy.app.feature.hospitalbag.data.api.HospitalBagApi
import com.yonababy.app.feature.prenatal.data.api.PrenatalApi
import com.yonababy.app.feature.journal.data.api.JournalApi
import com.yonababy.app.feature.notification.data.api.NotificationApi
import com.yonababy.app.feature.pregnancy.data.api.PregnancyApi
import com.yonababy.app.feature.reminder.data.api.ReminderApi
import com.yonababy.app.feature.spirit.data.api.SpiritApi
import com.yonababy.app.logging.AndroidAppLogger
import com.yonababy.app.logging.AppLogger
import com.yonababy.app.logging.NetworkLoggingInterceptor
import com.yonababy.app.network.AuthInterceptor
import com.yonababy.app.session.EncryptedTokenStore
import com.yonababy.app.session.TokenStore
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {
    @Provides
    @Singleton
    fun logger(): AppLogger = AndroidAppLogger(verbose = BuildConfig.DEBUG)

    @Provides
    @Singleton
    fun networkLogging(logger: AppLogger): NetworkLoggingInterceptor =
        NetworkLoggingInterceptor(logger, verboseBodies = BuildConfig.DEBUG)

    @Provides
    @Singleton
    @RefreshClient
    fun refreshClient(logging: NetworkLoggingInterceptor): OkHttpClient = OkHttpClient.Builder()
        .callTimeout(20, TimeUnit.SECONDS)
        .addInterceptor(logging)
        .build()

    @Provides
    @Singleton
    @RefreshClient
    fun refreshRetrofit(@RefreshClient client: OkHttpClient): Retrofit = buildRetrofit(client)

    @Provides
    @Singleton
    @RefreshClient
    fun refreshAuth(@RefreshClient retrofit: Retrofit): AuthApi = retrofit.create(AuthApi::class.java)

    @Provides
    @Singleton
    fun okHttp(auth: AuthInterceptor, logging: NetworkLoggingInterceptor): OkHttpClient = OkHttpClient.Builder()
        .callTimeout(20, TimeUnit.SECONDS)
        .addInterceptor(logging)
        .addInterceptor(auth)
        .build()

    @Provides
    @Singleton
    fun retrofit(client: OkHttpClient): Retrofit = buildRetrofit(client)

    @Provides
    @Singleton
    fun authApi(retrofit: Retrofit): AuthApi = retrofit.create(AuthApi::class.java)

    @Provides @Singleton fun pregnancyApi(retrofit: Retrofit): PregnancyApi = retrofit.create(PregnancyApi::class.java)
    @Provides @Singleton fun dailyApi(retrofit: Retrofit): DailyApi = retrofit.create(DailyApi::class.java)
    @Provides @Singleton fun notificationApi(retrofit: Retrofit): NotificationApi = retrofit.create(NotificationApi::class.java)
    @Provides @Singleton fun journalApi(retrofit: Retrofit): JournalApi = retrofit.create(JournalApi::class.java)
    @Provides @Singleton fun reminderApi(retrofit: Retrofit): ReminderApi = retrofit.create(ReminderApi::class.java)
    @Provides @Singleton fun coupleApi(retrofit: Retrofit): CoupleApi = retrofit.create(CoupleApi::class.java)
    @Provides @Singleton fun babyNameApi(retrofit: Retrofit): BabyNameApi = retrofit.create(BabyNameApi::class.java)
    @Provides @Singleton fun spiritApi(retrofit: Retrofit): SpiritApi = retrofit.create(SpiritApi::class.java)
    @Provides @Singleton fun forumApi(retrofit: Retrofit): ForumApi = retrofit.create(ForumApi::class.java)
    @Provides @Singleton fun hospitalBagApi(retrofit: Retrofit): HospitalBagApi = retrofit.create(HospitalBagApi::class.java)
    @Provides @Singleton fun prenatalApi(retrofit: Retrofit): PrenatalApi = retrofit.create(PrenatalApi::class.java)
    @Provides @Singleton fun guideApi(retrofit: Retrofit): GuideApi = retrofit.create(GuideApi::class.java)
    @Provides @Singleton fun adsSettingsApi(retrofit: Retrofit): com.yonababy.app.feature.ads.data.AdsSettingsApi = retrofit.create(com.yonababy.app.feature.ads.data.AdsSettingsApi::class.java)
    @Provides @Singleton fun storyBookApi(retrofit: Retrofit): StoryBookApi = retrofit.create(StoryBookApi::class.java)
    @Provides @Singleton fun storyBooks(impl: StoryBookRepositoryImpl): StoryBookRepository = impl
    @Provides @Singleton fun storyCheckout(impl: PlayStoryCheckout): StoryCheckout = impl

    @Provides
    @Singleton
    fun tokenStore(@ApplicationContext context: Context): TokenStore = EncryptedTokenStore(context)

    private fun buildRetrofit(client: OkHttpClient): Retrofit {
        val base = apiBaseUrl(BuildConfig.API_BASE_URL, runningOnEmulator()).trimEnd('/') + "/"
        return Retrofit.Builder()
            .baseUrl(base)
            .client(client)
            .addConverterFactory(EmptyBodyConverter())
            .addConverterFactory(GsonConverterFactory.create(apiGson))
            .build()
    }
}
