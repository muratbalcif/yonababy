package com.yonababy.app.feature.dhikr.domain.repository

interface DhikrRepository {
    fun read(userId: String): String?

    fun write(userId: String, raw: String)
}
