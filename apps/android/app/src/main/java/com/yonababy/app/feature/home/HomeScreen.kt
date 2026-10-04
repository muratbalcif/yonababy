
package com.yonababy.app.feature.home

import com.yonababy.app.feature.daily.DailyHomeCard
import com.yonababy.app.ui.*

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yonababy.app.feature.pregnancy.model.homeCopy
import com.yonababy.app.feature.pregnancy.model.progressPercent

// Yonababy Color Palette


private const val LAST_TRACKED_WEEK = 41

@Composable
fun HomeScreen(
    state: UiState,
    onOpenWeek: () -> Unit,
    onEditDate: () -> Unit,
    onProfile: () -> Unit,
    onRegister: () -> Unit,
    onAskClose: () -> Unit,
    onClose: () -> Unit,
    onCancelClose: () -> Unit,
    onRelease: () -> Unit,
    onSpirit: () -> Unit,
    onOpenDaily: () -> Unit,
    onJournal: () -> Unit,
    onForum: () -> Unit,
) {
    val copy = homeCopy(state.pregnancy)
    val week = state.pregnancy?.week
    val day = state.pregnancy?.day

    var confirmRelease by rememberSaveable {
        mutableStateOf(false)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Page)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {

        // Header

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "YONABABY",
                    color = BrandRose,
                    fontSize = 12.sp,
                    letterSpacing = 1.2.sp
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Merhaba, ${state.name}",
                        color = TextPrimary,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.SemiBold
                    )

                    MiniLeaf()
                }

                Text(
                    text = "Bu yolculukta her gün yeni bir başlangıç.",
                    color = TextSecondary,
                    fontSize = 14.sp,
                    lineHeight = 20.sp
                )
            }

            HeartButton(onClick = onProfile)
        }

        // Guest account action

        if (state.role == "guest") {
            QuietLink(
                label = "Hesabını oluştur",
                onClick = onRegister
            )
        }

        // Pregnancy journey

        JourneyCard(
            state = state,
            copy = copy,
            week = week,
            day = day
        )

        // Daily content

        DailyHomeCard(
            state.dailyItem,
            state.dailyDate,
            state.dailyNotice,
            onOpenDaily
        )

        // Main action

        if (week != null && day != null && state.preferences.growth) {
            ForestButton(
                label = "Bugünün gelişimini keşfet",
                onClick = onOpenWeek
            )
        } else if (state.pregnancy == null) {
            ForestButton(
                label = "Gebelik tarihi ekle",
                onClick = onEditDate
            )
        }

        // Feature cards

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 132.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ActionTile(
                title = "Manevi Yolculuk",
                body = if (state.preferences.spirit) {
                    "Kalbine iyi gelecek içerikler"
                } else {
                    "Kapalı."
                },
                wash = SpiritWash,
                icon = {
                    BookMark(BrandRose)
                },
                onClick = onSpirit,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )

            ActionTile(
                title = "Anı Defterim",
                body = if (state.preferences.journal) {
                    "Biriktirdiğin güzel anlar"
                } else {
                    "Hatırlatma kapalı. Defter açık."
                },
                wash = JournalWash,
                icon = {
                    NoteMark(JournalIcon)
                },
                onClick = onJournal,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
        }

        // Community

        ActionTile(
            title = "Topluluk",
            body = "Deneyimini rumuzunla paylaş",
            wash = CommunityWash,
            icon = {
                CommunityMark()
            },
            onClick = onForum,
            modifier = Modifier.fillMaxWidth()
        )

        // Home note

        state.homeNote?.let {
            Text(
                text = it,
                color = TextSecondary,
                fontSize = 14.sp,
                lineHeight = 20.sp
            )
        }

        // Medical disclaimer

        if (state.preferences.growth && state.homeArticle != null) {
            Text(
                text = "Gelişim kişiden kişiye değişebilir. Bu not teşhis veya tedavi önerisi değildir.",
                color = TextSecondary,
                fontSize = 14.sp,
                lineHeight = 20.sp
            )
        }

        // Status messages

        state.notice?.let {
            Text(
                text = it,
                color = TextPrimary,
                fontSize = 16.sp
            )
        }

        state.error?.let {
            Text(
                text = it,
                color = ErrorColor,
                fontSize = 16.sp
            )
        }

        // Pregnancy date management

        QuietLink(
            label = if (state.pregnancy == null) {
                "Gebelik tarihi ekle"
            } else {
                "Gebelik tarihini değiştir"
            },
            onClick = onEditDate
        )

        // Close pregnancy

        if (state.pregnancy != null) {
            if (state.confirmClose) {
                Text(
                    text = "Bu gebelik kaydı kapatılsın mı? Kayıt silinmez ve yeniden açılmaz. Neden sorulmaz.",
                    color = TextSecondary,
                    fontSize = 16.sp,
                    lineHeight = 24.sp
                )

                SecondaryButton(
                    label = "Gebeliği kapat",
                    enabled = !state.busy,
                    onClick = onClose
                )

                QuietLink(
                    label = "Vazgeç",
                    enabled = !state.busy,
                    onClick = onCancelClose
                )
            } else {
                QuietLink(
                    label = "Gebeliği kapat",
                    enabled = !state.busy,
                    onClick = onAskClose
                )
            }
        }

        // Release session

        if (confirmRelease) {
            Text(
                text = "Kayıtlı oturum bırakılsın mı? Yalnızca bu cihazdaki oturum silinir. Sunucudaki hesap silinmez.",
                color = TextSecondary,
                fontSize = 16.sp,
                lineHeight = 24.sp
            )

            SecondaryButton(
                label = "Oturumu bırak",
                enabled = !state.busy,
                onClick = onRelease
            )

            QuietLink(
                label = "Vazgeç",
                enabled = !state.busy
            ) {
                confirmRelease = false
            }
        } else {
            QuietLink(
                label = "Oturumu bırak",
                enabled = !state.busy
            ) {
                confirmRelease = true
            }
        }
    }
}

