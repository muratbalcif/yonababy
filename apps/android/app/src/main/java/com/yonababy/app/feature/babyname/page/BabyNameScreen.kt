package com.yonababy.app.feature.babyname.page

import androidx.compose.ui.res.stringResource
import com.yonababy.app.R
import com.yonababy.core.designsystem.theme.ScreenTitle
import com.yonababy.core.designsystem.theme.SectionTitle
import com.yonababy.core.designsystem.theme.CardTitle
import com.yonababy.core.designsystem.theme.BodyLarge
import com.yonababy.core.designsystem.theme.Body
import com.yonababy.core.designsystem.theme.BodySmall

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yonababy.app.feature.babyname.model.BabyNameCard
import com.yonababy.app.feature.babyname.model.babyTraitEmoji
import com.yonababy.app.feature.babyname.state.BabyNameUi
import com.yonababy.app.feature.babyname.presentation.BabyNameActions
import com.yonababy.app.feature.pregnancy.model.PregnancySnapshot
import com.yonababy.app.ui.aboveKeyboard
import com.yonababy.app.ui.Border
import com.yonababy.app.ui.ErrorRed
import com.yonababy.app.ui.Fuchsia
import com.yonababy.app.ui.FuchsiaWash
import com.yonababy.app.ui.Page
import com.yonababy.app.ui.PrimaryButton
import com.yonababy.app.ui.ScreenToolbar
import com.yonababy.app.ui.SecondaryButton
import com.yonababy.app.ui.TextPrimary
import com.yonababy.app.ui.TextSecondary
import com.yonababy.app.ui.White

private val cardShape = RoundedCornerShape(20.dp)
private val genders = listOf("female" to "Kız", "male" to "Erkek", "unisex" to "Unisex", "unknown" to "Henüz bilmiyorum")

@Composable
fun BabyNameScreen(
    state: BabyNameUi,
    actions: BabyNameActions,
    onLeave: () -> Unit,
    onSaved: (PregnancySnapshot) -> Unit,
) {
    BackHandler {
        if (!actions.backStep()) onLeave()
    }
    Column(Modifier.fillMaxSize().background(Page)) {
        ScreenToolbar(stringResource(R.string.discovering_names), { if (!actions.backStep()) onLeave() }, inset = false)
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (state.step != "chosen") {
                state.currentName?.let { name ->
                    Text("Bebeğin adı: $name", style = SectionTitle, color = TextPrimary)
                }
            }
            when (state.step) {
                "traits" -> TraitStep(state, actions)
                "results" -> ResultStep(state, actions)
                "chosen" -> ChosenStep(state.chosen.orEmpty()) { actions.finish(onSaved) }
                else -> IntroStep(state, actions)
            }
            state.notice?.let { Text(it, style = BodySmall, color = TextSecondary) }
            state.error?.let { Text(it, style = BodySmall, color = ErrorRed) }
        }
    }
}

