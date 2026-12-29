package com.github.avbox.osc.ui.components

import androidx.compose.ui.graphics.Shape
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import com.github.avbox.osc.ui.theme.ThemeAccent

@Composable
internal expect fun PlatformFilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    cornerRadius: Dp,
    modifier: Modifier = Modifier,
    accent: ThemeAccent? = null,
)

@Composable
internal expect fun PlatformTextButton(onClick: () -> Unit, enabled: Boolean = true, content: @Composable () -> Unit)

@Composable
internal expect fun PlatformRadioMark(selected: Boolean)

@Composable
internal expect fun Modifier.platformPressFeedback(
    source: MutableInteractionSource,
    enabled: Boolean = true,
): Modifier

internal expect fun platformButtonShape(cornerRadius: Dp): Shape
