package com.yonababy.app.feature.notification.model

import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

data class QueuedNotice(
    val id: String,
    val title: String,
    val body: String,
    val link: String,
    val notificationId: String?,
)

data class TrayOpen(val link: String, val notificationId: String?)

class NoticeQueue {
    private val waiting = ArrayDeque<QueuedNotice>()
    private val seen = mutableSetOf<String>()
    var showing: QueuedNotice? = null
        private set

    fun offer(item: QueuedNotice): Boolean {
        if (!seen.add(item.id)) {
            return false
        }
        if (showing == null) {
            showing = item
        } else {
            waiting.addLast(item)
        }
        return true
    }

    fun dismiss() {
        showing = waiting.removeFirstOrNull()
    }

    fun remove(id: String) {
        if (showing?.id == id) {
            dismiss()
            return
        }
        val kept = ArrayDeque<QueuedNotice>()
        while (waiting.isNotEmpty()) {
            val item = waiting.removeFirst()
            if (item.id != id) {
                kept.addLast(item)
            }
        }
        kept.forEach { waiting.addLast(it) }
    }
}

fun noticeSurface(foreground: Boolean): String = if (foreground) "banner" else "system"

fun shouldPostSystemNotice(foreground: Boolean, hasDisplayPayload: Boolean): Boolean =
    !foreground && !hasDisplayPayload

@Singleton
class NoticeBoard @Inject constructor() {
    private val queue = NoticeQueue()
    private val foregroundFlow = MutableStateFlow<QueuedNotice?>(null)
    val foreground: StateFlow<QueuedNotice?> = foregroundFlow
    private val trayFlow = MutableStateFlow<TrayOpen?>(null)
    val tray: StateFlow<TrayOpen?> = trayFlow

    fun offer(item: QueuedNotice) {
        synchronized(queue) {
            queue.offer(item)
            foregroundFlow.value = queue.showing
        }
    }

    fun dismiss() {
        synchronized(queue) {
            queue.dismiss()
            foregroundFlow.value = queue.showing
        }
    }

    fun drop(id: String) {
        synchronized(queue) {
            queue.remove(id)
            foregroundFlow.value = queue.showing
        }
    }

    fun hold(link: String, notificationId: String?) {
        trayFlow.value = TrayOpen(link, notificationId)
    }

    fun consume() {
        trayFlow.value = null
    }
}

fun noticeLink(intentData: String?, deepLink: String?, notificationLink: String?): String? {
    return listOf(intentData, deepLink, notificationLink).firstOrNull { !it.isNullOrBlank() && it.startsWith("nur://") }
}
