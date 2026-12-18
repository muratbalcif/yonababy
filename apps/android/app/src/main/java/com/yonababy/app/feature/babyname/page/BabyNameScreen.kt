package com.yonababy.app.feature.babyname.page

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yonababy.app.R
import com.yonababy.app.feature.babyname.model.BabyNameCard
import com.yonababy.app.feature.babyname.model.babyTraitEmoji
import com.yonababy.app.feature.babyname.model.ownBabyName
import com.yonababy.app.feature.babyname.presentation.BabyNameActions
import com.yonababy.app.feature.babyname.state.BabyNameUi
import com.yonababy.app.feature.forum.page.CommunitySearchBar
import com.yonababy.app.feature.home.page.HomeLargeShape
import com.yonababy.app.feature.home.page.HomeSmallShape
import com.yonababy.app.feature.home.page.homeSurface
import com.yonababy.app.feature.pregnancy.model.PregnancySnapshot
import com.yonababy.app.ui.ErrorRed
import com.yonababy.app.ui.PrimaryButton
import com.yonababy.app.ui.ScreenToolbar
import com.yonababy.app.ui.SecondaryButton
import com.yonababy.app.ui.White
import com.yonababy.core.designsystem.color.HomeBackground
import com.yonababy.core.designsystem.color.HomePrimary
import com.yonababy.core.designsystem.color.HomeSurfacePink
import com.yonababy.core.designsystem.color.HomeText
import com.yonababy.core.designsystem.color.HomeTextSecondary
import com.yonababy.core.designsystem.theme.Body
import com.yonababy.core.designsystem.theme.BodySmall
import com.yonababy.core.designsystem.theme.CardTitle
import com.yonababy.core.designsystem.theme.Display
import com.yonababy.core.designsystem.theme.HomeSectionTitle

@Composable
fun BabyNameScreen(
    state: BabyNameUi,
    actions: BabyNameActions,
    onLeave: () -> Unit,
    onSaved: (PregnancySnapshot) -> Unit,
) {
    val detail = state.detail
    val back = if (detail != null) actions::closeDetail else onLeave
    BackHandler(onBack = back)
    // Liste konumu ayrıntıdan dönünce korunsun diye burada tutulur.
    val listState = rememberLazyListState()
    LaunchedEffect(state.favorites, state.gender, state.selected, state.search) {
        if (state.loading) listState.scrollToItem(0)
    }
    Column(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(HomeSurfacePink, HomeBackground, HomeBackground)))) {
        ScreenToolbar(stringResource(R.string.world_names), back, inset = false)
        if (detail != null) {
            NameDetail(detail, state, actions, onSaved)
            return@Column
        }
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item("top") { NameFilters(state, actions) }
            nameOf(state)?.let { name -> item("current") { CurrentName(name) } }
            val own = if (state.favorites || state.loading) null else ownBabyName(state.search, state.names)
            if (own != null) item("own") { OwnNameRow(own, !state.saving) { actions.choose(own, onSaved) } }
            items(state.names, key = { it.id }) { card -> NameCard(card, state, actions, onSaved) }
            item("end") { ListEnd(state, own != null, actions) }
        }
    }
}

private fun nameOf(state: BabyNameUi) = state.currentName?.ifBlank { null }

@Composable
private fun NameFilters(state: BabyNameUi, actions: BabyNameActions) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NameTab(stringResource(R.string.names_tab_discover), !state.favorites, Modifier.weight(1f)) { actions.showFavorites(false) }
            NameTab(stringResource(R.string.names_tab_favorites), state.favorites, Modifier.weight(1f)) { actions.showFavorites(true) }
        }
        if (!state.favorites) {
            CommunitySearchBar(state.search, stringResource(R.string.names_search_hint), actions::search)
            ChipRow {
                NameChip(stringResource(R.string.common_all), state.gender == "unknown") { actions.gender("unknown") }
                NameChip(stringResource(R.string.loc_babynamescreen_kiz), state.gender == "female") { actions.gender("female") }
                NameChip(stringResource(R.string.loc_babynamescreen_erkek), state.gender == "male") { actions.gender("male") }
            }
            if (state.traits.isNotEmpty()) {
                ChipRow {
                    state.traits.forEach { trait ->
                        NameChip("${babyTraitEmoji(trait.key)} ${trait.name}", trait.key in state.selected) { actions.toggle(trait.key) }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChipRow(content: @Composable () -> Unit) {
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) { content() }
}

@Composable
private fun NameTab(label: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Text(
        label,
        style = CardTitle,
        color = if (selected) White else HomePrimary,
        textAlign = TextAlign.Center,
        modifier = modifier
            .clip(HomeSmallShape)
            .background(if (selected) HomePrimary else White)
            .selectable(selected, role = Role.Tab, onClick = onClick)
            .heightIn(min = 48.dp)
            .wrapContentHeight()
            .padding(horizontal = 8.dp),
    )
}

@Composable
private fun NameChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Text(
        label,
        style = BodySmall,
        maxLines = 1,
        color = if (selected) White else HomeText,
        modifier = Modifier
            .clip(HomeLargeShape)
            .background(if (selected) HomePrimary else White)
            .toggleable(selected, role = Role.Checkbox) { onClick() }
            .heightIn(min = 48.dp)
            .wrapContentHeight()
            .padding(horizontal = 16.dp),
    )
}

@Composable
private fun CurrentName(name: String) {
    Row(
        Modifier.fillMaxWidth().clip(HomeSmallShape).background(HomePrimary).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(Icons.Filled.Favorite, contentDescription = null, tint = White)
        Text(stringResource(R.string.world_names_chosen, name), style = CardTitle, color = White)
    }
}

@Composable
private fun OwnNameRow(name: String, enabled: Boolean, onChoose: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().homeSurface(HomeSmallShape).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(name, style = HomeSectionTitle, color = HomeText)
            Text(stringResource(R.string.names_own_note), style = BodySmall, color = HomeTextSecondary)
        }
        ChoosePill(enabled, onChoose)
    }
}

