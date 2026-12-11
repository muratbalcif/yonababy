package com.yonababy.app.feature.forum.page

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.dp
import com.yonababy.app.feature.forum.model.CommunityArt
import com.yonababy.core.designsystem.color.HomeBaby
import com.yonababy.core.designsystem.color.HomeBirth
import com.yonababy.core.designsystem.color.HomeCalendar
import com.yonababy.core.designsystem.color.HomeFabEnd
import com.yonababy.core.designsystem.color.HomeHealth
import com.yonababy.core.designsystem.color.HomeNutrition
import com.yonababy.core.designsystem.color.HomePrimary
import com.yonababy.core.designsystem.color.HomeSecondary
import com.yonababy.core.designsystem.color.HomeSpiritSoft
import com.yonababy.core.designsystem.color.HomeSurfaceBlueSoft
import com.yonababy.core.designsystem.color.HomeSurfaceGreenSoft
import com.yonababy.core.designsystem.color.HomeSurfaceLavender
import com.yonababy.core.designsystem.color.HomeSurfacePeach
import com.yonababy.core.designsystem.color.HomeSurfacePink
import com.yonababy.core.designsystem.color.HomeSurfaceSpirit
import com.yonababy.core.designsystem.color.White

@Composable
internal fun CommunityIllustration(art: CommunityArt, modifier: Modifier = Modifier) {
    Canvas(modifier.size(84.dp)) {
        when (art) {
            CommunityArt.Weeks -> weeks()
            CommunityArt.Symptoms -> symptoms()
            CommunityArt.Nutrition -> nutrition()
            CommunityArt.Birth -> birthBag()
            CommunityArt.Baby -> babyCare()
            CommunityArt.Spirit -> spiritBook()
            CommunityArt.Chat -> chatBubbles()
        }
    }
}

@Composable
internal fun CommunityGathering(modifier: Modifier = Modifier) {
    Canvas(modifier.size(width = 220.dp, height = 120.dp)) {
        fun figure(x: Float, body: Color, scarf: Boolean) {
            val ground = size.height * 0.92f
            drawRoundRect(body, Offset(x, size.height * 0.42f), Size(size.width * 0.28f, size.height * 0.5f), CornerRadius(40f, 40f))
            drawCircle(Color(0xFFF3D2C4), size.minDimension * 0.11f, Offset(x + size.width * 0.14f, size.height * 0.34f))
            if (scarf) {
                drawArc(body.copy(alpha = 0.95f), 200f, 140f, false, Offset(x + size.width * 0.04f, size.height * 0.2f), Size(size.width * 0.2f, size.height * 0.22f))
            } else {
                drawArc(Color(0xFF4A3428), 200f, 140f, false, Offset(x + size.width * 0.05f, size.height * 0.2f), Size(size.width * 0.18f, size.height * 0.18f))
            }
            drawCircle(HomeSecondary.copy(alpha = 0.35f), 8f, Offset(x + size.width * 0.26f, ground - 8f))
        }
        drawCircle(HomeSurfacePink, size.minDimension * 0.22f, Offset(size.width * 0.2f, size.height * 0.7f))
        drawCircle(HomeSurfaceLavender, size.minDimension * 0.16f, Offset(size.width * 0.78f, size.height * 0.55f))
        figure(size.width * 0.02f, HomeFabEnd, scarf = true)
        figure(size.width * 0.34f, HomeSecondary, scarf = false)
        figure(size.width * 0.64f, HomePrimary.copy(alpha = 0.75f), scarf = true)
        heart(Offset(size.width * 0.48f, size.height * 0.16f), 10f, HomeSecondary)
    }
}

private fun DrawScope.weeks() {
    leaf(Offset(size.width * 0.78f, size.height * 0.28f), HomeNutrition)
    drawRoundRect(White, Offset(size.width * 0.12f, size.height * 0.22f), Size(size.width * 0.62f, size.height * 0.62f), CornerRadius(18f, 18f))
    drawRect(HomeCalendar, Offset(size.width * 0.12f, size.height * 0.22f), Size(size.width * 0.62f, size.height * 0.16f))
    drawCircle(HomeCalendar, 5f, Offset(size.width * 0.32f, size.height * 0.55f))
    drawCircle(HomeSurfaceLavender, 5f, Offset(size.width * 0.46f, size.height * 0.55f))
    drawCircle(HomeCalendar.copy(alpha = 0.45f), 5f, Offset(size.width * 0.6f, size.height * 0.55f))
    leaf(Offset(size.width * 0.16f, size.height * 0.78f), HomeNutrition.copy(alpha = 0.8f))
}

