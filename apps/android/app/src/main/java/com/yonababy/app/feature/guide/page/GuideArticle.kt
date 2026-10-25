package com.yonababy.app.feature.guide.page

import com.yonababy.core.watchface.localization.localized

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yonababy.app.R
import com.yonababy.app.feature.guide.model.GuideArticle
import com.yonababy.app.feature.guide.model.GuideBlock
import com.yonababy.app.feature.guide.model.GuideSource
import com.yonababy.app.feature.guide.model.guideBlocks
import com.yonababy.app.feature.guide.model.guideHttpUrl
import com.yonababy.app.feature.guide.model.guidePageRange
import com.yonababy.app.feature.guide.model.guidePieces
import com.yonababy.app.feature.guide.model.guidePublishedLabel
import com.yonababy.app.feature.home.model.guideCoverHttps
import com.yonababy.core.designsystem.color.Fuchsia
import com.yonababy.core.designsystem.color.WatchInk
import com.yonababy.core.designsystem.color.WatchMuted
import com.yonababy.core.designsystem.color.White
import com.yonababy.core.designsystem.theme.BodyLarge
import com.yonababy.core.designsystem.theme.BodySmall
import com.yonababy.core.designsystem.theme.Caption
import com.yonababy.core.designsystem.theme.CardTitle
import com.yonababy.core.designsystem.theme.ScreenTitle
import com.yonababy.core.designsystem.theme.SectionTitle

private val SoftPink = Color(0xFFFAF1F6)
private val Hairline = Color(0xFFEAE2E8)
private val NoticeWash = Color(0xFFF6F4F5)
private val Panel = RoundedCornerShape(16.dp)

@Composable
fun GuideArticle(article: GuideArticle) {
    val blocks = guideBlocks(article.titleTr, article.bodyTr)
    val context = LocalContext.current
    LazyColumn(
        Modifier.fillMaxSize().background(White),
        contentPadding = PaddingValues(bottom = 24.dp),
    ) {
        item(key = "heading") { GuideHeading(article) }
        itemsIndexed(blocks, key = { index, block -> "block-$index-${block::class.simpleName}" }) { index, block ->
            GuideBlockView(block, index == 0)
        }
        if (article.sources.isNotEmpty()) {
            item(key = "sources") { GuideSources(article.sources) { url -> context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) } }
        }
        item(key = "notice") { GuideNotice() }
    }
}

