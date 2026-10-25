package com.yonababy.app.feature.profile.page

import com.yonababy.core.watchface.localization.localized

import androidx.compose.ui.res.stringResource
import com.yonababy.app.R
import com.yonababy.core.designsystem.theme.HeroTitle
import com.yonababy.core.designsystem.theme.ScreenTitle
import com.yonababy.core.designsystem.theme.SectionTitle
import com.yonababy.core.designsystem.theme.CardTitle
import com.yonababy.core.designsystem.theme.BodyLarge
import com.yonababy.core.designsystem.theme.BodySmall
import com.yonababy.core.designsystem.theme.ButtonLabel

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yonababy.app.feature.pregnancy.model.formatIsoDateTr
import com.yonababy.app.feature.profile.model.emailVerificationLabel
import com.yonababy.app.feature.profile.model.showsSignOut
import com.yonababy.app.feature.profile.model.profileMonogram
import com.yonababy.app.feature.profile.model.splitProfileName
import com.yonababy.app.feature.profile.state.ProfileCommunityTab
import com.yonababy.app.feature.profile.state.ProfileCommunityUi
import com.yonababy.app.state.UiState
import com.yonababy.app.ui.*

@Composable
fun ProfileHubScreen(
    state: UiState,
    onEdit: () -> Unit,
    onPregnancy: () -> Unit,
    onSettings: () -> Unit,
    onCouple: () -> Unit,
    onRegister: () -> Unit,
    onLogin: () -> Unit,
    onSupport: () -> Unit,
    onSignOut: () -> Unit,
    onStory: () -> Unit = {},
    community: ProfileCommunityUi = ProfileCommunityUi(),
    onCommunity: (ProfileCommunityTab) -> Unit = {},
    onCommunityRetry: () -> Unit = {},
    onOpenTopic: (String, String?) -> Unit = { _, _ -> },
    onUnfollow: (String) -> Unit = {},
    onLoadMore: () -> Unit = {},
    onJournal: () -> Unit = {},
    onFavorites: () -> Unit = {},
    onBabyName: () -> Unit = {},
    onNotifications: () -> Unit = {},
    onPrivacy: () -> Unit = {},
    onDeletion: () -> Unit = {},
    onHospitalBag: () -> Unit = {},
    onPrenatal: () -> Unit = {},
) {
    val copyEditProfile = stringResource(R.string.edit_profile)
    val copySettings1 = stringResource(R.string.settings)
    val copyFrequentlyAskedQuestions2 = stringResource(R.string.frequently_asked_questions)
    val pregnancy = state.pregnancy
    val week = pregnancy?.week
    val day = pregnancy?.day

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        if (state.busy) {
            Text(stringResource(R.string.common_loading_done), style = BodySmall, color = MutedInk)
        }

        ProfileHeader(state, community.nickname, onEdit)

        state.notice?.let { InfoCard(it) }
        state.error?.let { Text(it, style = BodySmall, color = ErrorRed) }

        ProfileCommunitySection(community, onCommunity, onCommunityRetry, onOpenTopic, onUnfollow, onLoadMore)

        AccountCard(
            state = state,
            onRegister = onRegister,
            onLogin = onLogin,
        )
        if (showsSignOut(state.role)) {
            SecondaryButton(stringResource(R.string.sign_out), enabled = !state.busy, onClick = onSignOut)
        }
    }
}

@Composable
private fun ProfileHeader(state: UiState, forumName: String?, onEdit: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ProfileMonogram(state.name)

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = if (state.role == "guest") stringResource(R.string.guest_session) else state.name, style = SectionTitle,
                color = Ink,
                maxLines = 2,
            )
            if (state.role != "guest" && !forumName.isNullOrBlank()) {
                Text(stringResource(R.string.profile_forum_name, forumName), style = BodySmall, color = MutedInk, maxLines = 1)
            }
            val week = state.pregnancy?.week
            val trimester = state.pregnancy?.trimester
            if (state.role != "guest" && week != null) {
                val weekLine = stringResource(R.string.profile_week_line, week)
                val trimesterLine = if (trimester != null && trimester in 1..3) stringResource(R.string.trimester_chip, trimester) else null
                Text(listOfNotNull(weekLine, trimesterLine).joinToString(" · "), style = BodySmall, color = MutedInk, maxLines = 2)
            }
            if (state.role != "guest") {
                Text(stringResource(R.string.edit_profile), style = ButtonLabel, color = DeepRose, modifier = Modifier.clickable { onEdit() })
            }
        }
    }
}

