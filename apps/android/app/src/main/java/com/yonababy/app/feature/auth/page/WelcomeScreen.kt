package com.yonababy.app.feature.auth.page

import com.yonababy.app.state.UiState
import com.yonababy.app.ui.*

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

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
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("BİRLİKTE BÜYÜYEN BİR YOLCULUK", color = MutedInk, fontSize = 14.sp)
        Text("İçindeki mucizeyle tanışmaya hazır mısın?", color = Ink, fontSize = 28.sp, fontWeight = FontWeight.SemiBold, lineHeight = 36.sp)
        Text(
            "Gebelik yolculuğunu hafta hafta keşfet. Bebeğinin gelişimini takip et, güzel anlarını biriktir ve kendine iyi bak.",
            color = MutedInk,
            fontSize = 16.sp,
            lineHeight = 24.sp,
        )
        state.error?.let { Text(it, color = ErrorRed, fontSize = 16.sp) }
        if (state.route is Route.Held) {
            PrimaryButton("Tekrar dene", enabled = !state.busy, onClick = onRetry)
            if (state.confirmRelease) {
                Text("Kayıtlı oturum bırakılsın mı? Yalnızca bu cihazdaki oturum silinir. Sunucudaki hesap silinmez.", color = MutedInk)
                PrimaryButton("Oturumu bırak", enabled = !state.busy, onClick = onRelease)
                SecondaryButton("Vazgeç", enabled = !state.busy, onClick = onCancelRelease)
            } else {
                QuietLink("Kayıtlı oturumu bırak", enabled = !state.busy, onClick = onAskRelease)
            }
        } else {
            PrimaryButton("Yolculuğa başla", enabled = !state.busy, onClick = onIntro)
            SecondaryButton("Misafir olarak devam et", enabled = !state.busy, onClick = onStartGuest)
            QuietLink("Zaten hesabın var mı? Giriş yap", enabled = !state.busy, onClick = onLogin)
        }
    }
}

@Composable
fun GuestScreen(state: UiState, onBack: () -> Unit, onContinue: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        QuietLink("Geri", enabled = !state.busy, onClick = onBack)
        Spacer(Modifier.height(12.dp))
        Text("Misafir olarak devam et", color = Ink, fontSize = 28.sp, fontWeight = FontWeight.SemiBold, lineHeight = 36.sp)
        Text(
            "İstediğin zaman hesap oluşturabilirsin. Hesap açılınca misafir kaydın aynı kullanıcıda kalır.",
            color = MutedInk,
            fontSize = 16.sp,
            lineHeight = 24.sp,
        )
        state.error?.let { Text(it, color = ErrorRed, fontSize = 16.sp) }
        PrimaryButton(if (state.busy) "Devam ediliyor" else "Devam et", enabled = !state.busy, onClick = onContinue)
    }
}
