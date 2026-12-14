package com.yonababy.app.feature.babyname.state

import com.yonababy.app.feature.babyname.model.BabyNameCard
import com.yonababy.app.feature.babyname.model.BabyTrait

data class BabyNameUi(
    val favorites: Boolean = false,
    val currentName: String? = null,
    val search: String = "",
    val gender: String = "unknown",
    val traits: List<BabyTrait> = emptyList(),
    val selected: List<String> = emptyList(),
    val names: List<BabyNameCard> = emptyList(),
    val cursor: String? = null,
    val hasMore: Boolean = false,
    val loading: Boolean = false,
    val loadingMore: Boolean = false,
    val saving: Boolean = false,
    val error: String? = null,
    val detailId: String? = null,
) {
    val detail: BabyNameCard? get() = names.firstOrNull { it.id == detailId }
}
