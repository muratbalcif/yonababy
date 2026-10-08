package com.yonababy.app.feature.dhikr.data.repository

import com.yonababy.app.feature.dhikr.domain.repository.DhikrRepository
import com.yonababy.app.session.LocalCache
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DhikrRepositoryImpl @Inject constructor(
    private val cache: LocalCache,
) : DhikrRepository {
    override fun read(userId: String): String? = cache.readDhikr(userId)

    override fun write(userId: String, raw: String) = cache.writeDhikr(userId, raw)
}
