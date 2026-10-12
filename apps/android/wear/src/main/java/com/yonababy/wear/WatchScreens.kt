package com.yonababy.wear

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.foundation.lazy.AutoCenteringParams
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberScalingLazyListState
import androidx.wear.compose.material.Button
import androidx.wear.compose.material.CircularProgressIndicator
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
import com.yonababy.core.watchface.WatchSummaryKind
import com.yonababy.core.watchface.watchSummary

private val SoftPink = androidx.compose.ui.graphics.Color(0xFFFAF1F6)

@Composable
fun WatchApp(
    disk: WatchDisk,
    connected: Boolean,
    onOpenPhone: () -> Unit,
    onOpenDhikr: () -> Unit,
    onOpenSpirit: () -> Unit,
) {
    val list = rememberScalingLazyListState()
    val summary = watchSummary(disk.face)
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
            ScalingLazyColumn(
                modifier = Modifier.fillMaxSize(),
                state = list,
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 32.dp),
                autoCentering = AutoCenteringParams(itemIndex = 0),
            ) {
                item {
                    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp)) {
                        Text(stringResource(R.string.common_brand), color = Fuchsia, fontSize = 12.sp, maxLines = 1)
                        when (summary.kind) {
                            WatchSummaryKind.Empty -> Text(
                                stringResource(R.string.not_synced_yet),
                                color = WatchInk,
                                fontSize = 16.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            WatchSummaryKind.NeedsDate -> Text(
                                stringResource(R.string.when_pregnancy_date_added_phone_week),
                                color = WatchInk,
                                fontSize = 15.sp,
                                maxLines = 4,
                                overflow = TextOverflow.Ellipsis,
                            )
                            WatchSummaryKind.Born -> {
                                Text(stringResource(R.string.watch_birth_title), color = WatchInk, fontSize = 18.sp, maxLines = 2)
                                Text(summary.development, color = WatchMuted, fontSize = 14.sp, maxLines = 3, overflow = TextOverflow.Ellipsis)
                            }
                            WatchSummaryKind.Pregnant -> PregnantBlock(summary)
                        }
                        if (disk.failed) {
                            Text(stringResource(R.string.last_sync_did_not_finish), color = Fuchsia, fontSize = 12.sp, maxLines = 2)
                        }
                        if (!connected && summary.kind != WatchSummaryKind.Empty) {
                            Text(stringResource(R.string.phone_not_connected), color = WatchMuted, fontSize = 12.sp, maxLines = 1)
                        }
                        if (summary.syncedLabel.isNotBlank()) {
                            Text(summary.syncedLabel, color = WatchMuted, fontSize = 11.sp, maxLines = 2)
                        }
                    }
                }
                item {
                    Button(onClick = onOpenDhikr, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                        Text(stringResource(R.string.watch_dhikr), maxLines = 1)
                    }
                }
                item {
                    Button(onClick = onOpenSpirit, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                        Text(stringResource(R.string.watch_spirit), maxLines = 1)
                    }
                }
                item {
                    Button(onClick = onOpenPhone, enabled = connected, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                        Text(stringResource(R.string.open_phone), maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun PregnantBlock(summary: com.yonababy.core.watchface.WatchSummary) {
    Box(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(
            progress = summary.progress,
            modifier = Modifier.size(96.dp),
            indicatorColor = Fuchsia,
            trackColor = SoftPink,
            strokeWidth = 6.dp,
        )
        Text(
            summary.weekNumber.orEmpty(),
            color = WatchInk,
            fontSize = 22.sp,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.width(52.dp),
        )
    }
    summary.weekTitle?.let {
        Text(it, color = WatchInk, fontSize = 18.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(), maxLines = 1)
    }
    summary.detail?.let {
        Text(it, color = WatchMuted, fontSize = 14.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(), maxLines = 2)
    }
    summary.remaining?.let {
        Text(it, color = WatchInk, fontSize = 14.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
    Text(summary.development, color = WatchMuted, fontSize = 13.sp, maxLines = 4, overflow = TextOverflow.Ellipsis)
}
