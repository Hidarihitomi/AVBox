package com.github.avbox.osc.ui.page

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SecondaryScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextOverflow
import com.github.avbox.osc.ui.components.mouseDragScroll
import com.github.avbox.osc.ui.theme.controlAccent
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.github.avbox.osc.bean.MovieSort

private val HomeTabIndicatorInset = 16.dp

private val HomeTabIndicatorHeight = 3.dp

private val HomeTabWheelStep = 64.dp

@Composable
internal actual fun HomeCategoryTabs(
    sorts: List<MovieSort.SortData>,
    selectedIndex: Int,
    onSelect: (String) -> Unit,
    modifier: Modifier,
) {
    val tabScrollState = rememberScrollState()
    SecondaryScrollableTabRow(
        selectedTabIndex = selectedIndex,
        modifier = modifier
            .horizontalWheelScroll(tabScrollState)
            .mouseDragScroll(tabScrollState),
        scrollState = tabScrollState,
        containerColor = Color.Transparent,
        contentColor = controlAccent().color,
        edgePadding = 16.dp,
        divider = {},
        indicator = {
            Box(
                modifier = Modifier
                    .tabIndicatorOffset(selectedIndex)
                    .fillMaxWidth()
                    .padding(horizontal = HomeTabIndicatorInset)
                    .height(HomeTabIndicatorHeight)
                    .clip(CircleShape)
                    .background(controlAccent().color),
            )
        },
    ) {
        sorts.forEachIndexed { index, item ->
            Tab(
                selected = index == selectedIndex,
                onClick = { onSelect(item.id.orEmpty()) },
                text = {
                    Text(
                        text = item.name ?: "",
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                selectedContentColor = controlAccent().color,
                unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private fun Modifier.horizontalWheelScroll(state: ScrollState): Modifier = pointerInput(state) {
    awaitPointerEventScope {
        while (true) {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            if (event.type != PointerEventType.Scroll) continue
            val change = event.changes.firstOrNull() ?: continue
            val delta = change.scrollDelta
            if (delta.x != 0f || delta.y == 0f) continue
            state.dispatchRawDelta(delta.y * HomeTabWheelStep.toPx())
            change.consume()
        }
    }
}
