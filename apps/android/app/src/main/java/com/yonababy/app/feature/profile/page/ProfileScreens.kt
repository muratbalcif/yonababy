package com.yonababy.app.feature.profile.page

import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yonababy.app.feature.pregnancy.model.formatIsoDateTr
import com.yonababy.app.feature.profile.model.emailVerificationLabel
import com.yonababy.app.feature.profile.model.profileMonogram
import com.yonababy.app.feature.profile.model.splitProfileName
import com.yonababy.app.state.UiState
import com.yonababy.app.ui.*

@Composable
fun ProfileHubScreen(
    state: UiState,
    onEdit: () -> Unit,
    onPregnancy: () -> Unit,
    onSettings: () -> Unit,
    onCouple: () -> Unit,
    onRegister: () -> Unit,
    onLogin: () -> Unit,
    onSupport: () -> Unit,
    onSignOut: () -> Unit,
    onStory: () -> Unit = {},
) {
    val pregnancy = state.pregnancy
    val week = pregnancy?.week
    val day = pregnancy?.day

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        if (state.busy) {
            Text("Yükleniyor.", color = MutedInk, fontSize = 14.sp)
        }

        ProfileHeader(state)

        state.notice?.let { InfoCard(it) }
        state.error?.let { Text(it, color = ErrorRed, fontSize = 14.sp, lineHeight = 20.sp) }

        SectionTitle("Gebelik yolculuğum")

        PregnancyCard(
            week = week,
            day = day,
            dueDate = pregnancy?.dueDate,
            message = pregnancy?.message,
            enabled = !state.busy,
            born = pregnancy?.status == "born",
            birthDate = pregnancy?.birthDate,
            babyName = pregnancy?.babyName,
            onClick = if (pregnancy?.status == "born") onStory else onPregnancy,
        )

        SectionTitle("Profilim")

        SettingsCard {
            MenuRow("Profili düzenle", enabled = !state.busy, onClick = onEdit)
            MenuRow("Ayarlar", enabled = !state.busy, onClick = onSettings)
        }

        SectionTitle("Aile")

        CoupleCard(enabled = !state.busy, onClick = onCouple)

        SectionTitle("Yardım")

        SettingsCard {
            MenuRow("Sıkça sorulan sorular", enabled = !state.busy, onClick = onSupport)
        }

        SectionTitle("Hesap")

        AccountCard(
            state = state,
            onRegister = onRegister,
            onLogin = onLogin,
        )

        SecondaryButton("Çıkış Yap", enabled = !state.busy, onClick = onSignOut)
    }
}

@Composable
private fun ProfileHeader(state: UiState) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ProfileMonogram(state.name)

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = if (state.role == "guest") "Merhaba 🌿" else "Merhaba, ${state.name}",
                color = Ink,
                fontSize = 24.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = if (state.role == "guest") {
                    "Gebelik yolculuğuna birlikte devam edelim."
                } else {
                    "Gebelik yolculuğundaki bilgilerini buradan yönetebilirsin."
                },
                color = MutedInk,
                fontSize = 14.sp,
                lineHeight = 20.sp,
            )
            if (state.role == "guest") {
                Text("Misafir oturumu", color = MutedInk, fontSize = 13.sp)
            } else {
                state.email?.let { Text(it, color = MutedInk, fontSize = 13.sp) }
            }
        }
    }
}

