package com.yonababy.app.feature.babyname.presentation

import com.yonababy.app.feature.pregnancy.model.PregnancySnapshot

interface BabyNameActions {
    fun showFavorites(value: Boolean)
    fun search(value: String)
    fun gender(value: String)
    fun toggle(key: String)
    fun more()
    fun retry()
    fun openDetail(id: String)
    fun closeDetail()
    fun favorite(id: String, favorite: Boolean)
    fun choose(name: String, onSaved: (PregnancySnapshot) -> Unit)
}
