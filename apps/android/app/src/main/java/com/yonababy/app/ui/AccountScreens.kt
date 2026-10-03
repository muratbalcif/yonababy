package com.yonababy.app.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Switch
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yonababy.app.daily.dailyCategoryLabel
import com.yonababy.app.daily.dailyUserCategories
import com.yonababy.app.identity.googleUnconfigured

private val slides = listOf(
    "Hafta hafta bebeğinin gelişimini takip et" to "Bebeğinin büyüme sürecini anlaşılır ve güvenilir bilgilerle keşfet.",
    "Manevi yolculuğuna eşlik eden içerikler" to "İsteğe bağlı manevi içerik, bu yolculukta yanında durabilir.",
    "Güzel anlarını biriktir" to "Anı defterinde bu yolculuğun senin için değerli anlarını saklayabilirsin.",
)

@Composable
fun IntroScreen(onGuest: () -> Unit, onRegister: () -> Unit) {
    var index by rememberSaveable { mutableStateOf(0) }
    val slide = slides[index]
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        QuietLink("Atla", onClick = onGuest)
        Text(slide.first, color = Ink, fontSize = 28.sp, fontWeight = FontWeight.SemiBold, lineHeight = 36.sp)
        Text(slide.second, color = MutedInk, fontSize = 16.sp, lineHeight = 24.sp)
        Text("${index + 1} / ${slides.size}", color = MutedInk)
        PrimaryButton(if (index == slides.lastIndex) "Başla" else "İleri") {
            if (index == slides.lastIndex) onGuest() else index += 1
        }
        QuietLink("Hesap oluştur", onClick = onRegister)
    }
}

@Composable
fun CredentialsScreen(login: Boolean, state: UiState, onBack: () -> Unit, onSubmit: (String, String) -> Unit, onForgot: () -> Unit, onSwitch: () -> Unit, onGuest: () -> Unit) {
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        QuietLink("Geri", enabled = !state.busy, onClick = onBack)
        Text(if (login) "Giriş yap" else "Hesabını oluştur", color = Ink, fontSize = 28.sp, fontWeight = FontWeight.SemiBold)
        Text(
            if (login) "E-postanla veya Google ile devam edebilirsin." else "Yolculuğunu güvene saklamak için hesabını oluştur.",
            color = MutedInk,
            fontSize = 16.sp,
            lineHeight = 24.sp,
        )
        if (!login && state.role == "guest" && state.userId.isNotBlank()) {
            Text("Misafir kaydın bu hesaba bağlanır. Veriler aynı kullanıcıda kalır.", color = MutedInk, fontSize = 16.sp)
        }
        if (login && state.role == "guest" && state.userId.isNotBlank()) {
            Text("Var olan bir hesaba giriş, misafir verisini o hesaba taşımaz.", color = MutedInk, fontSize = 16.sp)
        }
        Text(googleUnconfigured, color = MutedInk, fontSize = 16.sp, lineHeight = 24.sp)
        Text("veya", color = MutedInk, fontSize = 16.sp)
        OutlinedTextField(email, { email = it }, Modifier.fillMaxWidth(), label = { Text("E-posta adresi") }, singleLine = true, isError = state.fields.email != null, supportingText = { state.fields.email?.let { Text(it) } })
        OutlinedTextField(password, { password = it }, Modifier.fillMaxWidth(), label = { Text("Parola") }, singleLine = true, visualTransformation = PasswordVisualTransformation(), isError = state.fields.password != null, supportingText = { state.fields.password?.let { Text(it) } })
        if (!login) Text("En az 12 karakter; harf ve rakam birlikte.", color = MutedInk, fontSize = 14.sp)
        if (login) QuietLink("Parolamı unuttum", enabled = !state.busy, onClick = onForgot)
        state.error?.let { Text(it, color = ErrorRed, fontSize = 16.sp) }
        PrimaryButton(if (login) "Giriş yap" else "Hesap oluştur", enabled = !state.busy) { onSubmit(email, password) }
        if (login) QuietLink("Misafir olarak devam et", enabled = !state.busy, onClick = onGuest)
        QuietLink(if (login) "Hesabın yok mu? Hesap oluştur" else "Zaten hesabın var mı? Giriş yap", enabled = !state.busy, onClick = onSwitch)
    }
}

