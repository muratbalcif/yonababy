package com.yonababy.app.feature.home.page

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yonababy.app.R
import com.yonababy.app.feature.guide.model.GuideCard
import com.yonababy.app.feature.guide.page.rememberGuideBitmap
import com.yonababy.app.feature.home.model.guideCoverHttps
import com.yonababy.core.designsystem.color.HomeBag
import com.yonababy.core.designsystem.color.HomeCalendar
import com.yonababy.core.designsystem.color.HomeHealth
import com.yonababy.core.designsystem.color.HomePrimary
import com.yonababy.core.designsystem.color.HomeSpirit
import com.yonababy.core.designsystem.color.HomeSurfaceBlue
import com.yonababy.core.designsystem.color.HomeSurfaceGreen
import com.yonababy.core.designsystem.color.HomeSurfaceLavender
import com.yonababy.core.designsystem.color.HomeSurfacePink
import com.yonababy.core.designsystem.color.HomeText
import com.yonababy.core.designsystem.color.HomeTextSecondary
import com.yonababy.core.designsystem.theme.ButtonLabel
import com.yonababy.core.designsystem.theme.HomeLabel
import com.yonababy.core.designsystem.theme.HomeSectionTitle

private val ThumbShape = RoundedCornerShape(12.dp)

@Composable
fun PersonalizedArticlesSection(
    cards: List<GuideCard>,
    onOpen: (String?) -> Unit,
    onSave: (String) -> Unit,
    title: String = stringResource(R.string.guide_home_title),
    showCategory: Boolean = false,
) {
    if (cards.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Icon(painterResource(R.drawable.ic_home_book), contentDescription = null, tint = HomePrimary, modifier = Modifier.size(24.dp))
            Text(
                title, style = HomeSectionTitle, color = HomeText,
                modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
            )
            Text(
                stringResource(R.string.home_today_see_all) + " →", style = ButtonLabel, color = HomePrimary,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(role = Role.Button) { onOpen(null) }
                    .heightIn(min = 48.dp)
                    .wrapContentHeight(),
            )
        }
        Row(
            Modifier
                .homeBleed()
                .horizontalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, bottom = 8.dp)
                .height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            cards.forEach { ArticleCard(it, showCategory, { onOpen(it.slug) }, { onSave(it.slug) }) }
        }
    }
}

/** Yatay liste ekran kenarına kadar kayar; sayfanın 16 dp boşluğu içerikte korunur. */
private fun Modifier.homeBleed() = layout { measurable, constraints ->
    val edge = 16.dp.roundToPx()
    val placed = measurable.measure(constraints.copy(minWidth = 0, maxWidth = constraints.maxWidth + edge * 2))
    layout(constraints.maxWidth, placed.height) { placed.place(-edge, 0) }
}

@Composable
private fun ArticleCard(card: GuideCard, showCategory: Boolean, onOpen: () -> Unit, onSave: () -> Unit) {
    val saveLabel = stringResource(if (card.saved) R.string.home_unsave_article else R.string.home_save_article, card.titleTr)
    Row(
        Modifier.width(272.dp).fillMaxHeight().homePressable(HomeSmallShape, onClick = onOpen).padding(start = 10.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        GuideThumb(card.coverImageKey, card.categorySlug, Modifier.size(76.dp))
        Column(Modifier.weight(1f).padding(start = 12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (showCategory && card.categoryTitleTr.isNotBlank()) {
                Text(card.categoryTitleTr, style = HomeLabel, color = HomePrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Text(card.titleTr, style = ButtonLabel, color = HomeText, maxLines = 3, overflow = TextOverflow.Ellipsis)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Icon(painterResource(R.drawable.ic_home_clock), contentDescription = null, tint = HomeTextSecondary, modifier = Modifier.size(14.dp))
                Text(stringResource(R.string.guide_minutes, card.readingMinutes), style = HomeLabel, color = HomeTextSecondary)
            }
        }
        IconButton(onSave, Modifier.align(Alignment.Top).size(48.dp).semantics { contentDescription = saveLabel }) {
            Icon(
                painterResource(if (card.saved) R.drawable.ic_bookmark_filled else R.drawable.ic_bookmark),
                contentDescription = null, tint = HomePrimary, modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun GuideThumb(cover: String?, categorySlug: String, modifier: Modifier) {
    val https = guideCoverHttps(cover)
    val bitmap = https?.let { rememberGuideBitmap(it) }
    val (icon, tint, wash) = categoryArt(categorySlug)
    Box(modifier.clip(ThumbShape).background(wash), contentAlignment = Alignment.Center) {
        if (bitmap != null) {
            Image(bitmap, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        } else {
            Icon(painterResource(icon), contentDescription = null, tint = tint, modifier = Modifier.size(34.dp))
        }
    }
}

private fun categoryArt(slug: String): Triple<Int, Color, Color> = when {
    slug.contains("beslenme") -> Triple(R.drawable.ic_home_leaf, HomeSpirit, HomeSurfaceGreen)
    slug.contains("anne") -> Triple(R.drawable.ic_home_mother, HomeHealth, HomeSurfacePink)
    slug.contains("tahlil") || slug.contains("test") || slug.contains("kontrol") -> Triple(R.drawable.ic_home_bag, HomeBag, HomeSurfaceBlue)
    slug.contains("dogum") || slug.contains("gebelik") -> Triple(R.drawable.ic_home_calendar, HomeCalendar, HomeSurfaceLavender)
    else -> Triple(R.drawable.ic_home_book, HomePrimary, HomeSurfacePink)
}
