package com.github.avbox.osc.ui.page

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.avbox.osc.bean.MovieSort
import com.github.avbox.osc.testing.TestApplication
import com.github.avbox.osc.ui.ComposeTestActivity
import com.github.avbox.osc.ui.WindowSize
import com.github.avbox.shared.ui.resources.Res
import com.github.avbox.shared.ui.resources.common_filter
import com.itos.coui.theme.CouiTheme
import org.jetbrains.compose.resources.stringResource
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w800dp-h360dp-land-mdpi", application = TestApplication::class)
class HomeGridInsetsTest {
    @get:Rule val rule = createAndroidComposeRule<ComposeTestActivity>()

    @Test
    fun tabsFilterAndGridUseTheSameSafeWidthAfterInsetsChange() {
        val sort = MovieSort.SortData("a", "Category").apply {
            filters.add(MovieSort.SortFilter().apply {
                key = "genre"
                name = "Genre"
                values = linkedMapOf("film" to "Film")
            })
        }
        val grid = LazyGridState()
        val states = mutableMapOf("a" to grid)
        var padding by mutableStateOf(PaddingValues(0.dp))
        var direction by mutableStateOf(LayoutDirection.Ltr)
        lateinit var filter: String
        rule.setContent {
            CouiTheme(darkTheme = false) {
                CompositionLocalProvider(LocalLayoutDirection provides direction) {
                    filter = stringResource(Res.string.common_filter)
                    Box(Modifier.fillMaxSize().testTag("home")) {
                        HomeGridLayout(
                            sorts = listOf(sort),
                            partitions = emptyList(),
                            activeSortId = "a",
                            sortLoadFailed = false,
                            sourceKey = "demo",
                            topPadding = 48.dp,
                            contentPadding = padding,
                            onCardClick = {},
                            onCardLongClick = {},
                            onSelectSort = {},
                            onApplyFilter = { _, _ -> },
                            onRetrySort = {},
                            onRetryPartition = {},
                            onLoadMore = {},
                            gridStates = states,
                        )
                    }
                }
            }
        }
        val area = rule.onNodeWithTag("home").fetchSemanticsNode().boundsInRoot
        fun checkEdges(start: Int, end: Int, rtl: Boolean = false) {
            rule.runOnIdle {
                direction = if (rtl) LayoutDirection.Rtl else LayoutDirection.Ltr
                padding = PaddingValues(start = start.dp, end = end.dp)
            }
            val button = rule.onNodeWithContentDescription(filter).assertHasClickAction()
                .fetchSemanticsNode().boundsInRoot
            val endGap = if (rtl) button.left - area.left else area.right - button.right
            assertEquals(end + 12f, endGap, 1f)
            rule.runOnIdle {
                val available = area.width.toInt() - start - end - 32
                val items = grid.layoutInfo.visibleItemsInfo
                assertEquals(available, items.first().size.width)
                assertEquals(WindowSize.gridColumns(available, 3), items.count { it.row == 1 })
            }
        }
        checkEdges(start = 0, end = 48)
        checkEdges(start = 32, end = 48)
        checkEdges(start = 32, end = 48, rtl = true)
        checkEdges(start = 0, end = 0)
    }
}
