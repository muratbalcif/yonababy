package com.yonababy.app.feature.auth.page

import androidx.compose.ui.res.stringResource
import com.yonababy.core.designsystem.theme.HeroTitle
import com.yonababy.core.designsystem.theme.SectionTitle
import com.yonababy.core.designsystem.theme.BodyLarge
import com.yonababy.core.designsystem.theme.Body
import com.yonababy.core.designsystem.theme.BodySmall
import com.yonababy.core.designsystem.theme.ButtonLabel
import com.yonababy.core.designsystem.theme.Caption
import com.yonababy.core.designsystem.theme.BadgeLabel

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yonababy.app.R
import com.yonababy.app.state.UiState
import com.yonababy.app.ui.*


@Composable
fun WelcomeScreen(
    state: UiState,
    onIntro: () -> Unit,
    onStartGuest: () -> Unit,
    onLogin: () -> Unit,
    onRetry: () -> Unit,
    onAskRelease: () -> Unit,
    onRelease: () -> Unit,
    onCancelRelease: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Background)
            .padding(horizontal = 24.dp),
    ) {



        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1.2f),
         ) {
            Text(
                text = "Atla", style = ButtonLabel,
                color = Fuchsia,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(top = 8.dp).clickable(enabled = true){
                        onLogin()
                    }
            )
            WelcomeHero(modifier = Modifier.align(Alignment.BottomCenter))
        }

        Spacer(modifier = Modifier.padding(top = 16.dp))
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {

            Text(
                text = stringResource(R.string.journey_grows_together), style = ButtonLabel,
                color = MutedInk,
                letterSpacing = 0.8.sp
            )

            Text(
                text = stringResource(R.string.ready_meet_miracle_carry), style = SectionTitle,
                color = Ink
            )

            Text(
                text = "Gebelik yolculuğunu hafta hafta keşfet. " +
                        "Bebeğinin gelişimini takip et, güzel anlarını " +
                        "biriktir ve kendine iyi bak.",
                style = Body,
                color = MutedInk
            )

            state.error?.let { error ->
                Text(
                    text = error, style = BodySmall,
                    color = ErrorRed
                )
            }
        }

        Spacer(
            modifier = Modifier.height(20.dp)
        )

        if (state.route is Route.Held) {

            PrimaryButton(
                label = stringResource(R.string.common_retry),
                enabled = !state.busy,
                onClick = onRetry,
            )

            Spacer(
                modifier = Modifier.height(4.dp)
            )

            if (state.confirmRelease) {

                ReleaseSessionCard()

                PrimaryButton(
                    label = stringResource(R.string.leave_session),
                    enabled = !state.busy,
                    onClick = onRelease,
                )
                Spacer(modifier = Modifier.height(8.dp))
                SecondaryButton(
                    label = stringResource(R.string.common_cancel),
                    enabled = !state.busy,
                    onClick = onCancelRelease,
                )

            } else {

                QuietLink(
                    label = stringResource(R.string.leave_saved_session),
                    enabled = !state.busy,
                    onClick = onAskRelease,
                )
            }

        } else {

            PrimaryButton(
                label = stringResource(R.string.begin_journey),
                enabled = !state.busy,
                onClick = onIntro,
            )

            Spacer(modifier = Modifier.height(8.dp))
            SecondaryButton(
                label = stringResource(R.string.already_have_account_sign),
                enabled = !state.busy,
                onClick = onLogin,
            )
            Spacer(modifier = Modifier.padding(bottom = 24.dp))

        }
    }
}

@Composable
private fun WelcomeHero(modifier: Modifier) {
    Image(
        painter = painterResource(R.drawable.welcome_hero),
        contentDescription = stringResource(R.string.mother_baby),
        modifier = modifier
            .fillMaxWidth()

            .padding(horizontal = 8.dp),
        contentScale = ContentScale.FillWidth
    )
}

@Composable
private fun ReleaseSessionCard() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(FuchsiaWash)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {

        Text(
            text = stringResource(R.string.saved_session_was_found), style = ButtonLabel,
            color = Ink
        )

        Text(
            text = "Oturumu bırakırsan yalnızca bu cihazdaki " +
                    "oturum silinir. Sunucudaki hesabın silinmez.", style = BodySmall,
            color = MutedInk
        )
    }
}


@Composable
fun GuestScreen(
    state: UiState,
    onBack: () -> Unit,
    onContinue: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Background)
            .padding(horizontal = 24.dp)
    ) {

        QuietLink(
            label = stringResource(R.string.common_back),
            enabled = !state.busy,
            onClick = onBack,
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentAlignment = Alignment.Center
        ) {
            GuestHero()
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {

            Text(
                text = stringResource(R.string.continue_guest), style = HeroTitle,
                color = Ink
            )

            Text(
                text = "Hesap oluşturmadan yolculuğuna başlayabilirsin. " +
                        "İstediğin zaman hesap oluşturarak kaldığın yerden " +
                        "devam edebilirsin.", style = BodyLarge,
                color = MutedInk
            )

            Spacer(
                modifier = Modifier.height(4.dp)
            )

            GuestFeature(
                text = "Gebelik bilgilerini kaydet"
            )

            GuestFeature(
                text = "Bebeğinin gelişimini hafta hafta takip et"
            )

            GuestFeature(
                text = "Güzel anlarını sakla"
            )

            state.error?.let { error ->
                Text(
                    text = error, style = BodySmall,
                    color = ErrorRed
                )
            }
        }

        Spacer(
            modifier = Modifier.height(20.dp)
        )

        PrimaryButton(
            label = if (state.busy) {
                "Devam ediliyor"
            } else {
                "Devam et"
            },
            enabled = !state.busy,
            onClick = onContinue,
        )

        Spacer(
            modifier = Modifier.height(16.dp)
        )
    }
}

@Composable
private fun GuestFeature(
    text: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {

        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(FuchsiaWash),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "✓", style = BadgeLabel,
                color = Fuchsia
            )
        }

        Spacer(
            modifier = Modifier.size(10.dp)
        )

        Text(
            text = text, style = Body,
            color = Ink
        )
    }
}

@Composable
private fun GuestHero() {
    Image(
        painter = painterResource(R.drawable.guest_hero),
        contentDescription = stringResource(R.string.pregnancy_journey),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp),
        contentScale = ContentScale.Fit
    )
}