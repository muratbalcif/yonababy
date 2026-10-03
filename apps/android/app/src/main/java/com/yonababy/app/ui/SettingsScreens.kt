package com.yonababy.app.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yonababy.app.BuildConfig
import com.yonababy.app.daily.dailyCategoryLabel
import com.yonababy.app.daily.dailyUserCategories

@Composable
fun SettingsHomeScreen(
    onAccount: () -> Unit,
    onNotifications: () -> Unit,
    onPreferences: () -> Unit,
    onPrivacy: () -> Unit,
    onSupport: () -> Unit,
    onAbout: () -> Unit,
    onBack: () -> Unit,
) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Ayarlar", color = Ink, fontSize = 28.sp, fontWeight = FontWeight.SemiBold)
        SecondaryButton("Hesap ve güvenlik", onClick = onAccount)
        SecondaryButton("Bildirimler", onClick = onNotifications)
        SecondaryButton("Uygulama tercihleri", onClick = onPreferences)
        SecondaryButton("Gizlilik", onClick = onPrivacy)
        SecondaryButton("Yardım ve destek", onClick = onSupport)
        SecondaryButton("Hakkında", onClick = onAbout)
        QuietLink("Geri dön", onClick = onBack)
    }
}

@Composable
fun AccountScreen(
    state: UiState,
    onLogin: () -> Unit,
    onRegister: () -> Unit,
    onLink: () -> Unit,
    onSignOut: () -> Unit,
    onBack: () -> Unit,
) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Hesap ve güvenlik", color = Ink, fontSize = 28.sp, fontWeight = FontWeight.SemiBold)
        if (state.role == "guest") {
            Text("Misafir oturumu açık. Parola ve e-posta bu oturumda yok.", color = MutedInk, fontSize = 16.sp, lineHeight = 24.sp)
            SecondaryButton("Giriş yap", onClick = onLogin)
            SecondaryButton("Hesap oluştur", onClick = onRegister)
        } else {
            Text(state.email ?: "E-posta kayıtlı değil", color = Ink, fontSize = 16.sp)
            Text("Oturum açık. Parola bu ekrandan değiştirilmez. Sıfırlama, çıkış sonrası giriş ekranındadır ve e-posta göndericisi yoksa iletilmez.", color = MutedInk, fontSize = 16.sp, lineHeight = 24.sp)
            SecondaryButton("Google hesabı", onClick = onLink)
        }
        state.error?.let { Text(it, color = ErrorRed, fontSize = 16.sp) }
        SecondaryButton("Çıkış", enabled = !state.busy, onClick = onSignOut)
        QuietLink("Geri dön", onClick = onBack)
    }
}

@Composable
fun NotificationSettingsScreen(
    state: UiState,
    onDailyNotification: (Boolean, String) -> Unit,
    onDailyCategory: (String, Boolean) -> Unit,
    onReminders: () -> Unit,
    onBack: () -> Unit,
) {
    var notify by rememberSaveable { mutableStateOf(state.dailyNotify) }
    var time by rememberSaveable { mutableStateOf(state.dailyTime) }
    var permissionNote by rememberSaveable { mutableStateOf<String?>(null) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            notify = true
            onDailyNotification(true, time)
        } else {
            notify = false
            permissionNote = "Bildirim izni verilmedi. İçerik uygulamada görünmeye devam eder."
            onDailyNotification(false, time)
        }
    }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Bildirimler", color = Ink, fontSize = 28.sp, fontWeight = FontWeight.SemiBold)
        Text("Uygulama izni ile kayıtlı tercih ayrıdır. Anlık gebelik bildirimi yoktur.", color = MutedInk, fontSize = 16.sp, lineHeight = 24.sp)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Günün içeriğini haber ver", color = MutedInk, fontSize = 16.sp, modifier = Modifier.weight(1f))
            Switch(checked = notify, onCheckedChange = { checked ->
                if (!checked) {
                    notify = false
                    permissionNote = null
                    onDailyNotification(false, time)
                } else if (Build.VERSION.SDK_INT >= 33) {
                    permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    notify = true
                    onDailyNotification(true, time)
                }
            })
        }
        OutlinedTextField(time, { time = it }, Modifier.fillMaxWidth(), label = { Text("Saat (SS:dd)") }, singleLine = true)
        SecondaryButton("Bildirim saatini kaydet", enabled = !state.busy && notify) { onDailyNotification(true, time) }
        permissionNote?.let { Text(it, color = MutedInk, fontSize = 14.sp, lineHeight = 20.sp) }
        dailyUserCategories.forEach { category ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(dailyCategoryLabel(category), color = MutedInk, fontSize = 16.sp, modifier = Modifier.weight(1f))
                Switch(
                    checked = state.dailyCategories[category] != false,
                    onCheckedChange = { onDailyCategory(category, it) },
                    enabled = !state.busy,
                )
            }
        }
        Text("Kategorilerin hepsi kapalı olsa da genel karşılama ana sayfada kalır.", color = MutedInk, fontSize = 14.sp, lineHeight = 20.sp)
        SecondaryButton("Kişisel hatırlatmalar", onClick = onReminders)
        state.error?.let { Text(it, color = ErrorRed, fontSize = 16.sp) }
        QuietLink("Geri dön", onClick = onBack)
    }
}

