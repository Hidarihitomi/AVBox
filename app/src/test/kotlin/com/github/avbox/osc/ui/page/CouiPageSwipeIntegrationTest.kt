package com.github.avbox.osc.ui.page

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.avbox.osc.bean.VodInfo
import com.github.avbox.osc.testing.TestApplication
import com.github.avbox.osc.ui.ComposeTestActivity
import com.github.avbox.osc.ui.components.CouiWindowBackdropHost
import com.github.avbox.shared.ui.resources.*
import com.itos.coui.theme.CouiPresets
import com.itos.coui.theme.CouiTheme
import org.jetbrains.compose.resources.stringResource
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = TestApplication::class, qualifiers = "zh-rCN-w360dp-h800dp-port-mdpi")
class CouiPageSwipeIntegrationTest {
    @get:Rule val rule = createAndroidComposeRule<ComposeTestActivity>()
    private val tab = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)
    private val watched = VodInfo(name = "Watched", sourceKey = "A", id = "1")
    private val saved = CollectRowModel(1, "current", "1", "A", "Saved", null)
    private var exits = 0
    private var opens = 0
    private var recordState by mutableStateOf(RecordsUiState(historyLoading = false, collectLoading = false))
    private var day by mutableStateOf<Int?>(null)
    private var editing by mutableStateOf(false)
    private var checked by mutableStateOf(emptySet<Int>())
    private val dayCommits = mutableListOf<Int?>()
    private lateinit var historyEmpty: String
    private lateinit var collectEmpty: String
    private lateinit var dayEmpty: String
    private lateinit var followingEmpty: String
    private lateinit var cancel: String
    private lateinit var deleteMessage: String

    private fun themed(content: @Composable () -> Unit) {
        rule.setContent {
            CouiTheme(darkTheme = false, colorScheme = CouiPresets.Light) {
                CouiWindowBackdropHost(overlay = {}, content = content)
            }
        }
    }

    private fun showRecords() {
        val actions = RecordsUiActions(
            exitEdit = {
                exits++
                recordState = recordState.copy(
                    historyEdit = false, collectEdit = false,
                    historySelected = emptySet(), collectSelected = emptySet(),
                )
            },
            enterHistoryEdit = { recordState = recordState.copy(historyEdit = true) },
            enterCollectEdit = { recordState = recordState.copy(collectEdit = true) },
            toggleHistorySelected = {}, toggleCollectSelected = {},
            pruneHistorySelection = {}, pruneCollectSelection = {},
            deleteHistoryItems = {}, deleteCollectItems = {}, clearHistory = {}, clearCollect = {},
            openHistoryItem = { opens++ }, openCollectItem = { opens++ },
        )
        themed {
            historyEmpty = stringResource(Res.string.history_empty)
            collectEmpty = stringResource(Res.string.collect_empty)
            cancel = stringResource(Res.string.common_cancel)
            deleteMessage = stringResource(Res.string.history_delete_message, "Watched")
            CouiRecordsPage(recordState, actions, currentCid = "current")
        }
    }

    private fun showFollowing(items: List<FollowEntry> = emptyList()) {
        themed {
            dayEmpty = stringResource(Res.string.following_day_empty)
            followingEmpty = stringResource(Res.string.following_empty)
            CouiFollowingPage(
                items = items, loading = false, today = 0, selectedDay = day,
                editMode = editing, selected = checked,
                episodeTotals = emptyMap(), playedPercents = emptyMap(),
                onSelectDay = { dayCommits.add(it); day = it },
                onEnterEdit = { editing = true },
                onExitEdit = { exits++; editing = false; checked = emptySet() },
                onToggleSelected = { checked = checked + it },
                onPruneSelection = {}, onDeleteSelected = {}, onDeleteItem = {}, onClearAll = {},
                onOpenItem = { opens++ },
            )
        }
    }

    private fun swipe(tag: String, left: Boolean) {
        rule.onNodeWithTag(tag).performTouchInput {
            val start = if (left) 0.85f else 0.15f
            val end = if (left) 0.15f else 0.85f
            // Stay below the collapsing bar and filter; this is real list/empty-body input.
            swipe(Offset(width * start, height * 0.55f), Offset(width * end, height * 0.55f), 600L)
        }
        rule.waitForIdle()
    }

    private fun followingTab(page: Int, index: Int): SemanticsNodeInteraction =
        rule.onAllNodes(tab and hasAnyAncestor(hasTestTag("couiFollowingPage$page")))[index]

    private fun follow(id: Int, days: String = "0"): FollowEntry = FollowEntry(
        follow = FollowRowModel(id, "current", "A", "$id", "Series $id", null, days, 21, id.toLong(), 5),
        history = null,
        watchedDays = emptySet(),
    )

    @Test
    fun recordsSwipeSynchronizesSegmentsAndEachEmptyOverlayBelongsToItsPage() {
        showRecords()
        rule.onAllNodes(tab)[0].assertIsSelected()
        rule.onNodeWithText(historyEmpty).assertIsDisplayed()
        swipe("couiRecordsPager", left = false)
        rule.onAllNodes(tab)[0].assertIsSelected()
        swipe("couiRecordsPager", left = true)
        rule.onAllNodes(tab)[1].assertIsSelected()
        rule.onNodeWithText(collectEmpty).assertIsDisplayed()
        swipe("couiRecordsPager", left = true)
        rule.onAllNodes(tab)[1].assertIsSelected()
        rule.onAllNodes(tab)[0].performClick().assertIsSelected()
        rule.onNodeWithText(historyEmpty).assertIsDisplayed()
        rule.runOnIdle { assertEquals(2, exits) }
    }

    @Test
    fun recordsVerticalScrollingDoesNotSwitchSegmentsOrOpenRows() {
        recordState = recordState.copy(
            historyItems = (1..40).map { watched.copy(id = "$it", name = "Watched $it") },
            collectItems = listOf(saved),
        )
        showRecords()
        rule.onNodeWithTag("couiRecordsPager").performTouchInput {
            swipe(Offset(width * 0.48f, height * 0.85f), Offset(width * 0.52f, height * 0.35f), 650L)
        }
        rule.onAllNodes(tab)[0].assertIsSelected()
        rule.runOnIdle { assertEquals(0, exits); assertEquals(0, opens) }
    }

    @Test
    fun recordsEditingLocksSwipesAndReselectButExplicitSwitchExitsEditExactlyOnce() {
        recordState = recordState.copy(
            historyItems = listOf(watched), collectItems = listOf(saved),
            historyEdit = true, historySelected = setOf(historyKey(watched)),
        )
        showRecords()
        swipe("couiRecordsPager", left = true)
        rule.onAllNodes(tab)[0].assertIsSelected().performClick()
        rule.onNodeWithText("Watched").assertIsOn()
        rule.runOnIdle { assertEquals(0, exits) }
        rule.onAllNodes(tab)[1].performClick().assertIsSelected()
        rule.onNodeWithText("Saved").assertIsDisplayed()
        rule.runOnIdle {
            assertEquals(1, exits)
            assertEquals(false, recordState.historyEdit)
            assertEquals(emptySet<String>(), recordState.historySelected)
        }
    }

    @Test
    fun openDeleteDialogDisablesSegmentClicksAndBodySwipesWithoutChangingTheTarget() {
        recordState = recordState.copy(historyItems = listOf(watched), collectItems = listOf(saved))
        showRecords()
        rule.onNodeWithText("Watched").performTouchInput { longClick() }
        rule.onNodeWithText(deleteMessage).assertIsDisplayed()
        rule.onAllNodes(tab)[1].assertIsNotEnabled().performClick()
        swipe("couiRecordsPager", left = true)
        rule.onAllNodes(tab)[0].assertIsSelected()
        rule.onNodeWithText(deleteMessage).assertIsDisplayed()
        rule.runOnIdle { assertEquals(0, exits); assertEquals(0, opens) }
        rule.onNode(hasText(cancel) and hasClickAction()).performClick()
        rule.onAllNodes(tab)[1].assertIsEnabled().performClick().assertIsSelected()
        rule.onNodeWithText("Saved").assertIsDisplayed()
    }

    @Test
    fun followingEmptyBodySwipesWholeWeekThroughSundayWithoutWrappingAndClicksRemainInSync() {
        showFollowing()
        followingTab(0, 0).assertIsSelected()
        rule.onNodeWithText(followingEmpty).assertIsDisplayed()
        swipe("couiFollowingPager", left = false)
        rule.runOnIdle { assertEquals(null, day); assertEquals(emptyList<Int?>(), dayCommits) }
        swipe("couiFollowingPager", left = true)
        followingTab(1, 1).assertIsSelected()
        rule.runOnIdle { assertEquals(0, day) }
        followingTab(1, 7).performClick()
        followingTab(7, 7).assertIsSelected()
        rule.runOnIdle { assertEquals(6, day) }
        swipe("couiFollowingPager", left = true)
        followingTab(7, 7).assertIsSelected()
        swipe("couiFollowingPager", left = false)
        followingTab(6, 6).assertIsSelected()
        followingTab(6, 0).performClick()
        followingTab(0, 0).assertIsSelected()
        rule.runOnIdle { assertEquals(listOf(0, 6, 5, null), dayCommits); assertEquals(0, opens) }
    }

    @Test
    fun followingSpecificEmptyDayIsNotWholeWeekAndExternalSelectionSynchronizesThePager() {
        showFollowing(items = listOf(follow(1)))
        rule.onNodeWithText("Series 1").assertIsDisplayed()
        followingTab(0, 2).performClick() // Tuesday has no entries; never silently fall back to week.
        followingTab(2, 2).assertIsSelected()
        rule.onNodeWithText(dayEmpty).assertIsDisplayed()
        rule.runOnIdle { day = 0 }
        followingTab(1, 1).assertIsSelected()
        rule.onNodeWithText("Series 1").assertIsDisplayed()
        rule.runOnIdle { assertEquals(listOf(1), dayCommits) }
    }

    @Test
    fun followingEditingProtectsSelectedItemsFromSwipesButClickingAnotherDayClearsEdit() {
        editing = true
        checked = setOf(1)
        showFollowing(items = listOf(follow(1, "0,1")))
        swipe("couiFollowingPager", left = true)
        followingTab(0, 0).assertIsSelected().performClick()
        rule.runOnIdle {
            assertEquals(null, day)
            assertEquals(setOf(1), checked)
            assertEquals(0, exits)
        }
        followingTab(0, 1).performClick()
        followingTab(1, 1).assertIsSelected()
        rule.runOnIdle {
            assertEquals(0, day)
            assertEquals(false, editing)
            assertEquals(emptySet<Int>(), checked)
            assertEquals(1, exits)
        }
    }
}