private fun DrawScope.symptoms() {
    drawCircle(HomeSurfacePink, size.minDimension * 0.42f, center)
    heart(Offset(center.x, center.y + 6f), size.minDimension * 0.22f, HomeHealth)
    leaf(Offset(size.width * 0.78f, size.height * 0.3f), HomeNutrition)
}

private fun DrawScope.nutrition() {
    drawRoundRect(White, Offset(size.width * 0.34f, size.height * 0.28f), Size(size.width * 0.28f, size.height * 0.48f), CornerRadius(16f, 16f))
    drawRoundRect(HomeNutrition, Offset(size.width * 0.4f, size.height * 0.18f), Size(size.width * 0.16f, size.height * 0.14f), CornerRadius(8f, 8f))
    drawCircle(HomeNutrition, size.minDimension * 0.12f, Offset(size.width * 0.48f, size.height * 0.52f))
    leaf(Offset(size.width * 0.72f, size.height * 0.62f), HomeNutrition)
    drawCircle(Color(0xFFF2C14E), size.minDimension * 0.1f, Offset(size.width * 0.22f, size.height * 0.7f))
}

private fun DrawScope.birthBag() {
    drawRoundRect(HomeSurfaceBlueSoft, Offset(size.width * 0.22f, size.height * 0.32f), Size(size.width * 0.56f, size.height * 0.46f), CornerRadius(18f, 18f))
    drawArc(HomeBirth, 200f, 140f, false, Offset(size.width * 0.34f, size.height * 0.12f), Size(size.width * 0.32f, size.height * 0.28f))
    heart(Offset(size.width * 0.5f, size.height * 0.56f), 12f, HomeBirth)
}

private fun DrawScope.babyCare() {
    drawRoundRect(White, Offset(size.width * 0.38f, size.height * 0.22f), Size(size.width * 0.22f, size.height * 0.42f), CornerRadius(20f, 20f))
    drawCircle(HomeBaby, 7f, Offset(size.width * 0.49f, size.height * 0.34f))
    drawCircle(HomeSurfacePeach, size.minDimension * 0.16f, Offset(size.width * 0.28f, size.height * 0.7f))
    heart(Offset(size.width * 0.74f, size.height * 0.66f), 12f, HomeBaby)
}

private fun DrawScope.spiritBook() {
    drawRoundRect(White, Offset(size.width * 0.18f, size.height * 0.28f), Size(size.width * 0.3f, size.height * 0.42f), CornerRadius(8f, 8f))
    drawRoundRect(HomeSurfaceSpirit, Offset(size.width * 0.46f, size.height * 0.28f), Size(size.width * 0.3f, size.height * 0.42f), CornerRadius(8f, 8f))
    leaf(Offset(size.width * 0.7f, size.height * 0.22f), HomeNutrition)
    heart(Offset(size.width * 0.58f, size.height * 0.48f), 8f, HomeSpiritSoft)
}

private fun DrawScope.chatBubbles() {
    drawRoundRect(White, Offset(size.width * 0.08f, size.height * 0.22f), Size(size.width * 0.5f, size.height * 0.32f), CornerRadius(18f, 18f))
    drawRoundRect(HomeSurfacePink, Offset(size.width * 0.36f, size.height * 0.46f), Size(size.width * 0.52f, size.height * 0.3f), CornerRadius(18f, 18f))
    heart(Offset(size.width * 0.78f, size.height * 0.28f), 8f, HomeSecondary)
}

private fun DrawScope.leaf(at: Offset, color: Color) {
    val path = Path().apply {
        moveTo(at.x, at.y + 18f)
        quadraticTo(at.x + 22f, at.y - 8f, at.x + 4f, at.y - 16f)
        quadraticTo(at.x - 8f, at.y + 4f, at.x, at.y + 18f)
        close()
    }
    drawPath(path, color.copy(alpha = 0.85f))
}

private fun DrawScope.heart(at: Offset, radius: Float, color: Color) {
    val path = Path().apply {
        moveTo(at.x, at.y + radius)
        cubicTo(at.x - radius * 1.7f, at.y - radius * 0.2f, at.x - radius * 0.6f, at.y - radius * 1.4f, at.x, at.y - radius * 0.4f)
        cubicTo(at.x + radius * 0.6f, at.y - radius * 1.4f, at.x + radius * 1.7f, at.y - radius * 0.2f, at.x, at.y + radius)
        close()
    }
    drawPath(path, color)
}
