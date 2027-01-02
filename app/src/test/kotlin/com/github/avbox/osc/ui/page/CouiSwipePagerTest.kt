package com.github.avbox.osc.ui.page

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.avbox.osc.testing.TestApplication
import com.github.avbox.osc.ui.ComposeTestActivity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = TestApplication::class, qualifiers = "w360dp-h800dp-port-mdpi")
class CouiSwipePagerTest {
    @get:Rule val rule = createAndroidComposeRule<ComposeTestActivity>()

    private var externalPage by mutableIntStateOf(0)
    private var swipeEnabled by mutableStateOf(true)
    private val commits = mutableListOf<Int>()
    private lateinit var selection: CouiPageSelection
    private lateinit var lists: List<LazyListState>

    private fun show(emptyPages: Set<Int> = emptySet()) {
        rule.setContent {
            selection = rememberCouiPageSelection(
                selectedPage = externalPage,
                pageCount = FollowingSwipePages.Count,
                swipeEnabled = swipeEnabled,
                onSelectPage = { commits.add(it); externalPage = it },
            )
            lists = (0 until FollowingSwipePages.Count).map { rememberLazyListState() }
            Column(Modifier.fillMaxSize()) {
                Row(Modifier.fillMaxWidth()) {
                    repeat(FollowingSwipePages.Count) { page ->
                        BasicText(
                            "$page",
                            Modifier.weight(1f).testTag("tab$page")
                                .selectable(
                                    selected = selection.selectedPage == page,
                                    role = Role.Tab,
                                    onClick = { selection.selectPage(page) },
                                ).padding(8.dp),
                        )
                    }
                }
                CouiSwipePager(
                    selection = selection,
                    userScrollEnabled = swipeEnabled,
                    modifier = Modifier.weight(1f).fillMaxWidth().testTag("pager"),
                ) { page ->
                    if (page in emptyPages) {
                        BasicText("Empty $page", Modifier.fillMaxSize().testTag("empty$page"))
                    } else {
                        LazyColumn(
                            state = lists[page],
                            modifier = Modifier.fillMaxSize().testTag("list$page"),
                        ) {
                            items(60) { row ->
                                BasicText("$page:$row", Modifier.fillMaxWidth().height(64.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    private fun swipe(left: Boolean) {
        rule.onNodeWithTag("pager").performTouchInput {
            val from = if (left) 0.85f else 0.15f
            val to = if (left) 0.15f else 0.85f
            swipe(Offset(width * from, height * 0.5f), Offset(width * to, height * 0.5f), 600L)
        }
        rule.waitForIdle()
    }

    private fun assertSettled(page: Int) {
        rule.runOnIdle {
            assertEquals(page, externalPage)
            assertEquals(page, selection.selectedPage)
            assertEquals(page, selection.pagerState.settledPage)
            assertEquals(0f, selection.pagerState.currentPageOffsetFraction, 0.001f)
        }
        rule.onNodeWithTag("tab$page").assertIsSelected()
    }

    @Test
    fun wholeWeekAndSevenDaysKeepTheExistingMapping() {
        assertEquals(8, FollowingSwipePages.Count)
        assertEquals(0, FollowingSwipePages.pageForDay(null))
        assertEquals(null, FollowingSwipePages.dayForPage(0))
        for (day in 0..6) {
            assertEquals(day + 1, FollowingSwipePages.pageForDay(day))
            assertEquals(day, FollowingSwipePages.dayForPage(day + 1))
        }
    }

    @Test
    fun realHorizontalSwipesCommitOnceAndDoNotWrapAtEitherEndpoint() {
        show()
        swipe(left = false)
        assertSettled(0)
        swipe(left = true)
        assertSettled(1)
        swipe(left = false)
        assertSettled(0)
        rule.runOnIdle { assertEquals(listOf(1, 0), commits) }
        rule.onNodeWithTag("tab7").performClick()
        assertSettled(7)
        swipe(left = true)
        assertSettled(7)
        rule.runOnIdle { assertEquals(listOf(1, 0, 7), commits) }
    }

    @Test
    fun verticalListSwipeWithHorizontalDriftDoesNotChangePagesAndPositionsStayIndependent() {
        show()
        rule.onNodeWithTag("list0").performTouchInput {
            swipe(Offset(width * 0.48f, height * 0.8f), Offset(width * 0.52f, height * 0.2f), 650L)
        }
        var previousRow = 0
        rule.runOnIdle {
            assertTrue(lists[0].firstVisibleItemIndex > 0)
            previousRow = lists[0].firstVisibleItemIndex
            assertEquals(emptyList<Int>(), commits)
        }
        assertSettled(0)
        swipe(left = true)
        assertSettled(1)
        rule.runOnIdle { assertEquals(0, lists[1].firstVisibleItemIndex) }
        swipe(left = false)
        assertSettled(0)
        rule.runOnIdle { assertEquals(previousRow, lists[0].firstVisibleItemIndex) }
    }

    @Test
    fun clicksExternalChangesAndQueuedStaleIdleSnapshotsStaySynchronized() {
        show()
        rule.mainClock.autoAdvance = false
        rule.runOnIdle {
            selection.selectPage(7)
            selection.settle(0, swipeEnabled = true) // stale flow emission while command is queued
            assertEquals(7, selection.selectedPage)
            selection.selectPage(3)
            selection.selectPage(0)
        }
        rule.mainClock.autoAdvance = true
        assertSettled(0)
        rule.runOnIdle { assertEquals(listOf(7, 3, 0), commits) }
        rule.onNodeWithTag("tab2").performClick()
        assertSettled(2)
        rule.runOnIdle { externalPage = 6 }
        assertSettled(6)
        rule.runOnIdle { assertEquals(listOf(7, 3, 0, 2), commits) }
    }

    @Test
    fun parentResetWithinTheClickFrameOverridesAQueuedSelectionCommand() {
        show()
        rule.mainClock.autoAdvance = false
        rule.runOnIdle {
            selection.selectPage(7)
            externalPage = 0
        }
        rule.mainClock.autoAdvance = true
        assertSettled(0)
        rule.runOnIdle { assertEquals(listOf(7), commits) }
    }

    @Test
    fun emptyPagesStillSwipeAndDisabledGesturesStillAllowExplicitTabChanges() {
        show(emptyPages = setOf(0, 1))
        rule.onNodeWithTag("empty0").assertIsDisplayed()
        swipe(left = true)
        assertSettled(1)
        rule.onNodeWithTag("empty1").assertIsDisplayed()
        rule.runOnIdle { swipeEnabled = false }
        swipe(left = true)
        assertSettled(1)
        rule.onNodeWithTag("tab0").performClick()
        assertSettled(0)
        rule.runOnIdle { assertEquals(listOf(1, 0), commits) }
    }

    @Test
    fun disablingGesturesMidDragRestoresTheSelectedScopeWithoutCommittingThePreview() {
        show()
        rule.mainClock.autoAdvance = false
        rule.onNodeWithTag("pager").performTouchInput {
            down(Offset(width * 0.85f, height * 0.5f))
            moveTo(Offset(width * 0.2f, height * 0.5f), 350L)
        }
        rule.mainClock.advanceTimeByFrame()
        rule.runOnIdle {
            assertEquals(0, selection.selectedPage)
            assertEquals(emptyList<Int>(), commits)
            swipeEnabled = false
        }
        rule.mainClock.advanceTimeByFrame()
        rule.onNodeWithTag("pager").performTouchInput { up() }
        rule.mainClock.autoAdvance = true
        assertSettled(0)
        rule.runOnIdle { assertEquals(emptyList<Int>(), commits) }
    }
}
