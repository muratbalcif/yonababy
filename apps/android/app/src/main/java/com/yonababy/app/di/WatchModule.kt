package com.yonababy.app.di

import com.yonababy.app.feature.watch.DhikrSync
import com.yonababy.app.feature.watch.WearDhikrSync
import com.yonababy.core.watchface.WatchFaceBook
import com.yonababy.core.watchface.WatchFaceRelay
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object WatchModule {
    @Provides
    @Singleton
    fun watchFaceBook(relay: WatchFaceRelay): WatchFaceBook = WatchFaceBook(relay)

    @Provides
    @Singleton
    fun dhikrSync(sync: WearDhikrSync): DhikrSync = sync
}
