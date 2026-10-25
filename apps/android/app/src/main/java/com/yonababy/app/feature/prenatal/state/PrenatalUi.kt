package com.yonababy.app.feature.prenatal.state

import com.yonababy.app.feature.prenatal.model.PrenatalBoard

data class PrenatalUi(
    val loading: Boolean = false,
    val savingKey: String? = null,
    val board: PrenatalBoard? = null,
    val error: String? = null,
)
