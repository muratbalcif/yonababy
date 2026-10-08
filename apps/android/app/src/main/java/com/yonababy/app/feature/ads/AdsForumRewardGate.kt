package com.yonababy.app.feature.ads

import com.yonababy.app.feature.ads.model.AdGate
import com.yonababy.app.feature.forum.domain.ForumRewardGate
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AdsForumRewardGate @Inject constructor(
    private val ads: AdsRuntime,
) : ForumRewardGate {
    override fun topicNeedsReward(userId: String, adsEnabled: Boolean): Boolean =
        ads.topicGate(userId, premium = !adsEnabled) == AdGate.Rewarded

    override fun replyNeedsReward(userId: String, adsEnabled: Boolean): Boolean =
        ads.replyGate(userId, premium = !adsEnabled) == AdGate.Rewarded

    override fun commitTopic(userId: String, adsEnabled: Boolean, rewarded: Boolean) {
        ads.commitTopic(userId, premium = !adsEnabled, rewarded)
    }

    override fun commitReply(userId: String, adsEnabled: Boolean, rewarded: Boolean) {
        ads.commitReply(userId, premium = !adsEnabled, rewarded)
    }
}
