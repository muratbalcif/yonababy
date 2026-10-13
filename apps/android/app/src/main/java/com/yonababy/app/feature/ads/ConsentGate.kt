package com.yonababy.app.feature.ads

import android.app.Activity
import android.content.Context
import android.util.Log
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import com.yonababy.app.feature.ads.model.ConsentStatus

internal class ConsentGate(context: Context) {
    private val info: ConsentInformation = UserMessagingPlatform.getConsentInformation(context)

    fun update(activity: Activity, onResult: (ConsentStatus, Boolean, Boolean) -> Unit) {
        if (activity.isFinishing || activity.isDestroyed) {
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
                    UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { formError ->
                        if (formError != null) Log.w("YonaBabyAds", "UMP_FORM_FAILED code=${formError.errorCode} message=${formError.message}")
                        Log.i("YonaBabyAds", "UMP_RESULT status=${info.consentStatus} canRequestAds=${info.canRequestAds()}")
                        onResult(readStatus(), info.canRequestAds(), privacyRequired())
                    }
                },
                { error ->
                    Log.w("YonaBabyAds", "UMP_UPDATE_FAILED code=${error.errorCode} message=${error.message} cachedCanRequestAds=${info.canRequestAds()}")
                    onResult(readStatus(), info.canRequestAds(), privacyRequired())
                },
            )
        } catch (error: RuntimeException) {
            Log.e("YonaBabyAds", "UMP_UPDATE_EXCEPTION", error)
            onResult(readStatus(), info.canRequestAds(), privacyRequired())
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
