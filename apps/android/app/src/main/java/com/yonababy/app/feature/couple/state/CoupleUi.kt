package com.yonababy.app.feature.couple.state

import com.yonababy.app.feature.couple.model.CouplePreview
import com.yonababy.app.feature.couple.model.CoupleSpace
import com.yonababy.app.feature.couple.model.CoupleStatus

data class CoupleUi(
    val loading: Boolean = true,
    val error: String? = null,
    val status: CoupleStatus? = null,
    val tokenOnce: String? = null,
    val mailSent: Boolean = false,
    val preview: CouplePreview? = null,
    val space: CoupleSpace? = null,
    val confirmEnd: Boolean = false,
    val confirmLeave: Boolean = false,
)