@Composable
private fun ChoosePill(enabled: Boolean, onClick: () -> Unit) {
    Text(
        stringResource(R.string.names_pick),
        style = CardTitle,
        color = HomePrimary,
        modifier = Modifier
            .clip(HomeLargeShape)
            .background(HomeSurfacePink)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .heightIn(min = 48.dp)
            .wrapContentHeight()
            .padding(horizontal = 18.dp),
    )
}

@Composable
private fun NameCard(card: BabyNameCard, state: BabyNameUi, actions: BabyNameActions, onSaved: (PregnancySnapshot) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .homeSurface(HomeSmallShape, elevation = 2.dp)
            .clickable(role = Role.Button) { actions.openDetail(card.id) }
            .padding(start = 16.dp, top = 8.dp, bottom = 8.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(vertical = 4.dp)) {
            Text(card.name, style = HomeSectionTitle, color = HomeText)
            val note = card.meaning ?: card.traitNames.joinToString(" · ")
            if (note.isNotBlank()) Text(note, style = BodySmall, color = HomeTextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        when {
            !state.favorites -> Heart(card) { actions.favorite(card.id, it) }
            card.name == state.currentName -> Icon(
                Icons.Filled.Check,
                contentDescription = stringResource(R.string.names_is_chosen),
                tint = HomePrimary,
                modifier = Modifier.padding(12.dp),
            )
            else -> ChoosePill(!state.saving) { actions.choose(card.name, onSaved) }
        }
    }
}

@Composable
private fun Heart(card: BabyNameCard, onChange: (Boolean) -> Unit) {
    IconToggleButton(card.favorited, onChange) {
        Icon(
            if (card.favorited) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
            contentDescription = stringResource(R.string.names_favorite_label, card.name),
            tint = HomePrimary,
        )
    }
}

@Composable
private fun ListEnd(state: BabyNameUi, offersOwn: Boolean, actions: BabyNameActions) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        val error = state.error
        when {
            error != null -> {
                Text(error, style = Body, color = ErrorRed, textAlign = TextAlign.Center)
                SecondaryButton(stringResource(R.string.common_retry), onClick = actions::retry)
            }
            state.loading || state.loadingMore -> CircularProgressIndicator(color = HomePrimary, modifier = Modifier.padding(16.dp))
            state.hasMore -> SecondaryButton(stringResource(R.string.more_names), onClick = actions::more)
            state.names.isEmpty() && state.favorites -> {
                Text(stringResource(R.string.names_favorites_empty), style = Body, color = HomeTextSecondary, textAlign = TextAlign.Center)
                SecondaryButton(stringResource(R.string.explore_names), onClick = { actions.showFavorites(false) })
            }
            state.names.isEmpty() && !offersOwn ->
                Text(stringResource(R.string.no_published_name_matches_choice), style = Body, color = HomeTextSecondary, textAlign = TextAlign.Center)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NameDetail(card: BabyNameCard, state: BabyNameUi, actions: BabyNameActions, onSaved: (PregnancySnapshot) -> Unit) {
    Column(Modifier.fillMaxSize()) {
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(
                Modifier.fillMaxWidth().homeSurface(HomeLargeShape).padding(horizontal = 16.dp, vertical = 40.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(card.name, style = Display, color = HomePrimary, textAlign = TextAlign.Center, modifier = Modifier.semantics { heading() })
                genderLabel(card.gender)?.let { Text(it, style = Body, color = HomeTextSecondary) }
            }
            card.meaning?.let { DetailCard(stringResource(R.string.names_meaning)) { Text(it, style = Body, color = HomeText) } }
            card.origin?.let { DetailCard(stringResource(R.string.names_origin)) { Text(it, style = Body, color = HomeText) } }
            if (card.traitNames.isNotEmpty()) {
                DetailCard(stringResource(R.string.names_evokes)) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        card.traitNames.forEach { trait ->
                            Box(Modifier.clip(HomeLargeShape).background(HomeSurfacePink).padding(horizontal = 14.dp, vertical = 8.dp)) {
                                Text(trait, style = BodySmall, color = HomeText)
                            }
                        }
                    }
                }
            }
        }
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            state.error?.let { Text(it, style = BodySmall, color = ErrorRed) }
            SecondaryButton(
                stringResource(if (card.favorited) R.string.names_favorite_remove else R.string.names_favorite_add),
                onClick = { actions.favorite(card.id, !card.favorited) },
            )
            val chosen = card.name == state.currentName
            PrimaryButton(
                stringResource(if (chosen) R.string.names_is_chosen else R.string.names_choose),
                enabled = !chosen && !state.saving,
                onClick = { actions.choose(card.name, onSaved) },
            )
        }
    }
}

@Composable
private fun DetailCard(title: String, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth().homeSurface(HomeSmallShape, elevation = 2.dp).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, style = CardTitle, color = HomeText, modifier = Modifier.semantics { heading() })
        content()
    }
}

@Composable
private fun genderLabel(gender: String?): String? = when (gender) {
    "female" -> stringResource(R.string.names_girl)
    "male" -> stringResource(R.string.names_boy)
    "unisex" -> stringResource(R.string.loc_babynamescreen_unisex)
    else -> null
}
