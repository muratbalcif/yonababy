package com.yonababy.app.feature.notification.presentation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.yonababy.app.feature.notification.model.NoticeBoard
import com.yonababy.app.feature.notification.page.InAppNoticeBanner
import com.yonababy.app.feature.notification.viewmodel.NotificationViewModel
import com.yonababy.app.ui.Route
import com.yonababy.app.ui.mainTab
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent

@Composable
fun NotificationChrome(
    route: Route,
    adsOpen: Boolean,
    keyboard: Boolean,
    onOpenLink: (String) -> Boolean,
    onShellVisible: () -> Unit,
    content: @Composable () -> Unit,
) {
    val notes: NotificationViewModel = hiltViewModel()
    val board = rememberNoticeBoard()
    val owner = LocalLifecycleOwner.current
    LaunchedEffect(owner, route.mainTab() != null) {
        if (route.mainTab() == null) {
            return@LaunchedEffect
        }
        owner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            notes.refreshUnread()
            onShellVisible()
        }
    }
    val banner by board.foreground.collectAsStateWithLifecycle()
    val pending by board.tray.collectAsStateWithLifecycle()
    LaunchedEffect(pending, route) {
        val open = pending ?: return@LaunchedEffect
        if (route.mainTab() == null) {
            return@LaunchedEffect
        }
        board.consume()
        if (!onOpenLink(open.link)) {
            board.hold(open.link, open.notificationId)
        } else {
            open.notificationId?.let {
                board.drop(it)
                notes.acknowledge(it)
            }
        }
    }
    Box(Modifier.fillMaxSize()) {
        content()
        banner?.let { item ->
            InAppNoticeBanner(
                item,
                onOpen = {
                    board.dismiss()
                    if (!onOpenLink(item.link)) {
                        board.hold(item.link, item.notificationId)
                    } else if (item.notificationId != null) {
                        notes.acknowledge(item.notificationId)
                    }
                },
                onDismiss = { board.dismiss() },
                aboveBar = route.mainTab() != null,
                lift = if (adsOpen && !keyboard) 56.dp else 0.dp,
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
    }
}

@EntryPoint
@InstallIn(SingletonComponent::class)
interface NoticeBoardPoint {
    fun board(): NoticeBoard
}

@Composable
private fun rememberNoticeBoard(): NoticeBoard {
    val context = LocalContext.current.applicationContext
    return remember(context) {
        EntryPointAccessors.fromApplication(context, NoticeBoardPoint::class.java).board()
    }
}
