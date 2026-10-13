package com.yonababy.app.feature.forum.data

import android.content.Context
import com.yonababy.app.api.apiGson
import com.yonababy.app.feature.forum.model.ForumPromptBoard
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ForumPromptStore @Inject constructor(@ApplicationContext context: Context) {
    private val prefs = context.getSharedPreferences("yonababy.forum.prompts", Context.MODE_PRIVATE)

    fun read(): ForumPromptBoard? {
        val raw = prefs.getString(key, null) ?: return null
        return runCatching { apiGson.fromJson(raw, ForumPromptBoard::class.java) }.getOrNull()
    }

    fun save(board: ForumPromptBoard) {
        prefs.edit().putString(key, apiGson.toJson(board)).apply()
    }

    private companion object {
        const val key = "board"
    }
}
