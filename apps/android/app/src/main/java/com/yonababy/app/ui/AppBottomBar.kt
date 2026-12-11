package com.yonababy.app.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.yonababy.app.R
import com.yonababy.core.designsystem.color.HomePrimary
import com.yonababy.core.designsystem.color.HomeSurfacePink
import com.yonababy.core.designsystem.color.HomeTextSecondary
import com.yonababy.core.designsystem.theme.HomeLabel
import com.yonababy.core.watchface.localization.localized

private val BarShape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)

@Composable
fun AppBottomBar(selected: MainTab, onSelect: (MainTab) -> Unit) {
    // Beş etiket tek satırda kalmalı; büyük yazı burada sınırlanır, tam ad ekran okuyucuda durur.
    val density = LocalDensity.current
    val label = Density(density.density, density.fontScale.coerceAtMost(if (LocalConfiguration.current.screenWidthDp < 360) 1f else 1.1f))
    Row(
        Modifier
            .fillMaxWidth()
            .shadow(12.dp, BarShape)
            .background(White, BarShape)
            .windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Horizontal))
            .padding(horizontal = 6.dp, vertical = 8.dp)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        MainTab.entries.forEach { tab ->
            val active = tab == selected
            val wash by animateColorAsState(if (active) HomeSurfacePink else White, tween(200), label = "tabWash")
            val tint by animateColorAsState(if (active) HomePrimary else HomeTextSecondary, tween(200), label = "tabTint")
            Column(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(20.dp))
                    .background(wash)
                    .selectable(active, role = Role.Tab) { onSelect(tab) }
                    .heightIn(min = 52.dp)
                    .padding(vertical = 6.dp)
                    .semantics { contentDescription = localized("loc_appbottombar_sekmesi", tab.label) },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
            ) {
                Icon(tabPainter(tab), contentDescription = null, tint = tint, modifier = Modifier.size(24.dp))
                CompositionLocalProvider(LocalDensity provides label) {
                    Text(tab.label, style = HomeLabel, color = tint, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun tabPainter(tab: MainTab): Painter = when (tab) {
    MainTab.Home -> rememberVectorPainter(Icons.Outlined.Home)
    MainTab.Pregnancy -> rememberVectorPainter(Icons.Outlined.FavoriteBorder)
    MainTab.Content -> painterResource(R.drawable.ic_home_book)
    MainTab.Community -> painterResource(R.drawable.ic_home_community)
    MainTab.Profile -> rememberVectorPainter(Icons.Outlined.Person)
}
