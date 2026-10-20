package com.yonababy.app.feature.pregnancy.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.yonababy.app.R
import com.yonababy.app.feature.pregnancy.model.WeekFruit
import com.yonababy.app.ui.FuchsiaWash
import com.yonababy.app.ui.TextPrimary
import com.yonababy.app.ui.TextSecondary
import com.yonababy.core.designsystem.theme.BodySmall
import com.yonababy.core.designsystem.theme.CardTitle

@Composable
internal fun WeekFruitCard(fruit: WeekFruit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(FuchsiaWash)
            .semantics(mergeDescendants = true) {}.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Image(painterResource(fruitDrawable(fruit.assetName)), contentDescription = null, modifier = Modifier.size(88.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(stringResource(R.string.week_fruit_heading), style = BodySmall, color = TextSecondary)
                Text(fruit.name, style = CardTitle, color = TextPrimary)
                Text(stringResource(R.string.week_fruit_comparison), style = BodySmall, color = TextSecondary)
            }
        }
        Text(stringResource(R.string.week_fruit_disclaimer), style = BodySmall, color = TextSecondary)
    }
}

private fun fruitDrawable(assetName: String): Int = when (assetName) {
    "week_fruit_poppy_seed" -> R.drawable.week_fruit_poppy_seed
    "week_fruit_apple_seed" -> R.drawable.week_fruit_apple_seed
    "week_fruit_lentil" -> R.drawable.week_fruit_lentil
    "week_fruit_blueberry" -> R.drawable.week_fruit_blueberry
    "week_fruit_kidney_bean" -> R.drawable.week_fruit_kidney_bean
    "week_fruit_grape" -> R.drawable.week_fruit_grape
    "week_fruit_strawberry" -> R.drawable.week_fruit_strawberry
    "week_fruit_fig" -> R.drawable.week_fruit_fig
    "week_fruit_lime" -> R.drawable.week_fruit_lime
    "week_fruit_lemon" -> R.drawable.week_fruit_lemon
    "week_fruit_peach" -> R.drawable.week_fruit_peach
    "week_fruit_apple" -> R.drawable.week_fruit_apple
    "week_fruit_avocado" -> R.drawable.week_fruit_avocado
    "week_fruit_pomegranate" -> R.drawable.week_fruit_pomegranate
    "week_fruit_mango" -> R.drawable.week_fruit_mango
    "week_fruit_banana" -> R.drawable.week_fruit_banana
    "week_fruit_coconut" -> R.drawable.week_fruit_coconut
    "week_fruit_grapefruit" -> R.drawable.week_fruit_grapefruit
    "week_fruit_melon" -> R.drawable.week_fruit_melon
    "week_fruit_pineapple" -> R.drawable.week_fruit_pineapple
    "week_fruit_papaya" -> R.drawable.week_fruit_papaya
    "week_fruit_watermelon" -> R.drawable.week_fruit_watermelon
    else -> error("WeekFruit catalog contains an unbundled asset")
}
