package com.yonababy.app.ui

import androidx.compose.runtime.Composable
import com.yonababy.core.designsystem.component.PrimaryButton as DesignPrimaryButton
import com.yonababy.core.designsystem.component.QuietLink as DesignQuietLink
import com.yonababy.core.designsystem.component.SecondaryButton as DesignSecondaryButton
import com.yonababy.core.designsystem.theme.YonababyTheme as DesignYonababyTheme

@Composable
fun YonababyTheme(content: @Composable () -> Unit) = DesignYonababyTheme(content)

@Composable
fun PrimaryButton(label: String, enabled: Boolean = true, onClick: () -> Unit) =
    DesignPrimaryButton(label, enabled, onClick)

@Composable
fun SecondaryButton(label: String, enabled: Boolean = true, onClick: () -> Unit) =
    DesignSecondaryButton(label, enabled, onClick)

@Composable
fun QuietLink(label: String, enabled: Boolean = true, onClick: () -> Unit) =
    DesignQuietLink(label, enabled, onClick)