@Composable
private fun IntroStep(state: BabyNameUi, actions: BabyNameActions) {
    Text(
        if (state.currentName.isNullOrBlank()) "Bebeğine bir isim ver 💗" else "İsmi değiştir", style = ScreenTitle,
        color = TextPrimary,
    )
    Text(
        if (state.currentName.isNullOrBlank()) {
            "Henüz bir isim belirlemediysen sana uygun isimleri birlikte keşfedelim."
        } else {
            "Yeni bir isim yazabilir veya aşağıdan keşfedebilirsin."
        }, style = BodyLarge,
        color = TextSecondary,
    )
    OutlinedTextField(
        value = state.typed,
        onValueChange = actions::type,
        modifier = Modifier.fillMaxWidth().aboveKeyboard(),
        label = { Text(stringResource(R.string.name)) },
        singleLine = true,
    )
    PrimaryButton(
        if (state.currentName.isNullOrBlank()) "Bu ismi kaydet" else "İsmi değiştir",
        enabled = state.typed.trim().length >= 2 && !state.loading,
        onClick = actions::saveTyped,
    )
    SecondaryButton(stringResource(R.string.explore_names), enabled = !state.loading, onClick = actions::traitsStep)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TraitStep(state: BabyNameUi, actions: BabyNameActions) {
    Text(stringResource(R.string.how_do_picture_baby), style = ScreenTitle, color = TextPrimary)
    Text(stringResource(R.string.choose_qualities_feel_closest_names_will), style = BodyLarge, color = TextSecondary)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        state.traits.forEach { trait ->
            val selected = state.selected.contains(trait.key)
            Text(
                "${babyTraitEmoji(trait.key)} ${trait.name}", style = Body,
                color = if (selected) Fuchsia else TextPrimary,
                modifier = Modifier
                    .background(if (selected) FuchsiaWash else White, RoundedCornerShape(20.dp))
                    .border(1.dp, if (selected) Fuchsia else Border, RoundedCornerShape(20.dp))
                    .clickable { actions.toggle(trait.key) }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
            )
        }
    }
    Text(stringResource(R.string.gender), style = CardTitle, color = TextPrimary)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        genders.forEach { (key, label) ->
            val selected = state.gender == key
            Text(
                label,
                color = if (selected) Fuchsia else TextPrimary,
                modifier = Modifier
                    .background(if (selected) FuchsiaWash else White, RoundedCornerShape(20.dp))
                    .border(1.dp, if (selected) Fuchsia else Border, RoundedCornerShape(20.dp))
                    .clickable { actions.gender(key) }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
            )
        }
    }
    PrimaryButton(stringResource(R.string.see_names), enabled = state.selected.isNotEmpty() && !state.loading, onClick = actions::discover)
}

@Composable
private fun ResultStep(state: BabyNameUi, actions: BabyNameActions) {
    Text(stringResource(R.string.chosen), style = ScreenTitle, color = TextPrimary)
    Text(stringResource(R.string.names_fit_qualities_chose), style = BodyLarge, color = TextSecondary)
    if (state.loading && state.names.isEmpty()) {
        CircularProgressIndicator(color = Fuchsia)
        Text(stringResource(R.string.new_names_coming), style = Body, color = TextSecondary)
    }
    state.names.forEach { card -> NameCard(card, state.currentName, actions) }
    when {
        state.loadingMore -> Text(stringResource(R.string.new_names_coming), style = Body, color = TextSecondary)
        state.hasMore -> SecondaryButton(stringResource(R.string.more_names), onClick = actions::more)
        state.names.isNotEmpty() -> Text(stringResource(R.string.have_seen_every_suggestion_now), style = Body, color = TextSecondary)
        !state.loading -> Text(stringResource(R.string.no_published_name_matches_choice), style = Body, color = TextSecondary)
    }
}

@Composable
private fun NameCard(card: BabyNameCard, currentName: String?, actions: BabyNameActions) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(if (card.favorited) FuchsiaWash else White, cardShape)
            .border(1.dp, if (card.favorited) Fuchsia else Border, cardShape)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(card.name, style = ScreenTitle, color = TextPrimary)
        if (card.traitNames.isNotEmpty()) {
            Text(card.traitNames.joinToString(" · "), style = BodySmall, color = TextSecondary)
        }
        card.callout?.let { Text(it, style = Body, color = TextPrimary) }
        Text(
            if (card.favorited) "♥" else "♡", style = ScreenTitle,
            color = Fuchsia,
            modifier = Modifier.clickable { actions.favorite(card.id, !card.favorited) },
        )
        SecondaryButton(
            if (currentName.isNullOrBlank()) "Bu ismi seç" else "Bu isimle değiştir",
            onClick = { actions.choose(card.name) },
        )
    }
}

@Composable
private fun ChosenStep(name: String, onDone: () -> Unit) {
    Text("$name bebeğin için seçildi 💗", style = ScreenTitle, color = TextPrimary)
    PrimaryButton(if (name.isBlank()) "Bebeğim" else "Bebeğim $name", onClick = onDone)
}
