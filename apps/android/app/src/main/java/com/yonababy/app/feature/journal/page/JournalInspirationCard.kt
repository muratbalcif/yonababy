package com.yonababy.app.feature.journal.page

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.yonababy.app.R
import com.yonababy.app.feature.journal.model.JournalInspiration
import com.yonababy.app.feature.journal.model.JournalInspirationCategory
import com.yonababy.app.ui.*
import com.yonababy.core.designsystem.theme.Body
import com.yonababy.core.designsystem.theme.BodySmall
import com.yonababy.core.designsystem.theme.CardTitle

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun JournalInspirationCard(body: String, busy: Boolean, onBodyChange: (String) -> Unit) {
    var categoryKey by rememberSaveable { mutableStateOf(JournalInspirationCategory.LETTER.name) }
    var index by rememberSaveable { mutableStateOf(0) }
    var limitReached by rememberSaveable { mutableStateOf(false) }
    val category = JournalInspirationCategory.valueOf(categoryKey)
    val suggestion = JournalInspiration.suggestion(category, index)

    Surface(color = FuchsiaWash, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.journal_inspiration_title), style = CardTitle, color = TextPrimary,
                modifier = Modifier.semantics { heading() })
            Text(stringResource(R.string.journal_inspiration_hint), style = BodySmall, color = TextSecondary)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                JournalInspirationCategory.entries.forEach { option ->
                    val label = when (option) {
                        JournalInspirationCategory.LETTER -> R.string.journal_inspiration_letter
                        JournalInspirationCategory.FEELINGS -> R.string.journal_inspiration_feelings
                        JournalInspirationCategory.PHOTO -> R.string.journal_inspiration_photo
                    }
                    FilterChip(
                        selected = category == option,
                        enabled = !busy,
                        onClick = { categoryKey = option.name; index = 0; limitReached = false },
                        label = { Text(stringResource(label)) },
                        modifier = Modifier.heightIn(min = 48.dp),
                    )
                }
            }
            Text(suggestion, style = Body, color = TextPrimary)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(enabled = !busy, onClick = { index = (index + 1) % 15; limitReached = false }) {
                    Text(stringResource(R.string.journal_inspiration_next), color = DeepFuchsia)
                }
                TextButton(enabled = !busy, onClick = {
                    val combined = JournalInspiration.append(body, suggestion)
                    limitReached = combined == null
                    if (combined != null) onBodyChange(combined)
                }) {
                    Text(stringResource(R.string.journal_inspiration_insert), color = DeepFuchsia)
                }
            }
            if (limitReached) {
                Text(stringResource(R.string.journal_inspiration_limit), style = BodySmall, color = ErrorRed,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
            }
        }
    }
}
