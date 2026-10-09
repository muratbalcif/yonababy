package com.yonababy.app.feature.settings.page

import com.yonababy.app.feature.profile.model.emailVerificationLabel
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.yonababy.app.BuildConfig
import com.yonababy.app.feature.ads.page.BannerAd
import com.yonababy.app.feature.daily.model.dailyCategoryLabel
import com.yonababy.app.feature.daily.model.dailyUserCategories

@Composable
fun SettingsHomeScreen(
    onAccount: () -> Unit,
    onNotifications: () -> Unit,
    onPreferences: () -> Unit,
    onPrivacy: () -> Unit,
    onSupport: () -> Unit,
    onAbout: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxSize()
            .background(Color.White)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        MenuRow("Hesap ve güvenlik", onClick = onAccount)
        MenuRow("Bildirimler", onClick = onNotifications)
        MenuRow("Uygulama tercihleri", onClick = onPreferences)
        MenuRow("Gizlilik", onClick = onPrivacy)
        MenuRow("Yardım ve destek", onClick = onSupport)
        MenuRow("Hakkında", onClick = onAbout)
        if (!isKeyboardVisible()) BannerAd()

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
                "Misafir oturumu açık. E-posta, parola ve Google kaydı bu oturumda yok.",
                color = MutedInk,
                fontSize = 16.sp,
                lineHeight = 24.sp
            )
            PrimaryButton("Hesap oluştur", onClick = onRegister)
            SecondaryButton("Giriş yap", onClick = onLogin)
            SecondaryButton("Oturumu kapat", enabled = !state.busy, onClick = onSignOut)
        } else {
            Text(state.email ?: "E-posta kayıtlı değil", color = Ink, fontSize = 16.sp)
            emailVerificationLabel(state.emailVerified)?.let {
                Text(it, color = MutedInk, fontSize = 16.sp, lineHeight = 24.sp)
            }
            if (state.hasGoogle) {
                Text(
                    "Google ile giriş bu hesapta kayıtlı. Ayırma işlemi yok.",
                    color = MutedInk,
                    fontSize = 16.sp,
                    lineHeight = 24.sp
                )
            }
            if (state.hasPassword) {
                MenuRow("Parola değiştir", enabled = !state.busy, onClick = onPassword)
            } else if (state.hasGoogle) {
                Text("Bu hesapta parola yok.", color = MutedInk, fontSize = 16.sp)
            }
            if (!state.email.isNullOrBlank()) {
                MenuRow("Parola sıfırlama", enabled = !state.busy, onClick = onPasswordReset)
            }
            if (state.emailVerified == false) {
                MenuRow(
                    "Doğrulama e-postasını yeniden gönder",
                    enabled = !state.busy,
                    onClick = onVerify
                )
            }
            if (!state.hasGoogle && !state.email.isNullOrBlank()) {
                MenuRow("Google hesabını bağla", enabled = !state.busy, onClick = onLinkGoogle)
            }
            state.notice?.let { Text(it, color = Ink, fontSize = 16.sp) }
            state.error?.let { Text(it, color = ErrorRed, fontSize = 16.sp) }
            MenuRow("Hesap silme talebi", onClick = onDeletion)
            SecondaryButton("Oturumu kapat", enabled = !state.busy, onClick = onSignOut)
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
        if (state.busy) Text("Kaydediliyor.", color = MutedInk, fontSize = 16.sp)
        OutlinedTextField(
            current,
            { current = it },
            Modifier
                .fillMaxWidth()
                .aboveKeyboard(),
            label = { Text("Mevcut parola") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation()
        )
        OutlinedTextField(
            next,
            { next = it },
            Modifier
                .fillMaxWidth()
                .aboveKeyboard(),
            label = { Text("Yeni parola") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation()
        )
        OutlinedTextField(
            again,
            { again = it },
            Modifier
                .fillMaxWidth()
                .aboveKeyboard(),
            label = { Text("Yeni parola, yeniden") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation()
        )
        Text(
            "Diğer cihazlardaki oturumlar kapanır. Bu cihazdaki oturum yenilenir.",
            color = MutedInk,
            fontSize = 14.sp,
            lineHeight = 20.sp
        )
        state.error?.let { Text(it, color = ErrorRed, fontSize = 16.sp) }
        PrimaryButton("Kaydet", enabled = !state.busy) { onSave(current, next, again) }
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
        Text(state.email ?: "E-posta kayıtlı değil", color = Ink, fontSize = 16.sp)
        Text(
            "İstek, kayıtlı adres için aynı genel yanıtı verir. E-posta göndericisi yoksa bağlantı iletilmez.",
            color = MutedInk,
            fontSize = 16.sp,
            lineHeight = 24.sp
        )
        if (state.busy) Text("Gönderiliyor.", color = MutedInk, fontSize = 16.sp)
        state.notice?.let { Text(it, color = Ink, fontSize = 16.sp, lineHeight = 24.sp) }
        state.error?.let { Text(it, color = ErrorRed, fontSize = 16.sp) }
        PrimaryButton(
            "Sıfırlama iste",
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
            "Uygulama izni ile kayıtlı tercih ayrıdır. Sessiz saat 22:00–08:00 arasındadır.",
            color = MutedInk,
            fontSize = 16.sp,
            lineHeight = 24.sp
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
            if (unreadCount > 0) "Gelen bildirimler ($unreadCount)" else "Gelen bildirimler",
            onClick = onInbox
        )
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Günlük içerikler",
                color = MutedInk,
                fontSize = 16.sp,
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
            label = { Text("Saat (SS:dd)") },
            singleLine = true
        )
        SecondaryButton(
            "Bildirim saatini kaydet",
            enabled = !state.busy && notify
        ) { onDailyNotification(true, time) }
        dailyUserCategories.forEach { category ->
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    dailyCategoryLabel(category),
                    color = MutedInk,
                    fontSize = 16.sp,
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
            "Kategorilerin hepsi kapalı olsa da genel karşılama ana sayfada kalır.",
            color = MutedInk,
            fontSize = 14.sp,
            lineHeight = 20.sp
        )
        types()
        SecondaryButton("Kişisel hatırlatmalar", onClick = onReminders)
        state.error?.let { Text(it, color = ErrorRed, fontSize = 16.sp) }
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
            "Uygulama dili Türkçedir. Aydınlık tema kullanılır. Ayrı dil veya tema seçeneği yoktur.",
            color = MutedInk,
            fontSize = 16.sp,
            lineHeight = 24.sp
        )
        preferenceRow("Gelişim", state.preferences.growth, state.busy) {
            onPreference(
                "growth",
                it
            )
        }
        preferenceRow(
            "Manevi içerik",
            state.preferences.spirit,
            state.busy
        ) { onPreference("spirit", it) }
        preferenceRow("Bakım", state.preferences.care, state.busy) { onPreference("care", it) }
        preferenceRow(
            "Anı defteri",
            state.preferences.journal,
            state.busy
        ) { onPreference("journal", it) }
        state.error?.let { Text(it, color = ErrorRed, fontSize = 16.sp) }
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
        Text(label, color = MutedInk, fontSize = 16.sp, modifier = Modifier.weight(1f))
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
            "Hesap silme bir taleptir; hesap bu ekrandan silinmez.",
            color = MutedInk,
            fontSize = 16.sp,
            lineHeight = 24.sp
        )
        if (policyUrl != null) {
            MenuRow("Gizlilik politikası") {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(policyUrl)))
            }
        }
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Kullanım ölçümü", color = MutedInk, fontSize = 16.sp)
                Text(
                    "Kapalı başlar. Açılınca ekran ve işlem adları ölçülür. Ad, e-posta, gebelik tarihi ve yazdığın metin gönderilmez.",
                    color = MutedInk,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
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
            MenuRow("Reklam gizlilik seçenekleri", onClick = onAdChoices)
        }
        if (!guest) {
            MenuRow("Hesap silme talebi", onClick = onDeletion)
        }
    }
}

