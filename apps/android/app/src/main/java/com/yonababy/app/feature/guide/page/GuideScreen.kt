package com.yonababy.app.feature.guide.page

import com.yonababy.core.watchface.localization.localized

import android.content.Intent
import androidx.compose.foundation.Image
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Share
import androidx.compose.ui.res.painterResource
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yonababy.app.R
import com.yonababy.app.feature.ads.page.LocalAdsOpen
import com.yonababy.app.feature.ads.page.NativeAd
import com.yonababy.app.feature.guide.model.GuideCard
import com.yonababy.app.feature.guide.model.GuideFeedRow
import com.yonababy.app.feature.guide.model.guideFeed
import com.yonababy.app.feature.guide.model.guideFeedKey
import com.yonababy.app.feature.guide.state.GuideUi
import com.yonababy.app.feature.guide.viewmodel.GuideActions
import com.yonababy.app.feature.home.model.guideCoverHttps
import com.yonababy.app.ui.ScreenToolbar
import com.yonababy.core.designsystem.color.Fuchsia
import com.yonababy.core.designsystem.color.TextPrimary
import com.yonababy.core.designsystem.color.TextSecondary
import com.yonababy.core.designsystem.color.White
import com.yonababy.core.designsystem.theme.Body
import com.yonababy.core.designsystem.theme.BodySmall
import com.yonababy.core.designsystem.theme.Caption
import com.yonababy.core.designsystem.theme.CardTitle

private val SoftPink = Color(0xFFFAF1F6)
private val CardShape = RoundedCornerShape(16.dp)
private val ChipShape = RoundedCornerShape(50)

@Composable
fun GuideScreen(state: GuideUi, actions: GuideActions, onBack: () -> Unit) {
    val listState = rememberLazyListState()
    LaunchedEffect(state.category, state.savedOnly) {
        listState.scrollToItem(0)
    }
    val article = state.article
    Column(Modifier.fillMaxSize().background(White)) {
        if (article != null) {
            val context = LocalContext.current
            val shareTitle = stringResource(R.string.guide_share)
            val saveLabel = stringResource(if (article.saved) R.string.guide_saved_on else R.string.guide_save)
            ScreenToolbar(stringResource(R.string.guide_title), actions::closeArticle, inset = false, actions = {
                IconButton(onClick = actions::toggleSave) {
                    Icon(
                        painterResource(if (article.saved) R.drawable.ic_bookmark_filled else R.drawable.ic_bookmark),
                        contentDescription = saveLabel,
                        tint = Fuchsia,
                    )
                }
                IconButton(
                    onClick = {
                        val send = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, "${article.titleTr}\n\n${article.summaryTr}")
                        }
                        context.startActivity(Intent.createChooser(send, shareTitle))
                    },
                ) {
                    Icon(Icons.Outlined.Share, contentDescription = shareTitle, tint = Fuchsia)
                }
            })
            GuideArticle(article)
        } else {
            ScreenToolbar(stringResource(R.string.guide_title), onBack, inset = false)
            GuideList(state, actions, listState)
        }
    }
}

@Composable
private fun GuideList(
    state: GuideUi,
    actions: GuideActions,
    listState: LazyListState,
) {
    val feed = guideFeed(state.items, LocalAdsOpen.current)
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
    ) {
        item(key = "search") {
            OutlinedTextField(
                value = state.query,
                onValueChange = actions::setQuery,
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                label = { Text(stringResource(R.string.guide_search)) },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { actions.search() }),
                singleLine = true,
            )
        }
        item(key = "categories") {
            GuideCategories(state, actions)
        }
        item(key = "heading") {
            Text(
                stringResource(R.string.guide_latest),
                style = CardTitle,
                color = TextPrimary,
                modifier = Modifier.padding(top = 12.dp, bottom = 8.dp),
            )
            if (state.notice.isNotBlank()) {
                Text(state.notice, style = BodySmall, color = TextSecondary, modifier = Modifier.padding(bottom = 8.dp))
            }
        }
        state.error?.let { message ->
            item(key = "error") { Text(message, style = Body, color = Fuchsia, modifier = Modifier.padding(bottom = 8.dp)) }
        }
        if (!state.loading && state.items.isEmpty()) {
            item(key = "empty") { Text(stringResource(R.string.guide_empty), style = Body, color = TextSecondary) }
        }
        items(feed, key = ::guideFeedKey, contentType = { it::class }) { row ->
            when (row) {
                is GuideFeedRow.Article -> GuideCardRow(row.card, actions::open)
                is GuideFeedRow.Ad -> NativeAd("guide-${row.afterSlug}", Modifier.padding(bottom = 12.dp))
            }
        }
        if (state.nextOffset != null) {
            item(key = "more") {
                TextButton(onClick = actions::loadMore, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.guide_more), color = Fuchsia)
                }
            }
        }
    }
}

@Composable
private fun GuideCategories(state: GuideUi, actions: GuideActions) {
    val all = stringResource(R.string.common_all)
    val saved = stringResource(if (state.savedOnly) R.string.guide_saved_on else R.string.guide_saved)
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(bottom = 4.dp),
    ) {
        item(key = "all") {
            GuideChip(all, state.category == null && !state.savedOnly) { actions.selectCategory(null) }
        }
        items(state.categories, key = { it.slug }) { category ->
            GuideChip(category.titleTr, state.category == category.slug && !state.savedOnly) {
                actions.selectCategory(category.slug)
            }
        }
        item(key = "saved") {
            GuideChip(saved, state.savedOnly, actions::showSaved)
        }
    }
}

@Composable
private fun GuideChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Text(
        label,
        color = if (selected) White else TextPrimary,
        style = BodySmall,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .wrapContentWidth()
            .heightIn(min = 36.dp)
            .clip(ChipShape)
            .background(if (selected) Fuchsia else SoftPink)
            .clickable(onClick = onClick)
            .semantics { role = Role.Button }
            .padding(horizontal = 14.dp, vertical = 8.dp),
    )
}

@Composable
private fun GuideCardRow(card: GuideCard, onOpen: (String) -> Unit) {
    val minutes = stringResource(R.string.guide_minutes, card.readingMinutes)
    val cover = guideCoverHttps(card.coverImageKey)?.let { rememberGuideBitmap(it) }
    Row(
        Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp)
            .clip(CardShape)
            .background(SoftPink)
            .clickable { onOpen(card.slug) }
            .semantics { role = Role.Button; contentDescription = localized("loc_guidescreen_", card.categoryTitleTr, card.titleTr, minutes) }
            .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (card.categoryTitleTr.isNotBlank()) {
                Text(card.categoryTitleTr, style = Caption, color = Fuchsia, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Text(card.titleTr, style = CardTitle, color = TextPrimary, maxLines = 3, overflow = TextOverflow.Ellipsis)
            if (card.summaryTr.isNotBlank()) {
                Text(card.summaryTr, style = BodySmall, color = TextSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            Text(minutes, style = Caption, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (cover != null) {
            Image(
                cover,
                contentDescription = null,
                modifier = Modifier.size(84.dp).clip(RoundedCornerShape(12.dp)),
                contentScale = ContentScale.Crop,
            )
        }
    }
}

