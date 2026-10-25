package com.yonababy.app.feature.hospitalbag.page

import com.yonababy.core.watchface.localization.localized

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextDecoration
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.yonababy.app.R
import com.yonababy.app.feature.hospitalbag.model.HospitalBagItem
import com.yonababy.app.feature.hospitalbag.model.hospitalBagPriorityLabel
import com.yonababy.app.feature.hospitalbag.model.hospitalBagStatusLabel
import com.yonababy.app.feature.hospitalbag.model.key
import com.yonababy.app.feature.hospitalbag.presentation.HospitalBagActions
import com.yonababy.app.feature.hospitalbag.state.HospitalBagPage
import com.yonababy.app.feature.hospitalbag.state.HospitalBagUi
import com.yonababy.core.designsystem.color.Fuchsia
import com.yonababy.core.designsystem.color.TextPrimary
import com.yonababy.core.designsystem.color.TextSecondary
import com.yonababy.core.designsystem.color.White
import com.yonababy.core.designsystem.theme.Body
import com.yonababy.core.designsystem.theme.BodySmall
import com.yonababy.core.designsystem.theme.CardTitle
import com.yonababy.core.designsystem.theme.ScreenTitle

private val SoftPink = Color(0xFFFAF1F6)
private val CardShape = RoundedCornerShape(22.dp)

private enum class BagFilter { ALL, MISSING, PACKED }