@Composable
private fun PregnancyCard(
    week: Int?,
    day: Int?,
    dueDate: String?,
    message: String?,
    enabled: Boolean,
    born: Boolean = false,
    birthDate: String? = null,
    babyName: String? = null,
    onClick: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = ClayWash),
        onClick = onClick,
        enabled = enabled,
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column {
                    Text(
                        "BENİM YOLCULUĞUM",
                        color = MutedInk,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.sp,
                    )
                    Text(
                        when {
                            born -> babyName?.takeIf { it.isNotBlank() } ?: "Doğum kaydı"
                            week != null && day != null -> "${week}. hafta, ${day}. gün"
                            else -> "Gebelik bilgilerin"
                        },
                        color = Ink,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }

                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(White),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("🤰", fontSize = 25.sp)
                }
            }

            if (born) {
                birthDate?.let {
                    Text("Doğum tarihi ${formatIsoDateTr(it)}", color = MutedInk, fontSize = 14.sp)
                }
                Text("Hamilelik hikâyesi  ›", color = DeepRose, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            } else if (week != null) {
                val progress = week.coerceIn(0, 40) / 40f
                LinearProgressIndicator(
                    progress = progress,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(8.dp)),
                    color = Clay,
                    trackColor = White,
                )

                dueDate?.let {
                    Text(
                        "Tahmini doğum ${formatIsoDateTr(it)}",
                        color = MutedInk,
                        fontSize = 14.sp,
                    )
                }
            } else {
                Text(
                    message ?: "Gebelik tarihini ekleyerek haftanı ve tahmini doğum tarihini görebilirsin.",
                    color = MutedInk,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                )
            }

            if (!born) {
                Text(
                    "Gebelik bilgilerini düzenle  ›",
                    color = DeepRose,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

@Composable
private fun CoupleCard(enabled: Boolean, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
        onClick = onClick,
        enabled = enabled,
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(HeartWash),
                contentAlignment = Alignment.Center,
            ) {
                Text("♥", color = DeepRose, fontSize = 22.sp)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("Eşini davet et", color = Ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                Text("Gebelik yolculuğunu eşinle paylaş.", color = MutedInk, fontSize = 13.sp, lineHeight = 18.sp)
            }
            Text("›", color = MutedInk, fontSize = 24.sp)
        }
    }
}

@Composable
private fun AccountCard(
    state: UiState,
    onRegister: () -> Unit,
    onLogin: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
    ) {
        Column(modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)) {
            if (state.role == "guest") {
                MenuRow("Hesap oluştur", enabled = !state.busy, onClick = onRegister)
                QuietLink("Zaten hesabım var — Giriş yap", onClick = onLogin)
            } else {
                Text(
                    if (state.hasGoogle) "Google hesabı bağlı" else "Hesabın aktif",
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
                    color = MutedInk,
                    fontSize = 14.sp,
                )
            }
        }
    }
}

@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
    ) {
        Column(modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)) {
            content()
        }
    }
}

@Composable
private fun SectionTitle(title: String) {
    Text(title, color = Ink, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
}

@Composable
private fun InfoCard(text: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = SageWash),
    ) {
        Text(
            text,
            modifier = Modifier.padding(16.dp),
            color = Ink,
            fontSize = 14.sp,
            lineHeight = 20.sp,
        )
    }
}

@Composable
private fun ProfileMonogram(name: String) {
    Box(
        Modifier
            .size(72.dp)
            .clip(CircleShape)
            .background(FuchsiaWash),
        contentAlignment = Alignment.Center,
    ) {
        Text(profileMonogram(name), color = DeepFuchsia, fontSize = 28.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun ProfileEditScreen(state: UiState, onSave: (String, String) -> Unit) {
    val parts = splitProfileName(state.displayName)
    var given by rememberSaveable { mutableStateOf(parts.first) }
    var family by rememberSaveable { mutableStateOf(parts.second) }
    val registered = state.role != "guest"

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (state.busy) Text("Kaydediliyor.", color = MutedInk, fontSize = 16.sp)

        Text("Profil bilgilerin", color = Ink, fontSize = 24.sp, fontWeight = FontWeight.SemiBold)
        Text(
            "Seni ve gebelik yolculuğunu doğru şekilde karşılamak için bilgilerini güncel tutabilirsin.",
            color = MutedInk,
            fontSize = 14.sp,
            lineHeight = 20.sp,
        )

        OutlinedTextField(given, { given = it }, Modifier.fillMaxWidth().aboveKeyboard(), label = { Text("Ad") }, singleLine = true)
        OutlinedTextField(family, { family = it }, Modifier.fillMaxWidth().aboveKeyboard(), label = { Text("Soyad") }, singleLine = true)

        if (registered) {
            Text(state.email ?: "E-posta kayıtlı değil", color = Ink, fontSize = 16.sp)
            emailVerificationLabel(state.emailVerified)?.let {
                Text(it, color = MutedInk, fontSize = 14.sp, lineHeight = 20.sp)
            }
        }

        Text(
            "Profil görseli yüklenmez. Varsayılan görsel kullanılır.",
            color = MutedInk,
            fontSize = 14.sp,
            lineHeight = 20.sp,
        )

        state.error?.let { Text(it, color = ErrorRed, fontSize = 14.sp, lineHeight = 20.sp) }

        PrimaryButton("Kaydet", enabled = !state.busy) {
            onSave(given, family)
        }
    }
}
