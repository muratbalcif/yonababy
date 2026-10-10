package com.yonababy.app.feature.dhikr.page

import androidx.compose.ui.res.stringResource
import com.yonababy.app.R

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yonababy.app.feature.ads.page.BannerAd
import com.yonababy.app.feature.dhikr.dhikrTick
import com.yonababy.app.feature.dhikr.model.dhikrTargets
import com.yonababy.app.feature.dhikr.model.todayTotal
import com.yonababy.app.feature.dhikr.model.weekBars
import com.yonababy.app.feature.dhikr.model.DhikrSaved
import com.yonababy.app.ui.DeepFuchsia
import com.yonababy.app.ui.FuchsiaWash
import com.yonababy.app.ui.Page
import com.yonababy.app.ui.PrimaryButton
import com.yonababy.app.ui.TextPrimary
import com.yonababy.app.ui.TextSecondary
import java.time.LocalDate
import java.time.ZoneId

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DhikrScreen(
    saved: DhikrSaved,
    onBack: () -> Unit,
    onTap: () -> Unit,
    onTarget: (Int) -> Unit,
    onAgain: () -> Unit,
    onHaptic: (Boolean) -> Unit,
    onChoose: (String) -> Unit,
    onUseCustom: (String) -> Unit,
    onSaveCustom: (String, Int, String?) -> String?,
    onCreatedId: () -> String,
    onDeleteCustom: (String) -> Unit,
    onReset: () -> Unit,
) {
    val copyVibration = stringResource(R.string.vibration)
    val session = saved.session
    val context = LocalContext.current
    var sheet by remember { mutableStateOf("") }
    var confirmReset by remember { mutableStateOf(false) }
    var highlightedId by remember { mutableStateOf("") }
    var notice by remember { mutableStateOf("") }
    val scale = remember { Animatable(1f) }
    val progress by animateFloatAsState(
        if (session.target == 0) 0f else session.count / session.target.toFloat(),
        tween(180),
        label = "ring",
    )
    LaunchedEffect(session.count) {
        if (session.count == 0) {
            return@LaunchedEffect
        }
        scale.animateTo(1.04f, tween(90))
        scale.animateTo(1f, tween(90))
    }
    val today = LocalDate.now(ZoneId.of("Europe/Istanbul"))
    Column(
        Modifier
            .fillMaxSize()
            .background(Page)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            IconButton(onClick = onBack, modifier = Modifier.align(Alignment.CenterStart)) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.common_back),
                    tint = TextPrimary
                )
            }
            Text(
                stringResource(R.string.dhikr_counter),
                color = TextPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold
            )
            IconButton(
                onClick = { sheet = "stats" },
                modifier = Modifier.align(Alignment.CenterEnd)
            ) {
                Icon(
                    Icons.AutoMirrored.Outlined.List,
                    contentDescription = stringResource(R.string.statistics),
                    tint = DeepFuchsia
                )
            }
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .clickable { sheet = "pick" }
                .semantics { role = Role.Button }) {
            Row() {
                Text(
                    session.name,
                    color = TextPrimary,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center
                )
                Icon(Icons.Filled.Edit, contentDescription = "")
            }
            Text("${session.target} hedef", color = TextSecondary, fontSize = 15.sp)
        }
        Box(
            Modifier
                .size(280.dp)
                .scale(scale.value)
                .clip(CircleShape)
                .clickable(enabled = !session.completed) {
                    onTap()
                    if (session.hapticEnabled) dhikrTick(context)
                }
                .semantics {
                    role = Role.Button
                    contentDescription =
                        "Zikri artır. Mevcut sayı ${session.count}, hedef ${session.target}."
                },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier
                .fillMaxSize()
                .padding(12.dp)) {
                val stroke = 14.dp.toPx()
                val arc = Size(size.width - stroke, size.height - stroke)
                val top = Offset(stroke / 2, stroke / 2)
                drawArc(
                    FuchsiaWash,
                    0f,
                    360f,
                    false,
                    top,
                    arc,
                    style = Stroke(stroke, cap = StrokeCap.Round)
                )
                drawArc(
                    DeepFuchsia,
                    -90f,
                    360f * progress,
                    false,
                    top,
                    arc,
                    style = Stroke(stroke, cap = StrokeCap.Round)
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    "${session.count}",
                    color = TextPrimary,
                    fontSize = 64.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text("/${session.target}", color = TextSecondary, fontSize = 18.sp)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
            dhikrTargets.forEach { target ->
                val chosen = target == session.target
                TextButton(onClick = { onTarget(target) }) {
                    Text(
                        if (chosen) "● $target" else "$target",
                        color = if (chosen) DeepFuchsia else TextSecondary,
                        fontSize = 16.sp
                    )
                }
            }
        }
        if (session.completed) {
            Text("✓", color = DeepFuchsia, fontSize = 28.sp)
            Text(
                "${session.count} zikir tamamlandı",
                color = TextPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(stringResource(R.string.mashallah), color = TextSecondary, fontSize = 16.sp)
            PrimaryButton(stringResource(R.string.start_new_dhikr)) { onAgain() }
        } else {
            TextButton(onClick = { confirmReset = true }) { Text(stringResource(R.string.reset)) }
        }
        Text(stringResource(R.string.todays_dhikr), color = TextSecondary, fontSize = 14.sp)
        Text(
            "${todayTotal(saved, today.toString())}",
            color = TextPrimary,
            fontSize = 28.sp,
            fontWeight = FontWeight.SemiBold
        )
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(stringResource(R.string.vibration), color = TextPrimary, fontSize = 16.sp)
            Switch(
                checked = session.hapticEnabled,
                onCheckedChange = onHaptic,
                modifier = Modifier.semantics { contentDescription = copyVibration },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = Color(0xFF8C306D),
                    uncheckedThumbColor =Color(0x838C306D),
                    uncheckedTrackColor = Color(0xFFE8E2E5)
                ) )
        }
        BannerAd()
    }
    if (sheet == "pick") {
        ModalBottomSheet(
            onDismissRequest = { sheet = "" },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            DhikrPicker(
                customs = saved.customs,
                sessionName = session.name,
                sessionDhikrId = session.dhikrId,
                highlightedId = highlightedId,
                notice = notice,
                onSelectSuggested = {
                    highlightedId = ""
                    notice = ""
                    onChoose(it)
                    sheet = ""
                },
                onUseCustom = {
                    highlightedId = ""
                    notice = ""
                    onUseCustom(it)
                    sheet = ""
                },
                onSave = { name, target, id ->
                    val error = onSaveCustom(name, target, id)
                    if (error == null) {
                        notice = if (id == null) "Zikir eklendi." else "Zikir güncellendi."
                        if (id == null) {
                            highlightedId = onCreatedId()
                        }
                    }
                    error
                },
                onDelete = {
                    if (highlightedId == it) highlightedId = ""
                    onDeleteCustom(it)
                },
            )
        }
    }
    if (sheet == "stats") {
        ModalBottomSheet(
            onDismissRequest = { sheet = "" },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            DhikrStats(
                todayTotal(saved, today.toString()),
                weekBars(saved.days, today),
                saved.history
            )
        }
    }
    if (confirmReset) {
        DhikrResetDialog(onDismiss = { confirmReset = false }) {
            onReset()
            confirmReset = false
        }
    }
}