@Composable
fun HospitalBagScreen(
    state: HospitalBagUi,
    actions: HospitalBagActions,
    onBack: () -> Unit,
    onOpenGuide: () -> Unit = {},
) {
    val english = LocalConfiguration.current.locales[0].language == "en"
    val bag = state.bag
    var editor by remember { mutableStateOf<HospitalBagItem?>(null) }
    var adding by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(BagFilter.ALL) }
    var collapsed by remember { mutableStateOf(setOf<String>()) }
    val normalizedQuery = query.trim()
    val categories = bag?.categories.orEmpty()
    val packed = bag?.packedCount ?: 0
    val total = bag?.totalCount ?: 0

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(White),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "header") {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = onBack, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.common_back), color = TextPrimary)
                }
                Text(stringResource(R.string.hospital_bag_title), style = ScreenTitle, color = TextPrimary)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    BagTab(stringResource(R.string.hospital_bag_tab_mine), state.page == HospitalBagPage.Mine) {
                        actions.selectPage(HospitalBagPage.Mine)
                    }
                    BagTab(stringResource(R.string.hospital_bag_tab_lists), state.page == HospitalBagPage.Lists) {
                        actions.selectPage(HospitalBagPage.Lists)
                    }
                    BagTab(stringResource(R.string.hospital_bag_tab_guides), state.page == HospitalBagPage.Guides) {
                        actions.selectPage(HospitalBagPage.Guides)
                    }
                }
            }
        }
        if (state.page == HospitalBagPage.Lists) {
            hospitalBagLists(state, actions, english)
            return@LazyColumn
        }
        if (state.page == HospitalBagPage.Guides) {
            hospitalBagGuides(state, english)
            return@LazyColumn
        }
        item(key = "progress") {
            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Text(stringResource(R.string.hospital_bag_subtitle), style = BodySmall, color = TextSecondary)
                Text(stringResource(R.string.hospital_bag_progress, packed, total), style = CardTitle, color = Fuchsia)
                LinearProgressIndicator(
                    progress = { if (total <= 0) 0f else (packed.toFloat() / total).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(6.dp),
                    color = Fuchsia,
                    trackColor = SoftPink,
                )
            }
        }
        item(key = "search") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text(stringResource(R.string.hospital_bag_search_hint), style = BodySmall) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f),
                    )
                    Button(
                        onClick = { adding = true },
                        enabled = categories.isNotEmpty(),
                        modifier = Modifier.heightIn(min = 52.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Fuchsia),
                    ) {
                        Text(stringResource(R.string.hospital_bag_add_short), color = White)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BagFilter.entries.forEach { option ->
                        val label = when (option) {
                            BagFilter.ALL -> stringResource(R.string.hospital_bag_filter_all)
                            BagFilter.MISSING -> stringResource(R.string.hospital_bag_filter_missing)
                            BagFilter.PACKED -> stringResource(R.string.hospital_bag_filter_packed)
                        }
                        FilterChip(
                            selected = filter == option,
                            onClick = { filter = option },
                            label = { Text(label, style = BodySmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Fuchsia,
                                selectedLabelColor = White,
                                containerColor = SoftPink,
                                labelColor = Fuchsia,
                            ),
                            border = null,
                        )
                    }
                }
            }
        }
        state.error?.let { message -> item(key = "error") { Text(message, style = Body, color = Color(0xFFB95768)) } }
        if (state.loading && bag == null) {
            item(key = "loading") { Text(stringResource(R.string.hospital_bag_loading), style = Body, color = TextSecondary) }
        }
        var visibleCount = 0
        categories.forEach { category ->
            val matching = category.items.filter { product ->
                val name = if (english) product.nameEn else product.nameTr
                val matchesSearch = normalizedQuery.isBlank() ||
                    name.contains(normalizedQuery, ignoreCase = true) ||
                    (if (english) category.nameEn else category.nameTr).contains(normalizedQuery, ignoreCase = true)
                val matchesStatus = when (filter) {
                    BagFilter.ALL -> true
                    BagFilter.MISSING -> product.status != "PACKED"
                    BagFilter.PACKED -> product.status == "PACKED"
                }
                matchesSearch && matchesStatus
            }
            if (matching.isNotEmpty()) {
                visibleCount += matching.size
                val isCollapsed = category.id in collapsed
                item(key = "category_${category.id}") {
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable {
                            collapsed = if (isCollapsed) collapsed - category.id else collapsed + category.id
                        }.heightIn(min = 48.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(if (english) category.nameEn else category.nameTr, style = CardTitle, color = TextPrimary, modifier = Modifier.weight(1f))
                        val categoryPacked = category.items.count { it.status == "PACKED" }
                        Text(stringResource(R.string.loc_hospitalbagscreen_, categoryPacked, category.items.size), style = BodySmall, color = Fuchsia)
                        Spacer(Modifier.width(10.dp))
                        Text(if (isCollapsed) localized("loc_hospitalbagscreen__2") else localized("loc_hospitalbagscreen__3"), style = CardTitle, color = TextSecondary)
                    }
                }
                if (!isCollapsed) {
                    items(matching, key = { "bag_${it.key()}" }) { product ->
                        BagRow(
                            item = product,
                            english = english,
                            busy = state.savingKey == product.key(),
                            actions = actions,
                            onEdit = { editor = product },
                        )
                    }
                }
            }
        }
        if (visibleCount == 0 && !state.loading) {
            item(key = "empty") {
                Text(
                    stringResource(if (query.isNotBlank() || filter != BagFilter.ALL) R.string.hospital_bag_no_matches else R.string.hospital_bag_empty),
                    style = BodySmall, color = TextSecondary, modifier = Modifier.padding(vertical = 24.dp),
                )
            }
        }
        item(key = "footer") {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                val disclaimer = if (english) bag?.disclaimerEn else bag?.disclaimerTr
                if (!disclaimer.isNullOrBlank()) {
                    Text(disclaimer, style = BodySmall, color = TextSecondary, modifier = Modifier.padding(top = 12.dp))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { actions.askReset(true) }, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text(stringResource(R.string.hospital_bag_reset), color = TextSecondary)
                    }
                    TextButton(onClick = onOpenGuide, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text(stringResource(R.string.guide_birth_link), color = Fuchsia)
                    }
                }
            }
        }
    }
    editor?.let { product ->
        DetailDialog(
            item = product,
            english = english,
            onClose = { editor = null },
            onSave = { quantity, note ->
                actions.saveDetails(product, quantity, note)
                editor = null
            },
            onStatus = { status ->
                actions.setStatus(product, status)
                editor = null
            },
            onRemove = {
                actions.remove(product)
                editor = null
            },
        )
    }
    if (adding) {
        AddDialog(categories.map { it.id to if (english) it.nameEn else it.nameTr }, { adding = false }) { categoryId, name, quantity ->
            actions.addCustom(categoryId, name, quantity)
            adding = false
        }
    }
    if (state.confirmReset) {
        AlertDialog(
            onDismissRequest = { actions.askReset(false) },
            title = { Text(stringResource(R.string.hospital_bag_reset)) },
            text = { Text(stringResource(R.string.hospital_bag_reset_body)) },
            confirmButton = { TextButton(onClick = actions::reset) { Text(stringResource(R.string.hospital_bag_reset)) } },
            dismissButton = { TextButton(onClick = { actions.askReset(false) }) { Text(stringResource(R.string.common_back)) } },
        )
    }
}

@Composable
private fun BagTab(label: String, selected: Boolean, onClick: () -> Unit) {
    TextButton(onClick = onClick, modifier = Modifier.heightIn(min = 48.dp)) {
        Text(label, style = BodySmall, color = if (selected) Fuchsia else TextSecondary)
    }
}

