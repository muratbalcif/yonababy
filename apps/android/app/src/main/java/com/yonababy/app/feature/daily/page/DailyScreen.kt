@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.yonababy.app.feature.daily.page

import androidx.compose.ui.res.stringResource
import com.yonababy.app.R
import com.yonababy.core.designsystem.theme.ScreenTitle
import com.yonababy.core.designsystem.theme.SectionTitle
import com.yonababy.core.designsystem.theme.CardTitle
import com.yonababy.core.designsystem.theme.BodyLarge
import com.yonababy.core.designsystem.theme.Body
import com.yonababy.core.designsystem.theme.BodySmall
import com.yonababy.core.designsystem.theme.Caption

import com.yonababy.app.ui.*

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import java.util.Locale
import com.yonababy.app.feature.daily.model.DailyItem
import com.yonababy.app.feature.daily.model.dailyCategoryLabel
import com.yonababy.app.feature.daily.model.dailyShareText
import com.yonababy.app.feature.daily.model.dailySourceHttpUrl
import com.yonababy.app.feature.daily.model.dailySummaryVisible
import com.yonababy.app.feature.daily.model.formatDailyPublishedDate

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
fun DailyScreen(item: DailyItem?, notice: String?, onBack: () -> Unit) {
    val context = LocalContext.current
    val shareLabel = stringResource(R.string.common_share)
    Column(Modifier.fillMaxSize().background(White)) {
        DailyArticleBar(
            onBack = onBack,
            onShare = item?.let { reading ->
                {
                    val send = Intent(Intent.ACTION_SEND)
                        .setType("text/plain")
                        .putExtra(Intent.EXTRA_TEXT, dailyShareText(reading.title, reading.summary, reading.body))
                    context.startActivity(Intent.createChooser(send, shareLabel))
                }
            },
        )
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (item == null) {
                val missingDaily = stringResource(R.string.there_no_published_daily_reading_today)
                Text(notice ?: missingDaily, style = BodyLarge, color = MutedInk)
            } else {
                DailyArticle(item)
            }
        }
    }
}

@Composable
private fun DailyArticleBar(onBack: () -> Unit, onShare: (() -> Unit)?) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.common_back), tint = Ink)
        }
        Text(
            stringResource(R.string.todays_reading),
            style = ScreenTitle,
            color = Ink,
            modifier = Modifier.weight(1f),
        )
        if (onShare != null) {
            IconButton(onClick = onShare, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Outlined.Share, contentDescription = stringResource(R.string.common_share), tint = Fuchsia)
            }
        }
    }
}

@Composable
private fun DailyArticle(item: DailyItem) {
    val locales = LocalConfiguration.current.locales
    val locale = if (locales.isEmpty) Locale.getDefault() else locales[0]
    val context = LocalContext.current
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            dailyCategoryLabel(item.category),
            style = Caption,
            color = Fuchsia,
            modifier = Modifier
                .background(FuchsiaWash, RoundedCornerShape(16.dp))
                .padding(horizontal = 10.dp, vertical = 4.dp),
        )
        Text(formatDailyPublishedDate(item.date, locale), style = BodySmall, color = MutedInk)
    }
    Text(item.title, style = ScreenTitle, color = Ink)
    if (dailySummaryVisible(item.summary, item.body)) {
        Text(item.summary, style = Body, color = MutedInk)
    }
    HorizontalDivider(color = Border, thickness = 1.dp)
    Text(item.body, style = BodyLarge, color = Ink)
    /*if (item.sources.isNotEmpty()) {
        Column(
            Modifier
                .fillMaxWidth()
                .background(FuchsiaWash, RoundedCornerShape(16.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(stringResource(R.string.week_sources), style = BodySmall, color = Ink)
            item.sources.forEach { source ->
                val line = listOfNotNull(source.title, source.organization).joinToString(" · ")
                if (line.isNotBlank()) {
                    Text(line, style = BodySmall, color = Ink)
                }
                val url = dailySourceHttpUrl(source.url)
                if (url != null) {
                    Text(
                        url,
                        style = BodySmall,
                        color = Fuchsia,
                        modifier = Modifier.clickable {
                            try {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                            } catch (_: ActivityNotFoundException) {
                                Unit
                            }
                        },
                    )
                }
            }
        }
    }*/
    Text(stringResource(R.string.text_not_diagnosis_treatment_religious_ruling), style = Caption, color = MutedInk)
}
