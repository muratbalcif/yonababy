package com.yonababy.app.feature.pregnancy.components

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yonababy.app.R
import com.yonababy.app.feature.home.page.homeSurface
import com.yonababy.app.feature.pregnancy.model.WeekTopic
import com.yonababy.app.feature.pregnancy.model.WeekTopicItem
import com.yonababy.app.feature.pregnancy.model.weekTopicItems
import com.yonababy.app.feature.pregnancy.state.PregnancyArticleUi
import com.yonababy.core.designsystem.color.HomeAmber
import com.yonababy.core.designsystem.color.HomeBag
import com.yonababy.core.designsystem.color.HomeCalendar
import com.yonababy.core.designsystem.color.HomeCream
import com.yonababy.core.designsystem.color.HomeHealth
import com.yonababy.core.designsystem.color.HomeOrange
import com.yonababy.core.designsystem.color.HomePeach
import com.yonababy.core.designsystem.color.HomePrimary
import com.yonababy.core.designsystem.color.HomeSpirit
import com.yonababy.core.designsystem.color.HomeSurfaceBlue
import com.yonababy.core.designsystem.color.HomeSurfaceGreen
import com.yonababy.core.designsystem.color.HomeSurfaceLavender
import com.yonababy.core.designsystem.color.HomeSurfacePink
import com.yonababy.core.designsystem.color.HomeText
import com.yonababy.core.designsystem.color.HomeTextSecondary
import com.yonababy.core.designsystem.theme.BodySmall
import com.yonababy.core.designsystem.theme.CardTitle
import com.yonababy.core.designsystem.theme.HomeLabel
import com.yonababy.core.designsystem.theme.HomeSectionTitle

private const val FIRST_ROWS = 4

@Composable
internal fun WeeklyDevelopmentSection(mother: Boolean, article: PregnancyArticleUi?, summary: String?) {
    val text = if (mother) article?.motherChanges else article?.babyDevelopment
    val items = remember(text, mother) { weekTopicItems(text.orEmpty(), if (mother) WeekTopic.mother else WeekTopic.baby) }
    var all by remember(text) { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            stringResource(if (mother) R.string.week_mother_heading else R.string.week_baby_heading),
            style = HomeSectionTitle, color = HomeText, modifier = Modifier.semantics { heading() },
        )
        if (items.isEmpty()) {
            Text(
                stringResource(if (mother) R.string.there_no_note_mother_week else R.string.there_no_note_baby_week),
                style = BodySmall, color = HomeTextSecondary,
            )
            return
        }
        if (!mother && !summary.isNullOrBlank()) Text(summary, style = BodySmall, color = HomeTextSecondary)
        Column(Modifier.fillMaxWidth().homeSurface(CardShape).padding(vertical = 4.dp).animateContentSize(tween(200))) {
            (if (all) items else items.take(FIRST_ROWS)).forEach { DevelopmentInfoItem(it) }
            if (items.size > FIRST_ROWS) {
                Box(Modifier.padding(horizontal = 16.dp)) {
                    LinkText(stringResource(if (all) R.string.common_show_less else R.string.week_read_more)) { all = !all }
                }
            }
        }
        Text(stringResource(R.string.development_differs_person_person_note_not), style = HomeLabel, color = HomeTextSecondary)
    }
}

/** Uzun metin üç satırda kısalır; satıra dokununca tamamı açılır. */
@Composable
private fun DevelopmentInfoItem(item: WeekTopicItem) {
    val art = topicArt(item.topic)
    var open by remember(item) { mutableStateOf(false) }
    var long by remember(item) { mutableStateOf(false) }
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(enabled = long || open, role = Role.Button) { open = !open }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(44.dp).clip(CircleShape).background(art.wash), contentAlignment = Alignment.Center) {
            Icon(painterResource(art.icon), contentDescription = null, tint = art.tint, modifier = Modifier.size(24.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(stringResource(art.title), style = CardTitle, color = HomeText)
            Text(
                item.text, style = BodySmall, color = HomeTextSecondary,
                maxLines = if (open) Int.MAX_VALUE else 3, overflow = TextOverflow.Ellipsis,
                onTextLayout = { if (it.hasVisualOverflow) long = true },
            )
        }
        if (long || open) {
            Icon(Icons.Outlined.KeyboardArrowDown, contentDescription = null, tint = HomePrimary, modifier = Modifier.align(Alignment.CenterVertically).rotate(if (open) 180f else 0f))
        }
    }
}

/** Yönetim panelindeki "Ek açıklamalar" alanı. Öneri olduğu bilinmediği için not olarak adlandırılır. */
@Composable
internal fun WeeklyTipCard(text: String) {
    var open by remember(text) { mutableStateOf(false) }
    var long by remember(text) { mutableStateOf(false) }
    Row(
        Modifier.fillMaxWidth().homeSurface(CardShape, HomeCream, 3.dp).padding(16.dp).animateContentSize(tween(200)),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(painterResource(R.drawable.ic_week_bulb), contentDescription = null, tint = HomeAmber, modifier = Modifier.size(28.dp))
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.week_tip_title), style = CardTitle, color = HomeText)
            Text(
                text, style = BodySmall, color = HomeTextSecondary,
                maxLines = if (open) Int.MAX_VALUE else 3, overflow = TextOverflow.Ellipsis,
                onTextLayout = { if (it.hasVisualOverflow) long = true },
            )
            if (long || open) LinkText(stringResource(if (open) R.string.common_show_less else R.string.week_read_more)) { open = !open }
        }
    }
}

private class TopicArt(val title: Int, val icon: Int, val tint: Color, val wash: Color)

private fun topicArt(topic: WeekTopic) = when (topic) {
    WeekTopic.Brain -> TopicArt(R.string.topic_brain, R.drawable.ic_week_brain, HomeCalendar, HomeSurfaceLavender)
    WeekTopic.Heart -> TopicArt(R.string.topic_heart, R.drawable.ic_week_heart, HomeHealth, HomeSurfacePink)
    WeekTopic.Bones -> TopicArt(R.string.topic_bones, R.drawable.ic_week_bone, HomeBag, HomeSurfaceBlue)
    WeekTopic.Face -> TopicArt(R.string.topic_face, R.drawable.ic_week_face, HomePrimary, HomeSurfacePink)
    WeekTopic.Senses -> TopicArt(R.string.topic_senses, R.drawable.ic_week_senses, HomeSpirit, HomeSurfaceGreen)
    WeekTopic.Movement -> TopicArt(R.string.topic_movement, R.drawable.ic_week_movement, HomeOrange, HomePeach)
    WeekTopic.Growth -> TopicArt(R.string.topic_growth, R.drawable.ic_sparkle, HomePrimary, HomeSurfaceLavender)
    WeekTopic.Attention -> TopicArt(R.string.topic_attention, R.drawable.ic_week_alert, HomeAmber, HomeCream)
    WeekTopic.Nutrition -> TopicArt(R.string.topic_nutrition, R.drawable.ic_week_food, HomeSpirit, HomeSurfaceGreen)
    WeekTopic.Care -> TopicArt(R.string.topic_care, R.drawable.ic_week_moon, HomeCalendar, HomeSurfaceLavender)
    WeekTopic.Symptoms -> TopicArt(R.string.topic_symptoms, R.drawable.ic_week_movement, HomeOrange, HomePeach)
    WeekTopic.Body -> TopicArt(R.string.topic_body, R.drawable.ic_home_mother, HomeHealth, HomeSurfacePink)
}
