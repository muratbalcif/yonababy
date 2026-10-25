package com.yonababy.app.feature.settings.page

import com.yonababy.core.watchface.localization.localized

import androidx.compose.ui.res.stringResource
import com.yonababy.app.R
import com.yonababy.core.designsystem.theme.ScreenTitle
import com.yonababy.core.designsystem.theme.BodyLarge
import com.yonababy.core.designsystem.theme.BodySmall
import com.yonababy.core.designsystem.theme.ButtonLabel

import com.yonababy.app.feature.profile.model.emailVerificationLabel
import com.yonababy.app.feature.profile.model.showsSignOut
import com.yonababy.app.state.UiState
import com.yonababy.app.ui.*

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import com.yonababy.app.feature.settings.model.privacyPolicyHttpsUrl
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.SwitchDefaults
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.NotificationManagerCompat
import com.yonababy.app.feature.notification.model.nextNoticeStep
import com.yonababy.app.feature.notification.page.NoticeOsNote
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.yonababy.app.BuildConfig
import com.yonababy.app.feature.ads.page.BannerAd
import com.yonababy.app.feature.daily.model.dailyCategoryLabel
import com.yonababy.app.feature.daily.model.dailyUserCategories
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yonababy.app.feature.birth.page.BirthDialog
import com.yonababy.app.feature.pregnancy.viewmodel.PregnancyViewModel
import com.yonababy.app.feature.profile.page.ProfileSettingsMenus
import com.yonababy.app.feature.profile.state.ProfileCommunityTab

@Composable
fun SettingsHomeScreen(
    state: UiState,
    onAccount: () -> Unit,
    onNotifications: () -> Unit,
    onPreferences: () -> Unit,
    onPrivacy: () -> Unit,
    onSupport: () -> Unit,
    onAbout: () -> Unit,
    onCouple: () -> Unit,
    onPregnancy: () -> Unit,
    onStory: () -> Unit,
    onHospitalBag: () -> Unit,
    onPrenatal: () -> Unit,
    onBabyName: () -> Unit,
    onJournal: () -> Unit,
    onFavorites: () -> Unit,
    onEdit: () -> Unit,
    onDeletion: () -> Unit,
    onCommunity: (ProfileCommunityTab) -> Unit,
) {
    val pregnancyModel: PregnancyViewModel = hiltViewModel()
    val birth by pregnancyModel.birth.collectAsStateWithLifecycle()
    Column(
        Modifier
            .fillMaxSize()
            .background(Color.White)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ProfileSettingsMenus(
            state = state,
            onCouple = onCouple,
            onPregnancy = onPregnancy,
            onStory = onStory,
            onBirth = { pregnancyModel.openBirth(false) },
            onHospitalBag = onHospitalBag,
            onPrenatal = onPrenatal,
            onBabyName = onBabyName,
            onJournal = onJournal,
            onFavorites = onFavorites,
            onEdit = onEdit,
            onNotifications = onNotifications,
            onPrivacy = onPrivacy,
            onPreferences = onPreferences,
            onAccount = onAccount,
            onSupport = onSupport,
            onAbout = onAbout,
            onDeletion = onDeletion,
            onCommunity = onCommunity,
        )
        if (!isKeyboardVisible()) BannerAd()
    }
    if (birth.open) {
        BirthDialog(
            birth,
            state.pregnancy,
            pregnancyModel::editBirthDate,
            pregnancyModel::editBirthName,
            pregnancyModel::submitBirth,
            pregnancyModel::dismissBirth,
        )
    }
}

@Composable
fun isKeyboardVisible(): Boolean {
    val imePx = WindowInsets.ime.getBottom(LocalDensity.current)
    val keyboard = imePx > 0
    return keyboard
}

