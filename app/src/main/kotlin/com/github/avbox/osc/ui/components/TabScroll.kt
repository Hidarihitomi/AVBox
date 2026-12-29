package com.github.avbox.osc.ui.components

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.github.avbox.osc.ui.navbar.NavMetrics
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.collectLatest

internal val LocalTabTopRequests = compositionLocalOf<SharedFlow<Unit>?> { null }

@Composable
internal fun TabTopEffect(key: Any?, scroll: suspend () -> Unit) {
    val requests = LocalTabTopRequests.current ?: return
    val latest by rememberUpdatedState(scroll)
    LaunchedEffect(requests, key) { requests.collectLatest { latest() } }
}

internal suspend fun ScrollableState.scrollTabToTop() {
    when (this) {
        is LazyGridState -> if (layoutInfo.totalItemsCount > 0) animateScrollToItem(0)
        is ScrollState -> animateScrollTo(0)
    }
}

internal fun Modifier.tabDoubleTaps(
    tabs: Int,
    live: Boolean,
    direction: LayoutDirection,
    onDoubleTap: (Int) -> Unit,
): Modifier = pointerInput(tabs, live, direction) {
    val action = if (live) NavMetrics.actionSlotFor(tabs) else null
    val slots = if (live) tabs + 1 else tabs
    val padding = 4.dp.toPx()
    var previous: Int? = null
    var lastUp = 0L
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        val width = size.width - padding * 2
        val x = (if (direction == LayoutDirection.Rtl) size.width - down.position.x else down.position.x) - padding
        val slot = if (x >= 0f && x < width) (x * slots / width).toInt() else -1
        val tab = if (slot < 0 || slot == action) null else NavMetrics.tabIndexOfSlot(slot, action)
        val match = tab != null && tab == previous &&
            down.uptimeMillis - lastUp in viewConfiguration.doubleTapMinTimeMillis..viewConfiguration.doubleTapTimeoutMillis
        previous = null
        if (tab == null) return@awaitEachGesture
        while (true) {
            val change = awaitPointerEvent(PointerEventPass.Initial).changes.singleOrNull() ?: break
            if (change.id != down.id || (change.position - down.position).getDistance() > viewConfiguration.touchSlop ||
                change.uptimeMillis - down.uptimeMillis >= viewConfiguration.longPressTimeoutMillis) break
            if (!change.pressed) {
                if (match) onDoubleTap(tab) else {
                    previous = tab
                    lastUp = change.uptimeMillis
                }
                break
            }
        }
    }
}
