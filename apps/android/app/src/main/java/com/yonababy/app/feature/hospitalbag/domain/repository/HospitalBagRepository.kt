package com.yonababy.app.feature.hospitalbag.domain.repository

import com.yonababy.app.feature.hospitalbag.model.HospitalBag
import com.yonababy.app.feature.hospitalbag.model.HospitalBagApply
import com.yonababy.app.feature.hospitalbag.model.HospitalBagGuide
import com.yonababy.app.feature.hospitalbag.model.HospitalBagList
import com.yonababy.app.feature.hospitalbag.model.HospitalBagListDetail
import com.yonababy.app.feature.hospitalbag.model.HospitalBagWrite

interface HospitalBagRepository {
    suspend fun load(): HospitalBag
    suspend fun add(body: HospitalBagWrite): HospitalBag
    suspend fun update(id: String, body: HospitalBagWrite): HospitalBag
    suspend fun remove(id: String): HospitalBag
    suspend fun reset(): HospitalBag
    suspend fun lists(): List<HospitalBagList>
    suspend fun list(code: String): HospitalBagListDetail
    suspend fun applyList(code: String, itemIds: List<String>?): HospitalBagApply
    suspend fun guides(): List<HospitalBagGuide>
}
