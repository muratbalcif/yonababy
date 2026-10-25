package com.yonababy.app.feature.prenatal.data.repository

import com.yonababy.app.feature.prenatal.data.api.PrenatalApi
import com.yonababy.app.feature.prenatal.domain.repository.PrenatalRepository
import com.yonababy.app.feature.prenatal.model.PrenatalBoard
import com.yonababy.app.feature.prenatal.model.PrenatalWrite
import com.yonababy.app.network.networkCall
import com.yonababy.app.session.SessionManager
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PrenatalRepositoryImpl @Inject constructor(
    private val api: PrenatalApi,
    private val session: SessionManager,
) : PrenatalRepository {
    override suspend fun load(): PrenatalBoard = call { api.board() }
    override suspend fun add(body: PrenatalWrite): PrenatalBoard = call { api.add(body) }
    override suspend fun update(id: String, body: PrenatalWrite): PrenatalBoard = call { api.update(id, body) }
    override suspend fun remove(id: String): PrenatalBoard = call { api.remove(id) }

    override suspend fun attach(id: String, bytes: ByteArray, mimeType: String, fileName: String): PrenatalBoard =
        session.requireSession {
            networkCall { api.attach(id, fileName, bytes.toRequestBody(mimeType.toMediaType())) }
            networkCall { api.board() }
        }

    private suspend fun call(block: suspend () -> PrenatalBoard): PrenatalBoard =
        session.requireSession { networkCall(block) }
}
