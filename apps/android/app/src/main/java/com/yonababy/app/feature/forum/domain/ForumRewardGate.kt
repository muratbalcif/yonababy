package com.yonababy.app.feature.forum.domain

interface ForumRewardGate {
    fun topicNeedsReward(userId: String, adsEnabled: Boolean): Boolean
    fun replyNeedsReward(userId: String, adsEnabled: Boolean): Boolean
    fun commitTopic(userId: String, adsEnabled: Boolean, rewarded: Boolean)
    fun commitReply(userId: String, adsEnabled: Boolean, rewarded: Boolean)
}