@Composable
private fun BagRow(
    item: HospitalBagItem,
    english: Boolean,
    busy: Boolean,
    actions: HospitalBagActions,
    onEdit: () -> Unit,
) {
    val name = if (english) item.nameEn else item.nameTr
    val quantity = if (english) item.quantityLabelEn else item.quantityLabelTr
    val packed = item.status == "PACKED"
    Column {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Checkbox(
                checked = packed,
                onCheckedChange = { if (!busy) actions.togglePacked(item) },
                enabled = !busy,
                colors = CheckboxDefaults.colors(checkedColor = Fuchsia, uncheckedColor = TextSecondary),
                modifier = Modifier.semantics { contentDescription = name },
            )
            Column(
                modifier = Modifier.weight(1f).clickable(enabled = !busy, onClick = onEdit).padding(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    name,
                    style = Body,
                    color = if (packed) TextSecondary else TextPrimary,
                    textDecoration = if (packed) TextDecoration.LineThrough else TextDecoration.None,
                )
                Text(
                    localized("hospital_bag_quantity_priority", quantity, hospitalBagPriorityLabel(item.priority, english)) +
                        if (item.status == "READY" || item.status == "TO_BUY") localized("loc_hospitalbagscreen__4", hospitalBagStatusLabel(item.status, english)) else "",
                    style = BodySmall, color = TextSecondary,
                    maxLines = 2, overflow = TextOverflow.Ellipsis,
                )
            }
            TextButton(onClick = onEdit, enabled = !busy, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.loc_hospitalbagscreen__5), style = CardTitle, color = TextSecondary)
            }
        }
        HorizontalDivider(color = Color(0xFFF0E6EC), thickness = 1.dp)
    }
}

@Composable
private fun DetailDialog(item: HospitalBagItem, english: Boolean, onClose: () -> Unit, onSave: (Int, String) -> Unit, onStatus: (String) -> Unit, onRemove: () -> Unit) {
    var quantity by remember(item.key()) { mutableStateOf(item.quantity.toString()) }
    var note by remember(item.key()) { mutableStateOf(item.note.orEmpty()) }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(if (english) item.nameEn else item.nameTr) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(quantity, { quantity = it.filter(Char::isDigit).take(2) }, label = { Text(stringResource(R.string.hospital_bag_quantity)) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                OutlinedTextField(note, { note = it.take(500) }, label = { Text(stringResource(R.string.hospital_bag_note)) })
                Text(stringResource(R.string.hospital_bag_status), style = BodySmall, color = TextSecondary)
                listOf("TO_BUY", "READY", "PACKED").forEach { status ->
                    TextButton(onClick = { onStatus(status) }, modifier = Modifier.fillMaxWidth()) {
                        Text(hospitalBagStatusLabel(status, english), color = if (item.status == status) Fuchsia else TextSecondary)
                    }
                }
                TextButton(onClick = onRemove) { Text(stringResource(R.string.hospital_bag_remove), color = TextSecondary) }
            }
        },
        confirmButton = { TextButton(onClick = { onSave(quantity.toIntOrNull() ?: 0, note) }) { Text(stringResource(R.string.common_save)) } },
        dismissButton = { TextButton(onClick = onClose) { Text(stringResource(R.string.common_back)) } },
    )
}

@Composable
private fun AddDialog(categories: List<Pair<String, String>>, onClose: () -> Unit, onSave: (String, String, Int) -> Unit) {
    var name by remember { mutableStateOf("") }
    var quantity by remember { mutableStateOf("1") }
    var categoryId by remember { mutableStateOf(categories.firstOrNull()?.first.orEmpty()) }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(stringResource(R.string.hospital_bag_add)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                categories.forEach { (id, label) ->
                    TextButton(onClick = { categoryId = id }) {
                        Text(if (id == categoryId) localized("loc_hospitalbagscreen__6", label) else label, color = if (id == categoryId) Fuchsia else TextSecondary)
                    }
                }
                OutlinedTextField(name, { name = it.take(80) }, label = { Text(stringResource(R.string.hospital_bag_name)) })
                OutlinedTextField(quantity, { quantity = it.filter(Char::isDigit).take(2) }, label = { Text(stringResource(R.string.hospital_bag_quantity)) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            }
        },
        confirmButton = {
            TextButton(onClick = { if (name.isNotBlank() && categoryId.isNotBlank()) onSave(categoryId, name, quantity.toIntOrNull() ?: 1) }) {
                Text(stringResource(R.string.common_save))
            }
        },
        dismissButton = { TextButton(onClick = onClose) { Text(stringResource(R.string.common_back)) } },
    )
}
