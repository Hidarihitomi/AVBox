package com.github.avbox.osc.ui.platform

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp

@Composable
expect fun PlatformLoadingIndicator(modifier: Modifier = Modifier)

@Composable
expect fun PlatformLoadingIndicator(modifier: Modifier, color: Color, strokeWidth: Dp)

@Composable
expect fun PlatformLinearProgress(modifier: Modifier = Modifier)

@Composable
expect fun cookieCornerShape(): Shape

@Composable
expect fun appBadgeShape(): Shape

@Composable
expect fun PlatformMorphButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    interactionSource: MutableInteractionSource? = null,
    colors: ButtonColors = ButtonDefaults.buttonColors(),
    content: @Composable RowScope.() -> Unit,
)

@Composable
internal expect fun PlatformPlayerLoading(modifier: Modifier)

@Composable
internal expect fun PlatformPullLoading(modifier: Modifier, progress: Float)
