package com.yonababy.app.feature.profile

import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.yonababy.app.R
import com.yonababy.app.api.DeletionGlance
import com.yonababy.app.feature.daily.model.dailyCategoryLabel
import com.yonababy.app.feature.auth.page.DeletionScreen
import com.yonababy.app.feature.forum.model.ForumReply
import com.yonababy.app.feature.pregnancy.model.PregnancySnapshot
import com.yonababy.app.feature.profile.page.ProfileEditScreen
import com.yonababy.app.feature.profile.page.ProfileHubScreen
import com.yonababy.app.feature.profile.page.ProfileSettingsMenus
import com.yonababy.app.feature.profile.state.ProfileCommunityUi
import com.yonababy.app.feature.settings.page.AboutScreen
import com.yonababy.app.feature.settings.page.AccountScreen
import com.yonababy.app.feature.settings.page.AppPreferencesScreen
import com.yonababy.app.feature.settings.page.NotificationSettingsScreen
import com.yonababy.app.feature.settings.page.PrivacyScreen
import com.yonababy.app.feature.settings.page.SupportScreen
import com.yonababy.app.state.UiState
import com.yonababy.app.ui.YonababyTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.io.File

class ProfileSettingsScreenTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val member = UiState(
        userId = "u1", role = "user", email = "ornek@example.com", name = "Örnek Kullanıcı", displayName = "Örnek Kullanıcı",
        emailVerified = false, hasPassword = true,
        pregnancy = PregnancySnapshot("2026-09-03", "2027-06-10", 14, 1, null, trimester = 2),
    )
    private val community = ProfileCommunityUi(
        guest = false, ready = true, nickname = "ornekanne", topicCount = 3, replyCount = 12, unreadReplyCount = 1,
        replies = listOf(ForumReply("r1", "t1", "Örnek yanıt metni burada en fazla üç satır görünür.", "visible", "örneküye", 0, false, "2026-12-03T08:00:00Z", topicTitle = "Örnek konu başlığı", read = false)),
    )

    @Test
    fun screensFitNormalAndLargeText() {
        val pending = member.copy(deletion = DeletionGlance("pending", "2026-12-10T09:00:00.000Z"))
        val screens = listOf<Pair<String, @Composable () -> Unit>>(
            "profile" to { ProfileHubScreen(member, {}, {}, {}, {}, {}, {}, {}, {}, community = community) },
            "profile-guest" to { ProfileHubScreen(UiState(), {}, {}, {}, {}, {}, {}, {}, {}) },
            "settings" to {
                Column(Modifier.verticalScroll(rememberScrollState()).padding(20.dp, 8.dp), Arrangement.spacedBy(12.dp)) {
                    ProfileSettingsMenus(member, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {})
                }
            },
            "edit" to { ProfileEditScreen(member) { _, _ -> } },
            "account" to { AccountScreen(member, {}, {}, {}, {}, {}, {}, {}, {}) },
            "notices" to { NotificationSettingsScreen(member, { _, _ -> }, { _, _ -> }, {}, {}) {} },
            "preferences" to { AppPreferencesScreen(member) { _, _ -> } },
            "privacy" to { PrivacyScreen() },
            "support" to { SupportScreen() },
            "about" to { AboutScreen() },
            "deletion" to { DeletionScreen(pending, {}, {}) },
        )
        val current = mutableStateOf(screens.first())
        val size = mutableStateOf(411 to 1f)
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, size.value.second)) {
                YonababyTheme {
                    Box(Modifier.width(size.value.first.dp).testTag("page")) { current.value.second() }
                }
            }
        }
        for (next in listOf(411 to 1f, 320 to 1.5f)) {
            size.value = next
            for (screen in screens) {
                current.value = screen
                capture("${screen.first}-${next.first}")
            }
        }
    }

    @Test
    fun noticeTimeIsPickedAndSaved() {
        val saved = mutableListOf<Pair<Boolean, String>>()
        val toggled = mutableListOf<Pair<String, Boolean>>()
        compose.setContent {
            YonababyTheme {
                NotificationSettingsScreen(member.copy(dailyTime = "08:30"), { on, time -> saved += on to time }, { key, on -> toggled += key to on }, {}, {}) {}
            }
        }
        compose.onNodeWithText(compose.activity.getString(R.string.notification_time, "08:30")).performScrollTo().performClick()
        compose.onNodeWithText(compose.activity.getString(R.string.common_save)).performClick()
        compose.onNodeWithText(dailyCategoryLabel("growth")).performScrollTo().performClick()
        assertEquals(listOf(true to "08:30"), saved)
        assertEquals(listOf("growth" to false), toggled)
    }

    private fun capture(name: String) {
        compose.waitForIdle()
        File(compose.activity.getExternalFilesDir(null), "$name.png").outputStream().use {
            compose.onNodeWithTag("page").captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }
}