@Composable
fun SupportScreen() {
    val questions = listOf(
        "Gebelik haftam nasıl hesaplanıyor?" to
                "Gebelik haftası, uygulamaya girdiğin gebelik tarihine göre hesaplanır. Hafta ve gün bilgisi ana ekranda ve profilindeki gebelik kartında gösterilir.",
        "Tahmini doğum tarihi nasıl belirleniyor?" to
                "Tahmini doğum tarihi, gebelik bilgilerindeki tarihten hesaplanır ve profilindeki gebelik yolculuğu kartında gösterilir.",
        "Misafir olarak uygulamayı kullanabilir miyim?" to
                "Evet. Hesap oluşturmadan misafir olarak devam edebilir ve temel gebelik deneyimini kullanabilirsin. Daha sonra hesap oluşturabilirsin.",
        "Gebelik bilgilerimi değiştirebilir miyim?" to
                "Evet. Profil ekranındaki Gebelik bilgileri bölümünden mevcut gebelik bilgilerini düzenleyebilirsin.",
        "İçerik tercihlerini değiştirebilir miyim?" to
                "Evet. Ayarlar > Uygulama tercihleri bölümünden gelişim, manevi içerik, bakım ve anı defteri tercihlerini değiştirebilirsin.",
        "Manevi içerikleri kapatabilir miyim?" to
                "Evet. Uygulama tercihleri bölümündeki Manevi içerik seçeneğini kapatarak bu içerikleri kişiselleştirebilirsin.",
        "Eşimi nasıl davet ederim?" to
                "Profil ekranındaki Eşini davet et alanından eş paylaşımı akışına ulaşabilirsin. Bu özellik yalnızca eş paylaşımı için tasarlanmıştır.",
        "Hesabımı nasıl silebilirim?" to
                "Ayarlar > Hesap ve güvenlik bölümündeki Hesap silme talebi üzerinden silme talebi oluşturabilirsin. Hesap bu ekrandan doğrudan silinmez.",
        "Bildirimleri kapatabilir miyim?" to
                "Evet. Ayarlar > Bildirimler bölümünden günlük içerik bildirimini kapatabilir veya bildirim saatini değiştirebilirsin.",
        "yonababy tıbbi danışmanlık verir mi?" to
                "Hayır. yonababy bir sağlık hizmeti veya dinî otorite değildir. Uygulamadaki bilgiler profesyonel sağlık hizmetinin yerine geçmez."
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
            "Sıkça sorulan sorular",
            color = Ink,
            fontSize = 24.sp,
            fontWeight = FontWeight.SemiBold,
        )

        Text(
            "yonababy kullanımı ve gebelik yolculuğunla ilgili sık sorulan soruların cevapları.",
            color = MutedInk,
            fontSize = 14.sp,
            lineHeight = 20.sp,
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
                            question,
                            modifier = Modifier.weight(1f),
                            color = Ink,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            if (expanded) "−" else "+",
                            color = Clay,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }

                    if (expanded) {
                        Text(
                            answer,
                            color = MutedInk,
                            fontSize = 14.sp,
                            lineHeight = 21.sp,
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
        Text("yonababy", color = Ink, fontSize = 16.sp)
        Text("Sürüm ${BuildConfig.VERSION_NAME}", color = MutedInk, fontSize = 16.sp)
        Text(
            "Sağlık hizmeti veya dinî otorite değildir.",
            color = MutedInk,
            fontSize = 16.sp,
            lineHeight = 24.sp
        )
    }
}
