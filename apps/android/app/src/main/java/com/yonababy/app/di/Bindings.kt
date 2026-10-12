package com.yonababy.app.di

import com.yonababy.app.analytics.Analytics
import com.yonababy.app.analytics.AnalyticsConsent
import com.yonababy.app.analytics.AnalyticsManager
import com.yonababy.app.analytics.AnalyticsSink
import com.yonababy.app.analytics.data.FirebaseAnalyticsSink
import com.yonababy.app.analytics.data.PreferencesAnalyticsConsent
import com.yonababy.app.feature.ads.AdsController
import com.yonababy.app.feature.ads.AdsForumRewardGate
import com.yonababy.app.feature.ads.AdsRuntime
import com.yonababy.app.feature.auth.data.CredentialGatewayImpl
import com.yonababy.app.feature.auth.data.repository.AuthRepositoryImpl
import com.yonababy.app.feature.auth.domain.repository.AuthRepository
import com.yonababy.app.feature.auth.model.CredentialGateway
import com.yonababy.app.feature.babyname.data.repository.BabyNameRepositoryImpl
import com.yonababy.app.feature.babyname.domain.repository.BabyNameRepository
import com.yonababy.app.feature.couple.data.repository.CoupleRepositoryImpl
import com.yonababy.app.feature.couple.domain.repository.CoupleRepository
import com.yonababy.app.feature.daily.data.repository.DailyRepositoryImpl
import com.yonababy.app.feature.dhikr.data.repository.DhikrRepositoryImpl
import com.yonababy.app.feature.dhikr.domain.repository.DhikrRepository
import com.yonababy.app.feature.daily.DailyReminder
import com.yonababy.app.feature.daily.domain.DailyAlarm
import com.yonababy.app.feature.daily.domain.repository.DailyRepository
import com.yonababy.app.feature.forum.data.ForumRepositoryImpl
import com.yonababy.app.feature.guide.data.repository.GuideRepositoryImpl
import com.yonababy.app.feature.guide.domain.repository.GuideRepository
import com.yonababy.app.feature.hospitalbag.data.repository.HospitalBagRepositoryImpl
import com.yonababy.app.feature.hospitalbag.domain.repository.HospitalBagRepository
import com.yonababy.app.feature.prenatal.data.repository.PrenatalRepositoryImpl
import com.yonababy.app.feature.prenatal.domain.repository.PrenatalRepository
import com.yonababy.app.feature.forum.domain.ForumRepository
import com.yonababy.app.feature.forum.domain.ForumRewardGate
import com.yonababy.app.feature.journal.data.repository.JournalPhotoRepositoryImpl
import com.yonababy.app.feature.journal.data.repository.JournalRepositoryImpl
import com.yonababy.app.feature.journal.domain.repository.JournalPhotoRepository
import com.yonababy.app.feature.journal.domain.repository.JournalRepository
import com.yonababy.app.feature.notification.data.DeviceLogout
import com.yonababy.app.feature.notification.data.DeviceNotificationsImpl
import com.yonababy.app.feature.notification.domain.DeviceNotifications
import com.yonababy.app.feature.notification.data.PushDeviceRegistration
import com.yonababy.app.feature.notification.data.repository.NotificationRepositoryImpl
import com.yonababy.app.feature.notification.domain.repository.NotificationRepository
import com.yonababy.app.feature.pregnancy.data.repository.PregnancyRepositoryImpl
import com.yonababy.app.feature.pregnancy.domain.repository.PregnancyRepository
import com.yonababy.app.feature.profile.data.repository.UserRepositoryImpl
import com.yonababy.app.feature.profile.domain.repository.UserRepository
import com.yonababy.app.feature.reminder.data.ReminderSchedulerImpl
import com.yonababy.app.feature.reminder.data.repository.ReminderRepositoryImpl
import com.yonababy.app.feature.reminder.domain.ReminderScheduler
import com.yonababy.app.feature.reminder.domain.repository.ReminderRepository
import com.yonababy.app.feature.spirit.data.repository.SpiritRepositoryImpl
import com.yonababy.app.feature.spirit.domain.repository.SpiritRepository
import com.yonababy.app.feature.watch.WearDataRelay
import com.yonababy.app.session.LocalCache
import com.yonababy.app.session.SessionCache
import com.yonababy.core.watchface.WatchFaceRelay
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class Bindings {
    @Binds @Singleton abstract fun forumRepository(impl: ForumRepositoryImpl): ForumRepository
    @Binds @Singleton abstract fun adsController(impl: AdsRuntime): AdsController
    @Binds @Singleton abstract fun deviceNotifications(impl: DeviceNotificationsImpl): DeviceNotifications
    @Binds @Singleton abstract fun reminderScheduler(impl: ReminderSchedulerImpl): ReminderScheduler
    @Binds @Singleton abstract fun dhikrRepository(impl: DhikrRepositoryImpl): DhikrRepository
    @Binds @Singleton abstract fun forumRewardGate(impl: AdsForumRewardGate): ForumRewardGate
    @Binds @Singleton abstract fun authRepository(impl: AuthRepositoryImpl): AuthRepository
    @Binds @Singleton abstract fun credentialGateway(impl: CredentialGatewayImpl): CredentialGateway
    @Binds @Singleton abstract fun userRepository(impl: UserRepositoryImpl): UserRepository
    @Binds @Singleton abstract fun pregnancyRepository(impl: PregnancyRepositoryImpl): PregnancyRepository
    @Binds @Singleton abstract fun dailyRepository(impl: DailyRepositoryImpl): DailyRepository
    @Binds @Singleton abstract fun dailyAlarm(impl: DailyReminder): DailyAlarm
    @Binds @Singleton abstract fun notificationRepository(impl: NotificationRepositoryImpl): NotificationRepository
    @Binds @Singleton abstract fun journalRepository(impl: JournalRepositoryImpl): JournalRepository
    @Binds @Singleton abstract fun journalPhotos(impl: JournalPhotoRepositoryImpl): JournalPhotoRepository
    @Binds @Singleton abstract fun reminderRepository(impl: ReminderRepositoryImpl): ReminderRepository
    @Binds @Singleton abstract fun hospitalBagRepository(impl: HospitalBagRepositoryImpl): HospitalBagRepository
    @Binds @Singleton abstract fun guideRepository(impl: GuideRepositoryImpl): GuideRepository
    @Binds @Singleton abstract fun prenatalRepository(impl: PrenatalRepositoryImpl): PrenatalRepository
    @Binds @Singleton abstract fun coupleRepository(impl: CoupleRepositoryImpl): CoupleRepository
    @Binds @Singleton abstract fun babyNameRepository(impl: BabyNameRepositoryImpl): BabyNameRepository
    @Binds @Singleton abstract fun spiritRepository(impl: SpiritRepositoryImpl): SpiritRepository
    @Binds @Singleton abstract fun sessionCache(impl: LocalCache): SessionCache
    @Binds @Singleton abstract fun analytics(impl: AnalyticsManager): Analytics
    @Binds @Singleton abstract fun analyticsSink(impl: FirebaseAnalyticsSink): AnalyticsSink
    @Binds @Singleton abstract fun analyticsConsent(impl: PreferencesAnalyticsConsent): AnalyticsConsent
    @Binds @Singleton abstract fun deviceLogout(impl: PushDeviceRegistration): DeviceLogout
    @Binds @Singleton abstract fun watchRelay(impl: WearDataRelay): WatchFaceRelay
}
