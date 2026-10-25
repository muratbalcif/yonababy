package com.yonababy.app.feature.hospitalbag.page


import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.yonababy.app.R
import com.yonababy.app.feature.hospitalbag.model.HospitalBagGuide
import com.yonababy.app.feature.hospitalbag.model.HospitalBagList
import com.yonababy.app.feature.hospitalbag.model.HospitalBagListDetail
import com.yonababy.app.feature.hospitalbag.model.hospitalBagPriorityLabel
import com.yonababy.app.feature.hospitalbag.presentation.HospitalBagActions
import com.yonababy.app.feature.hospitalbag.state.HospitalBagUi
import com.yonababy.core.designsystem.color.Fuchsia
import com.yonababy.core.designsystem.color.TextPrimary
import com.yonababy.core.designsystem.color.TextSecondary
import com.yonababy.core.designsystem.color.White
import com.yonababy.core.designsystem.theme.Body
import com.yonababy.core.designsystem.theme.BodySmall
import com.yonababy.core.designsystem.theme.CardTitle

private val SoftPink = Color(0xFFFAF1F6)
private val CardShape = RoundedCornerShape(16.dp)

fun LazyListScope.hospitalBagLists(state: HospitalBagUi, actions: HospitalBagActions, english: Boolean) {
    state.notice?.let { message -> item { Text(message, style = BodySmall, color = Fuchsia) } }
    state.listsError?.let { message -> item { Text(message, style = Body, color = Color(0xFFB95768)) } }
    val detail = state.openList
    if (detail != null) {
        item { ListDetail(detail, english, state.savingKey == detail.code, actions) }
        return
    }
    if (state.loading && state.lists.isEmpty()) {
        item { Text(stringResource(R.string.hospital_bag_loading), style = Body, color = TextSecondary) }
        return
    }
    if (!state.loading && state.lists.isEmpty() && state.listsError == null) {
        item { Text(stringResource(R.string.hospital_bag_lists_empty), style = Body, color = TextSecondary) }
        return
    }
    items(state.lists, key = { it.code }) { list ->
        ListCard(list, english, state.savingKey == list.code, actions)
    }
}

fun LazyListScope.hospitalBagGuides(state: HospitalBagUi, english: Boolean) {
    state.guidesError?.let { message -> item { Text(message, style = Body, color = Color(0xFFB95768)) } }
    if (state.loading && state.guides.isEmpty()) {
        item { Text(stringResource(R.string.hospital_bag_loading), style = Body, color = TextSecondary) }
        return
    }
    if (!state.loading && state.guides.isEmpty() && state.guidesError == null) {
        item { Text(stringResource(R.string.hospital_bag_guides_empty), style = Body, color = TextSecondary) }
        return
    }
    items(state.guides, key = { it.code }) { guide ->
        GuideCard(guide, english)
    }
}

@Composable
private fun ListCard(list: HospitalBagList, english: Boolean, busy: Boolean, actions: HospitalBagActions) {
    Surface(shape = CardShape, color = SoftPink, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(if (english) list.titleEn else list.titleTr, style = CardTitle, color = TextPrimary)
            val note = if (english) list.descriptionEn else list.descriptionTr
            if (!note.isNullOrBlank()) Text(note, style = BodySmall, color = TextSecondary)
            Text(stringResource(R.string.hospital_bag_item_count, list.itemCount), style = BodySmall, color = TextSecondary)
            Row {
                TextButton(onClick = { actions.openList(list.code) }, enabled = !busy, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.hospital_bag_preview), color = Fuchsia)
                }
                TextButton(onClick = { actions.applyList(list.code, null) }, enabled = !busy, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.hospital_bag_add_pack), color = Fuchsia)
                }
            }
        }
    }
}

@Composable
private fun ListDetail(detail: HospitalBagListDetail, english: Boolean, busy: Boolean, actions: HospitalBagActions) {
    var selected by remember(detail.code) { mutableStateOf(detail.items.map { it.id }.toSet()) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        TextButton(onClick = actions::closeList, modifier = Modifier.heightIn(min = 48.dp)) {
            Text(stringResource(R.string.common_back), color = TextPrimary)
        }
        Text(if (english) detail.titleEn else detail.titleTr, style = CardTitle, color = TextPrimary)
        detail.items.forEach { item ->
            Surface(shape = CardShape, color = White, modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(12.dp)) {
                    Checkbox(checked = selected.contains(item.id), onCheckedChange = { checked ->
                        selected = if (checked) selected + item.id else selected - item.id
                    })
                    Column(Modifier.weight(1f)) {
                        Text(if (english) item.nameEn else item.nameTr, style = Body, color = TextPrimary)
                        val quantity = if (english) item.quantityLabelEn else item.quantityLabelTr
                        Text(stringResource(R.string.loc_hospitalbaglibrary_, quantity, hospitalBagPriorityLabel(item.priority, english)), style = BodySmall, color = TextSecondary)
                        val note = if (english) item.descriptionEn else item.descriptionTr
                        if (!note.isNullOrBlank()) Text(note, style = BodySmall, color = TextSecondary)
                    }
                }
            }
        }
        TextButton(
            onClick = { actions.applyList(detail.code, selected.toList()) },
            enabled = !busy && selected.isNotEmpty(),
            modifier = Modifier.heightIn(min = 48.dp),
        ) {
            Text(stringResource(R.string.hospital_bag_add_selected), color = Fuchsia)
        }
    }
}

@Composable
private fun GuideCard(guide: HospitalBagGuide, english: Boolean) {
    Surface(shape = CardShape, color = SoftPink, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(if (english) guide.titleEn else guide.titleTr, style = CardTitle, color = TextPrimary)
            Text(if (english) guide.bodyEn else guide.bodyTr, style = Body, color = TextSecondary)
        }
    }
}
