package com.yonababy.app.feature.ads

import android.app.Activity
import com.yonababy.app.feature.ads.model.AdsEligibility
import kotlinx.coroutines.flow.StateFlow

interface AdsController {
    val eligibility: StateFlow<AdsEligibility>

    fun attach(activity: Activity?)

    fun noteAccount(userId: String)

    fun onNavigationReady()

    fun showPrivacyOptions(activity: Activity?)

    fun showRewarded(activity: Activity?, onReward: () -> Unit, onDismiss: () -> Unit, onUnavailable: () -> Unit)

    fun showPhotoReward(
        activity: Activity?,
        customData: String,
        onReward: () -> Unit,
        onDismiss: () -> Unit,
        onUnavailable: () -> Unit,
    )
}
