package com.yonababy.app.feature.home.page

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.yonababy.app.feature.home.model.homeActionColumns
import com.yonababy.core.designsystem.color.HomeText
import com.yonababy.core.designsystem.theme.HomeLabel

data class QuickAction(
    val title: String,
    @param:DrawableRes val icon: Int,
    val tint: Color,
    val wash: Color,
    val onClick: () -> Unit,
)

@Composable
fun QuickActionsSection(items: List<QuickAction>) {
    val fontScale = LocalDensity.current.fontScale
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val columns = homeActionColumns(maxWidth.value, fontScale, items.size)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items.chunked(columns).forEach { row ->
                Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { QuickActionCard(it, Modifier.weight(1f).fillMaxHeight()) }
                    repeat(columns - row.size) { Box(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
fun QuickActionCard(item: QuickAction, modifier: Modifier = Modifier) {
    Column(
        modifier.homePressable(HomeSmallShape, onClick = item.onClick).padding(horizontal = 4.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(Modifier.size(42.dp).clip(CircleShape).background(item.wash), contentAlignment = Alignment.Center) {
            Icon(painterResource(item.icon), contentDescription = null, tint = item.tint, modifier = Modifier.size(24.dp))
        }
        Text(item.title, style = HomeLabel, color = HomeText, textAlign = TextAlign.Center)
    }
}
