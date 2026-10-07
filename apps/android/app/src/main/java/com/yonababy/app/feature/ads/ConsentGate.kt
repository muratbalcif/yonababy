package com.yonababy.app.feature.ads

import android.app.Activity
import android.content.Context
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import com.yonababy.app.feature.ads.model.ConsentStatus

internal class ConsentGate(context: Context) {
    private val info: ConsentInformation = UserMessagingPlatform.getConsentInformation(context)

    fun update(activity: Activity, onResult: (ConsentStatus, Boolean, Boolean) -> Unit) {
        if (activity.isFinishing) {
            onResult(ConsentStatus.Unknown, false, false)
            return
        }
        val params = ConsentRequestParameters.Builder()
            .setTagForUnderAgeOfConsent(false)
            .build()
        try {
            info.requestConsentInfoUpdate(
                activity,
                params,
                {
                    UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { _ ->
                        onResult(readStatus(), info.canRequestAds(), privacyRequired())
                    }
                },
                { _ ->
                    onResult(ConsentStatus.Unknown, false, false)
                },
            )
        } catch (error: RuntimeException) {
            onResult(ConsentStatus.Unknown, false, false)
        }
    }

    fun showPrivacy(activity: Activity, onResult: (ConsentStatus, Boolean, Boolean) -> Unit) {
        if (activity.isFinishing || !privacyRequired()) {
            onResult(readStatus(), info.canRequestAds(), privacyRequired())
            return
        }
        try {
            UserMessagingPlatform.showPrivacyOptionsForm(activity) { _ ->
                onResult(readStatus(), info.canRequestAds(), privacyRequired())
            }
        } catch (error: RuntimeException) {
            onResult(ConsentStatus.Unknown, false, privacyRequired())
        }
    }

    private fun privacyRequired(): Boolean {
        return info.privacyOptionsRequirementStatus == ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED
    }

    private fun readStatus(): ConsentStatus = when (info.consentStatus) {
        ConsentInformation.ConsentStatus.REQUIRED -> ConsentStatus.Required
        ConsentInformation.ConsentStatus.OBTAINED -> ConsentStatus.Obtained
        ConsentInformation.ConsentStatus.NOT_REQUIRED -> ConsentStatus.NotRequired
        else -> ConsentStatus.Unknown
    }
}
