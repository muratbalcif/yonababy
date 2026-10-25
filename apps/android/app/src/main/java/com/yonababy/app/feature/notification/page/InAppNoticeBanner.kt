package com.yonababy.app.feature.notification.page


import androidx.compose.ui.res.stringResource
import com.yonababy.app.R
import com.yonababy.core.designsystem.theme.CardTitle
import com.yonababy.core.designsystem.theme.BodySmall

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yonababy.app.feature.notification.model.QueuedNotice
import com.yonababy.app.ui.Ink
import com.yonababy.app.ui.MutedInk
import com.yonababy.app.ui.White
import kotlinx.coroutines.delay

@Composable
fun InAppNoticeBanner(
    item: QueuedNotice,
    onOpen: () -> Unit,
    onDismiss: () -> Unit,
    aboveBar: Boolean,
    lift: androidx.compose.ui.unit.Dp = 0.dp,
    modifier: Modifier = Modifier,
) {
    var closed by remember(item.id) { mutableStateOf(false) }
    LaunchedEffect(item.id) {
        delay(6_000)
        if (!closed) {
            closed = true
            onDismiss()
        }
    }
    Surface(
        modifier = modifier
            .navigationBarsPadding()
            .padding(start = 16.dp, end = 16.dp, bottom = (if (aboveBar) 88.dp else 12.dp) + lift)
            .fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = White,
        shadowElevation = 8.dp,
    ) {
        Row(Modifier.padding(start = 16.dp, end = 4.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(
                Modifier.weight(1f).clickable {
                    if (!closed) {
                        closed = true
                        onOpen()
                    }
                }.padding(vertical = 8.dp),
            ) {
                Text(item.title, style = CardTitle, color = Ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(item.body, style = BodySmall, color = MutedInk, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            Text(stringResource(R.string.loc_hospitalbagscreen__5), color = Ink, fontSize = 22.sp, modifier = Modifier.padding(horizontal = 4.dp))
            TextButton(onClick = {
                if (!closed) {
                    closed = true
                    onDismiss()
                }
            }) {
                Text(stringResource(R.string.common_close))
            }
        }
    }
}
