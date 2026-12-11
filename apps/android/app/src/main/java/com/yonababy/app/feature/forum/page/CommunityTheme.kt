package com.yonababy.app.feature.forum.page

import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import com.yonababy.app.R
import com.yonababy.app.feature.forum.model.CommunityArt
import com.yonababy.app.feature.forum.model.communityArt
import com.yonababy.core.designsystem.color.HomeBaby
import com.yonababy.core.designsystem.color.HomeBirth
import com.yonababy.core.designsystem.color.HomeCalendar
import com.yonababy.core.designsystem.color.HomeHealth
import com.yonababy.core.designsystem.color.HomeNutrition
import com.yonababy.core.designsystem.color.HomePrimary
import com.yonababy.core.designsystem.color.HomeSpiritSoft
import com.yonababy.core.designsystem.color.HomeSurfaceBlueSoft
import com.yonababy.core.designsystem.color.HomeSurfaceGreenSoft
import com.yonababy.core.designsystem.color.HomeSurfaceLavender
import com.yonababy.core.designsystem.color.HomeSurfacePeach
import com.yonababy.core.designsystem.color.HomeSurfacePink
import com.yonababy.core.designsystem.color.HomeSurfaceSpirit
import java.util.Locale

internal data class CommunityCategoryTheme(
    val art: CommunityArt,
    val wash: Color,
    val accent: Color,
    @DrawableRes val icon: Int,
)

internal fun communityCategoryTheme(name: String, description: String? = null): CommunityCategoryTheme {
    return when (communityArt(name, description)) {
        CommunityArt.Weeks -> theme(CommunityArt.Weeks, HomeSurfaceLavender, HomeCalendar, R.drawable.ic_home_calendar)
        CommunityArt.Symptoms -> theme(CommunityArt.Symptoms, HomeSurfacePink, HomeHealth, R.drawable.ic_community_pulse)
        CommunityArt.Nutrition -> theme(CommunityArt.Nutrition, HomeSurfaceGreenSoft, HomeNutrition, R.drawable.ic_home_leaf)
        CommunityArt.Birth -> theme(CommunityArt.Birth, HomeSurfaceBlueSoft, HomeBirth, R.drawable.ic_home_bag)
        CommunityArt.Baby -> theme(CommunityArt.Baby, HomeSurfacePeach, HomeBaby, R.drawable.ic_community_baby)
        CommunityArt.Spirit -> theme(CommunityArt.Spirit, HomeSurfaceSpirit, HomeSpiritSoft, R.drawable.ic_home_book)
        CommunityArt.Chat -> theme(CommunityArt.Chat, HomeSurfacePink, HomePrimary, R.drawable.ic_community_chat)
    }
}

private fun theme(art: CommunityArt, wash: Color, accent: Color, icon: Int) =
    CommunityCategoryTheme(art, wash, accent, icon)

internal fun communityAvatarColors(nickname: String): Pair<Color, Color> {
    val palette = listOf(
        HomeSurfacePink to HomeHealth,
        HomeSurfaceLavender to HomeCalendar,
        HomeSurfaceGreenSoft to HomeNutrition,
        HomeSurfaceBlueSoft to HomeBirth,
        HomeSurfacePeach to HomeBaby,
        HomeSurfaceSpirit to HomeSpiritSoft,
    )
    val key = nickname.trim()
    if (key.isEmpty()) return palette.first()
    val index = (key.lowercase(Locale.ROOT).hashCode() and Int.MAX_VALUE) % palette.size
    return palette[index]
}
