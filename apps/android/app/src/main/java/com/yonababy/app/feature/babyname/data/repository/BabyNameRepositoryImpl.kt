package com.yonababy.app.feature.babyname.data.repository

import com.yonababy.app.api.YonababyApi
import com.yonababy.app.feature.babyname.domain.repository.BabyNameRepository
import com.yonababy.app.feature.babyname.model.BabyNamePage
import com.yonababy.app.feature.babyname.model.BabyNameQuery
import com.yonababy.app.feature.babyname.model.BabyTrait
import com.yonababy.app.feature.pregnancy.model.PregnancySnapshot
import com.yonababy.app.session.SessionManager
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BabyNameRepositoryImpl @Inject constructor(
    private val api: YonababyApi,
    private val session: SessionManager,
) : BabyNameRepository {
    override suspend fun babyNameTraits(): List<BabyTrait> = session.requireSession { api.babyNameTraits() }

    override suspend fun babyNames(query: BabyNameQuery, cursor: String?): BabyNamePage =
        session.requireSession { api.babyNames(query, cursor) }

    override suspend fun favoriteBabyName(id: String, favorite: Boolean) {
        session.requireSession { api.favoriteBabyName(id, favorite) }
    }

    override suspend fun saveBabyName(name: String): PregnancySnapshot = session.requireSession { api.saveBabyName(name) }
}
