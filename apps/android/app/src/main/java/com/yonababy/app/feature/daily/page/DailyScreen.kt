package com.yonababy.app.feature.daily.page

import androidx.compose.ui.res.stringResource
import com.yonababy.app.R
import com.yonababy.core.designsystem.theme.ScreenTitle
import com.yonababy.core.designsystem.theme.SectionTitle
import com.yonababy.core.designsystem.theme.CardTitle
import com.yonababy.core.designsystem.theme.BodyLarge
import com.yonababy.core.designsystem.theme.Body
import com.yonababy.core.designsystem.theme.BodySmall

import com.yonababy.app.ui.*

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yonababy.app.feature.daily.model.DailyItem
import com.yonababy.app.feature.daily.model.dailyCategoryLabel

@Composable
fun DailyHomeCard(item: DailyItem?, date: String?, notice: String?, onOpen: () -> Unit) {
    Surface(onClick = onOpen, shape = RoundedCornerShape(24.dp), color = androidx.compose.ui.graphics.Color.White, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(stringResource(R.string.todays_reading), style = CardTitle, color = DeepSage)
            val todayLabel = stringResource(R.string.common_today)
            val missingDaily = stringResource(R.string.there_no_published_daily_reading_today)
            Text(date ?: todayLabel, style = BodySmall, color = MutedInk)
            if (item == null) {
                Text(notice ?: missingDaily, style = BodyLarge, color = Ink)
            } else {
                Text(dailyCategoryLabel(item.category), style = BodySmall, color = MutedInk)
                Text(item.title, style = SectionTitle, color = Ink)
                if (item.summary.isNotBlank()) {
                    Text(item.summary, style = Body, color = MutedInk)
                }
            }
        }
    }
}

@Composable
fun DailyScreen(item: DailyItem?, notice: String?) {
    val context = LocalContext.current
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (item == null) {
            val missingDaily = stringResource(R.string.there_no_published_daily_reading_today)
            Text(notice ?: missingDaily, style = BodyLarge, color = MutedInk)
        } else {
            Text(item.date, style = BodySmall, color = MutedInk)
            Text(dailyCategoryLabel(item.category), style = BodySmall, color = DeepSage)
            Text(item.title, style = ScreenTitle, color = Ink)
            if (item.summary.isNotBlank()) {
                Text(item.summary, style = BodyLarge, color = MutedInk)
            }
            Text(item.body, style = BodyLarge, color = Ink)
            item.sources.forEach { source ->
                Text(listOfNotNull(source.title, source.organization).joinToString(" · "), style = BodySmall, color = MutedInk)
            }
            Text(stringResource(R.string.text_not_diagnosis_treatment_religious_ruling), style = BodySmall, color = MutedInk)
            SecondaryButton(stringResource(R.string.common_share)) {
                val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, "${item.title}\n${item.summary}")
                context.startActivity(Intent.createChooser(send, "Paylaş"))
            }
        }
    }
}