@Composable
private fun GuideHeading(article: GuideArticle) {
    val cover = guideCoverHttps(article.coverImageKey)?.let { rememberGuideBitmap(it) }
    val date = guidePublishedLabel(article.publishedAt)
    Column(
        Modifier.fillMaxWidth().background(SoftPink).padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (article.categoryTitleTr.isNotBlank()) {
            Text(article.categoryTitleTr, style = Caption, color = Fuchsia)
        }
        Text(
            stringResource(R.string.guide_minutes, article.readingMinutes),
            style = Caption,
            color = WatchMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(article.titleTr, style = ScreenTitle, color = WatchInk)
        if (date != null) {
            Text(date, style = BodySmall, color = WatchMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (article.summaryTr.isNotBlank() && article.summaryTr.trim() != article.titleTr.trim()) {
            Text(article.summaryTr, style = BodySmall, color = WatchMuted)
        }
        if (cover != null) {
            Image(
                cover,
                contentDescription = null,
                modifier = Modifier.fillMaxWidth().clip(Panel),
                contentScale = ContentScale.Fit,
            )
        }
    }
}

@Composable
private fun GuideBlockView(block: GuideBlock, first: Boolean) {
    val body = BodyLarge.copy(lineHeight = BodyLarge.lineHeight, color = WatchInk)
    when (block) {
        is GuideBlock.Heading -> {
            val style = when (block.level) {
                1 -> ScreenTitle
                2 -> SectionTitle
                else -> CardTitle
            }
            GuideRichText(
                block.text,
                style,
                WatchInk,
                Modifier.padding(start = 20.dp, end = 20.dp, top = if (first) 20.dp else 22.dp, bottom = 8.dp),
            )
        }
        is GuideBlock.Paragraph -> GuideRichText(
            block.text,
            body,
            WatchInk,
            Modifier.padding(start = 20.dp, end = 20.dp, top = if (first) 16.dp else 0.dp, bottom = 14.dp),
        )
        is GuideBlock.Bullets -> GuideList(block.items, numbered = false, first = first)
        is GuideBlock.Numbers -> GuideList(block.items, numbered = true, first = first)
        is GuideBlock.Callout -> GuideCallout(block.text, first)
    }
}

@Composable
private fun GuideList(items: List<String>, numbered: Boolean, first: Boolean) {
    Column(
        Modifier.padding(start = 20.dp, end = 20.dp, top = if (first) 16.dp else 0.dp, bottom = 14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items.forEachIndexed { index, item ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    if (numbered) localized("loc_guidearticle_", index + 1) else localized("loc_guidearticle__2"),
                    style = BodyLarge,
                    color = Fuchsia,
                )
                GuideRichText(item, BodyLarge, WatchInk, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun GuideCallout(text: String, first: Boolean) {
    Column(
        Modifier
            .padding(start = 20.dp, end = 20.dp, top = if (first) 16.dp else 20.dp, bottom = 14.dp)
            .fillMaxWidth()
            .clip(Panel)
            .background(SoftPink)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            painterResource(R.drawable.ic_lightbulb),
            contentDescription = null,
            tint = Fuchsia,
            modifier = Modifier.size(18.dp),
        )
        text.split('\n').filter { it.isNotBlank() }.forEach { line ->
            GuideRichText(line, BodyLarge, WatchInk, Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun GuideSources(sources: List<GuideSource>, onOpen: (String) -> Unit) {
    Column(
        Modifier.padding(start = 20.dp, end = 20.dp, top = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(stringResource(R.string.guide_sources), style = SectionTitle, color = WatchInk)
        sources.forEach { source -> GuideSourceCard(source, onOpen) }
    }
}

@Composable
private fun GuideSourceCard(source: GuideSource, onOpen: (String) -> Unit) {
    val pages = guidePageRange(source.sourcePageStart, source.sourcePageEnd)
    val url = guideHttpUrl(source.sourceUrl)
    val year = source.publicationYear.takeIf { it > 0 }
    val title = source.sourceTitle.trim()
    val publisher = source.publisher.trim()
    val citation = source.citation.trim()
    val structured = title.isNotEmpty() || publisher.isNotEmpty() || year != null || pages != null || url != null
    if (!structured && citation.isEmpty()) return
    Column(
        Modifier
            .fillMaxWidth()
            .clip(Panel)
            .background(White)
            .border(1.dp, Hairline, Panel)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(painterResource(R.drawable.ic_book), contentDescription = null, tint = Fuchsia, modifier = Modifier.size(18.dp))
            Text(
                if (title.isNotEmpty()) title else citation,
                style = CardTitle,
                color = WatchInk,
            )
        }
        if (publisher.isNotEmpty()) Text(publisher, style = BodySmall, color = WatchMuted)
        if (year != null) Text(year.toString(), style = BodySmall, color = WatchMuted)
        if (pages != null) {
            val label = if (pages.first == pages.last) {
                stringResource(R.string.guide_source_page, pages.first)
            } else {
                stringResource(R.string.guide_source_pages, pages.first, pages.last)
            }
            Text(label, style = BodySmall, color = WatchMuted)
        }
        if (url != null) {
            Text(
                url,
                style = BodySmall,
                color = Fuchsia,
                textDecoration = TextDecoration.Underline,
                modifier = Modifier.clickable { onOpen(url) }.semantics { role = Role.Button },
            )
        }
    }
}

@Composable
private fun GuideNotice() {
    Text(
        stringResource(R.string.guide_medical_notice),
        style = BodySmall,
        color = WatchMuted,
        modifier = Modifier
            .padding(start = 20.dp, end = 20.dp, top = 16.dp)
            .fillMaxWidth()
            .clip(Panel)
            .background(NoticeWash)
            .padding(16.dp),
    )
}

@Composable
private fun GuideRichText(text: String, style: TextStyle, color: Color, modifier: Modifier = Modifier) {
    val pieces = guidePieces(text)
    if (pieces.isEmpty()) return
    val annotated = buildAnnotatedString {
        pieces.forEach { piece ->
            val start = length
            append(piece.text)
            addStyle(
                SpanStyle(
                    color = if (piece.url != null) Fuchsia else color,
                    fontWeight = if (piece.bold) FontWeight.SemiBold else null,
                    fontStyle = if (piece.italic) FontStyle.Italic else null,
                    textDecoration = if (piece.url != null) TextDecoration.Underline else null,
                ),
                start,
                length,
            )
            if (piece.url != null) addLink(LinkAnnotation.Url(piece.url), start, length)
        }
    }
    Text(annotated, style = style, modifier = modifier)
}
