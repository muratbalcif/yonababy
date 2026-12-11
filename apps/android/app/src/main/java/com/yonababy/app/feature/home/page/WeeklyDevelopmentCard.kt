package com.yonababy.app.feature.home.page

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yonababy.app.R
import com.yonababy.app.feature.pregnancy.weekBabyDrawable
import com.yonababy.core.designsystem.color.HomePrimary
import com.yonababy.core.designsystem.color.HomeSurfacePink
import com.yonababy.core.designsystem.color.HomeText
import com.yonababy.core.designsystem.color.HomeTextSecondary
import com.yonababy.core.designsystem.theme.BodySmall
import com.yonababy.core.designsystem.theme.CardTitle
import com.yonababy.core.designsystem.theme.HomeSectionTitle

@Composable
fun WeeklyDevelopmentCard(week: Int, text: String, onOpen: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().homePressable(HomeLargeShape, onClick = onOpen).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(stringResource(R.string.home_weekly_title), style = HomeSectionTitle, color = HomeText)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            weekBabyDrawable(week)?.let {
                Image(
                    painterResource(it),
                    contentDescription = null,
                    modifier = Modifier.size(72.dp).clip(RoundedCornerShape(16.dp)),
                    contentScale = ContentScale.Crop,
                )
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(stringResource(R.string.home_weekly_heading, week), style = CardTitle, color = HomePrimary)
                Text(text, style = BodySmall, color = HomeTextSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            HomeChevron()
        }
    }
}

@Composable
internal fun HomeChevron() {
    Box(Modifier.size(36.dp).clip(CircleShape).background(HomeSurfacePink), contentAlignment = Alignment.Center) {
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = HomePrimary)
    }
}
