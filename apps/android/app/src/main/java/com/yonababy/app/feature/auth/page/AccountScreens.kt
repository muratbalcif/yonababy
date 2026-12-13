package com.yonababy.app.feature.auth.page

import com.yonababy.app.feature.pregnancy.model.formatIsoDateTr
import com.yonababy.app.feature.profile.model.canRequestDeletion
import com.yonababy.app.feature.profile.model.deletionStatusLabel
import com.yonababy.core.watchface.localization.localized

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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.yonababy.app.R
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import com.yonababy.core.designsystem.color.HomeBackground
import com.yonababy.core.designsystem.color.HomeSurfacePink

/** Ana sayfa ile aynı pembe geçiş; giriş ve tanıtım ekranları düz beyaz kalmaz. */
internal val OnboardingBrush get() = Brush.verticalGradient(listOf(HomeSurfacePink, HomeBackground, HomeBackground))

@Composable
internal fun OnboardingBack(enabled: Boolean, onClick: () -> Unit) {
    IconButton(
        onClick = onClick, enabled = enabled,
        modifier = Modifier.size(48.dp).clip(CircleShape).background(Color.White),
    ) {
        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.common_back), tint = Ink)
    }
}

/** Google düğmesini e-posta formundan ayırır. */
@Composable
private fun OrDivider() {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f).height(1.dp).background(Border))
        Text(stringResource(R.string.loc_accountscreens_veya), style = BodySmall, color = MutedInk, modifier = Modifier.padding(horizontal = 12.dp))
        Box(Modifier.weight(1f).height(1.dp).background(Border))
    }
}

internal data class IntroSlide(
    @DrawableRes val art: Int,
    val title: String,
    val body: String,
    val description: String,
    val note: String = "",
)

internal val introSlides
    get() = listOf(
        IntroSlide(
            R.drawable.onboarding_growth,
            localized("loc_accountscreens_hafta_hafta_bebeginin_gelisimini_takip_et"),
            localized("loc_accountscreens_bebeginin_buyume_surecini_anlasilir_ve_guvenilir_bilgilerle_kesfe"),
            localized("loc_accountscreens_gebelik_ve_bebek_gelisimini_gosteren_cizim"),
        ),
        IntroSlide(
            R.drawable.onboarding_spirit,
            localized("loc_accountscreens_manevi_yolculuguna_eslik_eden_icerikler"),
            localized("loc_accountscreens_istege_bagli_manevi_icerik_bu_yolculukta_yaninda_durabilir"),
            localized("loc_accountscreens_manevi_icerikleri_gosteren_cizim"),
        ),
        IntroSlide(
            R.drawable.onboarding_journal,
            localized("loc_accountscreens_guzel_anlarini_biriktir"),
            localized("loc_accountscreens_ani_defterinde_bu_yolculugun_senin_icin_degerli_anlarini_saklayab"),
            localized("loc_accountscreens_ani_defterini_gosteren_cizim"),
            localized("onboarding_spouse_note"),
        ),

        )

