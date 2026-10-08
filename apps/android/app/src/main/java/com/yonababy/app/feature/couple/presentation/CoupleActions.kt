package com.yonababy.app.feature.couple.presentation

interface CoupleActions {
    fun load()
    fun invite(email: String, message: String)
    fun revoke()
    fun preview(token: String)
    fun accept()
    fun decline()
    fun askEnd(open: Boolean)
    fun askLeave(open: Boolean)
    fun end()
    fun leave()
    fun addMemory(body: String)
    fun deleteMemory(id: String)
    fun addReminder(title: String, date: String, time: String)
}
