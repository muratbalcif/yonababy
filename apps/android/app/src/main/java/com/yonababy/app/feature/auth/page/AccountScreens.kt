package com.yonababy.app.feature.auth.page

import com.yonababy.app.state.UiState
import com.yonababy.app.ui.*

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yonababy.app.feature.auth.model.googleUnconfigured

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
fun CredentialsScreen(
    login: Boolean,
    state: UiState,
    onBack: () -> Unit,
    onSubmit: (String, String, String, String, String) -> Unit,
    onForgot: () -> Unit,
    onSwitch: () -> Unit,
    onGuest: () -> Unit,
) {
    var given by rememberSaveable { mutableStateOf("") }
    var family by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var again by rememberSaveable { mutableStateOf("") }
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
        if (!login) {
            OutlinedTextField(given, { given = it }, Modifier.fillMaxWidth(), label = { Text("Ad") }, singleLine = true, isError = state.fields.given != null, supportingText = { state.fields.given?.let { Text(it) } })
            OutlinedTextField(family, { family = it }, Modifier.fillMaxWidth(), label = { Text("Soyad") }, singleLine = true, isError = state.fields.family != null, supportingText = { state.fields.family?.let { Text(it) } })
        }
        OutlinedTextField(email, { email = it }, Modifier.fillMaxWidth(), label = { Text("E-posta adresi") }, singleLine = true, isError = state.fields.email != null, supportingText = { state.fields.email?.let { Text(it) } })
        OutlinedTextField(password, { password = it }, Modifier.fillMaxWidth(), label = { Text("Parola") }, singleLine = true, visualTransformation = PasswordVisualTransformation(), isError = state.fields.password != null, supportingText = { state.fields.password?.let { Text(it) } })
        if (!login) {
            OutlinedTextField(again, { again = it }, Modifier.fillMaxWidth(), label = { Text("Parola, yeniden") }, singleLine = true, visualTransformation = PasswordVisualTransformation(), isError = state.fields.passwordAgain != null, supportingText = { state.fields.passwordAgain?.let { Text(it) } })
            Text("En az 12 karakter; harf ve rakam birlikte.", color = MutedInk, fontSize = 14.sp)
        }
        if (login) QuietLink("Parolamı unuttum", enabled = !state.busy, onClick = onForgot)
        state.error?.let { Text(it, color = ErrorRed, fontSize = 16.sp) }
        PrimaryButton(if (login) "Giriş yap" else "Hesap oluştur", enabled = !state.busy) {
            onSubmit(if (login) "" else given, if (login) "" else family, email, password, if (login) "" else again)
        }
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
fun DeletionScreen(state: UiState, onRequest: () -> Unit, onCancel: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Bu işlem hesabı silmez. Talep kaydedilir ve operasyonel süreçle tamamlanır.", color = MutedInk, fontSize = 16.sp, lineHeight = 24.sp)
        state.deletion?.let { Text("Talep durumu: ${it.status}. Tarih: ${it.requestedAt}", color = Ink, fontSize = 16.sp) }
        state.error?.let { Text(it, color = ErrorRed, fontSize = 16.sp) }
        SecondaryButton("Silme talebi oluştur", enabled = !state.busy, onClick = onRequest)
        if (state.deletion?.status == "pending") SecondaryButton("Talebi iptal et", enabled = !state.busy, onClick = onCancel)
    }
}

@Composable
fun LinkScreen() {
    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Google hesabı yalnızca bu oturumun doğrulanmış e-postasıyla eşleşirse bağlanır. Başka bir kullanıcıya ait hesap taşınmaz.", color = MutedInk, fontSize = 16.sp, lineHeight = 24.sp)
        Text(googleUnconfigured, color = MutedInk, fontSize = 16.sp, lineHeight = 24.sp)
    }
}
