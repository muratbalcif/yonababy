package com.yonababy.app.feature.dhikr.page

import com.yonababy.core.watchface.localization.localized

import androidx.compose.ui.res.stringResource
import com.yonababy.app.R
import com.yonababy.core.designsystem.theme.ScreenTitle
import com.yonababy.core.designsystem.theme.BodyLarge
import com.yonababy.core.designsystem.theme.BodySmall

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yonababy.app.feature.dhikr.model.CustomDhikr
import com.yonababy.app.feature.dhikr.model.dhikrTargets
import com.yonababy.app.ui.aboveKeyboard
import com.yonababy.app.ui.DeepFuchsia
import com.yonababy.app.ui.Error
import com.yonababy.app.ui.Page
import com.yonababy.app.ui.PrimaryButton
import com.yonababy.app.ui.TextPrimary
import com.yonababy.app.ui.TextSecondary

@Composable
internal fun DhikrCustomForm(
    editing: CustomDhikr?,
    onCancel: () -> Unit,
    onSave: (String, Int) -> String?,
) {
    val copyDhikrName = stringResource(R.string.dhikr_name)
    val copySaveDhikr1 = stringResource(R.string.save_dhikr)
    var name by rememberSaveable(editing?.id) { mutableStateOf(editing?.name.orEmpty()) }
    var target by rememberSaveable(editing?.id) { mutableIntStateOf(editing?.defaultTarget ?: 33) }
    var error by rememberSaveable(editing?.id) { mutableStateOf("") }
    fun submit() {
        error = onSave(name, target).orEmpty()
    }
    Column(
        Modifier
            .fillMaxWidth()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .background(Page)
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            if (editing == null) localized("loc_dhikrcustomform_kendi_zikrini_ekle") else localized("loc_dhikrcustomform_kendi_zikrini_duzenle"), style = ScreenTitle,
            color = TextPrimary,
        )
        OutlinedTextField(
            value = name,
            onValueChange = {
                name = it
                error = ""
            },
            modifier = Modifier.fillMaxWidth().aboveKeyboard().semantics { contentDescription = copyDhikrName },
            label = { Text(stringResource(R.string.dhikr_name)) },
            placeholder = { Text(stringResource(R.string.example_hasbunallah)) },
            singleLine = true,
            isError = error.isNotBlank(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { submit() }),
        )
        if (error.isNotBlank()) {
            Text(error, style = BodySmall, color = Error)
        }
        Text(stringResource(R.string.loc_dhikrcustomform_hedef), style = BodyLarge, color = TextPrimary)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            dhikrTargets.forEach { value ->
                val chosen = value == target
                TextButton(onClick = { target = value }) {
                    Text(if (chosen) localized("loc_dhikrcustomform_", value) else localized("loc_hometoday__2", value), color = if (chosen) DeepFuchsia else TextSecondary)
                }
            }
        }
        Box(Modifier.semantics(mergeDescendants = true) { contentDescription = copySaveDhikr1 }) {
            PrimaryButton(stringResource(R.string.common_save)) { submit() }
        }
        TextButton(onClick = onCancel) { Text(stringResource(R.string.common_cancel)) }
    }
}