@Composable
fun AccountScreen(
    state: UiState,
    onLogin: () -> Unit,
    onRegister: () -> Unit,
    onPassword: () -> Unit,
    onPasswordReset: () -> Unit,
    onDeletion: () -> Unit,
    onSignOut: () -> Unit,
    onVerify: () -> Unit,
    onLinkGoogle: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (state.role == "guest") {
            Text(
                stringResource(R.string.guest_session_open_session_has_no), style = BodyLarge,
                color = MutedInk
            )
            PrimaryButton(stringResource(R.string.create_account), onClick = onRegister)
            SecondaryButton(stringResource(R.string.common_sign_in), onClick = onLogin)
        } else {
            val missingEmail = stringResource(R.string.email_not_registered)
            Text(state.email ?: missingEmail, style = BodyLarge, color = Ink)
            emailVerificationLabel(state.emailVerified)?.let {
                Text(it, style = BodyLarge, color = MutedInk)
            }
            if (state.hasGoogle) {
                Text(
                    stringResource(R.string.google_sign_already_saved_account_cannot), style = BodyLarge,
                    color = MutedInk
                )
            }
            if (state.hasPassword) {
                MenuRow(stringResource(R.string.change_password), enabled = !state.busy, onClick = onPassword)
            } else if (state.hasGoogle) {
                Text(stringResource(R.string.account_has_no_password), style = BodyLarge, color = MutedInk)
            }
            if (!state.email.isNullOrBlank()) {
                MenuRow(stringResource(R.string.password_reset), enabled = !state.busy, onClick = onPasswordReset)
            }
            if (state.emailVerified == false) {
                MenuRow(
                    stringResource(R.string.send_verification_email_again),
                    enabled = !state.busy,
                    onClick = onVerify
                )
            }
            if (!state.hasGoogle && !state.email.isNullOrBlank()) {
                MenuRow(stringResource(R.string.link_google_account), enabled = !state.busy, onClick = onLinkGoogle)
            }
            state.notice?.let { Text(it, style = BodyLarge, color = Ink) }
            state.error?.let { Text(it, style = BodyLarge, color = ErrorRed) }
            MenuRow(stringResource(R.string.account_deletion_request), onClick = onDeletion)
            if (showsSignOut(state.role)) {
                SecondaryButton(stringResource(R.string.sign_out), enabled = !state.busy, onClick = onSignOut)
            }
        }
    }
}

@Composable
fun PasswordChangeScreen(state: UiState, onSave: (String, String, String) -> Unit) {
    var current by remember { mutableStateOf("") }
    var next by remember { mutableStateOf("") }
    var again by remember { mutableStateOf("") }
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (state.busy) Text(stringResource(R.string.loc_settingsscreens_kaydediliyor), style = BodyLarge, color = MutedInk)
        OutlinedTextField(
            current,
            { current = it },
            Modifier
                .fillMaxWidth()
                .aboveKeyboard(),
            label = { Text(stringResource(R.string.current_password)) },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation()
        )
        OutlinedTextField(
            next,
            { next = it },
            Modifier
                .fillMaxWidth()
                .aboveKeyboard(),
            label = { Text(stringResource(R.string.new_password)) },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation()
        )
        OutlinedTextField(
            again,
            { again = it },
            Modifier
                .fillMaxWidth()
                .aboveKeyboard(),
            label = { Text(stringResource(R.string.new_password_again)) },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation()
        )
        Text(
            stringResource(R.string.sessions_other_devices_will_close_session), style = BodySmall,
            color = MutedInk
        )
        state.error?.let { Text(it, style = BodyLarge, color = ErrorRed) }
        PrimaryButton(stringResource(R.string.common_save), enabled = !state.busy) { onSave(current, next, again) }
    }
}

@Composable
fun PasswordResetRequestScreen(state: UiState, onRequest: () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        val missingEmail = stringResource(R.string.email_not_registered)
        Text(state.email ?: missingEmail, style = BodyLarge, color = Ink)
        Text(
            stringResource(R.string.request_gives_same_general_reply_saved), style = BodyLarge,
            color = MutedInk
        )
        if (state.busy) Text(stringResource(R.string.sending), style = BodyLarge, color = MutedInk)
        state.notice?.let { Text(it, style = BodyLarge, color = Ink) }
        state.error?.let { Text(it, style = BodyLarge, color = ErrorRed) }
        PrimaryButton(
            stringResource(R.string.request_reset),
            enabled = !state.busy && !state.email.isNullOrBlank()
        ) { onRequest() }
    }
}

