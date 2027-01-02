package com.github.avbox.osc.ui.page

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.avbox.osc.bean.VodInfo
import com.github.avbox.osc.testing.TestApplication
import com.github.avbox.osc.ui.ComposeTestActivity
import com.github.avbox.osc.ui.components.CouiWindowBackdropHost
import com.github.avbox.shared.ui.resources.Res
import com.github.avbox.shared.ui.resources.source_unavailable
import com.itos.coui.theme.CouiTheme
import org.jetbrains.compose.resources.stringResource
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = TestApplication::class, qualifiers = "w360dp-h800dp-port-xhdpi")
class CouiRecordsPageTest {
    @get:Rule val rule = createAndroidComposeRule<ComposeTestActivity>()

    private val watched = VodInfo(name = "Watched", sourceKey = "A", id = "1")
    private val local = CollectRowModel(1, "current", "1", "A", "Local", null)
    private val removed = local.copy(id = 2, cid = "removed", name = "Removed")
    private val checkbox = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Checkbox)
    private val tab = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)
    private var exits = 0
    private var state by mutableStateOf(RecordsUiState())
    private val actions = RecordsUiActions(
        exitEdit = {
            exits++
            state = state.copy(historyEdit = false, historySelected = emptySet(), collectEdit = false, collectSelected = emptySet())
        },
        enterHistoryEdit = {}, enterCollectEdit = {},
        toggleHistorySelected = { state = state.copy(historySelected = state.historySelected - it) },
        toggleCollectSelected = { state = state.copy(collectSelected = state.collectSelected + it) },
        pruneHistorySelection = { state = state.copy(historySelected = state.historySelected.intersect(it)) },
        pruneCollectSelection = { state = state.copy(collectSelected = state.collectSelected.intersect(it)) },
        deleteHistoryItems = {}, deleteCollectItems = {}, clearHistory = {}, clearCollect = {},
        openHistoryItem = {}, openCollectItem = {},
    )

    private lateinit var unavailable: String

    private fun showPage(): StateRestorationTester {
        val tester = StateRestorationTester(rule)
        tester.setContent {
            CouiTheme(darkTheme = false) {
                unavailable = stringResource(Res.string.source_unavailable)
                CouiWindowBackdropHost(overlay = {}) { CouiRecordsPage(state, actions) }
            }
        }
        return tester
    }

    @Test
    fun historySelectionSurvivesRecreationAndReselectButNotSegmentSwitch() {
        state = RecordsUiState(
            historyItems = listOf(watched), historyLoading = false,
            historyEdit = true, historySelected = setOf(historyKey(watched)),
        )
        val tester = showPage()
        rule.onNodeWithText("Watched").assert(checkbox).assertIsOn()
        tester.emulateSavedInstanceStateRestore()
        rule.onAllNodes(tab)[0].assertIsSelected().performClick()
        rule.onNodeWithText("Watched").assertIsOn().performClick().assertIsOff()
        rule.runOnIdle { assertEquals(0, exits) }
        rule.onAllNodes(tab)[1].performClick().assertIsSelected()
        rule.runOnIdle { assertEquals(1, exits) }
    }

    @Test
    fun restoredFavoritesRetainChecksUntilLoadedAndOnlyMissingSubscriptionGetsBadge() {
        val items = listOf(local, removed)
        val ids = unavailableCollectIds(items, "current", setOf("current")) { it == "A" }
        assertEquals(setOf(removed.id), ids)
        assertEquals(setOf(local.id), unavailableCollectIds(items, "current", setOf("current", "removed")) { false })
        state = RecordsUiState(collectEdit = true, collectSelected = setOf(local.id))
        showPage()
        rule.runOnIdle {
            state = state.copy(collectItems = items, collectLoading = false, collectUnavailable = ids)
        }
        rule.onNodeWithText("Local").assert(checkbox).assertIsOn()
        rule.onNodeWithText("Removed").assert(checkbox).assertIsOff().performClick().assertIsOn()
        rule.runOnIdle { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.onNodeWithText("Local").assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.ToggleableState))
        rule.onNodeWithText("Removed").assert(hasText(unavailable))
        rule.onAllNodesWithText(unavailable).assertCountEquals(1)
        rule.runOnIdle { assertEquals(1, exits) }
    }
}
