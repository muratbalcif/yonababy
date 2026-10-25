package com.yonababy.app.ui

import com.yonababy.core.watchface.localization.localized

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yonababy.core.designsystem.theme.Caption

@Composable
fun AppBottomBar(selected: MainTab, onSelect: (MainTab) -> Unit) {
    Column {
        HorizontalDivider(color = Border, thickness = 1.dp)
        NavigationBar(
        containerColor = Color.White,
        contentColor = MutedInk,
        tonalElevation = 0.dp,
        windowInsets = WindowInsets.systemBars.only(WindowInsetsSides.Horizontal),
    ) {
        MainTab.entries.forEach { tab ->
            val active = tab == selected
            NavigationBarItem(
                selected = active,
                onClick = { onSelect(tab) },
                icon = {
                    Icon(
                        tabIcon(tab),
                        contentDescription = null,
                        modifier = Modifier.size(22.dp),
                    )
                },
                label = {
                    Text(
                        tab.label, style = Caption,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                alwaysShowLabel = true,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .semantics { contentDescription = localized("loc_appbottombar_sekmesi", tab.label) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = Fuchsia,
                    selectedTextColor = DeepFuchsia,
                    unselectedIconColor = TextSecondary,
                    unselectedTextColor = TextSecondary,
                    indicatorColor = FuchsiaWash,
                ),
            )
        }
    }
    }
}

private fun tabIcon(tab: MainTab): ImageVector = when (tab) {
    MainTab.Home -> Icons.Outlined.Home
    MainTab.Pregnancy -> Icons.Outlined.FavoriteBorder
    MainTab.Content -> BookIcon
    MainTab.Community -> CommunityIcon
    MainTab.Profile -> Icons.Outlined.Person
}
