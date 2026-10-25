package com.yonababy.app.feature.guide.domain.repository

import com.yonababy.app.feature.guide.model.GuideArticle
import com.yonababy.app.feature.guide.model.GuideCategory
import com.yonababy.app.feature.guide.model.GuidePage
import com.yonababy.app.feature.guide.model.GuideSuggested

interface GuideRepository {
    suspend fun categories(): List<GuideCategory>
    suspend fun page(category: String?, query: String?, saved: Boolean, offset: Int): GuidePage
    suspend fun suggested(): GuideSuggested
    suspend fun detail(slug: String): GuideArticle
    suspend fun setSaved(slug: String, saved: Boolean): GuideArticle
}