@Composable
fun ForgotScreen(state: UiState, onSubmit: (String) -> Unit, onBack: () -> Unit) {
    var email by rememberSaveable { mutableStateOf("") }
    Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Parola sıfırlama", color = Ink, fontSize = 28.sp, fontWeight = FontWeight.SemiBold)
        Text("E-posta gönderimi yapılandırılmadıysa bu ekran sıfırlama yapılmış gibi davranmaz.", color = MutedInk, fontSize = 16.sp, lineHeight = 24.sp)
        OutlinedTextField(email, { email = it }, Modifier.fillMaxWidth(), label = { Text("E-posta") }, singleLine = true)
        state.notice?.let { Text(it, color = Ink, fontSize = 16.sp) }
        state.error?.let { Text(it, color = ErrorRed, fontSize = 16.sp) }
        PrimaryButton("Sıfırlama iste", enabled = !state.busy) { onSubmit(email) }
        SecondaryButton("Girişe dön", onClick = onBack)
    }
}

@Composable
fun ProfileScreen(
    state: UiState,
    onSave: (String) -> Unit,
    onRegister: () -> Unit,
    onLogin: () -> Unit,
    onLink: () -> Unit,
    onDeletion: () -> Unit,
    onSignOut: () -> Unit,
    onBack: () -> Unit,
    onDailyNotification: (Boolean, String) -> Unit,
    onDailyCategory: (String, Boolean) -> Unit,
    onReminders: () -> Unit,
    onCouple: () -> Unit,
) {
    var name by rememberSaveable { mutableStateOf(state.name) }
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
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Profil", color = Ink, fontSize = 28.sp, fontWeight = FontWeight.SemiBold)
        OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), label = { Text("Görünen ad") }, singleLine = true)
        Text("Günlük bildirim", color = Ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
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
        Text("Bildirim kapalıyken günlük içerik ana sayfada durur. İzin onboarding sırasında istenmez.", color = MutedInk, fontSize = 14.sp, lineHeight = 20.sp)
        SecondaryButton("Kişisel hatırlatmalar", onClick = onReminders)
        SecondaryButton("Eş paylaşımı", onClick = onCouple)
        Text("Günlük kategoriler", color = Ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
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
        state.error?.let { Text(it, color = ErrorRed, fontSize = 16.sp) }
        PrimaryButton("Kaydet", enabled = !state.busy) { onSave(name) }
        if (state.role == "guest") {
            SecondaryButton("Giriş yap", onClick = onLogin)
            SecondaryButton("Hesap oluştur", onClick = onRegister)
        } else {
            SecondaryButton("Google hesabını bağla", onClick = onLink)
        }
        SecondaryButton("Hesap silme talebi", onClick = onDeletion)
        SecondaryButton("Çıkış", enabled = !state.busy, onClick = onSignOut)
        QuietLink("Geri dön", onClick = onBack)
    }
}

@Composable
fun DeletionScreen(state: UiState, onRequest: () -> Unit, onCancel: () -> Unit, onBack: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Hesap silme talebi", color = Ink, fontSize = 28.sp, fontWeight = FontWeight.SemiBold, lineHeight = 36.sp)
        Text("Bu işlem hesabı silmez. Talep kaydedilir ve operasyonel süreçle tamamlanır.", color = MutedInk, fontSize = 16.sp, lineHeight = 24.sp)
        state.deletion?.let { Text("Talep durumu: ${it.status}. Tarih: ${it.requestedAt}", color = Ink, fontSize = 16.sp) }
        state.error?.let { Text(it, color = ErrorRed, fontSize = 16.sp) }
        SecondaryButton("Silme talebi oluştur", enabled = !state.busy, onClick = onRequest)
        if (state.deletion?.status == "pending") SecondaryButton("Talebi iptal et", enabled = !state.busy, onClick = onCancel)
        QuietLink("Geri dön", onClick = onBack)
    }
}

@Composable
fun LinkScreen(onBack: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Hesap bağlama", color = Ink, fontSize = 28.sp, fontWeight = FontWeight.SemiBold)
        Text("Google hesabı yalnızca bu oturumun doğrulanmış e-postasıyla eşleşirse bağlanır. Başka bir kullanıcıya ait hesap taşınmaz.", color = MutedInk, fontSize = 16.sp, lineHeight = 24.sp)
        Text(googleUnconfigured, color = MutedInk, fontSize = 16.sp, lineHeight = 24.sp)
        QuietLink("Geri dön", onClick = onBack)
    }
}
