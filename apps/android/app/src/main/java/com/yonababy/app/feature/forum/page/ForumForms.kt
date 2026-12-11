package com.yonababy.app.feature.forum.page

import com.yonababy.core.watchface.localization.localized

import androidx.compose.ui.res.stringResource
import com.yonababy.app.R
import com.yonababy.core.designsystem.theme.HeroTitle
import com.yonababy.core.designsystem.theme.ScreenTitle
import com.yonababy.core.designsystem.theme.BodyLarge
import com.yonababy.core.designsystem.theme.Body
import com.yonababy.core.designsystem.theme.BodySmall

import com.yonababy.app.feature.forum.model.ForumCategory
import com.yonababy.app.feature.forum.model.matchingForumCategories
import com.yonababy.app.feature.forum.presentation.ForumActions

import com.yonababy.app.feature.forum.state.ForumUi

import com.yonababy.app.ui.*

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private const val categorySearchFrom = 8

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ForumComposePage(state: ForumUi, model: ForumActions, onBack: () -> Unit) {
    val copyCommonCancel = stringResource(R.string.common_cancel)
    val copyTitle1 = stringResource(R.string.title)
    val copyTopicTitle2 = stringResource(R.string.topic_title)
    val copyContent3 = stringResource(R.string.content)
    val copyTellHere4 = stringResource(R.string.tell_here)
    val editing = state.editingTopic
    val current = state.topic
    val draft = state.promptDraft
    var categoryId by rememberSaveable(current?.id, editing, draft?.id) {
        mutableStateOf(when {
            editing -> current?.categoryId
            draft != null -> draft.categoryId
            else -> state.categoryId
        })
    }
    var title by rememberSaveable(current?.id, editing, draft?.id) {
        mutableStateOf(when {
            editing -> current?.title.orEmpty()
            draft != null -> draft.question
            else -> ""
        })
    }
    var body by rememberSaveable(current?.id, editing, draft?.id) { mutableStateOf(if (editing) current?.body.orEmpty() else "") }
    var sheet by rememberSaveable { mutableStateOf(false) }
    val selected = state.categories.firstOrNull { it.id == categoryId }
    val focus = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    KeyboardForm(
        modifier = Modifier.background(com.yonababy.core.designsystem.color.HomeBackground),
        contentPadding = PaddingValues(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        QuietLink(copyCommonCancel, onClick = onBack)
        Text(
            if (editing) localized("loc_forumforms_konuyu_duzenle") else stringResource(R.string.forum_compose_title),
            style = com.yonababy.core.designsystem.theme.HomeGreeting,
            color = com.yonababy.core.designsystem.color.HomeText,
        )
        if (!editing) {
            Text(stringResource(R.string.forum_compose_subtitle), style = BodySmall, color = MutedInk)
        }
        if (!editing) {
            CategoryField(selected, state.categories.isEmpty() && state.loading) {
                focus.clearFocus(force = true)
                keyboard?.hide()
                sheet = true
            }
            state.fields.category?.let { Text(it, style = BodySmall, color = ErrorRed) }
            CategoryCatalogNote(state, model::loadHome)
        }
        OutlinedTextField(
            value = title,
            onValueChange = { if (it.length <= 120) title = it },
            modifier = Modifier.fillMaxWidth().aboveKeyboard(),
            shape = RoundedCornerShape(20.dp),
            label = { Text(copyTitle1) },
            placeholder = { Text(copyTopicTitle2) },
            supportingText = { Text(stringResource(R.string.loc_forumforms_120, title.length)) },
            singleLine = true,
        )
        state.fields.title?.let { Text(it, style = BodySmall, color = ErrorRed) }
        OutlinedTextField(
            value = body,
            onValueChange = { if (it.length <= 4000) body = it },
            modifier = Modifier.fillMaxWidth().aboveKeyboard(),
            shape = RoundedCornerShape(20.dp),
            label = { Text(copyContent3) },
            placeholder = { Text(copyTellHere4) },
            supportingText = { Text(stringResource(R.string.loc_forumforms_4000, body.length)) },
            minLines = 5,
        )
        state.fields.body?.let { Text(it, style = BodySmall, color = ErrorRed) }
        Text(stringResource(R.string.forum_home_notice), style = BodySmall, color = MutedInk)
        Notice(state.notice)
        state.error?.takeIf { state.categories.isNotEmpty() || editing }?.let { Text(it, style = BodyLarge, color = ErrorRed) }
        CommunityGradientButton(
            when {
                state.busy && editing -> localized("loc_forumforms_kaydediliyor")
                state.busy -> localized("loc_forumforms_olusturuluyor")
                editing -> localized("common_save")
                else -> localized("loc_forumforms_konuyu_olustur")
            },
            enabled = !state.busy,
            onClick = { model.publish(categoryId, title, body) },
        )
    }
    if (sheet && !editing) {
        ModalBottomSheet(
            onDismissRequest = { sheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        ) {
            CategorySheet(state.categories, categoryId, state.loading, state.error, model::loadHome) {
                categoryId = it
                sheet = false
            }
        }
    }
}

@Composable
private fun CategoryField(selected: ForumCategory?, loading: Boolean, onOpen: () -> Unit) {
    val label = when {
        selected != null -> localized("loc_forumforms_kategori_kategoriyi_degistirmek_icin_dokunun", selected.name)
        loading -> localized("loc_forumforms_kategori_yukleniyor")
        else -> localized("loc_forumforms_kategori_secin")
    }
    Surface(
        onClick = onOpen,
        shape = RoundedCornerShape(16.dp),
        color = White,
        modifier = Modifier.fillMaxWidth().semantics {
            role = Role.Button
            contentDescription = label
        },
    ) {
        Row(
            Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(stringResource(R.string.category), style = BodySmall, color = MutedInk)
                Text(
                    selected?.name ?: if (loading) localized("common_loading_ellipsis") else localized("loc_forumforms_kategori_secin"), style = BodyLarge,
                    color = Ink,
                )
                selected?.description?.takeIf { it.isNotBlank() }?.let {
                    Text(it, style = BodySmall, color = MutedInk)
                }
            }
            if (selected == null) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MutedInk)
            } else {
                Icon(Icons.Filled.Check, contentDescription = stringResource(R.string.selected), tint = Clay)
            }
        }
    }
}

