package com.yonababy.app.feature.babyname.page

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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yonababy.app.feature.babyname.model.BabyNameCard
import com.yonababy.app.feature.babyname.model.babyTraitEmoji
import com.yonababy.app.feature.babyname.state.BabyNameUi
import com.yonababy.app.feature.babyname.viewmodel.BabyNameViewModel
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
    model: BabyNameViewModel,
    currentName: String?,
    onLeave: () -> Unit,
    onSaved: (PregnancySnapshot) -> Unit,
) {
    val state by model.state.collectAsState()
    LaunchedEffect(Unit) { model.open(currentName) }
    BackHandler {
        if (!model.backStep()) onLeave()
    }
    Column(Modifier.fillMaxSize().background(Page)) {
        ScreenToolbar("İsim keşfi", { if (!model.backStep()) onLeave() }, inset = false)
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (state.step != "chosen") {
                state.currentName?.let { name ->
                    Text("Bebeğin adı: $name", color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                }
            }
            when (state.step) {
                "traits" -> TraitStep(state, model)
                "results" -> ResultStep(state, model)
                "chosen" -> ChosenStep(state.chosen.orEmpty()) { model.finish(onSaved) }
                else -> IntroStep(state, model)
            }
            state.notice?.let { Text(it, color = TextSecondary, fontSize = 14.sp) }
            state.error?.let { Text(it, color = ErrorRed, fontSize = 14.sp) }
        }
    }
}

@Composable
private fun IntroStep(state: BabyNameUi, model: BabyNameViewModel) {
    Text(
        if (state.currentName.isNullOrBlank()) "Bebeğine bir isim ver 💗" else "İsmi değiştir",
        color = TextPrimary,
        fontSize = 26.sp,
        fontWeight = FontWeight.SemiBold,
    )
    Text(
        if (state.currentName.isNullOrBlank()) {
            "Henüz bir isim belirlemediysen sana uygun isimleri birlikte keşfedelim."
        } else {
            "Yeni bir isim yazabilir veya aşağıdan keşfedebilirsin."
        },
        color = TextSecondary,
        fontSize = 16.sp,
        lineHeight = 24.sp,
    )
    OutlinedTextField(
        value = state.typed,
        onValueChange = model::type,
        modifier = Modifier.fillMaxWidth().aboveKeyboard(),
        label = { Text("İsim") },
        singleLine = true,
    )
    PrimaryButton(
        if (state.currentName.isNullOrBlank()) "Bu ismi kaydet" else "İsmi değiştir",
        enabled = state.typed.trim().length >= 2 && !state.loading,
        onClick = model::saveTyped,
    )
    SecondaryButton("İsim keşfet", enabled = !state.loading, onClick = model::traitsStep)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TraitStep(state: BabyNameUi, model: BabyNameViewModel) {
    Text("Bebeğini nasıl hayal ediyorsun?", color = TextPrimary, fontSize = 26.sp, fontWeight = FontWeight.SemiBold)
    Text("Sana en yakın gelen özellikleri seç. Buna göre isimler önereceğiz.", color = TextSecondary, fontSize = 16.sp, lineHeight = 24.sp)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        state.traits.forEach { trait ->
            val selected = state.selected.contains(trait.key)
            Text(
                "${babyTraitEmoji(trait.key)} ${trait.name}",
                color = if (selected) Fuchsia else TextPrimary,
                fontSize = 15.sp,
                modifier = Modifier
                    .background(if (selected) FuchsiaWash else White, RoundedCornerShape(20.dp))
                    .border(1.dp, if (selected) Fuchsia else Border, RoundedCornerShape(20.dp))
                    .clickable { model.toggle(trait.key) }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
            )
        }
    }
    Text("Cinsiyet", color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        genders.forEach { (key, label) ->
            val selected = state.gender == key
            Text(
                label,
                color = if (selected) Fuchsia else TextPrimary,
                modifier = Modifier
                    .background(if (selected) FuchsiaWash else White, RoundedCornerShape(20.dp))
                    .border(1.dp, if (selected) Fuchsia else Border, RoundedCornerShape(20.dp))
                    .clickable { model.gender(key) }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
            )
        }
    }
    PrimaryButton("İsimleri gör", enabled = state.selected.isNotEmpty() && !state.loading, onClick = model::discover)
}

@Composable
private fun ResultStep(state: BabyNameUi, model: BabyNameViewModel) {
    Text("Senin için seçtik 💗", color = TextPrimary, fontSize = 26.sp, fontWeight = FontWeight.SemiBold)
    Text("Seçtiğin özelliklere uygun isimler.", color = TextSecondary, fontSize = 16.sp)
    if (state.loading && state.names.isEmpty()) {
        CircularProgressIndicator(color = Fuchsia)
        Text("Yeni isimler geliyor...", color = TextSecondary, fontSize = 15.sp)
    }
    state.names.forEach { card -> NameCard(card, state.currentName, model) }
    when {
        state.loadingMore -> Text("Yeni isimler geliyor...", color = TextSecondary, fontSize = 15.sp)
        state.hasMore -> SecondaryButton("Daha fazla isim", onClick = model::more)
        state.names.isNotEmpty() -> Text("Şimdilik tüm önerileri gördün.", color = TextSecondary, fontSize = 15.sp)
        !state.loading -> Text("Bu seçime uygun yayındaki isim yok.", color = TextSecondary, fontSize = 15.sp)
    }
}

@Composable
private fun NameCard(card: BabyNameCard, currentName: String?, model: BabyNameViewModel) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(if (card.favorited) FuchsiaWash else White, cardShape)
            .border(1.dp, if (card.favorited) Fuchsia else Border, cardShape)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(card.name, color = TextPrimary, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
        if (card.traitNames.isNotEmpty()) {
            Text(card.traitNames.joinToString(" · "), color = TextSecondary, fontSize = 14.sp)
        }
        card.callout?.let { Text(it, color = TextPrimary, fontSize = 15.sp, lineHeight = 22.sp) }
        Text(
            if (card.favorited) "♥" else "♡",
            color = Fuchsia,
            fontSize = 22.sp,
            modifier = Modifier.clickable { model.favorite(card.id, !card.favorited) },
        )
        SecondaryButton(
            if (currentName.isNullOrBlank()) "Bu ismi seç" else "Bu isimle değiştir",
            onClick = { model.choose(card.name) },
        )
    }
}

@Composable
private fun ChosenStep(name: String, onDone: () -> Unit) {
    Text("$name bebeğin için seçildi 💗", color = TextPrimary, fontSize = 26.sp, fontWeight = FontWeight.SemiBold)
    PrimaryButton(if (name.isBlank()) "Bebeğim" else "Bebeğim $name", onClick = onDone)
}
