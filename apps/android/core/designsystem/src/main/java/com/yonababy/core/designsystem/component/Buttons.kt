package com.yonababy.core.designsystem.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.yonababy.core.designsystem.color.AccentLight
import com.yonababy.core.designsystem.color.Border
import com.yonababy.core.designsystem.color.DeepFuchsia
import com.yonababy.core.designsystem.color.DisabledBackground
import com.yonababy.core.designsystem.color.Fuchsia
import com.yonababy.core.designsystem.color.FuchsiaWash
import com.yonababy.core.designsystem.color.TextSecondary
import com.yonababy.core.designsystem.color.White
import com.yonababy.core.designsystem.theme.ButtonShape
import com.yonababy.core.designsystem.theme.PrimaryButtonLabel
import com.yonababy.core.designsystem.theme.QuietLinkLabel
import com.yonababy.core.designsystem.theme.SecondaryButtonLabel

@Composable
fun PrimaryButton(label: String, enabled: Boolean = true, onClick: () -> Unit) {
    val press = remember { MutableInteractionSource() }
    val pressed by press.collectIsPressedAsState()
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
        shape = ButtonShape,
        interactionSource = press,
        colors = ButtonDefaults.buttonColors(
            containerColor = if (pressed) DeepFuchsia else Fuchsia,
            contentColor = White,
            disabledContainerColor = DisabledBackground,
            disabledContentColor = White,
        ),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
    ) {
        Text(
            text = label,
            style = PrimaryButtonLabel,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun SecondaryButton(label: String, enabled: Boolean = true, onClick: () -> Unit) {
    val press = remember { MutableInteractionSource() }
    val pressed by press.collectIsPressedAsState()
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
        shape = ButtonShape,
        interactionSource = press,
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = if (pressed) AccentLight else FuchsiaWash,
            contentColor = DeepFuchsia,
            disabledContainerColor = White,
            disabledContentColor = TextSecondary,
        ),
        border = BorderStroke(width = 1.dp, color = Border),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
    ) {
        Text(
            text = label,
            style = SecondaryButtonLabel,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun QuietLink(label: String, enabled: Boolean = true, onClick: () -> Unit) {
    TextButton(
        onClick = onClick,
        enabled = enabled,
        colors = ButtonDefaults.textButtonColors(
            contentColor = DeepFuchsia,
            disabledContentColor = TextSecondary,
        ),
    ) {
        Text(text = label, style = QuietLinkLabel)
    }
}
