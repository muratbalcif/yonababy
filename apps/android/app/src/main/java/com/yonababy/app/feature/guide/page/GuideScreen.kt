package com.yonababy.app.feature.guide.page

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.yonababy.app.R
import com.yonababy.app.feature.guide.model.GuideArticle
import com.yonababy.app.feature.guide.model.GuideCard
import com.yonababy.app.feature.guide.state.GuideUi
import com.yonababy.app.feature.guide.viewmodel.GuideActions
import com.yonababy.core.designsystem.color.Fuchsia
import com.yonababy.core.designsystem.color.TextPrimary
import com.yonababy.core.designsystem.color.TextSecondary
import com.yonababy.core.designsystem.color.White
import com.yonababy.core.designsystem.theme.Body
import com.yonababy.core.designsystem.theme.BodyLarge
import com.yonababy.core.designsystem.theme.BodySmall
import com.yonababy.core.designsystem.theme.CardTitle
import com.yonababy.core.designsystem.theme.ScreenTitle

private val SoftPink = Color(0xFFFAF1F6)
private val CardShape = RoundedCornerShape(22.dp)

@Composable
fun GuideScreen(state: GuideUi, actions: GuideActions, onBack: () -> Unit) {
    if (state.article != null) {
        GuideDetail(state.article, actions, onBack)
        return
    }
    LazyColumn(
        Modifier.fillMaxSize().background(White).padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            TextButton(onClick = onBack, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.common_back), style = Body, color = TextPrimary)
            }
            Text(stringResource(R.string.guide_title), style = ScreenTitle, color = TextPrimary)
            if (state.notice.isNotBlank()) {
                Text(state.notice, style = BodySmall, color = TextSecondary)
            }
        }
        item {
            OutlinedTextField(
                value = state.query,
                onValueChange = actions::setQuery,
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.guide_search)) },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { actions.search() }),
                singleLine = true,
            )
            Row {
                TextButton(onClick = actions::showSaved, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(
                        stringResource(if (state.savedOnly) R.string.guide_saved_on else R.string.guide_saved),
                        color = if (state.savedOnly) Fuchsia else TextSecondary,
                    )
                }
                TextButton(onClick = actions::search, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.guide_search_action), color = Fuchsia)
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                state.categories.forEach { category ->
                    TextButton(onClick = { actions.selectCategory(category.slug) }, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text(category.titleTr, color = if (state.category == category.slug) Fuchsia else TextSecondary, style = BodySmall)
                    }
                }
            }
        }
        if (state.suggested.isNotEmpty() && state.query.isBlank() && state.category == null && !state.savedOnly) {
            item { Text(stringResource(R.string.guide_for_week), style = CardTitle, color = TextPrimary) }
            items(state.suggested, key = { "s-${it.slug}" }) { card -> GuideCardRow(card, actions::open) }
        }
        item { Text(stringResource(R.string.guide_latest), style = CardTitle, color = TextPrimary) }
        state.error?.let { message -> item { Text(message, style = Body, color = Fuchsia) } }
        if (!state.loading && state.items.isEmpty()) {
            item { Text(stringResource(R.string.guide_empty), style = Body, color = TextSecondary) }
        }
        items(state.items, key = { it.slug }) { card -> GuideCardRow(card, actions::open) }
        if (state.nextOffset != null) {
            item {
                TextButton(onClick = actions::loadMore, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.guide_more), color = Fuchsia)
                }
            }
        }
    }
}

@Composable
private fun GuideCardRow(card: GuideCard, onOpen: (String) -> Unit) {
    Surface(shape = CardShape, color = SoftPink, modifier = Modifier.fillMaxWidth(), onClick = { onOpen(card.slug) }) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(card.categoryTitleTr, style = BodySmall, color = Fuchsia)
            Text(card.titleTr, style = CardTitle, color = TextPrimary)
            Text(card.summaryTr, style = BodySmall, color = TextSecondary)
            Text(stringResource(R.string.guide_minutes, card.readingMinutes), style = BodySmall, color = TextSecondary)
        }
    }
}

@Composable
private fun GuideDetail(article: GuideArticle, actions: GuideActions, onBack: () -> Unit) {
    val context = LocalContext.current
    val shareTitle = stringResource(R.string.guide_share)
    LazyColumn(
        Modifier.fillMaxSize().background(White).padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            TextButton(onClick = actions::closeArticle, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.common_back), style = Body, color = TextPrimary)
            }
            Text(article.categoryTitleTr, style = BodySmall, color = Fuchsia)
            Text(article.titleTr, style = ScreenTitle, color = TextPrimary)
            Text(stringResource(R.string.guide_minutes, article.readingMinutes), style = BodySmall, color = TextSecondary)
            article.publishedAt?.let { Text(it.take(10), style = BodySmall, color = TextSecondary) }
            if (!article.coverImageKey.isNullOrBlank()) {
                Surface(shape = CardShape, color = SoftPink, modifier = Modifier.fillMaxWidth().heightIn(min = 120.dp)) {
                    Text(stringResource(R.string.guide_cover), modifier = Modifier.padding(16.dp), style = BodySmall, color = Fuchsia)
                }
            }
        }
        items(article.bodyTr.lines()) { line ->
            when {
                line.startsWith("## ") -> Text(line.removePrefix("## "), style = CardTitle, color = TextPrimary)
                line.startsWith("- ") -> Text(line, style = Body, color = TextPrimary)
                line.isBlank() -> Text("", style = BodySmall)
                else -> Text(line, style = BodyLarge, color = TextPrimary)
            }
        }
        item {
            Text(stringResource(R.string.guide_sources), style = CardTitle, color = TextPrimary)
            article.sources.forEach { source ->
                Text(source.citation, style = BodySmall, color = TextSecondary)
            }
            Row {
                TextButton(onClick = actions::toggleSave, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(if (article.saved) R.string.guide_saved_on else R.string.guide_save), color = Fuchsia)
                }
                TextButton(
                    onClick = {
                        val send = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, "${article.titleTr}\n\n${article.summaryTr}")
                        }
                        context.startActivity(Intent.createChooser(send, shareTitle))
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) { Text(shareTitle, color = Fuchsia) }
            }
            TextButton(onClick = onBack, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.guide_close), color = TextSecondary)
            }
        }
    }
}
