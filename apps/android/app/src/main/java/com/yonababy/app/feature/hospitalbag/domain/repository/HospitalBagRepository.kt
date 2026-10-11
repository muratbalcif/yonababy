package com.yonababy.app.feature.hospitalbag.domain.repository

import com.yonababy.app.feature.hospitalbag.model.HospitalBag
import com.yonababy.app.feature.hospitalbag.model.HospitalBagWrite

interface HospitalBagRepository {
    suspend fun load(): HospitalBag
    suspend fun add(body: HospitalBagWrite): HospitalBag
    suspend fun update(id: String, body: HospitalBagWrite): HospitalBag
    suspend fun remove(id: String): HospitalBag
    suspend fun reset(): HospitalBag
}
