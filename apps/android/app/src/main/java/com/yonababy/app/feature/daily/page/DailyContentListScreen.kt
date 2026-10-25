package com.yonababy.app.feature.daily.page

import com.yonababy.core.watchface.localization.localized

import androidx.compose.ui.res.stringResource
import com.yonababy.app.R
import com.yonababy.core.designsystem.theme.CardTitle
import com.yonababy.core.designsystem.theme.BodyLarge
import com.yonababy.core.designsystem.theme.Body
import com.yonababy.core.designsystem.theme.BadgeLabel

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yonababy.app.feature.daily.model.DailyCatalog
import com.yonababy.app.feature.daily.model.DailyItem
import com.yonababy.app.feature.daily.model.dailyCatalog
import com.yonababy.app.feature.daily.model.dailyCategoryLabel
import com.yonababy.app.ui.Border
import com.yonababy.app.ui.Page
import com.yonababy.app.ui.ScreenToolbar
import com.yonababy.app.ui.Spiritual
import com.yonababy.app.ui.TextPrimary
import com.yonababy.app.ui.TextSecondary
import com.yonababy.app.ui.White

@Composable
fun DailyContentListScreen(
    items: List<DailyItem>,
    date: String?,
    notice: String?,
    onBack: () -> Unit,
    onOpen: (String) -> Unit,
    onRetry: () -> Unit,
) {
    Column(Modifier.fillMaxSize().background(Page)) {
        ScreenToolbar(stringResource(R.string.readings_today), onBack, inset = false)
        when (dailyCatalog(date, notice, items.size)) {
            DailyCatalog.Loading -> DailyListMessage(localized("loc_dailycontentlistscreen_icerikler_yukleniyor"))
            DailyCatalog.Failed -> DailyListRetry(notice ?: localized("loc_dailycontentlistscreen_icerikler_yuklenemedi"), onRetry)
            DailyCatalog.Empty -> DailyListMessage(localized("loc_dailycontentlistscreen_bu_hafta_icin_yayimlanmis_bir_gunluk_icerik_yok"))
            DailyCatalog.Ready -> DailyList(items, onOpen)
        }
    }
}

@Composable
private fun DailyList(items: List<DailyItem>, onOpen: (String) -> Unit) {
    val list = rememberLazyListState()
    LazyColumn(
        state = list,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(items, key = { it.id }) { item ->
            DailyListRow(item) { onOpen(item.id) }
        }
    }
}

@Composable
private fun DailyListRow(item: DailyItem, onOpen: () -> Unit) {
    val preview = item.summary.ifBlank { item.body }
    val shape = RoundedCornerShape(20.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(White)
            .border(1.dp, Border, shape)
            .clickable(onClick = onOpen)
            .semantics { role = Role.Button; contentDescription = item.title }
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(dailyCategoryLabel(item.category), style = BadgeLabel, color = Spiritual)
            Text(item.title, style = CardTitle, color = TextPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (preview.isNotBlank()) {
                Text(preview, style = Body, color = TextSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = TextSecondary)
    }
}

@Composable
private fun DailyListMessage(text: String) {
    Text(text, style = BodyLarge, color = TextSecondary, modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp))
}

@Composable
private fun DailyListRetry(text: String, onRetry: () -> Unit) {
    val copyCommonRetry = stringResource(R.string.common_retry)
    Column(Modifier.padding(horizontal = 20.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(text, style = BodyLarge, color = TextSecondary)
        Text(
            stringResource(R.string.common_retry), style = CardTitle,
            color = Spiritual,
            modifier = Modifier
                .heightIn(min = 48.dp)
                .clickable(onClick = onRetry)
                .semantics { role = Role.Button; contentDescription = copyCommonRetry }
                .padding(top = 4.dp),
        )
    }
}
