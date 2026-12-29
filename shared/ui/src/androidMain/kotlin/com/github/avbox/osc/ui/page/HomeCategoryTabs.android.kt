package com.github.avbox.osc.ui.page

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import com.github.avbox.osc.ui.CouiChoiceChip
import kotlinx.coroutines.flow.first
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.github.avbox.osc.bean.MovieSort
import com.itos.coui.theme.CouiTheme

@Composable
internal actual fun HomeCategoryTabs(
    sorts: List<MovieSort.SortData>,
    selectedIndex: Int,
    onSelect: (String) -> Unit,
    modifier: Modifier,
) {
    val labelColor = if (CouiTheme.isDark) Color.White else Color.Black
    val state = rememberLazyListState(initialFirstVisibleItemIndex = selectedIndex)
    LaunchedEffect(selectedIndex, sorts.size) {
        val layout = snapshotFlow { state.layoutInfo }.first {
            it.totalItemsCount == sorts.size && it.visibleItemsInfo.isNotEmpty()
        }
        val item = layout.visibleItemsInfo.firstOrNull { it.index == selectedIndex }
        if (item == null || item.offset < layout.viewportStartOffset || item.offset + item.size > layout.viewportEndOffset) {
            state.animateScrollToItem(selectedIndex)
        }
    }
    LazyRow(
        modifier = modifier.selectableGroup(),
        state = state,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(horizontal = 16.dp),
    ) {
        itemsIndexed(sorts) { index, sort ->
            CouiChoiceChip(
                name = sort.name.orEmpty(),
                selected = index == selectedIndex,
                unselectedContentColor = labelColor,
                onClick = { onSelect(sort.id.orEmpty()) },
            )
        }
    }
}
