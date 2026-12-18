package com.yonababy.app.feature.forum.page

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yonababy.app.R
import com.yonababy.app.feature.forum.model.ForumCategory
import com.yonababy.app.feature.forum.state.ForumTab
import com.yonababy.app.feature.home.page.homeSurface
import com.yonababy.core.designsystem.color.HomeBorder
import com.yonababy.core.designsystem.color.HomeFabEnd
import com.yonababy.core.designsystem.color.HomePrimary
import com.yonababy.core.designsystem.color.HomeSurfacePink
import com.yonababy.core.designsystem.color.HomeText
import com.yonababy.core.designsystem.color.HomeTextSecondary
import com.yonababy.core.designsystem.color.White
import com.yonababy.core.designsystem.theme.BodySmall
import com.yonababy.core.designsystem.theme.ButtonLabel
import com.yonababy.core.designsystem.theme.Caption
import com.yonababy.core.designsystem.theme.CardTitle
import com.yonababy.core.designsystem.theme.HomeGreeting
import com.yonababy.core.watchface.localization.localized

private val Pill = RoundedCornerShape(24.dp)
private val CommunityBrush = Brush.horizontalGradient(listOf(HomePrimary, HomeFabEnd))

@Composable
internal fun CommunityIntroduction(onInfo: () -> Unit) {
    val infoLabel = stringResource(R.string.forum_notice_details)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(HomeSurfacePink)
                .clickable(onClick = onInfo, role = Role.Button)
                .semantics { contentDescription = infoLabel },
            contentAlignment = Alignment.Center,
        ) {
            Icon(painterResource(R.drawable.ic_home_community), contentDescription = null, tint = HomePrimary, modifier = Modifier.size(24.dp))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(stringResource(R.string.community), style = HomeGreeting, color = HomeText, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.semantics { heading() })
            Text(stringResource(R.string.forum_intro), style = BodySmall, color = HomeTextSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
internal fun CommunitySearchBar(value: String, hint: String = stringResource(R.string.forum_search_hint), onValue: (String) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .homeSurface(Pill, elevation = 2.dp)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(Icons.Outlined.Search, contentDescription = null, tint = HomeTextSecondary, modifier = Modifier.size(20.dp))
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (value.isEmpty()) Text(hint, style = BodySmall, color = HomeTextSecondary, maxLines = 1)
            BasicTextField(
                value = value,
                onValueChange = onValue,
                singleLine = true,
                textStyle = BodySmall.copy(color = HomeText),
                cursorBrush = SolidColor(HomePrimary),
                modifier = Modifier.fillMaxWidth().semantics { contentDescription = hint },
            )
        }
        if (value.isNotEmpty()) {
            Box(Modifier.size(48.dp).clickable { onValue("") }, contentAlignment = Alignment.Center) {
                Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.clear_search), tint = HomeTextSecondary)
            }
        }
    }
}

@Composable
internal fun CommunityFilterTabs(selected: ForumTab, onSelect: (ForumTab) -> Unit) {
    val tabs = listOf(
        ForumTab.Latest to (stringResource(R.string.forum_tab_latest) to R.drawable.ic_home_clock),
        ForumTab.Categories to (stringResource(R.string.forum_tab_categories) to R.drawable.ic_community_grid),
        ForumTab.Popular to (stringResource(R.string.forum_tab_popular) to R.drawable.ic_community_flame),
        ForumTab.Following to (stringResource(R.string.forum_tab_following) to R.drawable.ic_bookmark),
    )
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        tabs.forEach { (tab, pair) ->
            val (label, icon) = pair
            val on = selected == tab
            Row(
                Modifier
                    .heightIn(min = 44.dp)
                    .clip(Pill)
                    .then(if (on) Modifier.background(CommunityBrush) else Modifier.background(HomeSurfacePink).border(1.dp, HomeBorder, Pill))
                    .clickable { onSelect(tab) }
                    .padding(horizontal = 14.dp)
                    .semantics { role = Role.Tab; this.selected = on; contentDescription = label },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(painterResource(icon), contentDescription = null, tint = if (on) White else HomePrimary, modifier = Modifier.size(16.dp))
                Text(label, style = ButtonLabel, color = if (on) White else HomeText, fontWeight = if (on) FontWeight.SemiBold else FontWeight.Medium, maxLines = 1)
            }
        }
    }
}

@Composable
internal fun CommunityCategoryGrid(categories: List<ForumCategory>, onOpen: (ForumCategory) -> Unit) {
    if (categories.isEmpty()) {
        Text(stringResource(R.string.there_no_open_category), style = BodySmall, color = HomeTextSecondary)
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        categories.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEach { category ->
                    CategoryTile(category, Modifier.weight(1f), onOpen)
                }
                if (row.size == 1) Box(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun CategoryTile(category: ForumCategory, modifier: Modifier, onOpen: (ForumCategory) -> Unit) {
    val theme = communityCategoryTheme(category.name, category.description)
    val count = localized("loc_forumhome_konu", category.topicCount)
    Column(
        modifier
            .heightIn(min = 132.dp)
            .homeSurface(RoundedCornerShape(24.dp), color = theme.wash, elevation = 4.dp)
            .clickable { onOpen(category) }
            .padding(14.dp)
            .semantics { contentDescription = "${category.name}. $count" },
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(painterResource(theme.icon), contentDescription = null, tint = theme.accent, modifier = Modifier.size(28.dp))
        Text(category.name, style = CardTitle, color = HomeText, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Text(count, style = Caption, color = HomeTextSecondary, maxLines = 1)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
            CommunityIllustration(theme.art, Modifier.size(48.dp))
            Text("›", style = CardTitle, color = theme.accent)
        }
    }
}

@Composable
internal fun CommunityEmptyState(searching: Boolean, title: String, hint: String?, action: String?, onAction: (() -> Unit)?, onAsk: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        if (!searching) CommunityGathering()
        Text(if (searching) stringResource(R.string.forum_no_results) else title, style = CardTitle, color = HomeText)
        if (!searching) hint?.let { Text(it, style = BodySmall, color = HomeTextSecondary) }
        if (!searching) CommunityGradientButton(stringResource(R.string.forum_ask_action), onAsk)
        if (!searching && action != null && onAction != null) {
            Text(action, style = ButtonLabel, color = HomePrimary, modifier = Modifier.clickable(onClick = onAction).padding(8.dp))
        }
    }
}

@Composable
internal fun CommunityGradientButton(label: String, onClick: () -> Unit, enabled: Boolean = true) {
    Box(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(Pill)
            .background(if (enabled) CommunityBrush else Brush.linearGradient(listOf(HomeBorder, HomeBorder)))
            .clickable(enabled = enabled, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Text(label, style = ButtonLabel.copy(fontSize = 16.sp), color = White, maxLines = 1)
    }
}

@Composable
internal fun AskQuestionFab(expanded: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val label = stringResource(R.string.forum_ask_action)
    Row(
        modifier
            .shadow(10.dp, Pill, ambientColor = HomePrimary.copy(alpha = 0.28f), spotColor = HomePrimary.copy(alpha = 0.35f))
            .heightIn(min = 56.dp)
            .clip(Pill)
            .background(CommunityBrush)
            .clickable(onClick = onClick)
            .padding(horizontal = if (expanded) 18.dp else 16.dp)
            .semantics { contentDescription = label },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(Icons.Filled.Add, contentDescription = null, tint = White)
        if (expanded) Text(label, style = ButtonLabel.copy(fontSize = 16.sp), color = White, maxLines = 1)
    }
}
