package com.yonababy.app.feature.pregnancy.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yonababy.core.designsystem.color.ClayWash
import com.yonababy.core.designsystem.color.Ink
import com.yonababy.core.designsystem.color.MutedInk
import com.yonababy.core.designsystem.component.QuietLink
import com.yonababy.app.feature.pregnancy.model.PregnancyArticleUi
import com.yonababy.app.feature.pregnancy.model.PregnancySizeUi
import com.yonababy.app.feature.pregnancy.model.PregnancyUiEffect

@Composable
fun BabySizeCard(size: PregnancySizeUi) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = ClayWash,
        modifier = Modifier.fillMaxWidth().semantics { contentDescription = size.accessibilityLabel },
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Bebeğin boyutu", color = Ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Text(size.comparisonLine, color = Ink, fontSize = 16.sp, lineHeight = 24.sp)
            Text(size.fallbackLine, color = MutedInk, fontSize = 16.sp, lineHeight = 24.sp)
            Text(size.lengthLine, color = Ink, fontSize = 16.sp)
            Text(size.measurementLine, color = MutedInk, fontSize = 16.sp, lineHeight = 24.sp)
            size.weightLine?.let { Text(it, color = Ink, fontSize = 16.sp) }
            Text(size.disclaimer, color = MutedInk, fontSize = 14.sp, lineHeight = 20.sp)
            Text(size.sourceLine, color = MutedInk, fontSize = 14.sp)
        }
    }
}

@Composable
fun BabyArticle(article: PregnancyArticleUi, onEffect: (PregnancyUiEffect) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Bebeğin gelişimi", color = Ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        Text(article.babyDevelopment, color = MutedInk, fontSize = 16.sp, lineHeight = 24.sp)
        Text("Anne adayındaki olası değişimler", color = Ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        Text(article.motherChanges, color = MutedInk, fontSize = 16.sp, lineHeight = 24.sp)
        if (article.notes.isNotBlank()) {
            Text("Bilgilendirici not", color = Ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Text(article.notes, color = MutedInk, fontSize = 16.sp, lineHeight = 24.sp)
        }
        Text(
            "Gelişim kişiden kişiye değişebilir. Bu not teşhis veya tedavi önerisi değildir.",
            color = MutedInk,
            fontSize = 14.sp,
            lineHeight = 20.sp,
        )
        Text("Kaynaklar", color = Ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        article.sources.forEach { source ->
            val url = source.url
            if (url != null && (url.startsWith("https://") || url.startsWith("http://"))) {
                QuietLink(source.label) { onEffect(PregnancyUiEffect.OpenSource(url)) }
            } else {
                Text(source.label, color = MutedInk, fontSize = 16.sp)
            }
        }
    }
}
