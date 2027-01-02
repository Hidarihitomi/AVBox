package com.github.avbox.osc.ui.page

import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerScope
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch

/** The existing filter order: the whole week, then Monday (0) through Sunday (6). */
internal object FollowingSwipePages {
    const val Count = 8

    fun pageForDay(day: Int?): Int = if (day == null) 0 else day.coerceIn(0, 6) + 1

    fun dayForPage(page: Int): Int? = page.coerceIn(0, Count - 1).takeIf { it > 0 }?.minus(1)
}

/**
 * One selection owner for tab clicks, external state changes and settled swipes. A new click cancels
 * the previous scroll; intermediate pages crossed by a long tab animation are never committed.
 * The visible selection changes immediately for clicks, and only after settling for touch swipes.
 */
@Stable
internal class CouiPageSelection(
    val pagerState: PagerState,
    initialPage: Int,
    private val scope: CoroutineScope,
    private val onSelectPage: (Int) -> Unit,
) {
    var selectedPage by mutableIntStateOf(initialPage)
        private set

    private var lastExternalPage = initialPage
    private var commandPending by mutableStateOf(false)
    private var commandSerial = 0
    private var scrollJob: Job? = null

    private fun bounded(page: Int): Int = page.coerceIn(0, (pagerState.pageCount - 1).coerceAtLeast(0))

    fun selectPage(page: Int) {
        val target = bounded(page)
        val changed = target != selectedPage
        selectedPage = target
        // Record the callback's expected echo before calling out. An external reset to the
        // previous page can arrive before the next composition; it must still be synchronized.
        if (changed) lastExternalPage = target
        // Reselecting also cancels a drag or a queued command, including the pre-launch window.
        if (changed || commandPending || pagerState.isScrollInProgress ||
            pagerState.currentPage != target || pagerState.currentPageOffsetFraction != 0f
        ) scrollToSelection(animated = true)
        if (changed) onSelectPage(target)
    }

    fun synchronize(page: Int) {
        val target = bounded(page)
        if (lastExternalPage == target) return
        lastExternalPage = target
        // An echo of our own callback must not interrupt the current gesture/animation.
        if (selectedPage != target) {
            selectedPage = target
            scrollToSelection(animated = true)
        }
    }

    internal fun idlePage(): Int? = pagerState.settledPage.takeIf {
        !pagerState.isScrollInProgress && !commandPending
    }

    internal fun settle(page: Int, swipeEnabled: Boolean) {
        // Recheck the snapshot at consumption time: a click/external update may have queued a
        // newer command after snapshotFlow observed idle. Never commit that stale idle page.
        if (commandPending || pagerState.isScrollInProgress || pagerState.settledPage != page) return
        val target = bounded(page)
        if (target == selectedPage) return
        if (!swipeEnabled) {
            keepSelectedPage()
            return
        }
        selectedPage = target
        lastExternalPage = target
        onSelectPage(target)
    }

    internal fun keepSelectedPage() {
        if (commandPending || pagerState.isScrollInProgress || pagerState.currentPage != selectedPage ||
            pagerState.currentPageOffsetFraction != 0f
        ) scrollToSelection(animated = false)
    }

    private fun scrollToSelection(animated: Boolean) {
        val target = selectedPage
        val serial = ++commandSerial
        commandPending = true
        scrollJob?.cancel()
        scrollJob = scope.launch {
            try {
                if (animated) pagerState.animateScrollToPage(target)
                else pagerState.scrollToPage(target)
            } finally {
                // A user drag can cancel an animation. Release that command, but never a newer one.
                if (commandSerial == serial) commandPending = false
            }
        }
    }
}

@Composable
internal fun rememberCouiPageSelection(
    selectedPage: Int,
    pageCount: Int,
    swipeEnabled: Boolean = true,
    onSelectPage: (Int) -> Unit,
): CouiPageSelection {
    require(pageCount > 0)
    val initialPage = selectedPage.coerceIn(0, pageCount - 1)
    val pagerState = rememberPagerState(initialPage = initialPage, pageCount = { pageCount })
    val scope = rememberCoroutineScope()
    val latestOnSelect by rememberUpdatedState(onSelectPage)
    val latestSwipeEnabled by rememberUpdatedState(swipeEnabled)
    val selection = remember(pagerState, scope) {
        CouiPageSelection(pagerState, initialPage, scope) { latestOnSelect(it) }
    }
    // A callback and a parent reset can coalesce into the original value in one frame.
    // Observe the local change too, so that a rejected selection cannot leave the pager ahead.
    LaunchedEffect(selection, selectedPage, selection.selectedPage, pageCount) {
        selection.synchronize(selectedPage)
    }
    LaunchedEffect(selection, swipeEnabled) {
        // Entering edit mode/opening a dialog mid-drag must not change its selected-item scope.
        if (!swipeEnabled) selection.keepSelectedPage()
    }
    LaunchedEffect(selection) {
        snapshotFlow { selection.idlePage() }.filterNotNull().collect {
            selection.settle(it, latestSwipeEnabled)
        }
    }
    return selection
}

@Composable
internal fun CouiSwipePager(
    selection: CouiPageSelection,
    modifier: Modifier = Modifier,
    userScrollEnabled: Boolean = true,
    content: @Composable PagerScope.(Int) -> Unit,
) {
    // Foundation Pager owns touch slop, axis locking, RTL, edge bounds and nested scrolling. Do not
    // add a full-screen pointer interceptor: it would steal vertical list scrolls and card actions.
    HorizontalPager(
        state = selection.pagerState,
        modifier = modifier,
        userScrollEnabled = userScrollEnabled,
        pageContent = content,
    )
}
