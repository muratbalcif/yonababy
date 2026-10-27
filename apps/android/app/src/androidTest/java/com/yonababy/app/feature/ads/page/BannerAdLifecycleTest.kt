package com.yonababy.app.feature.ads.page

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.junit4.createComposeRule
import org.junit.Rule
import org.junit.Test

class BannerAdLifecycleTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun multipleBannerSlotsCanAttachAtTheSameTime() {
        compose.setContent {
            CompositionLocalProvider(LocalAdsOpen provides true) {
                Column {
                    BannerAd()
                    BannerAd()
                }
            }
        }
        compose.waitForIdle()
    }

    @Test
    fun bannerCanBeRemovedAndMountedAgain() {
        val visible = mutableStateOf(true)
        compose.setContent {
            CompositionLocalProvider(LocalAdsOpen provides true) {
                if (visible.value) BannerAd()
            }
        }
        repeat(3) {
            compose.runOnIdle { visible.value = false }
            compose.waitForIdle()
            compose.runOnIdle { visible.value = true }
            compose.waitForIdle()
        }
    }
}
