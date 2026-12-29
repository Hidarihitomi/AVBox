package com.github.avbox.osc.ui.platform

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import com.github.avbox.osc.ui.components.PressMorphButtonShapes

@Composable
actual fun PlatformLoadingIndicator(modifier: Modifier) {
    ContainedLoadingIndicator(modifier)
}

@Composable
actual fun PlatformLoadingIndicator(modifier: Modifier, color: Color, strokeWidth: Dp) {
    CircularProgressIndicator(modifier = modifier, color = color, strokeWidth = strokeWidth)
}

@Composable
actual fun PlatformLinearProgress(modifier: Modifier) {
    LinearWavyProgressIndicator(modifier)
}

@Composable
actual fun cookieCornerShape(): Shape = MaterialShapes.Cookie7Sided.toShape()

@Composable
actual fun appBadgeShape(): Shape = MaterialShapes.Cookie12Sided.toShape()

@Composable
actual fun PlatformMorphButton(
    onClick: () -> Unit,
    modifier: Modifier,
    contentPadding: PaddingValues,
    interactionSource: MutableInteractionSource?,
    colors: ButtonColors,
    content: @Composable RowScope.() -> Unit,
) {
    Button(
        onClick = onClick,
        modifier = modifier,
        shapes = PressMorphButtonShapes,
        contentPadding = contentPadding,
        interactionSource = interactionSource,
        colors = colors,
        content = content,
    )
}

@Composable
internal actual fun PlatformPlayerLoading(modifier: Modifier) {
    ContainedLoadingIndicator(
        modifier = modifier,
        containerColor = Color.White.copy(alpha = 0.2f),
        indicatorColor = Color.White,
    )
}

@Composable
internal actual fun PlatformPullLoading(modifier: Modifier, progress: Float) {
    ContainedLoadingIndicator(progress = { progress }, modifier = modifier)
}
