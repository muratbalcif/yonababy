package com.yonababy.app.feature.babyname.state

import com.yonababy.app.feature.babyname.model.BabyNameCard
import com.yonababy.app.feature.babyname.model.BabyTrait

data class BabyNameUi(
    val step: String = "intro",
    val currentName: String? = null,
    val typed: String = "",
    val gender: String = "unknown",
    val traits: List<BabyTrait> = emptyList(),
    val selected: List<String> = emptyList(),
    val names: List<BabyNameCard> = emptyList(),
    val cursor: String? = null,
    val hasMore: Boolean = false,
    val seed: String = "",
    val loading: Boolean = false,
    val loadingMore: Boolean = false,
    val error: String? = null,
    val chosen: String? = null,
    val notice: String? = null,
)
