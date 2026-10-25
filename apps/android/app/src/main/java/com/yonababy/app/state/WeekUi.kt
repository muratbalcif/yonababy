package com.yonababy.app.state

import com.yonababy.app.feature.pregnancy.model.WeekFailure
import com.yonababy.app.feature.pregnancy.model.WeekPayload

data class WeekUi(
    val week: Int,
    val loading: Boolean,
    val failure: WeekFailure?,
    val payload: WeekPayload?,
    val cached: Boolean = false,
)
