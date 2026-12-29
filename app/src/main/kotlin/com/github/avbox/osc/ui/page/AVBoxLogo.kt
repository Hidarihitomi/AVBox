package com.github.avbox.osc.ui.page

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.unit.Dp

// The launcher foreground reserves about half of its viewport for adaptive masks.
// Enlarge only the transparent foreground, keeping the parent row and hit area intact.
@Composable
internal fun AVBoxLogo(painter: Painter, size: Dp, modifier: Modifier = Modifier) {
    Image(
        painter = painter,
        contentDescription = null,
        modifier = modifier.size(size).scale(1.8f),
    )
}