// Pregnancy Journey Card

@Composable
private fun JourneyCard(
    state: UiState,
    copy: com.yonababy.app.feature.pregnancy.model.HomeCopy,
    week: Int?,
    day: Int?
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = Journey,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Gebelik yolculuğun",
                color = BrandRose,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium
            )

            if (week != null && day != null) {
                Text(
                    text = "$week. hafta, $day. gün",
                    color = TextPrimary,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.SemiBold
                )

                Text(
                    text = copy.note,
                    color = TextSecondary,
                    fontSize = 15.sp,
                    lineHeight = 22.sp
                )

                state.pregnancy?.daysRemaining?.let { days ->
                    Text(
                        text = if (days >= 0) {
                            "Doğuma $days gün"
                        } else {
                            "Tahmini doğum tarihi geçti"
                        },
                        color = BrandRose,
                        fontSize = 15.sp
                    )
                }

                state.pregnancy?.trimester?.let { trimester ->
                    Text(
                        text = "$trimester. trimester",
                        color = TextSecondary,
                        fontSize = 15.sp
                    )
                }

                Text(
                    text = "Bu hesap tıbbi değerlendirme değildir.",
                    color = TextSecondary,
                    fontSize = 13.sp
                )

                if (state.preferences.growth) {
                    state.homeSizeLine?.let {
                        Text(
                            text = it,
                            color = TextPrimary,
                            fontSize = 15.sp,
                            lineHeight = 22.sp
                        )
                    }
                }

                val percent = progressPercent(week, day)

                LinearProgressIndicator(
                    progress = { percent / 100f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .semantics {
                            progressBarRangeInfo = ProgressBarRangeInfo(
                                percent.toFloat(),
                                0f..100f,
                                0
                            )
                            contentDescription =
                                "Hafta ilerlemesi, $week / $LAST_TRACKED_WEEK"
                        },
                    color = NatureGreen,
                    trackColor = Track
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Hafta ilerlemesi",
                        color = TextSecondary,
                        fontSize = 13.sp
                    )

                    Text(
                        text = "$week / $LAST_TRACKED_WEEK",
                        color = BrandRose,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            } else {
                Text(
                    text = copy.title,
                    color = TextPrimary,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.SemiBold
                )

                Text(
                    text = copy.note,
                    color = TextSecondary,
                    fontSize = 15.sp,
                    lineHeight = 22.sp
                )
            }
        }
    }
}

// Feature Cards

@Composable
private fun ActionTile(
    title: String,
    body: String,
    wash: Color,
    icon: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val content: @Composable () -> Unit = {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            icon()

            Text(
                text = title,
                color = TextPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold
            )

            Text(
                text = body,
                color = TextSecondary,
                fontSize = 13.sp,
                lineHeight = 18.sp
            )
        }
    }

    if (onClick == null) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = wash,
            modifier = modifier,
            content = content
        )
    } else {
        Surface(
            onClick = onClick,
            shape = RoundedCornerShape(20.dp),
            color = wash,
            modifier = modifier,
            content = content
        )
    }
}

