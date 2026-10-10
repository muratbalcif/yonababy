package com.yonababy.app.di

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
}
