package com.yonababy.app.feature.couple.model

data class CoupleUi(
    val loading: Boolean = true,
    val error: String? = null,
    val status: CoupleStatus? = null,
    val tokenOnce: String? = null,
    val preview: CouplePreview? = null,
    val space: CoupleSpace? = null,
    val confirmEnd: Boolean = false,
    val confirmLeave: Boolean = false,
)