@Composable
fun NotificationSettingsScreen(
    state: UiState,
    onDailyNotification: (Boolean, String) -> Unit,
    onDailyCategory: (String, Boolean) -> Unit,
    onReminders: () -> Unit,
    onInbox: () -> Unit,
    unreadCount: Int = 0,
    noticeAsked: () -> Boolean = { false },
    onMarkAsked: () -> Unit = {},
    savingToken: Boolean = false,
    tokenNote: String? = null,
    tokenError: String? = null,
    onSaveToken: () -> Unit = {},
    types: @Composable () -> Unit,
) {
    var notify by rememberSaveable { mutableStateOf(state.dailyNotify) }
    var time by rememberSaveable { mutableStateOf(state.dailyTime) }
    LaunchedEffect(state.dailyNotify) { notify = state.dailyNotify }
    var asked by remember { mutableStateOf(noticeAsked()) }
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                asked = noticeAsked()
            }
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
    val permission =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            asked = true
            if (granted) {
                notify = true
                onDailyNotification(true, time)
            } else {
                notify = false
                onDailyNotification(false, time)
            }
        }
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            stringResource(R.string.app_permission_saved_preference_separate_quiet), style = BodyLarge,
            color = MutedInk
        )
        /* SecondaryButton(
             if (savingToken) "Kaydediliyor…" else "Cihaz jetonunu kaydet",
             enabled = !savingToken,
             onClick = onSaveToken,
         )
         tokenNote?.let { Text(it, color = Ink, fontSize = 16.sp) }
         tokenError?.let { Text(it, color = ErrorRed, fontSize = 16.sp) }*/
        NoticeOsNote(asked)
        SecondaryButton(
            if (unreadCount > 0) localized("loc_settingsscreens_gelen_bildirimler", unreadCount) else localized("loc_settingsscreens_gelen_bildirimler_2"),
            onClick = onInbox
        )
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                stringResource(R.string.daily_readings), style = BodyLarge,
                color = MutedInk,
                modifier = Modifier.weight(1f)
            )
            Switch(
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = Color(0xFF8C306D),
                    uncheckedThumbColor = Color(0x838C306D),
                    uncheckedTrackColor = Color(0xFFE8E2E5)
                ), checked = notify, onCheckedChange = { checked ->
                    if (!checked) {
                        notify = false
                        onDailyNotification(false, time)
                        return@Switch
                    }
                    when (nextNoticeStep(
                        Build.VERSION.SDK_INT >= 33,
                        NotificationManagerCompat.from(context).areNotificationsEnabled(),
                        asked
                    )) {
                        "ask" -> {
                            asked = true
                            onMarkAsked()
                            permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }

                        "settings" -> context.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                        })

                        else -> {
                            notify = true
                            onDailyNotification(true, time)
                        }
                    }
                })
        }
        OutlinedTextField(
            time,
            { time = it },
            Modifier
                .fillMaxWidth()
                .aboveKeyboard(),
            label = { Text(stringResource(R.string.time_hh_mm)) },
            singleLine = true
        )
        SecondaryButton(
            stringResource(R.string.save_notification_time),
            enabled = !state.busy && notify
        ) { onDailyNotification(true, time) }
        dailyUserCategories.forEach { category ->
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    dailyCategoryLabel(category), style = BodyLarge,
                    color = MutedInk,
                    modifier = Modifier.weight(1f)
                )
                Switch(
                    checked = state.dailyCategories[category] != false,
                    onCheckedChange = { onDailyCategory(category, it) },
                    enabled = !state.busy,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = Color(0xFF8C306D),
                        uncheckedThumbColor = Color(0x838C306D),
                        uncheckedTrackColor = Color(0xFFE8E2E5)
                    ),
                )
            }
        }
        Text(
            stringResource(R.string.welcome_home_page_stays_even_if), style = BodySmall,
            color = MutedInk
        )
        types()
        SecondaryButton(stringResource(R.string.personal_reminders), onClick = onReminders)
        state.error?.let { Text(it, style = BodyLarge, color = ErrorRed) }
        if (!isKeyboardVisible()) BannerAd()


    }
}

@Composable
fun AppPreferencesScreen(
    state: UiState,
    onPreference: (String, Boolean) -> Unit,
) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            stringResource(R.string.app_language_turkish_light_theme_used), style = BodyLarge,
            color = MutedInk
        )
        preferenceRow(localized("loc_settingsscreens_gelisim"), state.preferences.growth, state.busy) {
            onPreference(
                "growth",
                it
            )
        }
        preferenceRow(
            localized("loc_settingsscreens_manevi_icerik"),
            state.preferences.spirit,
            state.busy
        ) { onPreference("spirit", it) }
        preferenceRow(localized("loc_settingsscreens_bakim"), state.preferences.care, state.busy) { onPreference("care", it) }
        preferenceRow(
            localized("memory_book"),
            state.preferences.journal,
            state.busy
        ) { onPreference("journal", it) }
        state.error?.let { Text(it, style = BodyLarge, color = ErrorRed) }
        if (!isKeyboardVisible()) BannerAd()
    }
}

@Composable
private fun preferenceRow(
    label: String,
    checked: Boolean,
    busy: Boolean,
    onChange: (Boolean) -> Unit
) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = BodyLarge, color = MutedInk, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            enabled = !busy,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = Color(0xFF8C306D),
                uncheckedThumbColor = Color(0x838C306D),
                uncheckedTrackColor = Color(0xFFE8E2E5)
            )
        )
    }
}