@Composable
private fun PregnancyCard(
    week: Int?,
    day: Int?,
    dueDate: String?,
    message: String?,
    enabled: Boolean,
    born: Boolean = false,
    birthDate: String? = null,
    babyName: String? = null,
    onClick: () -> Unit,
    onBirth: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = ClayWash),
        onClick = onClick,
        enabled = enabled,
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column {
                    Text(
                        stringResource(R.string.my_journey), style = BodySmall,
                        color = MutedInk,
                        letterSpacing = 1.sp,
                    )
                    Text(
                        when {
                            born -> babyName?.takeIf { it.isNotBlank() } ?: localized("loc_weekpresentation_dogum_kaydi")
                            week != null && day != null -> localized("loc_pregnancysessionviewmodel_hafta_gun", week, day)
                            else -> localized("loc_profilescreens_gebelik_bilgilerin")
                        },
                        style = ScreenTitle,
                        color = Ink,
                    )
                }

                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(White),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(stringResource(R.string.loc_profilescreens_), fontSize = 25.sp)
                }
            }

            if (born) {
                birthDate?.let {
                    Text(stringResource(R.string.loc_birthscreens_dogum_tarihi, formatIsoDateTr(it)), style = BodySmall, color = MutedInk)
                }
                Text(stringResource(R.string.pregnancy_story), style = ButtonLabel, color = DeepRose)
            } else if (week != null) {
                val progress = week.coerceIn(0, 40) / 40f
                LinearProgressIndicator(
                    progress = progress,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(8.dp)),
                    color = Clay,
                    trackColor = White,
                )

                dueDate?.let {
                    Text(
                        localized("loc_homesections_tahmini_dogum", formatIsoDateTr(it)), style = BodySmall,
                        color = MutedInk,
                    )
                }
            } else {
                val addDateMessage = stringResource(R.string.add_pregnancy_date_see_week_estimated)
                Text(
                    message ?: addDateMessage, style = BodySmall,
                    color = MutedInk,
                )
            }

            if (!born) {
                Text(
                    stringResource(R.string.edit_pregnancy_details), style = ButtonLabel,
                    color = DeepRose,
                )
                if (week != null) {
                    SecondaryButton(
                        localized("have_given_birth"),
                        enabled = enabled,
                        onClick = onBirth,
                    )
                }
            }
        }
    }
}

@Composable
internal fun ProfileSettingsMenus(
    state: UiState,
    onCouple: () -> Unit,
    onPregnancy: () -> Unit,
    onStory: () -> Unit,
    onBirth: () -> Unit,
    onHospitalBag: () -> Unit,
    onPrenatal: () -> Unit,
    onBabyName: () -> Unit,
    onJournal: () -> Unit,
    onFavorites: () -> Unit,
    onEdit: () -> Unit,
    onNotifications: () -> Unit,
    onPrivacy: () -> Unit,
    onPreferences: () -> Unit,
    onAccount: () -> Unit,
    onSupport: () -> Unit,
    onAbout: () -> Unit,
    onDeletion: () -> Unit,
    onCommunity: (ProfileCommunityTab) -> Unit,
) {
    val pregnancy = state.pregnancy
    val week = pregnancy?.week
    val day = pregnancy?.day
    CoupleCard(enabled = !state.busy, onClick = onCouple)
    SectionTitle(stringResource(R.string.profile_group_journey))
    PregnancyCard(
        week = week,
        day = day,
        dueDate = pregnancy?.dueDate,
        message = pregnancy?.message,
        enabled = !state.busy,
        born = pregnancy?.status == "born",
        birthDate = pregnancy?.birthDate,
        babyName = pregnancy?.babyName,
        onClick = if (pregnancy?.status == "born") onStory else onPregnancy,
        onBirth = onBirth,
    )
    SettingsCard {
        MenuRow(stringResource(R.string.hospital_bag_title), enabled = !state.busy, onClick = onHospitalBag)
        MenuRow(stringResource(R.string.prenatal_profile), enabled = !state.busy, onClick = onPrenatal)
        MenuRow(stringResource(R.string.profile_menu_baby_name), enabled = !state.busy, onClick = onBabyName)
        MenuRow(stringResource(R.string.profile_menu_journal), enabled = !state.busy, onClick = onJournal)
        MenuRow(stringResource(R.string.profile_menu_favorites), enabled = !state.busy, onClick = onFavorites)
    }
    SectionTitle(stringResource(R.string.profile_group_community))
    SettingsCard {
        MenuRow(stringResource(R.string.profile_community_title), enabled = !state.busy) { onCommunity(ProfileCommunityTab.Replies) }
        MenuRow(stringResource(R.string.profile_stat_topics), enabled = !state.busy) { onCommunity(ProfileCommunityTab.Topics) }
        MenuRow(stringResource(R.string.profile_stat_comments), enabled = !state.busy) { onCommunity(ProfileCommunityTab.Comments) }
        MenuRow(stringResource(R.string.profile_tab_following), enabled = !state.busy) { onCommunity(ProfileCommunityTab.Following) }
    }
    SectionTitle(stringResource(R.string.profile_group_account))
    SettingsCard {
        MenuRow(stringResource(R.string.edit_profile), enabled = !state.busy, onClick = onEdit)
        MenuRow(stringResource(R.string.account_security), enabled = !state.busy, onClick = onAccount)
        MenuRow(stringResource(R.string.profile_menu_notifications), enabled = !state.busy, onClick = onNotifications)
        MenuRow(stringResource(R.string.app_preferences), enabled = !state.busy, onClick = onPreferences)
        MenuRow(stringResource(R.string.profile_menu_privacy), enabled = !state.busy, onClick = onPrivacy)
        MenuRow(stringResource(R.string.frequently_asked_questions), enabled = !state.busy, onClick = onSupport)
        MenuRow(stringResource(R.string.about), enabled = !state.busy, onClick = onAbout)
        if (state.role != "guest") {
            MenuRow(stringResource(R.string.profile_menu_delete), enabled = !state.busy, onClick = onDeletion)
        }
    }
}

