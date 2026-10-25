package com.yonababy.app.feature.auth.page

import android.annotation.SuppressLint
import androidx.compose.ui.res.stringResource
import com.yonababy.core.designsystem.theme.HeroTitle
import com.yonababy.core.designsystem.theme.SectionTitle
import com.yonababy.core.designsystem.theme.BodyLarge
import com.yonababy.core.designsystem.theme.BodySmall
import com.yonababy.core.designsystem.theme.ButtonLabel

import com.yonababy.app.state.UiState
import com.yonababy.app.ui.*

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material.icons.Icons
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yonababy.app.R
internal data class IntroSlide(
    @DrawableRes val art: Int,
    val title: String,
    val body: String,
    val description: String,
    val note: String = "",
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
    IntroSlide(
        R.drawable.onboarding_family,
        "Bu yolculuk birlikte daha güzel 💕",
        "Bebeğinizin gelişimini, özel anlarınızı ve gebelik yolculuğunuzu eşinizle birlikte takip edebilirsiniz.",
        "Anne ve eşi",
        "Dilediğiniz zaman Profil > Eşimi Davet Et bölümünden eşinizi davet ederek bu özel yolculuğu birlikte yaşayabilirsiniz.",
    ),
)

@SuppressLint("UnusedBoxWithConstraintsScope")
@Composable
fun IntroScreen(onGuest: () -> Unit, onRegister: () -> Unit) {
    var index by rememberSaveable { mutableIntStateOf(0) }
    val slide = introSlides[index]
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val imageHeight = maxHeight / 2
        Column(Modifier.fillMaxSize()) {
            Text(
                text = "Atla",
                style = ButtonLabel,
                color = Fuchsia,
                modifier = Modifier
                    .padding(top = 8.dp, start = 16.dp, end = 16.dp)
                    .clickable { onGuest() },
            )
            WelcomeHero(
                slide,
                Modifier
                    .padding(horizontal = 16.dp)
                    .fillMaxWidth()
                    .height(imageHeight),
            )
            Column(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(slide.title, style = SectionTitle, color = Ink)
                Text(slide.body, style = BodySmall, color = MutedInk)
                if (slide.note.isNotEmpty()) {
                    Text(slide.note, style = BodySmall, color = Ink)
                }
                Text("${index + 1} / ${introSlides.size}", style = BodySmall, color = MutedInk)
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
            .clip(RoundedCornerShape(28.dp))
            .border(1.dp, FuchsiaWash, RoundedCornerShape(28.dp)),
        contentScale = ContentScale.Crop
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
    val copyCommonBack = stringResource(R.string.common_back)
    val copyGuestRecordLinkedAccountDataStays1 = stringResource(R.string.guest_record_linked_account_data_stays)
    val copySigningExistingAccountDoesNotMove2 = stringResource(R.string.signing_existing_account_does_not_move)
    val copyCommonGivenName3 = stringResource(R.string.common_given_name)
    val copyCommonFamilyName4 = stringResource(R.string.common_family_name)
    val copyEmailAddress5 = stringResource(R.string.email_address)
    val copyPassword6 = stringResource(R.string.password)
    val copyPasswordAgain7 = stringResource(R.string.password_again)
    val copyAtLeast12CharactersUsingBoth8 = stringResource(R.string.at_least_12_characters_using_both)
    val copyForgotMyPassword9 = stringResource(R.string.forgot_my_password)
    val copyContinueAsGuest10 = stringResource(R.string.continue_as_guest)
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
    var showPassword by rememberSaveable { mutableStateOf(false) }
    var showAgain by rememberSaveable { mutableStateOf(false) }
    KeyboardForm(
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (!(login && state.setupComplete && state.userId.isBlank())) {
            QuietLink(copyCommonBack, enabled = !state.busy, onClick = onBack)
        }
        if (login) {
            Box(Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 6.dp), contentAlignment = Alignment.Center) {
                Box(Modifier.clip(RoundedCornerShape(28.dp)).background(FuchsiaWash).padding(20.dp)) {
                    Text("♡", style = HeroTitle, color = Fuchsia)
                }
            }
        }
        Text(
            if (login) "Yolculuğuna hoş geldin" else "Hesabını oluştur", style = HeroTitle,
            color = Ink,
            modifier = if (login) Modifier.fillMaxWidth() else Modifier,
            textAlign = if (login) androidx.compose.ui.text.style.TextAlign.Center else androidx.compose.ui.text.style.TextAlign.Start,
        )
        Text(
            if (login) "Bebeğinle biriktirdiğin güzel anlara kaldığın yerden devam et." else "Yolculuğunu güvene saklamak için hesabını oluştur.", style = BodyLarge,
            color = MutedInk,
            textAlign = if (login) androidx.compose.ui.text.style.TextAlign.Center else androidx.compose.ui.text.style.TextAlign.Start,
        )
        if (!login && state.role == "guest" && state.userId.isNotBlank()) {
            Text(
                copyGuestRecordLinkedAccountDataStays1, style = BodyLarge,
                color = MutedInk
            )
        }
        if (login && state.role == "guest" && state.userId.isNotBlank()) {
            Text(
                copySigningExistingAccountDoesNotMove2, style = BodyLarge,
                color = MutedInk
            )
        }
        if (!login) {
            OutlinedTextField(
                given,
                { given = it },
                Modifier.fillMaxWidth().aboveKeyboard(),
                label = { Text(copyCommonGivenName3) },
                singleLine = true,
                isError = state.fields.given != null,
                supportingText = { state.fields.given?.let { Text(it) } })
            OutlinedTextField(
                family,
                { family = it },
                Modifier.fillMaxWidth().aboveKeyboard(),
                label = { Text(copyCommonFamilyName4) },
                singleLine = true,
                isError = state.fields.family != null,
                supportingText = { state.fields.family?.let { Text(it) } })
        }
        OutlinedTextField(
            email,
            { if (!state.googlePending) email = it },
            Modifier.fillMaxWidth().aboveKeyboard(),
            label = { Text(copyEmailAddress5) },
            singleLine = true,
            readOnly = state.googlePending,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            isError = state.fields.email != null,
            supportingText = { state.fields.email?.let { Text(it) } })
        if (!state.googlePending) OutlinedTextField(
            password,
            { password = it },
            Modifier.fillMaxWidth().aboveKeyboard(),
            label = { Text(copyPassword6) },
            singleLine = true,
            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            trailingIcon = {
                IconButton(onClick = { showPassword = !showPassword }) {
                    Icon(
                          if (showPassword) painterResource(R.drawable.outline_visibility_24) else painterResource(R.drawable.outline_visibility_off_24),
                        contentDescription = if (showPassword) "Parolayı gizle" else "Parolayı göster"
                    )                }
            },
            isError = state.fields.password != null,
            supportingText = { state.fields.password?.let { Text(it) } })
        if (!login && !state.googlePending) {
            OutlinedTextField(
                again,
                { again = it },
                Modifier.fillMaxWidth().aboveKeyboard(),
                label = { Text(copyPasswordAgain7) },
                singleLine = true,
                visualTransformation = if (showAgain) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                trailingIcon = {
                    IconButton(onClick = { showAgain = !showAgain }) {
                        Icon(
                            if (showAgain) painterResource(R.drawable.outline_visibility_24) else painterResource(R.drawable.outline_visibility_off_24),
                            contentDescription = if (showAgain) "Parolayı gizle" else "Parolayı göster"
                        )
                    }
                },
                isError = state.fields.passwordAgain != null,
                supportingText = { state.fields.passwordAgain?.let { Text(it) } })
            Text(copyAtLeast12CharactersUsingBoth8, style = BodySmall, color = MutedInk)
        }
        if (login) Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
            QuietLink(copyForgotMyPassword9, enabled = !state.busy, onClick = onForgot)
        }
        state.error?.let { Text(it, style = BodyLarge, color = ErrorRed) }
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
        if (!state.googlePending) {
            SecondaryButton(
                if (login) "Google ile giriş yap" else "Google ile kayıt ol",
                enabled = !state.busy,
            ) { onGoogle(given, family) }
            Text("veya", style = BodySmall, color = MutedInk, modifier = Modifier.fillMaxWidth(), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        }
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            QuietLink(
                if (login) "Henüz hesabın yok mu? Kayıt ol" else "Zaten hesabın var mı? Giriş yap",
                enabled = !state.busy,
                onClick = onSwitch,
            )
        }
        if (login) Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            QuietLink(copyContinueAsGuest10, enabled = !state.busy, onClick = onGuest)
        }
    }
}

