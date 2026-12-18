package com.yonababy.app.feature.babyname.domain.repository

import com.yonababy.app.feature.babyname.model.BabyNamePage
import com.yonababy.app.feature.babyname.model.BabyNameQuery
import com.yonababy.app.feature.babyname.model.BabyTrait
import com.yonababy.app.feature.pregnancy.model.PregnancySnapshot

interface BabyNameRepository {
    suspend fun babyNameTraits(): List<BabyTrait>

    suspend fun babyNames(query: BabyNameQuery, cursor: String?): BabyNamePage

    suspend fun favoriteBabyName(id: String, favorite: Boolean)

    suspend fun saveBabyName(name: String): PregnancySnapshot
}