@Composable
private fun CoupleCard(enabled: Boolean, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
        onClick = onClick,
        enabled = enabled,
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(HeartWash),
                contentAlignment = Alignment.Center,
            ) {
                Text(stringResource(R.string.loc_babynamescreen_), color = DeepRose, fontSize = 22.sp)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.invite_partner), style = CardTitle, color = Ink)
                Text(stringResource(R.string.share_pregnancy_journey_partner), style = BodySmall, color = MutedInk)
            }
            Text(stringResource(R.string.loc_hospitalbagscreen__5), color = MutedInk, fontSize = 24.sp)
        }
    }
}

@Composable
private fun AccountCard(
    state: UiState,
    onRegister: () -> Unit,
    onLogin: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
    ) {
        Column(modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)) {
            if (state.role == "guest") {
                MenuRow(stringResource(R.string.create_account), enabled = !state.busy, onClick = onRegister)
                QuietLink(stringResource(R.string.already_have_account_sign), onClick = onLogin)
            } else {
                Text(
                    if (state.hasGoogle) localized("loc_profilescreens_google_hesabi_bagli") else localized("loc_profilescreens_hesabin_aktif"), style = BodySmall,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
                    color = MutedInk,
                )
            }
        }
    }
}

@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
    ) {
        Column(modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)) {
            content()
        }
    }
}

@Composable
private fun SectionTitle(title: String) {
    Text(title, style = SectionTitle, color = Ink)
}

@Composable
private fun InfoCard(text: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = SageWash),
    ) {
        Text(
            text, style = BodySmall,
            modifier = Modifier.padding(16.dp),
            color = Ink,
        )
    }
}

@Composable
private fun ProfileMonogram(name: String) {
    Box(
        Modifier
            .size(72.dp)
            .clip(CircleShape)
            .background(FuchsiaWash),
        contentAlignment = Alignment.Center,
    ) {
        Text(profileMonogram(name), style = HeroTitle, color = DeepFuchsia)
    }
}

@Composable
fun ProfileEditScreen(state: UiState, onSave: (String, String) -> Unit) {
    val parts = splitProfileName(state.displayName)
    var given by rememberSaveable { mutableStateOf(parts.first) }
    var family by rememberSaveable { mutableStateOf(parts.second) }
    val registered = state.role != "guest"

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (state.busy) Text(stringResource(R.string.loc_settingsscreens_kaydediliyor), style = BodyLarge, color = MutedInk)

        Text(stringResource(R.string.profile), style = ScreenTitle, color = Ink)
        Text(
            stringResource(R.string.keep_details_current_so_pregnancy_journey), style = BodySmall,
            color = MutedInk,
        )

        OutlinedTextField(given, { given = it }, Modifier.fillMaxWidth().aboveKeyboard(), label = { Text(stringResource(R.string.common_given_name)) }, singleLine = true)
        OutlinedTextField(family, { family = it }, Modifier.fillMaxWidth().aboveKeyboard(), label = { Text(stringResource(R.string.common_family_name)) }, singleLine = true)

        if (registered) {
            val missingEmail = stringResource(R.string.email_not_registered)
            Text(state.email ?: missingEmail, style = BodyLarge, color = Ink)
            emailVerificationLabel(state.emailVerified)?.let {
                Text(it, style = BodySmall, color = MutedInk)
            }
        }

        Text(
            stringResource(R.string.profile_photo_not_uploaded_default_image), style = BodySmall,
            color = MutedInk,
        )

        state.error?.let { Text(it, style = BodySmall, color = ErrorRed) }

        PrimaryButton(stringResource(R.string.common_save), enabled = !state.busy) {
            onSave(given, family)
        }
    }
}
