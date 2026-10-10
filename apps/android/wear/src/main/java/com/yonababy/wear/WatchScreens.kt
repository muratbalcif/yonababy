package com.yonababy.wear

import androidx.compose.ui.res.stringResource

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberScalingLazyListState
import androidx.wear.compose.material.Button
import androidx.wear.compose.material.MaterialTheme
import androidx.wear.compose.material.PositionIndicator
import androidx.wear.compose.material.Scaffold
import androidx.wear.compose.material.Text
import androidx.wear.compose.material.TimeText
import com.yonababy.core.designsystem.color.Fuchsia
import com.yonababy.core.designsystem.color.WatchCanvas
import com.yonababy.core.designsystem.color.WatchInk
import com.yonababy.core.designsystem.color.WatchMuted
import com.yonababy.core.designsystem.color.White
import com.yonababy.core.watchface.WatchDisk
import com.yonababy.core.watchface.WatchFace
import com.yonababy.core.watchface.WatchFaceRules

@Composable
fun WatchApp(disk: WatchDisk, connected: Boolean, onOpenPhone: () -> Unit) {
    var page by remember { mutableIntStateOf(0) }
    val list = rememberScalingLazyListState()
    MaterialTheme(
        colors = MaterialTheme.colors.copy(
            primary = Fuchsia,
            background = WatchCanvas,
            onBackground = WatchInk,
            surface = WatchCanvas,
            onSurface = WatchInk,
            onPrimary = White,
        ),
    ) {
        Scaffold(
            timeText = { TimeText() },
            positionIndicator = { PositionIndicator(scalingLazyListState = list) },
        ) {
            ScalingLazyColumn(modifier = Modifier.fillMaxSize(), state = list) {
                item {
                    when (page) {
                        0 -> HomeBlock(disk, connected)
                        1 -> WeekBlock(disk.face)
                        else -> TodayBlock(disk.face, connected, onOpenPhone)
                    }
                }
                item {
                    if (page == 0) {
                        Column {
                            Button(onClick = { page = 1 }, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                                Text(stringResource(R.string.weekly_development))
                            }
                            Spacer(Modifier.height(8.dp))
                            Button(onClick = { page = 2 }, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                                Text(stringResource(R.string.common_today))
                            }
                        }
                    } else {
                        Button(onClick = { page = 0 }, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                            Text(stringResource(R.string.common_back))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeBlock(disk: WatchDisk, connected: Boolean) {
    val face = disk.face
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
        Text(stringResource(R.string.common_brand), color = Fuchsia, fontSize = 12.sp)
        if (face == null) {
            Text(stringResource(R.string.not_synced_yet), color = WatchInk, fontSize = 16.sp)
            return
        }
        Text(
            text = face.week?.toString() ?: "—",
            color = WatchInk,
            fontSize = 48.sp,
        )
        val weekFallback = stringResource(R.string.when_pregnancy_date_added_phone_week)
        Text(face.weekLine ?: weekFallback, color = WatchInk, fontSize = 14.sp)
        face.week?.let { Text("$it / 41", color = WatchMuted, fontSize = 12.sp) }
        WatchFaceRules.remainingLine(face.daysRemaining)?.let { Text(it, color = WatchInk, fontSize = 14.sp) }
        Text(
            text = if (face.developmentMissing) "Bu haftaya ait gelişim bilgisi şu anda bulunmuyor." else face.development,
            color = WatchMuted,
            fontSize = 13.sp,
            maxLines = 4,
            overflow = TextOverflow.Ellipsis,
        )
        if (disk.failed) Text(stringResource(R.string.last_sync_did_not_finish), color = Fuchsia, fontSize = 12.sp)
        if (!connected) Text(stringResource(R.string.phone_not_connected), color = WatchMuted, fontSize = 12.sp)
        if (face.syncedLabel.isNotBlank()) Text(face.syncedLabel, color = WatchMuted, fontSize = 12.sp)
    }
}

@Composable
private fun WeekBlock(face: WatchFace?) {
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
        Text(stringResource(R.string.weekly_development), color = Fuchsia, fontSize = 14.sp)
        Spacer(Modifier.height(4.dp))
        val text = face?.development?.takeIf { it.isNotBlank() && face.developmentMissing.not() }
            ?: "Bu haftaya ait gelişim bilgisi şu anda bulunmuyor."
        Text(text, color = WatchInk, fontSize = 14.sp)
    }
}

@Composable
private fun TodayBlock(face: WatchFace?, connected: Boolean, onOpenPhone: () -> Unit) {
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
        Text(stringResource(R.string.common_today), color = Fuchsia, fontSize = 14.sp)
        Spacer(Modifier.height(4.dp))
        if (face == null || face.dailyMissing || face.dailyTitle.isBlank()) {
            Text(stringResource(R.string.there_no_published_daily_reading_today), color = WatchInk, fontSize = 14.sp)
        } else {
            Text(face.dailyTitle, color = WatchInk, fontSize = 16.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (face.dailySummary.isNotBlank()) {
                Text(face.dailySummary, color = WatchMuted, fontSize = 13.sp, maxLines = 4, overflow = TextOverflow.Ellipsis)
            }
        }
        Spacer(Modifier.height(8.dp))
        Button(onClick = onOpenPhone, enabled = connected, modifier = Modifier.fillMaxWidth().height(48.dp)) {
            Text(stringResource(R.string.open_phone))
        }
    }
}
