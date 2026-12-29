package com.github.avbox.osc.ui.components

import androidx.compose.ui.graphics.lerp
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import com.itos.coui.button.CouiButtonDefaults
import com.itos.coui.button.CouiButtonStyle
import com.itos.coui.effect.couiButtonFeedback
import com.itos.coui.motion.couiPressMotion
import com.itos.coui.motion.rememberCouiPressMotion
import com.itos.coui.theme.CouiTheme
import com.itos.coui.theme.LocalCouiContentColor
import com.itos.coui.theme.LocalCouiTextStyle

@Composable
fun CouiCapsuleButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    dark: Boolean = CouiTheme.isDark,
    style: CouiButtonStyle = CouiButtonStyle.Secondary,
    contentPadding: PaddingValues = CouiButtonDefaults.contentPadding,
    content: @Composable RowScope.() -> Unit,
) {
    val colors = when (style) {
        CouiButtonStyle.Primary -> CouiButtonDefaults.primaryColors(dark)
        CouiButtonStyle.Secondary -> CouiButtonDefaults.secondaryColors(dark)
        CouiButtonStyle.Transparent -> CouiButtonDefaults.transparentColors(dark)
    }
    val interaction = remember { MutableInteractionSource() }
    val enabledProgress = selectionProgress(enabled)
    CompositionLocalProvider(
        LocalCouiContentColor provides lerp(colors.disabledContent, colors.content, enabledProgress),
        LocalCouiTextStyle provides CouiButtonDefaults.textStyle(),
    ) {
        Row(
            modifier = modifier
                .defaultMinSize(minWidth = CouiButtonDefaults.minHeight, minHeight = CouiButtonDefaults.minHeight)
                .couiCapsulePress(enabled)
                .clip(CircleShape)
                .background(lerp(colors.disabledSurface, colors.surface, enabledProgress))
                .couiButtonFeedback(dark, interaction, enabled)
                .clickable(interaction, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
                .padding(contentPadding),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
    }
}

// Let horizontal lists take over a drag without leaving the pill pressed.
@Composable
fun Modifier.couiCapsulePress(enabled: Boolean = true): Modifier {
    val press = rememberCouiPressMotion()
    return graphicsLayer {
        scaleX = press.scale.value
        scaleY = press.scale.value
    }.couiPressMotion(press, enabled, cancelOnConsumedMove = true)
}
