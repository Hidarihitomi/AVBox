package com.github.avbox.osc.ui.components

import androidx.compose.ui.graphics.Shape
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material3.RadioButton
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextButton
import com.github.avbox.osc.ui.theme.filterChipColors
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
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = label,
        modifier = modifier,
        shape = platformButtonShape(cornerRadius),
        colors = MaterialTheme.colorScheme.filterChipColors(accent = accent),
        border = null,
    )
}

@Composable
internal actual fun PlatformTextButton(onClick: () -> Unit, enabled: Boolean, content: @Composable () -> Unit) {
    TextButton(onClick = onClick, enabled = enabled) { content() }
}

@Composable
internal actual fun PlatformRadioMark(selected: Boolean) {
    RadioButton(selected = selected, onClick = null)
}

@Composable
internal actual fun Modifier.platformPressFeedback(source: MutableInteractionSource, enabled: Boolean): Modifier =
    if (enabled) indication(source, LocalIndication.current) else this

internal actual fun platformButtonShape(cornerRadius: Dp): Shape = RoundedCornerShape(cornerRadius)
