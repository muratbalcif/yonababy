package com.yonababy.app.feature.home.page

import com.yonababy.app.feature.home.viewmodel.HomeViewModel

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yonababy.app.feature.home.HomeArticles
import com.yonababy.app.feature.home.HomeCommunity
import com.yonababy.app.feature.home.HomeDevelopment
import com.yonababy.app.feature.home.HomeFeeling
import com.yonababy.app.feature.home.HomeHeader
import com.yonababy.app.feature.home.HomeHero
import com.yonababy.app.feature.home.HomeMeasure
import com.yonababy.app.feature.home.HomeRituals
import com.yonababy.app.feature.home.HomeTasks
import com.yonababy.app.feature.home.HomeTodaySpirit
import com.yonababy.app.feature.home.HomeVisitCard
import com.yonababy.app.feature.home.model.homeGreeting
import com.yonababy.app.ui.ErrorRed
import com.yonababy.app.ui.MutedInk
import com.yonababy.app.ui.Page
import com.yonababy.app.ui.QuietLink
import com.yonababy.app.ui.SecondaryButton
import com.yonababy.app.ui.TextPrimary
import com.yonababy.app.state.UiState
import java.time.ZoneId
import java.time.ZonedDateTime

@Composable
fun HomeScreen(
    state: UiState,
    homeModel: HomeViewModel,
    onOpenWeek: () -> Unit,
    onEditDate: () -> Unit,
    onRegister: () -> Unit,
    onAskClose: () -> Unit,
    onClose: () -> Unit,
    onCancelClose: () -> Unit,
    onRelease: () -> Unit,
    onSpirit: () -> Unit,
    onSpiritDaily: () -> Unit,
    onSpiritPrayers: () -> Unit,
    onOpenDaily: () -> Unit,
    onOpenReading: (String) -> Unit,
    onJournal: () -> Unit,
    onForum: () -> Unit,
    onReminders: () -> Unit,
    onNotifications: () -> Unit,
) {
    val dash by homeModel.state.collectAsState()
    var confirmRelease by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(state.userId) { homeModel.load() }
    val hour = ZonedDateTime.now(ZoneId.of("Europe/Istanbul")).hour

    Column(
        Modifier.fillMaxSize().background(Page).verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        HomeHeader(state.name, homeGreeting(hour), onNotifications)
        if (state.role == "guest") {
            QuietLink("Hesabını oluştur", onClick = onRegister)
        }
        HomeHero(state.pregnancy, state.homeComparison, state.homeLength, state.homeWeight, onEditDate)
        /*HomeMeasure(
            state.pregnancy?.week,
            state.preferences.growth,
            state.homeSizeLine,
            state.homeLength,
            state.homeWeight,
            onOpenWeek,
            onEditDate,
        )*/
        HomeDevelopment(
            state.pregnancy?.week,
            state.preferences.growth,
            state.homeComparison,
            state.homeNote,
            state.homeArticle,
            onOpenWeek,
        )
        if (state.preferences.spirit) {
            HomeTodaySpirit(onSpirit, onSpiritDaily, onSpiritPrayers, onSpirit)
        }
        HomeRituals(dash.board.rituals, onReminders)
        HomeFeeling(dash, homeModel::selectMood, homeModel::editNote, homeModel::saveFeeling, onJournal)
        HomeVisitCard(
            "Sıradaki randevun",
            "Takvim",
            dash.board.visit,
            "Yaklaşan doktor, kontrol veya ultrason hatırlatması yok.",
            onReminders,
        )
        HomeTasks(dash.board.tasks, onReminders)
        HomeArticles(
            state.dailyReadings,
            state.dailyItem,
            state.dailyDate,
            state.preferences.spirit,
            onOpenReading,
            onOpenDaily,
            onSpirit,
        )
        HomeCommunity(onForum)
        dash.error?.let { Text(it, color = ErrorRed, fontSize = 15.sp) }
        state.notice?.let { Text(it, color = TextPrimary, fontSize = 15.sp) }
        state.error?.let { Text(it, color = ErrorRed, fontSize = 15.sp) }
        QuietLink(
            if (state.pregnancy == null) "Gebelik tarihi ekle" else "Gebelik tarihini değiştir",
            onClick = onEditDate,
        )
        if (state.pregnancy != null) {
            if (state.confirmClose) {
                Text(
                    "Bu gebelik kaydı kapatılsın mı? Kayıt silinmez ve yeniden açılmaz. Neden sorulmaz.",
                    color = MutedInk,
                    fontSize = 15.sp,
                    lineHeight = 22.sp,
                )
                SecondaryButton("Gebeliği kapat", enabled = !state.busy, onClick = onClose)
                QuietLink("Vazgeç", enabled = !state.busy, onClick = onCancelClose)
            } else {
                QuietLink("Gebeliği kapat", enabled = !state.busy, onClick = onAskClose)
            }
        }
        if (confirmRelease) {
            Text(
                "Kayıtlı oturum bırakılsın mı? Yalnızca bu cihazdaki oturum silinir. Sunucudaki hesap silinmez.",
                color = MutedInk,
                fontSize = 15.sp,
                lineHeight = 22.sp,
            )
            SecondaryButton("Oturumu bırak", enabled = !state.busy, onClick = onRelease)
            QuietLink("Vazgeç", enabled = !state.busy) { confirmRelease = false }
        } else {
            QuietLink("Oturumu bırak") { confirmRelease = true }
        }
    }
}
