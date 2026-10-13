package com.yonababy.app.feature.forum.page

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.yonababy.app.R
import com.yonababy.app.feature.forum.model.ForumPrompt
import com.yonababy.app.feature.forum.state.ForumUi
import com.yonababy.core.designsystem.theme.BodySmall
import com.yonababy.core.designsystem.theme.CardTitle
import com.yonababy.app.ui.DeepFuchsia
import com.yonababy.app.ui.Fuchsia
import com.yonababy.app.ui.FuchsiaWash
import com.yonababy.app.ui.PrimaryButton
import com.yonababy.app.ui.TextPrimary
import com.yonababy.app.ui.TextSecondary
import com.yonababy.app.ui.White

@Composable
fun ForumPromptSection(state: ForumUi, onOpen: (ForumPrompt) -> Unit) {
    if (state.prompts.isEmpty() && state.dailyPrompt == null && state.promptsError == null) return
    Column(Modifier.padding(bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        state.dailyPrompt?.let { daily ->
            Surface(shape = RoundedCornerShape(20.dp), color = White, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Outlined.Info, contentDescription = null, tint = Fuchsia)
                        Text(stringResource(R.string.forum_daily_question), style = CardTitle, color = DeepFuchsia)
                    }
                    Text(daily.question, style = CardTitle, color = TextPrimary)
                    PrimaryButton(stringResource(R.string.forum_open_with_question), onClick = { onOpen(daily) })
                }
            }
        }
        if (state.promptsError != null && state.prompts.isEmpty()) {
            Text(state.promptsError, style = BodySmall, color = TextSecondary)
        }
        if (state.prompts.isNotEmpty()) {
            Text(stringResource(R.string.forum_ready_questions), style = CardTitle, color = TextPrimary)
            val categories = state.prompts.map { it.categoryId to it.categoryName }.distinctBy { it.first }
            var selected by rememberSaveable { mutableStateOf(categories.firstOrNull()?.first) }
            val current = selected?.takeIf { id -> categories.any { it.first == id } } ?: categories.firstOrNull()?.first
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                categories.forEach { (id, name) ->
                    val active = id == current
                    Surface(
                        onClick = { selected = id },
                        shape = RoundedCornerShape(20.dp),
                        color = if (active) Fuchsia else FuchsiaWash,
                    ) {
                        Text(
                            name.ifBlank { stringResource(R.string.forum_ready_questions) },
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            color = if (active) White else DeepFuchsia,
                        )
                    }
                }
            }
            state.prompts.filter { it.categoryId == current }.forEach { prompt ->
                Surface(onClick = { onOpen(prompt) }, shape = RoundedCornerShape(16.dp), color = White, modifier = Modifier.fillMaxWidth()) {
                    Text(prompt.question, modifier = Modifier.padding(14.dp), style = BodySmall, color = TextPrimary)
                }
            }
        }
    }
}