@Composable
fun PrivacyScreen(
    guest: Boolean,
    onDeletion: () -> Unit,
    onAdChoices: (() -> Unit)? = null,
    measurement: Boolean = false,
    onMeasurement: (Boolean) -> Unit = {},
) {
    val context = LocalContext.current
    val policyUrl = privacyPolicyHttpsUrl(BuildConfig.PRIVACY_POLICY_URL)
    Column(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            stringResource(R.string.deleting_account_request_account_not_deleted), style = BodyLarge,
            color = MutedInk
        )
        if (policyUrl != null) {
            MenuRow(stringResource(R.string.privacy_policy)) {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(policyUrl)))
            }
        }
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(stringResource(R.string.usage_measurement), style = BodyLarge, color = MutedInk)
                Text(
                    stringResource(R.string.stays_off_until_turn_then_screen), style = BodySmall,
                    color = MutedInk,
                )
            }
            Switch(
                checked = measurement,
                onCheckedChange = onMeasurement,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = Color(0xFF8C306D),
                    uncheckedThumbColor = Color(0x838C306D),
                    uncheckedTrackColor = Color(0xFFE8E2E5)
                )
            )
        }
        if (onAdChoices != null) {
            MenuRow(stringResource(R.string.ad_privacy_choices), onClick = onAdChoices)
        }
        if (!guest) {
            MenuRow(stringResource(R.string.account_deletion_request), onClick = onDeletion)
        }
    }
}

@Composable
fun SupportScreen() {
    val questions = listOf(
        localized("loc_settingsscreens_gebelik_haftam_nasil_hesaplaniyor") to
                localized("loc_settingsscreens_gebelik_haftasi_uygulamaya_girdigin_gebelik_tarihine_gore_hesapla"),
        localized("loc_settingsscreens_tahmini_dogum_tarihi_nasil_belirleniyor") to
                localized("loc_settingsscreens_tahmini_dogum_tarihi_gebelik_bilgilerindeki_tarihten_hesaplanir_v"),
        localized("loc_settingsscreens_misafir_olarak_uygulamayi_kullanabilir_miyim") to
                localized("loc_settingsscreens_evet_hesap_olusturmadan_misafir_olarak_devam_edebilir_ve_temel_ge"),
        localized("loc_settingsscreens_gebelik_bilgilerimi_degistirebilir_miyim") to
                localized("loc_settingsscreens_evet_profil_ekranindaki_gebelik_bilgileri_bolumunden_mevcut_gebel"),
        localized("loc_settingsscreens_icerik_tercihlerini_degistirebilir_miyim") to
                localized("loc_settingsscreens_evet_ayarlar_uygulama_tercihleri_bolumunden_gelisim_manevi_icerik"),
        localized("loc_settingsscreens_manevi_icerikleri_kapatabilir_miyim") to
                localized("loc_settingsscreens_evet_uygulama_tercihleri_bolumundeki_manevi_icerik_secenegini_kap"),
        localized("loc_settingsscreens_esimi_nasil_davet_ederim") to
                localized("loc_settingsscreens_profil_ekranindaki_esini_davet_et_alanindan_es_paylasimi_akisina_"),
        localized("loc_settingsscreens_hesabimi_nasil_silebilirim") to
                localized("loc_settingsscreens_ayarlar_hesap_ve_guvenlik_bolumundeki_hesap_silme_talebi_uzerinde"),
        localized("loc_settingsscreens_bildirimleri_kapatabilir_miyim") to
                localized("loc_settingsscreens_evet_ayarlar_bildirimler_bolumunden_gunluk_icerik_bildirimini_kap"),
        localized("loc_settingsscreens_yonababy_tibbi_danismanlik_verir_mi") to
                localized("loc_settingsscreens_hayir_yonababy_bir_saglik_hizmeti_veya_dini_otorite_degildir_uygu")
    )

    var expandedIndex by rememberSaveable { mutableIntStateOf(-1) }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            stringResource(R.string.frequently_asked_questions), style = ScreenTitle,
            color = Ink,
        )

        Text(
            stringResource(R.string.answers_common_questions_about_yonababy_pregnancy), style = BodySmall,
            color = MutedInk,
        )

        questions.forEachIndexed { index, (question, answer) ->
            val expanded = expandedIndex == index

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                onClick = {
                    expandedIndex = if (expanded) -1 else index
                },
            ) {
                Column(
                    Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            question, style = ButtonLabel,
                            modifier = Modifier.weight(1f),
                            color = Ink,
                        )
                        Text(
                            if (expanded) localized("loc_settingsscreens_") else localized("loc_settingsscreens__2"), style = ScreenTitle,
                            color = Clay,
                        )
                    }

                    if (expanded) {
                        Text(
                            answer, style = BodySmall,
                            color = MutedInk,
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        if (!isKeyboardVisible()) BannerAd()

    }
}

@Composable
fun AboutScreen() {
    Column(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(stringResource(R.string.loc_settingsscreens_yonababy), style = BodyLarge, color = Ink)
        Text(stringResource(R.string.loc_settingsscreens_surum, BuildConfig.VERSION_NAME), style = BodyLarge, color = MutedInk)
        Text(
            stringResource(R.string.not_health_service_religious_authority), style = BodyLarge,
            color = MutedInk
        )
        com.yonababy.app.logging.CrashlyticsDebugSection()
    }
}
