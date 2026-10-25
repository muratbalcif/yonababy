package com.yonababy.wear

import com.yonababy.core.watchface.dhikrDisplayName

import com.yonababy.core.watchface.localization.localized

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberScalingLazyListState
import androidx.wear.compose.material.Button
import androidx.wear.compose.material.ButtonDefaults
import androidx.wear.compose.material.Chip
import androidx.wear.compose.material.MaterialTheme
import androidx.wear.compose.material.Text
import com.yonababy.core.designsystem.color.Fuchsia
import com.yonababy.core.watchface.DhikrClock
import com.yonababy.core.watchface.DhikrClockRules
import com.yonababy.core.watchface.WatchFace

@Composable
fun WatchDhikrScreen(
    clock: DhikrClock,
    onTick: () -> Unit,
    onTarget: (Int) -> Unit,
    onName: (String) -> Unit,
    onReset: () -> Unit,
    onBack: () -> Unit,
) {
    var confirm by rememberSaveable { mutableStateOf(false) }
    var namesOpen by rememberSaveable { mutableStateOf(false) }
    val list = rememberScalingLazyListState()
    ScalingLazyColumn(
        modifier = Modifier.fillMaxSize().background(WatchNight),
        state = list,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 28.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        item {
            Text(stringResource(R.string.common_back), color = Fuchsia, fontSize = 12.sp, modifier = Modifier.padding(4.dp))
            Button(onClick = onBack, modifier = Modifier.fillMaxWidth().height(36.dp), colors = ButtonDefaults.secondaryButtonColors(backgroundColor = WatchCard, contentColor = WatchText)) {
                Text(stringResource(R.string.common_back), maxLines = 1)
            }
        }
        item {
            Text(dhikrDisplayName(clock.name), color = WatchText, fontSize = 14.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(), maxLines = 2)
            Button(onClick = onTick, modifier = Modifier.fillMaxWidth().height(72.dp), colors = ButtonDefaults.buttonColors(backgroundColor = Fuchsia)) {
                Text(stringResource(R.string.loc_watchdhikrscreen__2, clock.count), color = WatchText, fontSize = 32.sp, maxLines = 1)
            }
            Text(stringResource(R.string.loc_watchdhikrscreen_, clock.count, clock.target), color = WatchSub, fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        }
        item {
            Chip(label = { Text(stringResource(R.string.loc_watchdhikrscreen_33), maxLines = 1) }, onClick = { onTarget(33) }, colors = chipColors(clock.target == 33))
            Chip(label = { Text(stringResource(R.string.loc_watchdhikrscreen_99), maxLines = 1) }, onClick = { onTarget(99) }, colors = chipColors(clock.target == 99))
            Chip(
                label = { Text(stringResource(R.string.watch_special), maxLines = 1) },
                onClick = { onTarget(if (clock.target == 100) 1000 else 100) },
                colors = chipColors(clock.target == 100 || clock.target == 1000),
            )
        }
        item {
            Button(onClick = { namesOpen = !namesOpen }, modifier = Modifier.fillMaxWidth()) {
                Text(dhikrDisplayName(clock.name), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        if (namesOpen) {
            items(DhikrClockRules.names.size) { index ->
                val name = DhikrClockRules.names[index]
                Chip(label = { Text(dhikrDisplayName(name), maxLines = 1, overflow = TextOverflow.Ellipsis) }, onClick = { onName(name) })
            }
        }
        item {
            if (confirm) {
                Text(stringResource(R.string.watch_reset_confirm), color = WatchText, fontSize = 13.sp, maxLines = 2)
                Button(onClick = { confirm = false; onReset() }, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.watch_yes), maxLines = 1)
                }
                Button(onClick = { confirm = false }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.secondaryButtonColors(backgroundColor = WatchCard, contentColor = WatchText)) {
                    Text(stringResource(R.string.watch_no), maxLines = 1)
                }
            } else {
                Button(onClick = { confirm = true }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.secondaryButtonColors(backgroundColor = WatchCard, contentColor = WatchText)) {
                    Text(stringResource(R.string.watch_reset), maxLines = 1)
                }
            }
        }
    }
}

@Composable
fun WatchSpiritScreen(face: WatchFace?, onOpenPhone: () -> Unit, onBack: () -> Unit, connected: Boolean) {
    val list = rememberScalingLazyListState()
    val empty = face == null || face.spiritDay.isBlank()
    ScalingLazyColumn(
        modifier = Modifier.fillMaxSize().background(WatchNight),
        state = list,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 28.dp),
    ) {
        item {
            Button(onClick = onBack, modifier = Modifier.fillMaxWidth().height(36.dp), colors = ButtonDefaults.secondaryButtonColors(backgroundColor = WatchCard, contentColor = WatchText)) {
                Text(stringResource(R.string.common_back), maxLines = 1)
            }
        }
        if (empty) {
            item { Text(stringResource(R.string.watch_spirit_empty), color = WatchText, fontSize = 14.sp, maxLines = 3, overflow = TextOverflow.Ellipsis) }
        } else {
            item { SpiritBlock(stringResource(R.string.watch_intention), face.intention) }
            item { SpiritBlock(stringResource(R.string.watch_prayer), face.prayer) }
            item { SpiritBlock(stringResource(R.string.watch_verse), face.verse) }
            item { SpiritBlock(stringResource(R.string.watch_thought), face.thought) }
        }
        item {
            Button(onClick = onOpenPhone, enabled = connected, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.open_phone), maxLines = 1)
            }
        }
    }
}

@Composable
private fun SpiritBlock(title: String, body: String) {
    Text(title, color = Fuchsia, fontSize = 12.sp, maxLines = 1)
    Text(body.ifBlank { "—" }, color = WatchText, fontSize = 13.sp, maxLines = 3, overflow = TextOverflow.Ellipsis)
}

@Composable
private fun chipColors(selected: Boolean) = if (selected) {
    androidx.wear.compose.material.ChipDefaults.primaryChipColors(backgroundColor = Fuchsia, contentColor = WatchText)
} else {
    androidx.wear.compose.material.ChipDefaults.secondaryChipColors(backgroundColor = WatchCard, contentColor = WatchText)
}

fun buzz(context: Context, reached: Boolean) {
    val vibrator = context.getSystemService(Vibrator::class.java) ?: return
    val millis = if (reached) 180L else 30L
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        vibrator.vibrate(VibrationEffect.createOneShot(millis, VibrationEffect.DEFAULT_AMPLITUDE))
    } else {
        @Suppress("DEPRECATION")
        vibrator.vibrate(millis)
    }
}
