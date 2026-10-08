package com.yonababy.app.di

import com.yonababy.app.feature.ads.AdsForumRewardGate
import com.yonababy.app.feature.forum.data.ForumRepositoryImpl
import com.yonababy.app.feature.forum.domain.ForumRepository
import com.yonababy.app.feature.forum.domain.ForumRewardGate
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class Bindings {
    @Binds
    @Singleton
    abstract fun forumRepository(impl: ForumRepositoryImpl): ForumRepository

    @Binds
    @Singleton
    abstract fun forumRewardGate(impl: AdsForumRewardGate): ForumRewardGate
}
