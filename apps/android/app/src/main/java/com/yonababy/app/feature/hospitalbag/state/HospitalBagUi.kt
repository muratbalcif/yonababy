package com.yonababy.app.feature.hospitalbag.state

import com.yonababy.app.feature.hospitalbag.model.HospitalBag

data class HospitalBagUi(
    val loading: Boolean = false,
    val savingKey: String? = null,
    val bag: HospitalBag? = null,
    val error: String? = null,
    val confirmReset: Boolean = false,
)
