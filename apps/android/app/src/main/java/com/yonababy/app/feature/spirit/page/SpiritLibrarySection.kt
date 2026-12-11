package com.yonababy.app.feature.spirit.page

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.yonababy.app.R
import com.yonababy.app.feature.home.page.homePressable
import com.yonababy.core.designsystem.color.HomeBirth
import com.yonababy.core.designsystem.color.HomeCalendar
import com.yonababy.core.designsystem.color.HomeHealth
import com.yonababy.core.designsystem.color.HomePrimary
import com.yonababy.core.designsystem.color.HomeSpirit
import com.yonababy.core.designsystem.color.HomeSurfaceBlueSoft
import com.yonababy.core.designsystem.color.HomeSurfaceGreen
import com.yonababy.core.designsystem.color.HomeSurfaceLavender
import com.yonababy.core.designsystem.color.HomeSurfacePink
import com.yonababy.core.designsystem.color.HomeText
import com.yonababy.core.designsystem.color.HomeTextSecondary
import com.yonababy.core.designsystem.theme.ButtonLabel
import com.yonababy.core.designsystem.theme.CardTitle
import com.yonababy.core.designsystem.theme.HomeLabel
import com.yonababy.core.designsystem.theme.HomeSectionTitle

private val Shape = RoundedCornerShape(20.dp)

@Composable
internal fun SpiritLibrarySection(
    savedCount: Int,
    onExplore: () -> Unit,
    onSaved: () -> Unit,
    onHistory: () -> Unit,
    onCounter: () -> Unit,
    onReading: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            stringResource(R.string.spirit_library),
            style = HomeSectionTitle,
            color = HomeText,
            modifier = Modifier.padding(bottom = 4.dp).semantics { heading() },
        )
        val cards = listOf<@Composable (Modifier) -> Unit>(
            { LibraryCard(stringResource(R.string.explore), rememberVectorPainter(Icons.Outlined.Search), HomeCalendar, HomeSurfaceLavender, it, onClick = onExplore) },
            { LibraryCard(stringResource(R.string.spirit_favorites_title), painterResource(R.drawable.ic_heart), HomeHealth, HomeSurfacePink, it, savedCount, onSaved) },
            { LibraryCard(stringResource(R.string.history), painterResource(R.drawable.ic_home_clock), HomeBirth, HomeSurfaceBlueSoft, it, onClick = onHistory) },
            { LibraryCard(stringResource(R.string.dhikr_counter), painterResource(R.drawable.ic_spirit_beads), HomeSpirit, HomeSurfaceGreen, it, onClick = onCounter) },
        )
        val fontScale = LocalDensity.current.fontScale
        BoxWithConstraints {
            // Büyük yazıda başlık kelime ortasından bölünmesin diye tek sütuna iner.
            val columns = if (maxWidth.value / fontScale >= 280) 2 else 1
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                cards.chunked(columns).forEach { row ->
                    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { it(Modifier.weight(1f)) }
                    }
                }
            }
        }
        Row(
            Modifier.fillMaxWidth().homePressable(Shape, onClick = onReading).heightIn(min = 56.dp).padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(Icons.Outlined.Settings, contentDescription = null, tint = HomePrimary, modifier = Modifier.size(22.dp))
            Text(stringResource(R.string.reading_settings), style = CardTitle, color = HomeText, modifier = Modifier.weight(1f))
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = HomeTextSecondary)
        }
    }
}

@Composable
private fun LibraryCard(title: String, icon: Painter, tint: Color, wash: Color, modifier: Modifier, count: Int = 0, onClick: () -> Unit) {
    Row(
        modifier.fillMaxHeight().homePressable(Shape, wash, onClick = onClick).padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(Modifier.size(40.dp).background(Color.White.copy(alpha = 0.75f), CircleShape), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = ButtonLabel, color = HomeText)
            if (count > 0) Text(stringResource(R.string.spirit_saved_count, count), style = HomeLabel, color = HomeTextSecondary)
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
    }
}
