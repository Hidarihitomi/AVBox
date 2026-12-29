package com.github.avbox.osc.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.painter.Painter

@Composable
internal actual fun controlPainter(icon: ControlIcon): Painter = rememberVectorPainter(
    when (icon) {
        ControlIcon.Search -> Icons.Filled.Search
        ControlIcon.Close -> Icons.Filled.Close
        ControlIcon.Check -> Icons.Filled.Check
        ControlIcon.Next -> Icons.AutoMirrored.Filled.KeyboardArrowRight
        ControlIcon.ShowValue -> Icons.Filled.Visibility
        ControlIcon.HideValue -> Icons.Filled.VisibilityOff
    },
)
