package com.yonababy.app.feature.hospitalbag.page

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

@Composable
fun HospitalBagScreen(state: HospitalBagUi, actions: HospitalBagActions, onBack: () -> Unit, onOpenGuide: () -> Unit = {}) {
    val english = LocalConfiguration.current.locales[0].language == "en"
    val bag = state.bag
    var editor by remember { mutableStateOf<HospitalBagItem?>(null) }
    var adding by remember { mutableStateOf(false) }
    LazyColumn(
        Modifier.fillMaxSize().background(White).padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            TextButton(onClick = onBack, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.common_back), style = Body, color = TextPrimary)
            }
            Text(stringResource(R.string.hospital_bag_title), style = ScreenTitle, color = TextPrimary)
            TextButton(onClick = onOpenGuide, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.guide_birth_link), color = Fuchsia)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                BagTab(stringResource(R.string.hospital_bag_tab_mine), state.page == HospitalBagPage.Mine) { actions.selectPage(HospitalBagPage.Mine) }
                BagTab(stringResource(R.string.hospital_bag_tab_lists), state.page == HospitalBagPage.Lists) { actions.selectPage(HospitalBagPage.Lists) }
                BagTab(stringResource(R.string.hospital_bag_tab_guides), state.page == HospitalBagPage.Guides) { actions.selectPage(HospitalBagPage.Guides) }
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
        item {
            val packed = bag?.packedCount ?: 0
            val total = bag?.totalCount ?: 0
            Surface(shape = CardShape, color = SoftPink, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.hospital_bag_progress, packed, total), style = CardTitle, color = Fuchsia)
                    LinearProgressIndicator(
                        progress = { if (total == 0) 0f else packed.toFloat() / total.toFloat() },
                        modifier = Modifier.fillMaxWidth(),
                        color = Fuchsia,
                        trackColor = White,
                    )
                    Text(if (english) bag?.disclaimerEn.orEmpty() else bag?.disclaimerTr.orEmpty(), style = BodySmall, color = TextSecondary)
                }
            }
        }
        state.error?.let { message -> item { Text(message, style = Body, color = Color(0xFFB95768)) } }
        bag?.categories.orEmpty().forEach { category ->
            item {
                Text(if (english) category.nameEn else category.nameTr, style = CardTitle, color = TextPrimary)
                val note = if (english) category.descriptionEn else category.descriptionTr
                if (!note.isNullOrBlank()) Text(note, style = BodySmall, color = TextSecondary)
            }
            items(category.items, key = { it.key() }) { item ->
                BagRow(item, english, state.savingKey == item.key(), actions) { editor = item }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = { adding = true }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.hospital_bag_add), color = Fuchsia)
                }
                TextButton(onClick = { actions.askReset(true) }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.hospital_bag_reset), color = TextSecondary)
                }
            }
        }
    }
    editor?.let { item ->
        DetailDialog(item, english, { editor = null }) { quantity, note ->
            actions.saveDetails(item, quantity, note)
            editor = null
        }
    }
    if (adding) {
        AddDialog(bag?.categories.orEmpty().map { it.id to if (english) it.nameEn else it.nameTr }, { adding = false }) { categoryId, name, quantity ->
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
private fun BagRow(item: HospitalBagItem, english: Boolean, busy: Boolean, actions: HospitalBagActions, onEdit: () -> Unit) {
    val name = if (english) item.nameEn else item.nameTr
    val quantity = if (english) item.quantityLabelEn else item.quantityLabelTr
    val packed = item.status == "PACKED"
    Surface(shape = CardShape, color = if (packed) SoftPink else White, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = packed,
                    onCheckedChange = { if (!busy) actions.togglePacked(item) },
                    modifier = Modifier.semantics { contentDescription = name },
                )
                Column(Modifier.weight(1f)) {
                    Text(name, style = CardTitle, color = TextPrimary)
                    Text("$quantity · ${hospitalBagPriorityLabel(item.priority, english)}", style = BodySmall, color = TextSecondary)
                }
            }
            item.descriptionTr?.let { Text(if (english) item.descriptionEn ?: it else it, style = BodySmall, color = TextSecondary) }
            Text(hospitalBagStatusLabel(item.status, english), style = BodySmall, color = Fuchsia)
            Row {
                listOf("TO_BUY", "READY", "PACKED").forEach { status ->
                    TextButton(onClick = { if (!busy) actions.setStatus(item, status) }, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text(hospitalBagStatusLabel(status, english), color = if (item.status == status) Fuchsia else TextSecondary)
                    }
                }
            }
            item.note?.takeIf { it.isNotBlank() }?.let { Text(it, style = BodySmall, color = TextPrimary) }
            Row {
                TextButton(onClick = onEdit, enabled = !busy, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.hospital_bag_edit), color = Fuchsia)
                }
                TextButton(onClick = { actions.remove(item) }, enabled = !busy, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.hospital_bag_remove), color = TextSecondary)
                }
            }
        }
    }
}

@Composable
private fun DetailDialog(item: HospitalBagItem, english: Boolean, onClose: () -> Unit, onSave: (Int, String) -> Unit) {
    var quantity by remember(item.key()) { mutableStateOf(item.quantity.toString()) }
    var note by remember(item.key()) { mutableStateOf(item.note.orEmpty()) }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(if (english) item.nameEn else item.nameTr) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(quantity, { quantity = it.filter(Char::isDigit).take(2) }, label = { Text(stringResource(R.string.hospital_bag_quantity)) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                OutlinedTextField(note, { note = it.take(500) }, label = { Text(stringResource(R.string.hospital_bag_note)) })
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
                        Text(if (id == categoryId) "• $label" else label, color = if (id == categoryId) Fuchsia else TextSecondary)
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
