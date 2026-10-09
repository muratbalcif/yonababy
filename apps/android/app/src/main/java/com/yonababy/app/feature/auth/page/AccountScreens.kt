package com.yonababy.app.feature.auth.page

import com.yonababy.app.state.UiState
import com.yonababy.app.ui.*

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yonababy.app.R
internal data class IntroSlide(
    @DrawableRes val art: Int,
    val title: String,
    val body: String,
    val description: String,
)

internal val introSlides = listOf(
    IntroSlide(
        R.drawable.onboarding_growth,
        "Hafta hafta bebeğinin gelişimini takip et",
        "Bebeğinin büyüme sürecini anlaşılır ve güvenilir bilgilerle keşfet.",
        "Gebelik ve bebek gelişimini gösteren çizim",
    ),
    IntroSlide(
        R.drawable.onboarding_spirit,
        "Manevi yolculuğuna eşlik eden içerikler",
        "İsteğe bağlı manevi içerik, bu yolculukta yanında durabilir.",
        "Manevi içerikleri gösteren çizim",
    ),
    IntroSlide(
        R.drawable.onboarding_journal,
        "Güzel anlarını biriktir",
        "Anı defterinde bu yolculuğun senin için değerli anlarını saklayabilirsin.",
        "Anı defterini gösteren çizim",
    ),
)

@Composable
fun IntroScreen(onGuest: () -> Unit, onRegister: () -> Unit) {
    var index by rememberSaveable { mutableIntStateOf(0) }
    val slide = introSlides[index]
    Column(
        Modifier
            .fillMaxSize()

            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Atla",
            color = Fuchsia,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier
                .padding(top = 8.dp, start = 16.dp, end = 16.dp)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp)
                .weight(2f) // Toplam 3 payın 1'ini alır
        ) {


            WelcomeHero(slide, modifier = Modifier.align(Alignment.BottomCenter))

        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .weight(1f) // Toplam 3 payın 1'ini alır
        ) {
            Column() {
                Text(
                    slide.title,
                    color = Ink,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    lineHeight = 22.sp
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(slide.body, color = MutedInk, fontSize = 13.sp, lineHeight = 24.sp)
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    "${index + 1} / ${introSlides.size}",
                    color = MutedInk,
                    fontSize = 13.sp,
                    lineHeight = 24.sp
                )
                Spacer(modifier = Modifier.height(8.dp))
                PrimaryButton(if (index == introSlides.lastIndex) "Başla" else "İleri") {
                    if (index == introSlides.lastIndex) onGuest() else index += 1
                }
            }
        }
    }
}

