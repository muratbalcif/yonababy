package com.yonababy.app.feature.guide.state

import com.yonababy.app.feature.guide.model.GuideArticle
import com.yonababy.app.feature.guide.model.GuideCard
import com.yonababy.app.feature.guide.model.GuideCategory

data class GuideUi(
    val loading: Boolean = false,
    val error: String? = null,
    val offline: Boolean = false,
    val categories: List<GuideCategory> = emptyList(),
    val category: String? = null,
    val query: String = "",
    val savedOnly: Boolean = false,
    val items: List<GuideCard> = emptyList(),
    val nextOffset: Int? = null,
    val suggested: List<GuideCard> = emptyList(),
    val suggestedReady: Boolean = false,
    val suggestedUserId: String? = null,
    val notice: String = "",
    val article: GuideArticle? = null,
)
