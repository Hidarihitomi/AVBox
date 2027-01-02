package com.github.avbox.osc.ui.player

import androidx.compose.ui.graphics.lerp
import com.github.avbox.osc.ui.components.selectionProgress
import androidx.compose.foundation.shape.CircleShape
import com.itos.coui.segmentbutton.SegmentedControl
import com.itos.coui.slider.CouiSliderDefaults
import com.itos.coui.slider.Slider
import com.github.avbox.osc.player.state.ParamsTab
import org.jetbrains.compose.resources.stringResource
import com.github.avbox.shared.ui.resources.Res
import com.github.avbox.shared.ui.resources.player_menu_params
import com.github.avbox.shared.ui.resources.player_menu_picture
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected as isSelected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.itos.coui.effect.couiButtonFeedback
import com.itos.coui.icon.Icon
import com.itos.coui.shape.CouiShape
import com.itos.coui.theme.CouiTheme
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

private val PanelShape = CouiShape(32.dp)

@Composable
internal actual fun PlatformSheetPanel(modifier: Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = modifier.shadow(6.dp, PanelShape, clip = true)
            .background(CouiTheme.colorScheme.surface),
        content = content,
    )
}

@Composable
actual fun SheetTitle(text: String) {
    BasicText(
        text = text,
        style = CouiTheme.typography.body.copy(
            color = CouiTheme.colorScheme.onSurface,
            fontSize = playerTextSize(PlayerDims.TS_26),
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
        ),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.fillMaxWidth().padding(horizontal = playerDim(PlayerDims.VS_30))
            .semantics { heading() },
    )
}

@Composable
actual fun SheetButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier,
    selected: Boolean,
    contentPadding: Dp,
    iconRes: DrawableResource?,
    onPressChange: ((Boolean) -> Unit)?,
) {
    val colors = CouiTheme.colorScheme
    val progress = selectionProgress(selected)
    val foreground = lerp(colors.onSurface, colors.onAccent, progress)
    val background = lerp(colors.onSurface.copy(alpha = 0.08f), colors.accent, progress)
    val source = remember { MutableInteractionSource() }
    if (onPressChange != null) {
        // Holding the compare button updates selection. Keep its ongoing press across recompositions.
        val notify by rememberUpdatedState(onPressChange)
        LaunchedEffect(source) {
            var pressed = false
            try {
                source.interactions.collect { interaction ->
                    val next = when (interaction) {
                        is PressInteraction.Press -> true
                        is PressInteraction.Release, is PressInteraction.Cancel -> false
                        else -> return@collect
                    }
                    if (next != pressed) {
                        pressed = next
                        notify(next)
                    }
                }
            } finally {
                if (pressed) notify(false)
            }
        }
    }
    Box(
        modifier = modifier.clip(CircleShape).background(background)
            .couiButtonFeedback(interactionSource = source)
            .semantics { isSelected = selected }
            .clickable(source, indication = null, role = Role.Button, onClick = onClick)
            .padding(horizontal = contentPadding)
            .height(playerDim(PlayerDims.VS_40)),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (iconRes != null) {
                Icon(
                    modifier = Modifier.size(playerDim(PlayerDims.VS_24)),
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    tint = foreground,
                )
                Spacer(Modifier.width(playerDim(PlayerDims.VS_8)))
            }
            BasicText(
                text = text,
                style = CouiTheme.typography.body.copy(
                    color = foreground,
                    fontSize = playerTextSize(PlayerDims.TS_20),
                    fontWeight = FontWeight.Medium,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
internal actual fun PlayerParamsTabs(tab: ParamsTab, onTabSelected: (ParamsTab) -> Unit) {
    SegmentedControl(
        modifier = Modifier.fillMaxWidth(),
        labels = listOf(stringResource(Res.string.player_menu_params), stringResource(Res.string.player_menu_picture)),
        selectedIndex = if (tab == ParamsTab.Playback) 0 else 1,
        onSelected = { onTabSelected(if (it == 0) ParamsTab.Playback else ParamsTab.Picture) },
    )
}

@Composable
internal actual fun PlayerParamsSlider(
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    modifier: Modifier,
    steps: Int,
    onValueChangeFinished: () -> Unit,
) {
    // Match SheetButton exactly, including dark palettes with a light accent and dark marks.
    val palette = CouiTheme.colorScheme
    Slider(
        colors = CouiSliderDefaults.colors(palette.accent, dark = CouiTheme.isDark).copy(
            thumb = palette.onAccent,
            activeTick = palette.onAccent,
        ),
        value = value.coerceIn(valueRange),
        valueRange = valueRange,
        steps = steps,
        showTickMarks = steps > 0,
        onValueChange = onValueChange,
        onValueChangeFinished = onValueChangeFinished,
        modifier = modifier,
    )
}
