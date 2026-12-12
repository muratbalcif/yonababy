package com.yonababy.app.feature.spirit.page

import com.yonababy.app.feature.home.page.HomeRows
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.yonababy.app.R
import com.yonababy.core.designsystem.color.HomePrimary
import com.yonababy.core.designsystem.color.HomeText
import com.yonababy.core.designsystem.color.HomeTextSecondary
import com.yonababy.core.designsystem.theme.CardTitle
import com.yonababy.core.designsystem.theme.HomeLabel
import com.yonababy.core.designsystem.theme.HomeSectionTitle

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
        HomeRows(
            listOf(
                { LibraryRow(stringResource(R.string.explore), rememberVectorPainter(Icons.Outlined.Search), onClick = onExplore) },
                { LibraryRow(stringResource(R.string.spirit_favorites_title), painterResource(R.drawable.ic_heart), savedCount, onSaved) },
                { LibraryRow(stringResource(R.string.history), painterResource(R.drawable.ic_home_clock), onClick = onHistory) },
                { LibraryRow(stringResource(R.string.dhikr_counter), painterResource(R.drawable.ic_spirit_beads), onClick = onCounter) },
                { LibraryRow(stringResource(R.string.reading_settings), rememberVectorPainter(Icons.Outlined.Settings), onClick = onReading) },
            ),
        )
    }
}

@Composable
private fun LibraryRow(title: String, icon: Painter, count: Int = 0, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick).heightIn(min = 52.dp).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(icon, contentDescription = null, tint = HomePrimary, modifier = Modifier.size(22.dp))
        Text(title, style = CardTitle, color = HomeText, modifier = Modifier.weight(1f))
        if (count > 0) Text(stringResource(R.string.spirit_saved_count, count), style = HomeLabel, color = HomeTextSecondary)
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = HomeTextSecondary)
    }
}
