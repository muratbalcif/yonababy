package com.yonababy.app.feature.home.page

import com.yonababy.core.watchface.localization.localized

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yonababy.app.R
import com.yonababy.app.feature.guide.model.GuideCard
import com.yonababy.app.feature.guide.page.rememberGuideBitmap
import com.yonababy.app.feature.home.model.guideCoverHttps
import com.yonababy.app.ui.Border
import com.yonababy.app.ui.Fuchsia
import com.yonababy.app.ui.TextPrimary
import com.yonababy.app.ui.TextSecondary
import com.yonababy.core.designsystem.theme.BadgeLabel
import com.yonababy.core.designsystem.theme.BodySmall
import com.yonababy.core.designsystem.theme.Caption
import com.yonababy.core.designsystem.theme.CardTitle

private val SoftPink = androidx.compose.ui.graphics.Color(0xFFFAF1F6)
private val CardShape = RoundedCornerShape(16.dp)
private val ThumbShape = RoundedCornerShape(12.dp)

@Composable
fun HomeGuideSection(cards: List<GuideCard>, onOpen: (String?) -> Unit) {
    if (cards.isEmpty()) return
    val seeAll = stringResource(R.string.home_today_see_all) + " →"
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        HomeSectionTitle(stringResource(R.string.guide_home_title), seeAll) { onOpen(null) }
        HomeGuideFeatured(cards.first(), onOpen)
        if (cards.size > 1) {
            Column {
                cards.drop(1).forEachIndexed { index, card ->
                    if (index > 0) HorizontalDivider(color = Border, thickness = 1.dp)
                    HomeGuideRow(card, onOpen)
                }
            }
        }
    }
}

@Composable
private fun HomeGuideFeatured(card: GuideCard, onOpen: (String?) -> Unit) {
    val minutes = stringResource(R.string.guide_minutes, card.readingMinutes)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(CardShape)
            .background(SoftPink)
            .clickable { onOpen(card.slug) }
            .semantics { role = Role.Button; contentDescription = localized("loc_guidescreen_", card.categoryTitleTr, card.titleTr, minutes) }
            .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(card.categoryTitleTr, style = BadgeLabel, color = Fuchsia, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(card.titleTr, style = CardTitle, color = TextPrimary, maxLines = 3, overflow = TextOverflow.Ellipsis)
            if (card.summaryTr.isNotBlank()) {
                Text(card.summaryTr, style = BodySmall, color = TextSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            Text(minutes, style = Caption, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        GuideThumb(card.coverImageKey, card.categorySlug, Modifier.size(88.dp))
    }
}

@Composable
private fun HomeGuideRow(card: GuideCard, onOpen: (String?) -> Unit) {
    val minutes = stringResource(R.string.guide_minutes, card.readingMinutes)
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable { onOpen(card.slug) }
            .semantics { role = Role.Button; contentDescription = localized("loc_guidescreen_", card.categoryTitleTr, card.titleTr, minutes) }
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        GuideThumb(card.coverImageKey, card.categorySlug, Modifier.size(84.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(card.categoryTitleTr, style = BadgeLabel, color = Fuchsia, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(card.titleTr, style = CardTitle, color = TextPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(minutes, style = Caption, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun GuideThumb(cover: String?, categorySlug: String, modifier: Modifier) {
    val https = guideCoverHttps(cover)
    val bitmap = https?.let { rememberGuideBitmap(it) }
    Box(modifier.clip(ThumbShape).background(SoftPink), contentAlignment = Alignment.Center) {
        if (bitmap != null) {
            Image(bitmap, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        } else {
            Icon(categoryIcon(categorySlug), contentDescription = null, tint = Fuchsia, modifier = Modifier.size(28.dp))
        }
    }
}

private fun categoryIcon(slug: String): ImageVector = when {
    slug.contains("beslenme") -> Icons.Outlined.Star
    slug.contains("anne") -> Icons.Outlined.FavoriteBorder
    slug.contains("dogum") || slug.contains("gebelik") -> Icons.Outlined.DateRange
    else -> Icons.Outlined.Info
}
