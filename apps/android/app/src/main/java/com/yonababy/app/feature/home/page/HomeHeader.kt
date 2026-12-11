package com.yonababy.app.feature.home.page

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.yonababy.app.R
import com.yonababy.core.designsystem.color.HomePrimaryDark
import com.yonababy.core.designsystem.color.HomeSecondary
import com.yonababy.core.designsystem.color.HomeText
import com.yonababy.core.designsystem.color.HomeTextSecondary
import com.yonababy.core.designsystem.color.White
import com.yonababy.core.designsystem.theme.BodySmall
import com.yonababy.core.designsystem.theme.HomeBrand
import com.yonababy.core.designsystem.theme.HomeGreeting

@Composable
fun HomeHeader(unread: Int, onNotifications: () -> Unit, onProfile: () -> Unit) {
    val first = stringResource(R.string.home_brand_first)
    val second = stringResource(R.string.home_brand_second)
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Row(
            Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Image(painterResource(R.drawable.ic_home_brand), contentDescription = null, modifier = Modifier.size(34.dp))
            Text(
                buildAnnotatedString {
                    withStyle(SpanStyle(color = HomePrimaryDark)) { append(first) }
                    withStyle(SpanStyle(color = HomeSecondary)) { append(second) }
                },
                style = HomeBrand,
            )
        }
        HeaderButton(
            Icons.Outlined.Notifications,
            if (unread > 0) stringResource(R.string.home_unread, unread) else stringResource(R.string.notifications),
            unread > 0,
            onNotifications,
        )
        HeaderButton(Icons.Outlined.Person, stringResource(R.string.home_profile), false, onProfile)
    }
}

@Composable
private fun HeaderButton(icon: ImageVector, label: String, dot: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.size(40.dp).homeSurface(CircleShape, elevation = 3.dp), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = HomeText, modifier = Modifier.size(22.dp))
        }
        AnimatedVisibility(
            dot,
            Modifier.align(Alignment.TopEnd).padding(top = 5.dp, end = 5.dp),
            enter = fadeIn(tween(200)) + scaleIn(tween(200)),
            exit = fadeOut(tween(200)) + scaleOut(tween(200)),
        ) {
            Box(Modifier.size(11.dp).clip(CircleShape).background(White).padding(1.5.dp).clip(CircleShape).background(HomeSecondary))
        }
    }
}

@Composable
fun PersonalizedGreeting(hello: String) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(hello, style = HomeGreeting, color = HomeText, modifier = Modifier.semantics { heading() })
        Text(stringResource(R.string.home_companion), style = BodySmall, color = HomeTextSecondary)
    }
}