@Composable
fun ForgotScreen(state: UiState, onSubmit: (String) -> Unit, onBack: () -> Unit) {
    val copyPasswordReset = stringResource(R.string.password_reset)
    val copyResetLinkSentByEmailIf1 = stringResource(R.string.reset_link_sent_by_email_if)
    val copyRequestReset2 = stringResource(R.string.request_reset)
    val copyBackSign3 = stringResource(R.string.back_sign)
    var email by rememberSaveable { mutableStateOf("") }
    KeyboardForm(
        contentPadding = PaddingValues(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(copyPasswordReset, style = HeroTitle, color = Ink)
        Text(
            copyResetLinkSentByEmailIf1, style = BodyLarge,
            color = MutedInk
        )
        OutlinedTextField(
            email,
            { email = it },
            Modifier.fillMaxWidth().aboveKeyboard(),
            label = { Text("E-posta") },
            singleLine = true
        )
        state.notice?.let { Text(it, style = BodyLarge, color = Ink) }
        state.error?.let { Text(it, style = BodyLarge, color = ErrorRed) }
        PrimaryButton(copyRequestReset2, enabled = !state.busy) { onSubmit(email) }
        SecondaryButton(copyBackSign3, onClick = onBack)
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
            stringResource(R.string.does_not_delete_account_request_saved), style = BodyLarge,
            color = MutedInk
        )
        state.deletion?.let {
            Text(
                "Talep durumu: ${it.status}. Tarih: ${it.requestedAt}", style = BodyLarge,
                color = Ink
            )
        }
        state.error?.let { Text(it, style = BodyLarge, color = ErrorRed) }
        SecondaryButton(stringResource(R.string.create_deletion_request), enabled = !state.busy, onClick = onRequest)
        if (state.deletion?.status == "pending") SecondaryButton(
            stringResource(R.string.cancel_request),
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
            stringResource(R.string.google_account_linked_only_when_matches), style = BodyLarge,
            color = MutedInk
        )
        Text(
            stringResource(R.string.linking_done_google_button_account_screen), style = BodyLarge,
            color = MutedInk,
        )
    }
}
