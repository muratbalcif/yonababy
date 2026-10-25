package com.yonababy.app.feature.home

import com.yonababy.core.watchface.localization.localized

import androidx.compose.ui.res.stringResource
import com.yonababy.app.R
import com.yonababy.core.designsystem.theme.SectionTitle
import com.yonababy.core.designsystem.theme.CardTitle
import com.yonababy.core.designsystem.theme.Body
import com.yonababy.core.designsystem.theme.Caption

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
        Text(stringResource(R.string.weeks_measurement), style = SectionTitle, color = TextPrimary)
        when {
            week == null -> {
                Text(
                    stringResource(R.string.when_pregnancy_date_added_published_measurement), style = Body,
                    color = MutedInk,
                )
                MeasureAction(localized("add_pregnancy_date"), onEditDate)
            }
            !growthOpen -> Text(stringResource(R.string.pregnancy_development_turned_off), style = Body, color = MutedInk)
            length == null && weight == null -> {
                Text(stringResource(R.string.there_no_published_measurement_week), style = Body, color = MutedInk)
                MeasureAction(localized("loc_homemeasure_haftalik_gelisimi_ac"), onOpenWeek)
            }
            else -> {
                sizeLine?.let {
                    Text(it, style = CardTitle, color = Ink)
                }
                length?.let { Text(it, style = Body, color = Ink) }
                weight?.let { Text(it, style = Body, color = Ink) }
                Text(
                    stringResource(R.string.average_likeness_not_medical_measurement), style = Caption,
                    color = MutedInk,
                )
                MeasureAction(localized("loc_homemeasure_haftalik_gelisimi_ac"), onOpenWeek)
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
