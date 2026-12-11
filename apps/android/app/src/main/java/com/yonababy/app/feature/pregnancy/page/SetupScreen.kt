package com.yonababy.app.feature.pregnancy.page

import com.yonababy.app.feature.auth.page.OnboardingBrush
import com.yonababy.core.watchface.localization.localized

import androidx.compose.ui.res.stringResource
import com.yonababy.core.designsystem.theme.HeroTitle
import com.yonababy.core.designsystem.theme.CardTitle
import com.yonababy.core.designsystem.theme.BodyLarge
import com.yonababy.core.designsystem.theme.Body
import com.yonababy.core.designsystem.theme.BodySmall
import com.yonababy.core.designsystem.theme.BadgeLabel

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import com.yonababy.app.state.UiState
import com.yonababy.app.ui.*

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yonababy.app.R
import com.yonababy.app.feature.pregnancy.PregnancyDateChooser
import com.yonababy.app.feature.pregnancy.keptDateForKind
import com.yonababy.app.feature.pregnancy.model.ContentPreferences
import java.time.LocalDate
import java.time.ZoneId

@Composable
fun SetupScreen(state: UiState, onSave: (String, String, ContentPreferences) -> Unit) {
    var step by rememberSaveable { mutableStateOf(0) }
    var kind by rememberSaveable { mutableStateOf("lastPeriod") }
    var date by rememberSaveable { mutableStateOf("") }
    var growth by rememberSaveable { mutableStateOf(true) }
    var spirit by rememberSaveable { mutableStateOf(true) }
    var care by rememberSaveable { mutableStateOf(true) }
    var journal by rememberSaveable { mutableStateOf(false) }
    BackHandler(enabled = step > 0) { step -= 1 }
    when (step) {
        0, 1 -> Column(
            modifier = Modifier.fillMaxSize().background(OnboardingBrush).verticalScroll(rememberScrollState()).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(stringResource(R.string.loc_setupscreen_adim_3, step + 1), style = BodySmall, color = MutedInk)
            if (step == 0) {
                Text(stringResource(R.string.let_us_mark_where_journey_begins), style = HeroTitle, color = Ink)
                Text(stringResource(R.string.choose_date_so_can_follow_babys), style = BodyLarge, color = MutedInk)
                PregnancyDateChooser(
                    kind,
                    date,
                    enabled = !state.busy,
                    onKind = { next ->
                        kind = next
                        date = keptDateForKind(next, date, LocalDate.now(ZoneId.of("Europe/Istanbul")))
                    },
                    onDate = { date = it },
                )
                PrimaryButton(stringResource(R.string.common_continue), enabled = date.isNotBlank()) { step = 1 }
            } else {
                Text(stringResource(R.string.what_should_keep_company), style = HeroTitle, color = Ink)
                Text(stringResource(R.string.can_turn_off_anything_like_notification), style = BodyLarge, color = MutedInk)
                Choice(localized("loc_setupscreen_gebelik_gelisimi"), localized("loc_setupscreen_haftalik_takip"), growth) { growth = it }
                Choice(localized("spiritual_readings"), localized("loc_setupscreen_istege_bagli"), spirit) { spirit = it }
                Choice(localized("loc_setupscreen_saglikli_yasam_onerileri"), localized("loc_setupscreen_kaynakli_notlar_sonraki_asamada"), care) { care = it }
                Choice(localized("loc_setupscreen_ani_defteri_hatirlatmalari"), localized("loc_setupscreen_kayit_tutulur_bildirim_gonderilmez"), journal) { journal = it }
                PrimaryButton(stringResource(R.string.common_continue)) { step = 2 }
                QuietLink(stringResource(R.string.common_back)) { step = 0 }
            }
        }
        else -> ReadyScreen(
            enabled = !state.busy,
            error = state.error,
            onHome = { onSave(kind, date, ContentPreferences(growth, spirit, care, journal)) },
            onBack = { step = 1 },
        )
    }
}

@Composable
fun ReadyScreen(
    enabled: Boolean,
    error: String?,
    onHome: () -> Unit,
    onBack: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(OnboardingBrush)
            .padding(start = 24.dp, end = 24.dp, bottom = 24.dp)
    ) {

        // ---------------------------------------------------------
        // STEP
        // ---------------------------------------------------------

        Text(
            text = stringResource(R.string.step), style = CardTitle,
            color = MutedInk,
            modifier = Modifier.padding(top = 24.dp)
        )

        // ---------------------------------------------------------
        // HERO
        // ---------------------------------------------------------

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentAlignment = Alignment.Center
        ) {
            ReadyHero()
        }

        // ---------------------------------------------------------
        // CONTENT
        // ---------------------------------------------------------

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {

            Text(
                text = stringResource(R.string.ready), style = HeroTitle,
                color = Ink
            )

            Text(
                text = localized("loc_setupscreen_gebelik_yolculugun_icin_her_sey_hazir") +
                        localized("loc_setupscreen_artik_bebeginin_gelisimini_hafta_hafta_takip_edebilirsin"), style = BodyLarge,
                color = MutedInk
            )

            Spacer(
                modifier = Modifier.height(4.dp)
            )

            ReadyFeature(
                text = localized("loc_setupscreen_gebelik_bilgilerin_kaydedildi")
            )

            ReadyFeature(
                text = localized("loc_setupscreen_tercihlerin_hazir")
            )

            ReadyFeature(
                text = localized("loc_setupscreen_haftalik_gelisim_takibin_baslayacak")
            )
        }

        Spacer(
            modifier = Modifier.height(20.dp)
        )

        // ---------------------------------------------------------
        // PRIMARY ACTION
        // ---------------------------------------------------------

        error?.let { Text(it, style = BodyLarge, color = ErrorRed) }
        PrimaryButton(
            label = stringResource(R.string.go_home_page),
            enabled = enabled,
            onClick = onHome,
        )
        QuietLink(
            label = stringResource(R.string.common_back),
            enabled = enabled,
            onClick = onBack,
        )
    }
}
@Composable
private fun ReadyFeature(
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
                .background(White),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = localized("loc_dhikrscreen__2"), style = BadgeLabel,
                color = Fuchsia
            )
        }

        Spacer(
            modifier = Modifier.width(10.dp)
        )

        Text(
            text = text, style = Body,
            color = Ink
        )
    }
}
@Composable
private fun ReadyHero() {
    Image(
        painter = painterResource(R.drawable.ready_hero),
        contentDescription = stringResource(R.string.ready_pregnancy_journey),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp),
        contentScale = ContentScale.Fit
    )
}
@Composable
private fun Choice(title: String, body: String, value: Boolean, onChange: (Boolean) -> Unit) {
    androidx.compose.foundation.layout.Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(Modifier.weight(1f)) {
            Text(title, style = CardTitle, color = Ink)
            Text(body, style = BodySmall, color = MutedInk)
        }
        Switch(checked = value, onCheckedChange = onChange,colors = SwitchDefaults.colors(
            checkedThumbColor = Color.White,
            checkedTrackColor = Color(0xFF8C306D),
            uncheckedThumbColor =Color(0x838C306D),
            uncheckedTrackColor = Color(0xFFE8E2E5)
        ))
    }
}
