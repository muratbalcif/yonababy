package com.yonababy.app.feature.home

import androidx.compose.ui.res.stringResource
import com.yonababy.app.R

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yonababy.app.ui.Fuchsia
import com.yonababy.app.ui.FuchsiaWash
import com.yonababy.app.ui.Ink
import com.yonababy.app.ui.MutedInk
import com.yonababy.app.ui.SurfaceWhite
import com.yonababy.app.ui.TextPrimary

@Composable
fun HomeMeasure(
    week: Int?,
    growthOpen: Boolean,
    sizeLine: String?,
    length: String?,
    weight: String?,
    onOpenWeek: () -> Unit,
    onEditDate: () -> Unit,
) {
    val shape = RoundedCornerShape(24.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(SurfaceWhite)
            .border(1.dp, FuchsiaWash, shape)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(stringResource(R.string.weeks_measurement), color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        when {
            week == null -> {
                Text(
                    stringResource(R.string.when_pregnancy_date_added_published_measurement),
                    color = MutedInk,
                    fontSize = 15.sp,
                    lineHeight = 22.sp,
                )
                MeasureAction("Gebelik tarihi ekle", onEditDate)
            }
            !growthOpen -> Text(stringResource(R.string.pregnancy_development_turned_off), color = MutedInk, fontSize = 15.sp)
            length == null && weight == null -> {
                Text(stringResource(R.string.there_no_published_measurement_week), color = MutedInk, fontSize = 15.sp, lineHeight = 22.sp)
                MeasureAction("Haftalık gelişimi aç", onOpenWeek)
            }
            else -> {
                sizeLine?.let {
                    Text(it, color = Ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, lineHeight = 22.sp)
                }
                length?.let { Text(it, color = Ink, fontSize = 15.sp) }
                weight?.let { Text(it, color = Ink, fontSize = 15.sp) }
                Text(
                    stringResource(R.string.average_likeness_not_medical_measurement),
                    color = MutedInk,
                    fontSize = 12.sp,
                    lineHeight = 18.sp,
                )
                MeasureAction("Haftalık gelişimi aç", onOpenWeek)
            }
        }
    }
}

@Composable
private fun MeasureAction(label: String, onClick: () -> Unit) {
    Text(
        label,
        color = Fuchsia,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.clickable(onClick = onClick).semantics { role = Role.Button },
    )
}