// Main Action Button

@Composable
private fun ForestButton(
    label: String,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = DeepFuchsia,
            contentColor = White,
            disabledContainerColor = DisabledBackground,
            disabledContentColor = TextSecondary
        )
    ) {
        Text(
            text = label,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center
        )
    }
}

// Profile Button

@Composable
private fun HeartButton(
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = HeartWash,
        modifier = Modifier
            .size(48.dp)
            .semantics {
                contentDescription = "Profil"
            }
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Canvas(Modifier.size(18.dp)) {
                val path = Path().apply {
                    moveTo(
                        size.width / 2f,
                        size.height * 0.88f
                    )

                    cubicTo(
                        size.width * -0.1f,
                        size.height * 0.45f,
                        size.width * 0.2f,
                        0f,
                        size.width / 2f,
                        size.height * 0.32f
                    )

                    cubicTo(
                        size.width * 0.8f,
                        0f,
                        size.width * 1.1f,
                        size.height * 0.45f,
                        size.width / 2f,
                        size.height * 0.88f
                    )

                    close()
                }

                drawPath(
                    path = path,
                    color = BrandRose
                )
            }
        }
    }
}

// Decorative Leaf

@Composable
private fun MiniLeaf() {
    Box(
        modifier = Modifier
            .size(10.dp, 16.dp)
            .graphicsLayer {
                rotationZ = -32f
            }
            .background(
                LeafGreen,
                RoundedCornerShape(8.dp)
            )
    )
}

// Spiritual Icon

@Composable
private fun BookMark(color: Color) {
    Canvas(Modifier.size(22.dp)) {
        val stroke = 1.6.dp.toPx()

        drawRoundRect(
            color = color,
            style = Stroke(stroke),
            cornerRadius = CornerRadius(
                3.dp.toPx(),
                3.dp.toPx()
            )
        )

        drawLine(
            color,
            Offset(
                size.width * 0.38f,
                size.height * 0.22f
            ),
            Offset(
                size.width * 0.38f,
                size.height * 0.78f
            ),
            stroke
        )
    }
}

// Journal Icon

@Composable
private fun NoteMark(color: Color) {
    Canvas(Modifier.size(22.dp)) {
        val stroke = 1.6.dp.toPx()

        drawRoundRect(
            color = color,
            style = Stroke(stroke),
            cornerRadius = CornerRadius(
                3.dp.toPx(),
                3.dp.toPx()
            )
        )

        drawLine(
            color,
            Offset(
                size.width * 0.28f,
                size.height * 0.38f
            ),
            Offset(
                size.width * 0.72f,
                size.height * 0.38f
            ),
            stroke
        )

        drawLine(
            color,
            Offset(
                size.width * 0.28f,
                size.height * 0.58f
            ),
            Offset(
                size.width * 0.62f,
                size.height * 0.58f
            ),
            stroke
        )
    }
}

// Community Icon

@Composable
private fun CommunityMark() {
    Canvas(Modifier.size(22.dp)) {
        val stroke = 1.6.dp.toPx()

        drawCircle(
            color = NatureGreen,
            radius = size.minDimension * 0.16f,
            center = Offset(
                size.width * 0.36f,
                size.height * 0.38f
            ),
            style = Stroke(stroke)
        )

        drawCircle(
            color = NatureGreen,
            radius = size.minDimension * 0.16f,
            center = Offset(
                size.width * 0.66f,
                size.height * 0.38f
            ),
            style = Stroke(stroke)
        )

        drawArc(
            color = NatureGreen,
            startAngle = 20f,
            sweepAngle = 140f,
            useCenter = false,
            topLeft = Offset(
                size.width * 0.16f,
                size.height * 0.48f
            ),
            size = androidx.compose.ui.geometry.Size(
                size.width * 0.32f,
                size.height * 0.36f
            ),
            style = Stroke(stroke)
        )

        drawArc(
            color = NatureGreen,
            startAngle = 20f,
            sweepAngle = 140f,
            useCenter = false,
            topLeft = Offset(
                size.width * 0.5f,
                size.height * 0.48f
            ),
            size = androidx.compose.ui.geometry.Size(
                size.width * 0.32f,
                size.height * 0.36f
            ),
            style = Stroke(stroke)
        )
    }
}
