package com.github.avbox.osc.ui.components

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalAccessibilityManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.github.avbox.osc.platform.toast.AndroidToast
import com.itos.coui.menu.rememberCouiWindowBackdrop
import com.itos.coui.theme.CouiTheme
import kotlinx.coroutines.delay

private class ToastNotice(val text: String, val long: Boolean)

@Composable
internal fun CouiToastHost() {
    var current by remember { mutableStateOf<ToastNotice?>(null) }
    LifecycleResumeEffect(Unit) {
        val detach = AndroidToast.bind { text, long ->
            val notice = ToastNotice(text, long)
            current = notice
            val cancel: () -> Unit = { if (current === notice) current = null }
            cancel
        }
        onPauseOrDispose {
            detach()
            current = null
        }
    }
    val notice = current ?: return
    val accessibility = LocalAccessibilityManager.current
    LaunchedEffect(notice) {
        val duration = if (notice.long) 3500L else 2000L
        delay(accessibility?.calculateRecommendedTimeoutMillis(duration, containsText = true) ?: duration)
        if (current === notice) current = null
    }
    val backdrop = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) rememberCouiWindowBackdrop() else null
    val density = LocalDensity.current
    val bottom = maxOf(WindowInsets.navigationBars.getBottom(density), WindowInsets.ime.getBottom(density))
    val dark = CouiTheme.isDark
    val surface = if (dark) Color(0xFF242426) else Color(0xFFFAFAFC)
    Popup(
        alignment = Alignment.BottomCenter,
        offset = IntOffset(0, -bottom - with(density) { 88.dp.roundToPx() }),
        properties = PopupProperties(focusable = false, dismissOnBackPress = false, dismissOnClickOutside = false),
    ) {
        CompositionLocalProvider(LocalCouiBarCapsuleBackdrop provides backdrop) {
            val shape = RoundedCornerShape(24.dp)
            Text(
                text = notice.text,
                modifier = Modifier.widthIn(max = 404.dp).padding(horizontal = 20.dp)
                    .clip(shape).couiGlass(shape, dark, surface, clipShadow = true)
                    .background(surface.copy(alpha = 0.52f), shape)
                    .padding(horizontal = 24.dp, vertical = 13.dp)
                    .semantics { liveRegion = LiveRegionMode.Polite },
                color = if (dark) Color.White else Color(0xFF19191B),
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
            )
        }
    }
}
