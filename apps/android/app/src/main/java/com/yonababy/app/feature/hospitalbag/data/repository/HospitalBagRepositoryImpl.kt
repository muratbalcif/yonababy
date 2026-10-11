package com.yonababy.app.feature.hospitalbag.data.repository

import com.yonababy.app.feature.hospitalbag.data.api.HospitalBagApi
import com.yonababy.app.feature.hospitalbag.domain.repository.HospitalBagRepository
import com.yonababy.app.feature.hospitalbag.model.HospitalBag
import com.yonababy.app.feature.hospitalbag.model.HospitalBagWrite
import com.yonababy.app.network.networkCall
import com.yonababy.app.session.SessionManager
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class HospitalBagRepositoryImpl @Inject constructor(
    private val api: HospitalBagApi,
    private val session: SessionManager,
) : HospitalBagRepository {
    override suspend fun load(): HospitalBag = call { api.bag() }
    override suspend fun add(body: HospitalBagWrite): HospitalBag = call { api.add(body) }
    override suspend fun update(id: String, body: HospitalBagWrite): HospitalBag = call { api.update(id, body) }
    override suspend fun remove(id: String): HospitalBag = call { api.remove(id) }
    override suspend fun reset(): HospitalBag = call { api.reset() }

    private suspend fun call(block: suspend () -> HospitalBag): HospitalBag =
        session.requireSession { networkCall(block) }
}
