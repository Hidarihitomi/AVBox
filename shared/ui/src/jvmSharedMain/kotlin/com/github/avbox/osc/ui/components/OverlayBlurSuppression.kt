package com.github.avbox.osc.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf



@Stable
class OverlayBlurSuppressionState {
    private var holders by mutableIntStateOf(0)

    val suppressed: Boolean get() = holders > 0

    fun acquire() {
        holders++
    }

    fun release() {
        holders = (holders - 1).coerceAtLeast(0)
    }
}

val LocalOverlayBlurSuppression = staticCompositionLocalOf<OverlayBlurSuppressionState?> { null }

@Composable
fun RegisterOverlayBlurSuppression() {
    val suppression = LocalOverlayBlurSuppression.current ?: return
    DisposableEffect(suppression) {
        suppression.acquire()
        onDispose { suppression.release() }
    }
}
