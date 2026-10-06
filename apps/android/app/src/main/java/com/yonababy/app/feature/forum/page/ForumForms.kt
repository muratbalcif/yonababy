package com.yonababy.app.feature.forum.page

import com.yonababy.app.feature.forum.viewmodel.ForumViewModel

import com.yonababy.app.feature.forum.state.ForumUi

import com.yonababy.app.ui.*

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun ForumComposePage(state: ForumUi, model: ForumViewModel, onBack: () -> Unit) {
    val editing = state.editingTopic
    val current = state.topic
    var categoryId by rememberSaveable(current?.id, editing) { mutableStateOf(if (editing) current?.categoryId else state.categoryId) }
    var title by rememberSaveable(current?.id, editing) { mutableStateOf(if (editing) current?.title.orEmpty() else "") }
    var body by rememberSaveable(current?.id, editing) { mutableStateOf(if (editing) current?.body.orEmpty() else "") }
    Column(
        Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        QuietLink("Vazgeç", onClick = onBack)
        Text(if (editing) "Konuyu düzenle" else "Yeni konu", color = Ink, fontSize = 28.sp, fontWeight = FontWeight.SemiBold)
        if (!editing) {
            Text("Kategori", color = Ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            state.categories.forEach { category ->
                Surface(
                    onClick = { categoryId = category.id },
                    shape = RoundedCornerShape(16.dp),
                    color = if (categoryId == category.id) ClayWash else Color.White,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(category.name, color = Ink, fontSize = 16.sp, modifier = Modifier.padding(14.dp))
                }
            }
            state.fields.category?.let { Text(it, color = ErrorRed, fontSize = 14.sp) }
        }
        OutlinedTextField(
            value = title,
            onValueChange = { if (it.length <= 120) title = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Başlık") },
            supportingText = { Text("${title.length}/120") },
        )
        state.fields.title?.let { Text(it, color = ErrorRed, fontSize = 14.sp) }
        OutlinedTextField(
            value = body,
            onValueChange = { if (it.length <= 4000) body = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Konu") },
            supportingText = { Text("${body.length}/4000") },
            minLines = 5,
        )
        state.fields.body?.let { Text(it, color = ErrorRed, fontSize = 14.sp) }
        Notice(state.notice)
        state.error?.let { Text(it, color = ErrorRed, fontSize = 16.sp) }
        PrimaryButton(if (editing) "Kaydet" else "Yayınla", enabled = !state.busy, onClick = { model.publish(categoryId, title, body) })
    }
}

@Composable
fun ForumNicknamePage(state: ForumUi, model: ForumViewModel, onBack: () -> Unit) {
    var nickname by rememberSaveable { mutableStateOf(state.nickname.orEmpty()) }
    Column(
        Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        QuietLink("Vazgeç", onClick = onBack)
        Text("Forum rumuzu", color = Ink, fontSize = 28.sp, fontWeight = FontWeight.SemiBold)
        Text("Rumuz 3 ile 24 karakterdir. Harf ile başlar; ardından harf ve rakam gelebilir. Görünen adın rumuz olarak kullanılmaz.", color = MutedInk, fontSize = 15.sp, lineHeight = 22.sp)
        state.nickname?.let { Text("Şu anki rumuzun: $it", color = Ink, fontSize = 15.sp) }
        OutlinedTextField(
            value = nickname,
            onValueChange = { if (it.length <= 24) nickname = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Rumuz") },
        )
        state.fields.nickname?.let { Text(it, color = ErrorRed, fontSize = 14.sp) }
        state.error?.let { Text(it, color = ErrorRed, fontSize = 16.sp) }
        PrimaryButton("Kaydet", enabled = !state.busy, onClick = { model.saveNickname(nickname) })
    }
}
