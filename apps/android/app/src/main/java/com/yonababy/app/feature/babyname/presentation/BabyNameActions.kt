package com.yonababy.app.feature.babyname.presentation

import com.yonababy.app.feature.pregnancy.model.PregnancySnapshot

interface BabyNameActions {
    fun type(value: String)
    fun gender(value: String)
    fun toggle(key: String)
    fun discover()
    fun more()
    fun traitsStep()
    fun backStep(): Boolean
    fun favorite(id: String, favorite: Boolean)
    fun choose(name: String)
    fun saveTyped()
    fun finish(onDone: (PregnancySnapshot) -> Unit)
}