@SuppressLint("UnusedBoxWithConstraintsScope")
@Composable
fun IntroScreen(
    onGuest: () -> Unit,
    onRegister: () -> Unit,
    busy: Boolean = false,
    error: String? = null
) {
    var index by rememberSaveable { mutableIntStateOf(0) }
    val current = index.coerceIn(0, introSlides.lastIndex)
    val slide = introSlides[current]
    val pageLabel = stringResource(R.string.loc_accountscreens_, current + 1, introSlides.size)
    BoxWithConstraints(Modifier
        .fillMaxSize()
        .background(OnboardingBrush)) {
        val compact = maxHeight < 480.dp || LocalDensity.current.fontScale > 1.3f
        val imageHeight = if (compact) (maxHeight * 0.24f).coerceAtMost(250.dp)
        else (maxHeight * 0.44f).coerceAtMost(400.dp)
        Column(Modifier.fillMaxSize()) {
            androidx.compose.material3.TextButton(
                onClick = onGuest, enabled = !busy,
                modifier = Modifier
                    .align(Alignment.End)
                    .padding(horizontal = 16.dp)
            ) {
                Text(localized("loc_welcomescreen_atla"), color = Fuchsia)
            }
            BoxWithConstraints(Modifier
                .weight(1f)
                .fillMaxWidth()) {
                val viewport = maxHeight
                Column(
                    Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .heightIn(min = viewport)
                        .padding(horizontal = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    OnboardingArt(
                        slide.art,
                        slide.description,
                        Modifier
                            .fillMaxWidth()
                            .height(imageHeight)
                    )
                    Spacer(Modifier.height(24.dp))
                    Text(
                        slide.title,
                        style = HeroTitle,
                        color = Ink,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        slide.body,
                        style = BodyLarge,
                        color = MutedInk,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (slide.note.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            slide.note,
                            style = BodySmall,
                            color = MutedInk,
                            textAlign = TextAlign.Center
                        )
                    }
                    error?.let {
                        Text(
                            it,
                            style = BodySmall,
                            color = ErrorRed,
                            textAlign = TextAlign.Center
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                }
            }
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.clearAndSetSemantics { contentDescription = pageLabel }) {
                    repeat(introSlides.size) { page ->
                        Box(
                            Modifier
                                .width(if (page == current) 18.dp else 6.dp)
                                .height(6.dp)
                                .clip(CircleShape)
                                .background(if (page == current) Fuchsia else Fuchsia.copy(alpha = 0.20f))
                        )
                    }
                }
                PrimaryButton(
                    if (current == introSlides.lastIndex) localized("loc_accountscreens_basla") else localized(
                        "loc_accountscreens_ileri"
                    ), enabled = !busy
                ) {
                    if (current == introSlides.lastIndex) onGuest() else index = current + 1
                }
            }
        }
    }
}

@SuppressLint("UnusedBoxWithConstraintsScope")
@Composable
internal fun OnboardingArt(
    @DrawableRes art: Int,
    description: String,
    modifier: Modifier = Modifier
) {
    val painter = painterResource(art)
    val intrinsic = painter.intrinsicSize
    val ratio = (intrinsic.width / intrinsic.height).takeIf { it.isFinite() && it > 0 } ?: 1f
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val artWidth = minOf(maxWidth, maxHeight * ratio)
        Image(
            painter = painter, contentDescription = description, contentScale = ContentScale.Fit,
            modifier = Modifier
                .size(artWidth, artWidth / ratio)
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                .drawWithContent {
                    drawContent()
                    drawRect(
                        Brush.horizontalGradient(
                            0f to Color.Transparent, 0.08f to Color.Black,
                            0.92f to Color.Black, 1f to Color.Transparent
                        ), blendMode = BlendMode.DstIn
                    )
                    drawRect(
                        Brush.verticalGradient(
                            0f to Color.Transparent, 0.08f to Color.Black,
                            0.88f to Color.Black, 1f to Color.Transparent
                        ), blendMode = BlendMode.DstIn
                    )
                })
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
    onGoogle: (String, String) -> Unit,
    onCompleteGoogle: (String, String) -> Unit,
) {
    val copyGuestRecordLinkedAccountDataStays1 =
        stringResource(R.string.guest_record_linked_account_data_stays)
    val copySigningExistingAccountDoesNotMove2 =
        stringResource(R.string.signing_existing_account_does_not_move)
    val copyCommonGivenName3 = stringResource(R.string.common_given_name)
    val copyCommonFamilyName4 = stringResource(R.string.common_family_name)
    val copyEmailAddress5 = stringResource(R.string.email_address)
    val copyPassword6 = stringResource(R.string.password)
    val copyPasswordAgain7 = stringResource(R.string.password_again)
    val copyAtLeast12CharactersUsingBoth8 =
        stringResource(R.string.at_least_12_characters_using_both)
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
        modifier = Modifier.background(OnboardingBrush),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (!(login && state.setupComplete && state.userId.isBlank())) {
            OnboardingBack(enabled = !state.busy, onClick = onBack)
        }
        Text(
            if (login) localized("loc_accountscreens_yolculuguna_hos_geldin") else localized("loc_accountscreens_hesabini_olustur"),
            style = HeroTitle,
            color = Ink,
        )
        Text(
            if (login) localized("loc_accountscreens_bebeginle_biriktirdigin_guzel_anlara_kaldigin_yerden_devam_et") else localized(
                "loc_accountscreens_yolculugunu_guvene_saklamak_icin_hesabini_olustur"
            ), style = BodyLarge,
            color = MutedInk,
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
        if (!state.googlePending) {
            Spacer(Modifier.height(4.dp))
            SecondaryButton(
                if (login) localized("loc_accountscreens_google_ile_giris_yap") else localized("loc_accountscreens_google_ile_kayit_ol"),
                enabled = !state.busy,
            ) { onGoogle(given, family) }
            OrDivider()
        }
        if (!login) {
            OutlinedTextField(
                given,
                { given = it },
                Modifier
                    .fillMaxWidth()
                    .aboveKeyboard(),
                label = { Text(copyCommonGivenName3) },
                singleLine = true,
                isError = state.fields.given != null,
                supportingText = { state.fields.given?.let { Text(it) } })
            OutlinedTextField(
                family,
                { family = it },
                Modifier
                    .fillMaxWidth()
                    .aboveKeyboard(),
                label = { Text(copyCommonFamilyName4) },
                singleLine = true,
                isError = state.fields.family != null,
                supportingText = { state.fields.family?.let { Text(it) } })
        }
        OutlinedTextField(
            email,
            { if (!state.googlePending) email = it },
            Modifier
                .fillMaxWidth()
                .aboveKeyboard(),
            label = { Text(copyEmailAddress5) },
            singleLine = true,
            readOnly = state.googlePending,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            isError = state.fields.email != null,
            supportingText = { state.fields.email?.let { Text(it) } })
        if (!state.googlePending) OutlinedTextField(
            password,
            { password = it },
            Modifier
                .fillMaxWidth()
                .aboveKeyboard(),
            label = { Text(copyPassword6) },
            singleLine = true,
            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            trailingIcon = {
                IconButton(onClick = { showPassword = !showPassword }) {
                    Icon(
                        if (showPassword) painterResource(R.drawable.outline_visibility_24) else painterResource(
                            R.drawable.outline_visibility_off_24
                        ),
                        contentDescription = if (showPassword) localized("loc_accountscreens_parolayi_gizle") else localized(
                            "loc_accountscreens_parolayi_goster"
                        )
                    )
                }
            },
            isError = state.fields.password != null,
            supportingText = { state.fields.password?.let { Text(it) } })
        if (!login && !state.googlePending) {
            OutlinedTextField(
                again,
                { again = it },
                Modifier
                    .fillMaxWidth()
                    .aboveKeyboard(),
                label = { Text(copyPasswordAgain7) },
                singleLine = true,
                visualTransformation = if (showAgain) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                trailingIcon = {
                    IconButton(onClick = { showAgain = !showAgain }) {
                        Icon(
                            if (showAgain) painterResource(R.drawable.outline_visibility_24) else painterResource(
                                R.drawable.outline_visibility_off_24
                            ),
                            contentDescription = if (showAgain) localized("loc_accountscreens_parolayi_gizle") else localized(
                                "loc_accountscreens_parolayi_goster"
                            )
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
                state.googlePending -> localized("loc_accountscreens_kaydi_tamamla")
                login -> localized("common_sign_in")
                else -> localized("create_account")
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
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            QuietLink(
                if (login) localized("loc_accountscreens_henuz_hesabin_yok_mu_kayit_ol") else localized(
                    "loc_accountscreens_zaten_hesabin_var_mi_giris_yap"
                ),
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
    var email by rememberSaveable { mutableStateOf("") }
    KeyboardForm(
        modifier = Modifier.background(OnboardingBrush),
        contentPadding = PaddingValues(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        OnboardingBack(enabled = !state.busy, onClick = onBack)
        Text(copyPasswordReset, style = HeroTitle, color = Ink)
        Text(
            copyResetLinkSentByEmailIf1, style = BodyLarge,
            color = MutedInk
        )
        OutlinedTextField(
            email,
            { email = it },
            Modifier
                .fillMaxWidth()
                .aboveKeyboard(),
            label = { Text(stringResource(R.string.loc_accountscreens_e_posta)) },
            singleLine = true
        )
        state.notice?.let { Text(it, style = BodyLarge, color = Ink) }
        state.error?.let { Text(it, style = BodyLarge, color = ErrorRed) }
        PrimaryButton(copyRequestReset2, enabled = !state.busy) { onSubmit(email) }
    }
}

@Composable
fun DeletionScreen(state: UiState, onRequest: () -> Unit, onCancel: () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            stringResource(R.string.does_not_delete_account_request_saved), style = BodyLarge,
            color = MutedInk
        )
        state.deletion?.let {
            Text(
                localized("loc_accountscreens_talep_durumu_tarih", deletionStatusLabel(it.status), formatIsoDateTr(it.requestedAt.take(10))),
                style = BodyLarge,
                color = Ink
            )
        }
        state.error?.let { Text(it, style = BodyLarge, color = ErrorRed) }
        if (canRequestDeletion(state.deletion?.status)) SecondaryButton(
            stringResource(R.string.create_deletion_request),
            enabled = !state.busy,
            onClick = onRequest
        )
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