@Composable
private fun WelcomeHero(slide: IntroSlide, modifier: Modifier) {
    Image(
        painter = painterResource(slide.art),
        contentDescription = slide.description,
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .border(
                width = 1.dp,
                color = FuchsiaWash,
                shape = RoundedCornerShape(28.dp)
            ),
        contentScale = ContentScale.FillWidth
    )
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
    onGoogle: (String, String) -> Unit,
    onCompleteGoogle: (String, String) -> Unit,
) {
    var given by rememberSaveable { mutableStateOf("") }
    var family by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf(if (state.googlePending) state.draftEmail else "") }
    LaunchedEffect(state.googlePending, state.draftEmail) {
        if (state.googlePending && state.draftEmail.isNotBlank()) {
            email = state.draftEmail
        }
    }
    var password by rememberSaveable { mutableStateOf("") }
    var again by rememberSaveable { mutableStateOf("") }
    KeyboardForm(
        contentPadding = PaddingValues(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (!(login && state.setupComplete && state.userId.isBlank())) {
            QuietLink("Geri", enabled = !state.busy, onClick = onBack)
        }
        Text(
            if (login) "Giriş yap" else "Hesabını oluştur",
            color = Ink,
            fontSize = 28.sp,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            if (login) "E-postanla veya Google ile devam edebilirsin." else "Yolculuğunu güvene saklamak için hesabını oluştur.",
            color = MutedInk,
            fontSize = 16.sp,
            lineHeight = 24.sp,
        )
        if (!login && state.role == "guest" && state.userId.isNotBlank()) {
            Text(
                "Misafir kaydın bu hesaba bağlanır. Veriler aynı kullanıcıda kalır.",
                color = MutedInk,
                fontSize = 16.sp
            )
        }
        if (login && state.role == "guest" && state.userId.isNotBlank()) {
            Text(
                "Var olan bir hesaba giriş, misafir verisini o hesaba taşımaz.",
                color = MutedInk,
                fontSize = 16.sp
            )
        }
        if (!state.googlePending) {
            SecondaryButton(
                if (login) "Google ile giriş yap" else "Google ile kayıt ol",
                enabled = !state.busy,
            ) { onGoogle(given, family) }
            Text("veya", color = MutedInk, fontSize = 16.sp)
        }
        if (!login) {
            OutlinedTextField(
                given,
                { given = it },
                Modifier.fillMaxWidth().aboveKeyboard(),
                label = { Text("Ad") },
                singleLine = true,
                isError = state.fields.given != null,
                supportingText = { state.fields.given?.let { Text(it) } })
            OutlinedTextField(
                family,
                { family = it },
                Modifier.fillMaxWidth().aboveKeyboard(),
                label = { Text("Soyad") },
                singleLine = true,
                isError = state.fields.family != null,
                supportingText = { state.fields.family?.let { Text(it) } })
        }
        OutlinedTextField(
            email,
            { if (!state.googlePending) email = it },
            Modifier.fillMaxWidth().aboveKeyboard(),
            label = { Text("E-posta adresi") },
            singleLine = true,
            readOnly = state.googlePending,
            isError = state.fields.email != null,
            supportingText = { state.fields.email?.let { Text(it) } })
        if (!state.googlePending) OutlinedTextField(
            password,
            { password = it },
            Modifier.fillMaxWidth().aboveKeyboard(),
            label = { Text("Parola") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            isError = state.fields.password != null,
            supportingText = { state.fields.password?.let { Text(it) } })
        if (!login && !state.googlePending) {
            OutlinedTextField(
                again,
                { again = it },
                Modifier.fillMaxWidth().aboveKeyboard(),
                label = { Text("Parola, yeniden") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                isError = state.fields.passwordAgain != null,
                supportingText = { state.fields.passwordAgain?.let { Text(it) } })
            Text("En az 12 karakter; harf ve rakam birlikte.", color = MutedInk, fontSize = 14.sp)
        }
        if (login) QuietLink("Parolamı unuttum", enabled = !state.busy, onClick = onForgot)
        state.error?.let { Text(it, color = ErrorRed, fontSize = 16.sp) }
        PrimaryButton(
            when {
                state.googlePending -> "Kaydı tamamla"
                login -> "Giriş yap"
                else -> "Hesap oluştur"
            },
            enabled = !state.busy,
        ) {
            if (state.googlePending) {
                onCompleteGoogle(given, family)
            } else {
                onSubmit(
                    if (login) "" else given,
                    if (login) "" else family,
                    email,
                    password,
                    if (login) "" else again
                )
            }
        }
        if (login) QuietLink("Misafir olarak devam et", enabled = !state.busy, onClick = onGuest)
        QuietLink(
            if (login) "Hesabın yok mu? Hesap oluştur" else "Zaten hesabın var mı? Giriş yap",
            enabled = !state.busy,
            onClick = onSwitch
        )
    }
}

@Composable
fun ForgotScreen(state: UiState, onSubmit: (String) -> Unit, onBack: () -> Unit) {
    var email by rememberSaveable { mutableStateOf("") }
    KeyboardForm(
        contentPadding = PaddingValues(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Parola sıfırlama", color = Ink, fontSize = 28.sp, fontWeight = FontWeight.SemiBold)
        Text(
            "Sıfırlama bağlantısı e-posta ile gönderilir. Eski parola hesabı henüz bağlı değilse önce mevcut parolanla bir kez giriş yap.",
            color = MutedInk,
            fontSize = 16.sp,
            lineHeight = 24.sp
        )
        OutlinedTextField(
            email,
            { email = it },
            Modifier.fillMaxWidth().aboveKeyboard(),
            label = { Text("E-posta") },
            singleLine = true
        )
        state.notice?.let { Text(it, color = Ink, fontSize = 16.sp) }
        state.error?.let { Text(it, color = ErrorRed, fontSize = 16.sp) }
        PrimaryButton("Sıfırlama iste", enabled = !state.busy) { onSubmit(email) }
        SecondaryButton("Girişe dön", onClick = onBack)
    }
}

@Composable
fun DeletionScreen(state: UiState, onRequest: () -> Unit, onCancel: () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            "Bu işlem hesabı silmez. Talep kaydedilir ve operasyonel süreçle tamamlanır.",
            color = MutedInk,
            fontSize = 16.sp,
            lineHeight = 24.sp
        )
        state.deletion?.let {
            Text(
                "Talep durumu: ${it.status}. Tarih: ${it.requestedAt}",
                color = Ink,
                fontSize = 16.sp
            )
        }
        state.error?.let { Text(it, color = ErrorRed, fontSize = 16.sp) }
        SecondaryButton("Silme talebi oluştur", enabled = !state.busy, onClick = onRequest)
        if (state.deletion?.status == "pending") SecondaryButton(
            "Talebi iptal et",
            enabled = !state.busy,
            onClick = onCancel
        )
    }
}

@Composable
fun LinkScreen() {
    Column(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            "Google hesabı yalnızca bu oturumun doğrulanmış e-postasıyla eşleşirse bağlanır. E-posta eşleşmesi tek başına hesap birleştirmez.",
            color = MutedInk,
            fontSize = 16.sp,
            lineHeight = 24.sp
        )
        Text(
            "Bağlama, hesap ekranındaki Google düğmesiyle ve doğrulanmış e-postayla yapılır.",
            color = MutedInk,
            fontSize = 16.sp,
            lineHeight = 24.sp,
        )
    }
}