@Composable
fun AppPreferencesScreen(
    state: UiState,
    onPreference: (String, Boolean) -> Unit,
    onBack: () -> Unit,
) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Uygulama tercihleri", color = Ink, fontSize = 28.sp, fontWeight = FontWeight.SemiBold)
        Text("Uygulama dili Türkçedir. Aydınlık tema kullanılır. Ayrı dil veya tema seçeneği yoktur.", color = MutedInk, fontSize = 16.sp, lineHeight = 24.sp)
        preferenceRow("Gelişim", state.preferences.growth, state.busy) { onPreference("growth", it) }
        preferenceRow("Manevi içerik", state.preferences.spirit, state.busy) { onPreference("spirit", it) }
        preferenceRow("Bakım", state.preferences.care, state.busy) { onPreference("care", it) }
        preferenceRow("Anı defteri", state.preferences.journal, state.busy) { onPreference("journal", it) }
        state.error?.let { Text(it, color = ErrorRed, fontSize = 16.sp) }
        QuietLink("Geri dön", onClick = onBack)
    }
}

@Composable
private fun preferenceRow(label: String, checked: Boolean, busy: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = MutedInk, fontSize = 16.sp, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange, enabled = !busy)
    }
}

@Composable
fun PrivacyScreen(onDeletion: () -> Unit, onBack: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Gizlilik", color = Ink, fontSize = 28.sp, fontWeight = FontWeight.SemiBold)
        Text("Yayımlanmış bir gizlilik metni bu sürümde yok. Hesap silme bir taleptir; hesap bu ekrandan silinmez.", color = MutedInk, fontSize = 16.sp, lineHeight = 24.sp)
        SecondaryButton("Hesap silme talebi", onClick = onDeletion)
        QuietLink("Geri dön", onClick = onBack)
    }
}

@Composable
fun SupportScreen(onBack: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Yardım ve destek", color = Ink, fontSize = 28.sp, fontWeight = FontWeight.SemiBold)
        Text("Destek kanalı tanımlanmadı. E-posta veya bağlantı gösterilmez.", color = MutedInk, fontSize = 16.sp, lineHeight = 24.sp)
        QuietLink("Geri dön", onClick = onBack)
    }
}

@Composable
fun AboutScreen(onBack: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Hakkında", color = Ink, fontSize = 28.sp, fontWeight = FontWeight.SemiBold)
        Text("yonababy", color = Ink, fontSize = 16.sp)
        Text("Sürüm ${BuildConfig.VERSION_NAME}", color = MutedInk, fontSize = 16.sp)
        Text("Sağlık hizmeti veya dinî otorite değildir.", color = MutedInk, fontSize = 16.sp, lineHeight = 24.sp)
        QuietLink("Geri dön", onClick = onBack)
    }
}
