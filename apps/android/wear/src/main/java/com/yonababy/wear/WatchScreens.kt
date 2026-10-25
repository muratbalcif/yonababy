package com.yonababy.wear

import com.yonababy.core.watchface.localization.localized

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.foundation.lazy.AutoCenteringParams
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberScalingLazyListState
import androidx.wear.compose.material.Button
import androidx.wear.compose.material.ButtonDefaults
import androidx.wear.compose.material.CircularProgressIndicator
import androidx.wear.compose.material.MaterialTheme
import androidx.wear.compose.material.PositionIndicator
import androidx.wear.compose.material.Scaffold
import androidx.wear.compose.material.Text
import androidx.wear.compose.material.TimeText
import com.yonababy.core.designsystem.color.Fuchsia
import com.yonababy.core.watchface.WatchDisk
import com.yonababy.core.watchface.WatchSummary
import com.yonababy.core.watchface.WatchSummaryKind
import com.yonababy.core.watchface.watchSummary

internal val WatchNight = Color(0xFF180F1B)
internal val WatchCard = Color(0xFF241326)
internal val WatchRing = Color(0xFFE185A2)
internal val WatchText = Color(0xFFFFFFFF)
internal val WatchSub = Color(0xFFE6CEDD)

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
            background = WatchNight,
            onBackground = WatchText,
            surface = WatchCard,
            onSurface = WatchText,
            onPrimary = WatchText,
        ),
    ) {
        Box(Modifier.fillMaxSize().background(WatchNight)) {
        Scaffold(
            timeText = { TimeText() },
            positionIndicator = { PositionIndicator(scalingLazyListState = list) },
        ) {
            ScalingLazyColumn(
                modifier = Modifier.fillMaxSize().background(WatchNight),
                state = list,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 28.dp),
                autoCentering = AutoCenteringParams(itemIndex = 0),
            ) {
                item {
                    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp)) {
                        Text(
                            stringResource(R.string.common_brand),
                            color = WatchText,
                            fontSize = 11.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                            maxLines = 1,
                        )
                        when (summary.kind) {
                            WatchSummaryKind.Empty -> Text(
                                stringResource(R.string.not_synced_yet),
                                color = WatchText,
                                fontSize = 15.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth(),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            WatchSummaryKind.NeedsDate -> Text(
                                stringResource(R.string.when_pregnancy_date_added_phone_week),
                                color = WatchSub,
                                fontSize = 13.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth(),
                                maxLines = 4,
                                overflow = TextOverflow.Ellipsis,
                            )
                            WatchSummaryKind.Born -> {
                                Text(stringResource(R.string.watch_birth_title), color = WatchText, fontSize = 16.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(), maxLines = 2)
                                Text(summary.development, color = WatchSub, fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(), maxLines = 3, overflow = TextOverflow.Ellipsis)
                            }
                            WatchSummaryKind.Pregnant -> PregnantBlock(summary)
                        }
                        if (disk.failed) {
                            Text(stringResource(R.string.last_sync_did_not_finish), color = WatchRing, fontSize = 11.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(), maxLines = 2)
                        }
                        if (!connected && summary.kind != WatchSummaryKind.Empty) {
                            Text(stringResource(R.string.phone_not_connected), color = WatchSub, fontSize = 11.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(), maxLines = 1)
                        }
                        if (summary.syncedLabel.isNotBlank()) {
                            Text(summary.syncedLabel, color = WatchSub, fontSize = 10.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(), maxLines = 2)
                        }
                    }
                }
                item {
                    Button(onClick = onOpenDhikr, modifier = Modifier.fillMaxWidth().height(40.dp), colors = nightButton()) {
                        Text(stringResource(R.string.watch_dhikr), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                item {
                    Button(onClick = onOpenSpirit, modifier = Modifier.fillMaxWidth().height(40.dp), colors = nightButton()) {
                        Text(stringResource(R.string.watch_spirit), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                item {
                    Button(onClick = onOpenPhone, enabled = connected, modifier = Modifier.fillMaxWidth().height(40.dp), colors = nightButton()) {
                        Text(stringResource(R.string.open_phone), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun nightButton() = ButtonDefaults.secondaryButtonColors(backgroundColor = WatchCard, contentColor = WatchText)

@Composable
private fun PregnantBlock(summary: WatchSummary) {
    Box(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(
            progress = summary.progress,
            modifier = Modifier.size(92.dp),
            indicatorColor = WatchRing,
            trackColor = WatchCard,
            strokeWidth = 7.dp,
        )
        Text(
            summary.mark.orEmpty(),
            color = WatchText,
            fontSize = 22.sp,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
    Text(
        localized("loc_watchscreens_", summary.progressPercent),
        color = WatchSub,
        fontSize = 13.sp,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth(),
        maxLines = 1,
    )
    summary.remaining?.let {
        Text(it, color = WatchText, fontSize = 13.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(), maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
    Measures(summary)
    Text(summary.development, color = WatchSub, fontSize = 11.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(), maxLines = 2, overflow = TextOverflow.Ellipsis)
}

@Composable
private fun Measures(summary: WatchSummary) {
    if (summary.length == null && summary.weight == null) {
        Text(
            stringResource(R.string.watch_size_missing),
            color = WatchSub,
            fontSize = 11.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        return
    }
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        summary.length?.let { MeasureCard(stringResource(R.string.watch_length), it, Modifier.weight(1f)) }
        summary.weight?.let { MeasureCard(stringResource(R.string.watch_weight), it, Modifier.weight(1f)) }
    }
}

@Composable
private fun MeasureCard(label: String, value: String, modifier: Modifier) {
    Column(
        modifier = modifier.clip(RoundedCornerShape(12.dp)).background(WatchCard).padding(vertical = 6.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(label, color = WatchSub, fontSize = 10.sp, maxLines = 1)
        Text(value, color = WatchText, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
