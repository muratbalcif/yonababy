package com.yonababy.app.feature.guide.data.repository

import android.content.Context
import com.google.gson.Gson
import com.yonababy.app.feature.guide.data.api.GuideApi
import com.yonababy.app.feature.guide.domain.repository.GuideRepository
import com.yonababy.app.feature.guide.model.GuideArticle
import com.yonababy.app.feature.guide.model.GuideCategory
import com.yonababy.app.feature.guide.model.GuidePage
import com.yonababy.app.feature.guide.model.GuideSuggested
import com.yonababy.app.network.networkCall
import com.yonababy.app.session.SessionManager
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class GuideRepositoryImpl @Inject constructor(
    private val api: GuideApi,
    private val session: SessionManager,
    @ApplicationContext context: Context,
) : GuideRepository {
    private val prefs = context.getSharedPreferences("yonababy.guide", Context.MODE_PRIVATE)
    private val gson = Gson()

    override suspend fun categories(): List<GuideCategory> = session.requireSession { networkCall { api.categories() } }

    override suspend fun page(category: String?, query: String?, saved: Boolean, offset: Int): GuidePage =
        session.requireSession { networkCall { api.page(category, query, if (saved) "1" else null, offset) } }

    override suspend fun suggested(): GuideSuggested = session.requireSession { networkCall { api.suggested() } }

    override suspend fun detail(slug: String): GuideArticle = session.requireSession {
        try {
            val article = networkCall { api.detail(slug) }
            prefs.edit().putString(key(slug), gson.toJson(article)).apply()
            article
        } catch (error: Exception) {
            cached(slug) ?: throw error
        }
    }

    override suspend fun setSaved(slug: String, saved: Boolean): GuideArticle = session.requireSession {
        val article = networkCall { if (saved) api.save(slug) else api.unsave(slug) }
        prefs.edit().putString(key(slug), gson.toJson(article)).apply()
        article
    }

    private fun cached(slug: String): GuideArticle? {
        val raw = prefs.getString(key(slug), null) ?: return null
        return runCatching { gson.fromJson(raw, GuideArticle::class.java) }.getOrNull()
    }

    private fun key(slug: String): String = "${session.userId()}:$slug"
}
