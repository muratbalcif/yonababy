package com.yonababy.app.feature.pregnancy

import com.yonababy.core.watchface.localization.localized

import androidx.compose.ui.res.stringResource
import com.yonababy.app.R
import com.yonababy.core.designsystem.theme.BodySmall
import com.yonababy.core.designsystem.theme.ButtonLabel

import android.app.DatePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yonababy.app.feature.pregnancy.model.dateInsideBounds
import com.yonababy.app.feature.pregnancy.model.formatIsoDateTr
import com.yonababy.app.feature.pregnancy.model.pregnancyDateBounds
import com.yonababy.app.ui.Border
import com.yonababy.app.ui.DeepFuchsia
import com.yonababy.app.ui.Fuchsia
import com.yonababy.app.ui.FuchsiaWash
import com.yonababy.app.ui.Ink
import com.yonababy.app.ui.MutedInk
import com.yonababy.app.ui.SecondaryButton
import com.yonababy.app.ui.SurfaceWhite
import java.time.LocalDate
import java.time.ZoneId
import java.util.Calendar
import java.util.TimeZone

@Composable
fun PregnancyDateChooser(
    kind: String,
    date: String,
    enabled: Boolean,
    onKind: (String) -> Unit,
    onDate: (String) -> Unit,
) {
    val context = LocalContext.current
    val today = LocalDate.now(ZoneId.of("Europe/Istanbul"))
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            KindButton(localized("loc_pregnancydatechooser_son_adet_tarihi"), kind == "lastPeriod", enabled, Modifier.weight(1f)) {
                onKind("lastPeriod")
            }
            KindButton(localized("loc_pregnancydatechooser_tahmini_dogum_tarihi"), kind == "due", enabled, Modifier.weight(1f)) {
                onKind("due")
            }
        }
        Text(
            stringResource(R.string.server_calculates_week_date_leave_empty), style = BodySmall,
            color = MutedInk,
        )
        SecondaryButton(
            if (date.isBlank()) localized("choose_date") else formatIsoDateTr(date),
            enabled = enabled,
        ) {
            val bounds = pregnancyDateBounds(kind, today)
            val initial = runCatching { LocalDate.parse(date) }.getOrNull()?.let { parsed ->
                if (parsed in bounds) parsed else if (today in bounds) today else bounds.endInclusive
            } ?: if (today in bounds) today else bounds.endInclusive
            val dialog = DatePickerDialog(
                context,
                { _, year, month, day ->
                    onDate("%04d-%02d-%02d".format(year, month + 1, day))
                },
                initial.year,
                initial.monthValue - 1,
                initial.dayOfMonth,
            )
            dialog.datePicker.maxDate = bounds.endInclusive.pickerMillis(endOfDay = true)
            dialog.datePicker.minDate = bounds.start.pickerMillis(endOfDay = false)
            dialog.datePicker.updateDate(initial.year, initial.monthValue - 1, initial.dayOfMonth)
            dialog.show()
        }
    }
}

fun keptDateForKind(kind: String, date: String, today: LocalDate): String {
    return if (dateInsideBounds(kind, date, today)) date else ""
}

@Composable
private fun KindButton(
    label: String,
    chosen: Boolean,
    enabled: Boolean,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier
            .heightIn(min = 52.dp)
            .clip(shape)
            .background(if (chosen) FuchsiaWash else SurfaceWhite)
            .border(1.dp, if (chosen) Fuchsia else Border, shape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 12.dp)
            .semantics {
                role = Role.RadioButton
                selected = chosen
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label, style = ButtonLabel,
            color = if (chosen) DeepFuchsia else Ink,
            textAlign = TextAlign.Center,
        )
    }
}

internal fun LocalDate.pickerMillis(endOfDay: Boolean): Long {
    val calendar = Calendar.getInstance(TimeZone.getTimeZone("Europe/Istanbul"))
    calendar.clear()
    if (endOfDay) {
        calendar.set(year, monthValue - 1, dayOfMonth, 23, 59, 59)
        calendar.set(Calendar.MILLISECOND, 999)
    } else {
        calendar.set(year, monthValue - 1, dayOfMonth, 0, 0, 0)
        calendar.set(Calendar.MILLISECOND, 0)
    }
    return calendar.timeInMillis
}
