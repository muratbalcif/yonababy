package com.yonababy.app.forum

import org.json.JSONObject

data class ForumCategory(
    val id: String,
    val name: String,
    val description: String?,
)

data class ForumTopic(
    val id: String,
    val title: String,
    val body: String?,
    val status: String,
    val categoryId: String,
    val categoryName: String,
    val nickname: String,
    val replyCount: Int,
    val likeCount: Int,
    val liked: Boolean,
    val lastActivityAt: String,
    val createdAt: String,
)

data class ForumReply(
    val id: String,
    val topicId: String,
    val body: String,
    val status: String,
    val nickname: String,
    val likeCount: Int,
    val liked: Boolean,
    val createdAt: String,
)

data class ForumCatalog(
    val notice: String?,
    val categories: List<ForumCategory>,
)

data class ForumTopicPage(
    val items: List<ForumTopic>,
    val page: Int,
    val hasMore: Boolean,
)

data class ForumTopicDetail(
    val notice: String?,
    val topic: ForumTopic,
    val replies: List<ForumReply>,
    val page: Int,
    val hasMore: Boolean,
)

data class ForumReplyPage(
    val items: List<ForumReply>,
    val page: Int,
    val hasMore: Boolean,
)

data class ForumLikeResult(val liked: Boolean, val likeCount: Int)

data class ForumSelf(
    val nickname: String?,
    val topics: List<ForumTopic>,
    val replies: List<ForumReply>,
) {
    val topicIds: Set<String> = topics.map { it.id }.toSet()
    val replyIds: Set<String> = replies.map { it.id }.toSet()
}

fun parseForumCatalog(body: String): ForumCatalog {
    val json = JSONObject(body)
    val rows = json.optJSONArray("categories")
    val categories = buildList {
        if (rows != null) {
            for (index in 0 until rows.length()) {
                val row = rows.getJSONObject(index)
                add(
                    ForumCategory(
                        id = row.optString("id"),
                        name = row.optString("name"),
                        description = optionalString(row, "description"),
                    ),
                )
            }
        }
    }
    return ForumCatalog(json.optString("notice").ifBlank { null }, categories)
}

fun parseForumTopicPage(body: String): ForumTopicPage {
    val json = JSONObject(body)
    return ForumTopicPage(parseTopics(json), json.optInt("page", 1), json.optBoolean("hasMore"))
}

fun parseForumTopicDetail(body: String): ForumTopicDetail {
    val json = JSONObject(body)
    val replies = json.optJSONArray("replies")
    return ForumTopicDetail(
        notice = json.optString("notice").ifBlank { null },
        topic = parseForumTopic(json.getJSONObject("topic")),
        replies = parseReplies(replies),
        page = json.optInt("page", 1),
        hasMore = json.optBoolean("hasMore"),
    )
}

fun parseForumReplyPage(body: String): ForumReplyPage {
    val json = JSONObject(body)
    return ForumReplyPage(parseReplies(json.optJSONArray("items")), json.optInt("page", 1), json.optBoolean("hasMore"))
}

fun parseForumTopic(json: JSONObject): ForumTopic {
    val category = json.optJSONObject("category")
    val author = json.optJSONObject("author")
    return ForumTopic(
        id = json.optString("id"),
        title = json.optString("title"),
        body = if (json.has("body") && !json.isNull("body")) json.optString("body").ifBlank { null } else null,
        status = json.optString("status", "visible"),
        categoryId = category?.optString("id").orEmpty(),
        categoryName = category?.optString("name").orEmpty(),
        nickname = author?.optString("nickname").orEmpty().ifBlank { "Üye" },
        replyCount = json.optInt("replyCount"),
        likeCount = json.optInt("likeCount"),
        liked = json.optBoolean("liked"),
        lastActivityAt = json.optString("lastActivityAt"),
        createdAt = json.optString("createdAt"),
    )
}

fun parseForumReply(json: JSONObject): ForumReply {
    val author = json.optJSONObject("author")
    return ForumReply(
        id = json.optString("id"),
        topicId = json.optString("topicId"),
        body = json.optString("body"),
        status = json.optString("status", "visible"),
        nickname = author?.optString("nickname").orEmpty().ifBlank { "Üye" },
        likeCount = json.optInt("likeCount"),
        liked = json.optBoolean("liked"),
        createdAt = json.optString("createdAt"),
    )
}

fun parseForumLike(body: String): ForumLikeResult {
    val json = JSONObject(body)
    return ForumLikeResult(json.optBoolean("liked"), json.optInt("likeCount"))
}

fun parseForumSelf(body: String): ForumSelf {
    val json = JSONObject(body)
    val topics = json.optJSONArray("topics")
    return ForumSelf(
        nickname = optionalString(json, "nickname"),
        topics = buildList {
            if (topics != null) {
                for (index in 0 until topics.length()) {
                    add(parseForumTopic(topics.getJSONObject(index)))
                }
            }
        },
        replies = parseReplies(json.optJSONArray("replies")),
    )
}

private fun optionalString(json: JSONObject, key: String): String? {
    if (!json.has(key) || json.isNull(key)) return null
    return json.optString(key).ifBlank { null }
}

private fun parseTopics(json: JSONObject): List<ForumTopic> {
    val items = json.optJSONArray("items") ?: return emptyList()
    return buildList {
        for (index in 0 until items.length()) {
            add(parseForumTopic(items.getJSONObject(index)))
        }
    }
}

private fun parseReplies(items: org.json.JSONArray?): List<ForumReply> {
    if (items == null) return emptyList()
    return buildList {
        for (index in 0 until items.length()) {
            add(parseForumReply(items.getJSONObject(index)))
        }
    }
}
