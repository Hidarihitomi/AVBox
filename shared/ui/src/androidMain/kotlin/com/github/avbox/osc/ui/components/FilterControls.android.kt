package com.github.avbox.osc.ui.components

import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.Shape
import androidx.compose.foundation.shape.CircleShape
import com.itos.coui.radiobutton.RadioButton
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.itos.coui.button.CouiButtonStyle
import com.itos.coui.effect.couiButtonFeedback
import com.itos.coui.theme.CouiTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import com.github.avbox.osc.ui.theme.ThemeAccent

@Composable
internal actual fun PlatformFilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    cornerRadius: Dp,
    modifier: Modifier,
    accent: ThemeAccent?,
) {
    val colors = CouiTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val progress = selectionProgress(selected)
    val background = lerp(colors.onSurface.copy(alpha = 0.07f), accent?.color ?: colors.accent, progress)
    val foreground = lerp(colors.onSurface, accent?.contentColor ?: colors.onAccent, progress)
    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 44.dp)
            .couiCapsulePress()
            .toggleable(selected, interaction, indication = null, role = Role.Checkbox) { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .defaultMinSize(minWidth = 48.dp, minHeight = 36.dp)
                .clip(platformButtonShape(cornerRadius))
                .background(background)
                .couiButtonFeedback(interactionSource = interaction)
                .padding(horizontal = 14.dp, vertical = 2.dp),
            contentAlignment = Alignment.Center,
        ) {
            CompositionLocalProvider(LocalContentColor provides foreground) {
                ProvideTextStyle(CouiTheme.typography.body.copy(color = foreground), content = label)
            }
        }
    }
}

@Composable
internal actual fun PlatformTextButton(onClick: () -> Unit, enabled: Boolean, content: @Composable () -> Unit) {
    val colors = CouiTheme.colorScheme
    val label = if (enabled) colors.accent else colors.onSurface.copy(alpha = 0.38f)
    CouiCapsuleButton(
        onClick = onClick,
        enabled = enabled,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
        style = CouiButtonStyle.Transparent,
    ) {
        CompositionLocalProvider(LocalContentColor provides label) {
            ProvideTextStyle(CouiTheme.typography.body.copy(color = label), content = content)
        }
    }
}

@Composable
internal actual fun PlatformRadioMark(selected: Boolean) {
    RadioButton(selected = selected)
}

@Composable
internal actual fun Modifier.platformPressFeedback(source: MutableInteractionSource, enabled: Boolean): Modifier =
    couiButtonFeedback(interactionSource = source, enabled = enabled)

internal actual fun platformButtonShape(cornerRadius: Dp): Shape = CircleShape
