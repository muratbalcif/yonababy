package com.yonababy.app.feature.home.state

import com.yonababy.app.feature.home.model.HomeBoard

data class HomeDash(
    val loading: Boolean = false,
    val error: String? = null,
    val saved: String? = null,
    val saving: Boolean = false,
    val board: HomeBoard = HomeBoard(emptyList(), null, emptyList()),
    val mood: String? = null,
    val note: String = "",
    val journalId: String? = null,
)
