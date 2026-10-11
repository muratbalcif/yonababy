package com.yonababy.app.feature.hospitalbag.state

import com.yonababy.app.feature.hospitalbag.model.HospitalBag
import com.yonababy.app.feature.hospitalbag.model.HospitalBagGuide
import com.yonababy.app.feature.hospitalbag.model.HospitalBagList
import com.yonababy.app.feature.hospitalbag.model.HospitalBagListDetail

enum class HospitalBagPage { Mine, Lists, Guides }

data class HospitalBagUi(
    val loading: Boolean = false,
    val savingKey: String? = null,
    val bag: HospitalBag? = null,
    val error: String? = null,
    val confirmReset: Boolean = false,
    val page: HospitalBagPage = HospitalBagPage.Mine,
    val lists: List<HospitalBagList> = emptyList(),
    val listsError: String? = null,
    val guides: List<HospitalBagGuide> = emptyList(),
    val guidesError: String? = null,
    val openList: HospitalBagListDetail? = null,
    val notice: String? = null,
)
