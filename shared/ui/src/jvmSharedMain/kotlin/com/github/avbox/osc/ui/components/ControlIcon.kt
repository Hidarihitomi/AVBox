package com.github.avbox.osc.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.painter.Painter

internal enum class ControlIcon { Search, Close, Check, Next, ShowValue, HideValue }

@Composable
internal expect fun controlPainter(icon: ControlIcon): Painter
