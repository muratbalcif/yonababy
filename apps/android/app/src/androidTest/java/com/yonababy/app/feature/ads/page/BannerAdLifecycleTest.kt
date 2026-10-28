package com.yonababy.app.feature.ads.page

import android.view.View
import android.view.ViewGroup
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import com.google.android.gms.ads.AdView
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class BannerAdLifecycleTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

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

    @Test
    fun bannerUsesItsSlotWidthAfterResizingAndHidesBelowMinimumWidth() {
        val width = mutableStateOf(360.dp)
        compose.setContent {
            CompositionLocalProvider(LocalAdsOpen provides true) {
                Column(Modifier.width(width.value)) { BannerAd() }
            }
        }
        for (slotWidth in listOf(360, 320, 280, 360)) {
            compose.runOnIdle { width.value = slotWidth.dp }
            compose.waitForIdle()
            compose.runOnIdle {
                val banners = bannersIn(compose.activity.window.decorView)
                if (slotWidth < 320) {
                    assertEquals("A narrow slot must not request an oversized banner", 0, banners.size)
                } else {
                    assertEquals(1, banners.size)
                    assertEquals(slotWidth, banners.single().adSize?.width)
                }
            }
        }
    }

    private fun bannersIn(view: View): List<AdView> = when (view) {
        is AdView -> listOf(view)
        is ViewGroup -> (0 until view.childCount).flatMap { bannersIn(view.getChildAt(it)) }
        else -> emptyList()
    }
}
