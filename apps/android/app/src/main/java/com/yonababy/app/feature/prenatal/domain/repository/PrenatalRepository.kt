package com.yonababy.app.feature.prenatal.domain.repository

import com.yonababy.app.feature.prenatal.model.PrenatalBoard
import com.yonababy.app.feature.prenatal.model.PrenatalWrite

interface PrenatalRepository {
    suspend fun load(): PrenatalBoard
    suspend fun add(body: PrenatalWrite): PrenatalBoard
    suspend fun update(id: String, body: PrenatalWrite): PrenatalBoard
    suspend fun remove(id: String): PrenatalBoard
    suspend fun attach(id: String, bytes: ByteArray, mimeType: String, fileName: String): PrenatalBoard
}