@Composable
private fun CategoryCatalogNote(state: ForumUi, onRetry: () -> Unit) {
    if (state.categories.isNotEmpty()) return
    if (state.loading) return
    if (state.error != null) {
        Text(stringResource(R.string.categories_could_not_loaded), style = BodySmall, color = ErrorRed)
        SecondaryButton(stringResource(R.string.common_retry_label), onClick = onRetry)
    } else {
        Text(stringResource(R.string.no_categories_yet), style = BodySmall, color = MutedInk)
    }
}

@Composable
private fun CategorySheet(
    categories: List<ForumCategory>,
    selectedId: String?,
    loading: Boolean,
    error: String?,
    onRetry: () -> Unit,
    onSelect: (String) -> Unit,
) {
    val copySelected = stringResource(R.string.selected)
    var query by rememberSaveable { mutableStateOf("") }
    val shown = matchingForumCategories(categories, query)
    Column(
        Modifier
            .fillMaxWidth()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(stringResource(R.string.choose_category), style = ScreenTitle, color = Ink)
        if (categories.size >= categorySearchFrom) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth().aboveKeyboard(),
                label = { Text(stringResource(R.string.search_categories)) },
                singleLine = true,
            )
        }
        when {
            categories.isEmpty() && loading -> Text(stringResource(R.string.common_loading_ellipsis), style = Body, color = MutedInk)
            categories.isEmpty() && error != null -> {
                Text(stringResource(R.string.categories_could_not_loaded), style = Body, color = ErrorRed)
                SecondaryButton(stringResource(R.string.common_retry_label), onClick = onRetry)
            }
            categories.isEmpty() -> Text(stringResource(R.string.no_categories_yet), style = Body, color = MutedInk)
            shown.isEmpty() -> Text(stringResource(R.string.category_not_found), style = Body, color = MutedInk)
            else -> shown.forEach { category ->
                val chosen = category.id == selectedId
                Surface(
                    onClick = { onSelect(category.id) },
                    shape = RoundedCornerShape(16.dp),
                    color = if (chosen) ClayWash else White,
                    modifier = Modifier.fillMaxWidth().semantics {
                        role = Role.Button
                        contentDescription = category.name + if (chosen) localized("loc_forumforms_secili") else ""
                    },
                ) {
                    Row(
                        Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(category.name, style = BodyLarge, color = Ink)
                            category.description?.takeIf { it.isNotBlank() }?.let {
                                Text(it, style = BodySmall, color = MutedInk)
                            }
                        }
                        if (chosen) Icon(Icons.Filled.Check, contentDescription = copySelected, tint = Clay)
                    }
                }
            }
        }
    }
}

@Composable
fun ForumNicknamePage(state: ForumUi, model: ForumActions, onBack: () -> Unit) {
    var nickname by rememberSaveable { mutableStateOf(state.nickname.orEmpty()) }
    Column(
        Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        QuietLink(stringResource(R.string.common_cancel), onClick = onBack)
        Text(stringResource(R.string.forum_nickname), style = HeroTitle, color = Ink)
        Text(stringResource(R.string.nickname_24_characters_starts_letter_then), style = Body, color = MutedInk)
        state.nickname?.let { Text(stringResource(R.string.loc_forumforms_su_anki_rumuzun, it), style = Body, color = Ink) }
        OutlinedTextField(
            value = nickname,
            onValueChange = { if (it.length <= 24) nickname = it },
            modifier = Modifier.fillMaxWidth().aboveKeyboard(),
            label = { Text(stringResource(R.string.loc_forumforms_rumuz)) },
        )
        state.fields.nickname?.let { Text(it, style = BodySmall, color = ErrorRed) }
        state.error?.let { Text(it, style = BodyLarge, color = ErrorRed) }
        PrimaryButton(stringResource(R.string.common_save), enabled = !state.busy, onClick = { model.saveNickname(nickname) })
    }
}
