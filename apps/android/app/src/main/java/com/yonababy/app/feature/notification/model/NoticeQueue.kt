package com.yonababy.app.feature.notification.model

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

object ForegroundNotices {
    private val queue = NoticeQueue()
    private val flow = MutableStateFlow<QueuedNotice?>(null)
    val current: StateFlow<QueuedNotice?> = flow

    fun offer(item: QueuedNotice) {
        synchronized(queue) {
            queue.offer(item)
            flow.value = queue.showing
        }
    }

    fun dismiss() {
        synchronized(queue) {
            queue.dismiss()
            flow.value = queue.showing
        }
    }

    fun drop(id: String) {
        synchronized(queue) {
            queue.remove(id)
            flow.value = queue.showing
        }
    }
}

object TrayNotices {
    private val flow = MutableStateFlow<TrayOpen?>(null)
    val current: StateFlow<TrayOpen?> = flow

    fun hold(link: String, notificationId: String?) {
        flow.value = TrayOpen(link, notificationId)
    }

    fun consume() {
        flow.value = null
    }
}

fun noticeLink(intentData: String?, deepLink: String?, notificationLink: String?): String? {
    return listOf(intentData, deepLink, notificationLink).firstOrNull { !it.isNullOrBlank() && it.startsWith("nur://") }
}
