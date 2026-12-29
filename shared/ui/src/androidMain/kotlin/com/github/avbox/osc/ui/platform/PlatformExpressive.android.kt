package com.github.avbox.osc.ui.platform

import com.github.avbox.osc.ui.components.couiCapsulePress
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import com.itos.coui.shape.CouiShape
import com.itos.coui.effect.couiButtonFeedback
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.progressSemantics
import androidx.compose.material3.ButtonColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.github.avbox.osc.ui.components.CouiLoadingIndicator
import com.itos.coui.theme.CouiTheme

@Composable
actual fun PlatformLoadingIndicator(modifier: Modifier) {
    CouiLoadingIndicator(modifier)
}

@Composable
actual fun PlatformLoadingIndicator(modifier: Modifier, color: Color, strokeWidth: Dp) {
    CouiLoadingIndicator(modifier, color = color, strokeWidth = strokeWidth)
}

@Composable
actual fun PlatformLinearProgress(modifier: Modifier) {
    // Search has no known total. COUI's seekable progress bar needs a fraction and API 33.
    val accent = CouiTheme.colorScheme.accent
    val position by rememberInfiniteTransition(label = "searchProgress").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1000), repeatMode = RepeatMode.Reverse),
        label = "searchProgressPosition",
    )
    Canvas(modifier.fillMaxWidth().height(3.dp).progressSemantics()) {
        val radius = CornerRadius(size.height / 2f)
        val width = size.width / 3f
        val fraction = if (layoutDirection == LayoutDirection.Rtl) 1f - position else position
        drawRoundRect(accent.copy(alpha = 0.16f), cornerRadius = radius)
        drawRoundRect(
            color = accent,
            topLeft = Offset((size.width - width) * fraction, 0f),
            size = Size(width, size.height),
            cornerRadius = radius,
        )
    }
}

@Composable
actual fun cookieCornerShape(): Shape = CouiShape(12.dp)

@Composable
actual fun appBadgeShape(): Shape = CouiShape(16.dp)

@Composable
actual fun PlatformMorphButton(
    onClick: () -> Unit,
    modifier: Modifier,
    contentPadding: PaddingValues,
    interactionSource: MutableInteractionSource?,
    colors: ButtonColors,
    content: @Composable RowScope.() -> Unit,
) {
    val source = interactionSource ?: remember { MutableInteractionSource() }
    CompositionLocalProvider(LocalContentColor provides colors.contentColor) {
        Row(
            modifier = modifier
                .defaultMinSize(minWidth = 48.dp, minHeight = 40.dp)
                .couiCapsulePress()
                .clip(CircleShape)
                .background(colors.containerColor)
                .couiButtonFeedback(interactionSource = source)
                .clickable(source, indication = null, role = Role.Button, onClick = onClick)
                .padding(contentPadding),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
    }
}

@Composable
internal actual fun PlatformPlayerLoading(modifier: Modifier) {
    CouiLoadingIndicator(modifier.size(36.dp), color = Color.White)
}

@Composable
internal actual fun PlatformPullLoading(modifier: Modifier, progress: Float) {
    Box(
        modifier = modifier.background(CouiTheme.colorScheme.surface, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        CouiLoadingIndicator(Modifier.size(26.dp), progress = progress)
    }
}
