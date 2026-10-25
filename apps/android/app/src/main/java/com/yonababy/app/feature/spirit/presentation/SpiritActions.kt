package com.yonababy.app.feature.spirit.presentation

interface SpiritActions {
    fun open(enabled: Boolean, userId: String = "")
    fun reload()
    fun openItem(id: String)
    fun consumeStart()
    fun loadBirth()
    fun toggleFavorite(id: String)
    fun saveBabyNote(body: String)
    fun refreshMoment(kind: String)
    fun markStep(kind: String)
    fun selectTheme(slug: String?)
}
