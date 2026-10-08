package com.yonababy.app.feature.notification.presentation

interface NotificationActions {
    fun open()
    fun showType(filter: String?)
    fun showUnread(unread: Boolean)
    fun openItem(id: String, onOpen: (String) -> Boolean)
    fun closeDetail()
    fun dismiss(id: String)
    fun dismissShown(ids: List<String>)
    fun markAll()
    fun noticeAsked(): Boolean
    fun markNoticeAsked()
    fun setType(type: String, enabled: Boolean)
}
