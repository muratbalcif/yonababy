package com.yonababy.core.designsystem.component

import androidx.compose.ui.res.stringResource
import com.yonababy.core.designsystem.R

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yonababy.core.designsystem.color.Cream
import com.yonababy.core.designsystem.color.DeepFuchsia
import com.yonababy.core.designsystem.color.Ink
import com.yonababy.core.designsystem.color.MutedInk
import com.yonababy.core.designsystem.color.White
import com.yonababy.core.designsystem.theme.RowChevron
import com.yonababy.core.designsystem.theme.RowLabel
import com.yonababy.core.designsystem.theme.RowShape
import com.yonababy.core.designsystem.theme.ToolbarTitle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScreenToolbar(
    title: String,
    onBack: (() -> Unit)? = null,
    inset: Boolean = true,
    actions: @Composable () -> Unit = {},
) {
    TopAppBar(
        title = {
            Text(title, color = Ink, style = ToolbarTitle, maxLines = 1, overflow = TextOverflow.Ellipsis)
        },
        navigationIcon = {
            if (onBack != null) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.common_back), tint = MutedInk)
                }
            }
        },
        actions = { actions() },
        windowInsets = if (inset) TopAppBarDefaults.windowInsets else WindowInsets(0, 0, 0, 0),
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = Cream,
            titleContentColor = Ink,
            navigationIconContentColor = MutedInk,
        ),
    )
}

@Composable
fun MenuRow(label: String, enabled: Boolean = true, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RowShape,
        color = White,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            Modifier.padding(horizontal = 16.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(label, color = if (enabled) Ink else MutedInk, style = RowLabel)
            Text("›", color = DeepFuchsia, style = RowChevron)
        }
    }
}
