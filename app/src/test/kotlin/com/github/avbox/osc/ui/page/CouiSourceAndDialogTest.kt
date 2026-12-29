package com.github.avbox.osc.ui.page

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.text.input.ImeAction
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.avbox.osc.bean.SourceBean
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
@Config(sdk = [32], application = TestApplication::class)
class CouiSourceAndDialogTest {
    @get:Rule val rule = createAndroidComposeRule<ComposeTestActivity>()

    private fun showUi(content: @Composable () -> Unit) {
        rule.setContent {
            CouiTheme(darkTheme = false, colorScheme = CouiPresets.Light) {
                CouiWindowBackdropHost(overlay = {}, content = content)
            }
        }
    }

    @Test
    @Config(sdk = [32, 34])
    fun subscriptionsLoadAndCheckDisabledBeforeClosingAndSwitching() {
        val active = SubscribeSource("Active", "current")
        val blocked = SubscribeSource("Blocked", "blocked")
        val available = SubscribeSource("", "available")
        var subscriptions by mutableStateOf(emptyList<SubscribeSource>())
        val site = SourceBean().apply { key = "A"; name = "Site A" }
        val shown = mutableStateOf(true)
        val actions = mutableListOf<String>()
        lateinit var menu: String
        lateinit var description: String
        showUi {
            menu = stringResource(Res.string.home_subscription_source)
            description = stringResource(Res.string.config_current_vod_source, active.name)
            CouiSourceSheet(
                visible = shown,
                onSaveOrder = {},
                defaultOrder = { listOf(site) },
                currentSource = site,
                sources = listOf(site),
                subscribeItems = subscriptions,
                activeSubscribeIndex = subscriptions.indexOf(active),
                onDismiss = {
                    actions.add("dismiss")
                    shown.value = false
                },
                onSwitchSubscribe = { actions.add(it.url) },
                onSwitchSource = {},
                onRecheckSubscribes = {},
                onOpenConfigManage = {},
                onSourceDisabled = { actions.add("disabled") },
                isSubscribeDisabled = { it == blocked },
            )
        }
        rule.onNodeWithText("Site A").assertIsSelected()
        rule.onNodeWithContentDescription(menu).assertDoesNotExist()
        rule.runOnIdle { subscriptions = listOf(active, blocked, available) }
        rule.onNodeWithContentDescription(menu).assert(hasStateDescription(description)).performClick()
        rule.onNodeWithText(active.name).performClick()
        rule.runOnIdle { assertEquals(emptyList<String>(), actions) }
        rule.onNodeWithContentDescription(menu).performClick()
        rule.onNodeWithText(blocked.name).performClick()
        rule.runOnIdle { assertEquals(listOf("disabled"), actions) }
        rule.onNodeWithContentDescription(menu).performClick()
        rule.onNodeWithText(available.url).performClick()
        rule.runOnIdle { assertEquals(listOf("disabled", "dismiss", available.url), actions) }
        rule.onNodeWithText("Site A").assertDoesNotExist()
    }

    @Test
    @Config(sdk = [32, 34])
    fun sortingHidesSubscriptionsAndDoesNotSelectThePressedSite() {
        val sites = listOf("A", "B").map { label ->
            SourceBean().apply {
                name = label
                key = label
            }
        }
        val shown = mutableStateOf(true)
        var changes = 0
        lateinit var menu: String
        lateinit var sort: String
        lateinit var save: String
        showUi {
            menu = stringResource(Res.string.home_subscription_source)
            sort = stringResource(Res.string.home_source_sort)
            save = stringResource(Res.string.common_save)
            CouiSourceSheet(
                visible = shown,
                onSaveOrder = {},
                defaultOrder = { sites },
                currentSource = sites.first(),
                sources = sites,
                subscribeItems = listOf(SubscribeSource("Subscription", "current")),
                activeSubscribeIndex = 0,
                onDismiss = { shown.value = false },
                onSwitchSubscribe = { changes++ },
                onSwitchSource = { changes++ },
                onRecheckSubscribes = {},
                onOpenConfigManage = {},
                isSubscribeDisabled = { false },
                onSourceDisabled = {},
            )
        }
        rule.onNodeWithContentDescription(menu).assertExists()
        rule.onNodeWithText("B").assertIsNotSelected().performTouchInput { longClick() }
        rule.onNodeWithContentDescription(menu).assertDoesNotExist()
        rule.onNodeWithText(sort).assertExists()
        rule.onNodeWithText(save).performClick()
        rule.runOnIdle {
            assertEquals(0, changes)
            assertEquals(false, shown.value)
        }
    }

    @Test
    @Config(sdk = [31, 34])
    fun filteredReorderValidatesPositionsAndMovesOnlyMatchingSitesOnDone() {
        val sites = listOf("Site A", "Other", "Site B").map { label ->
            SourceBean().apply { name = label; key = label }
        }
        val shown = mutableStateOf(true)
        val saves = mutableListOf<List<SourceBean>>()
        lateinit var sort: String
        lateinit var moveTo: String
        lateinit var range: String
        lateinit var confirm: String
        lateinit var save: String
        showUi {
            sort = stringResource(Res.string.home_source_sort)
            moveTo = stringResource(Res.string.home_source_move_to)
            range = stringResource(Res.string.home_source_position, 2)
            confirm = stringResource(Res.string.common_confirm)
            save = stringResource(Res.string.common_save)
            CouiSourceSheet(
                visible = shown,
                onSaveOrder = { saves.add(it) },
                defaultOrder = { sites },
                currentSource = sites.first(),
                sources = sites,
                subscribeItems = emptyList(),
                activeSubscribeIndex = -1,
                onDismiss = { shown.value = false },
                onSwitchSubscribe = {},
                onSwitchSource = {},
                onRecheckSubscribes = {},
                onOpenConfigManage = {},
                isSubscribeDisabled = { false },
                onSourceDisabled = {},
            )
        }
        val search = rule.onNode(hasImeAction(ImeAction.Search))
        search.performTextReplacement("site")
        search.performImeAction()
        rule.onNodeWithText("Other").assertDoesNotExist()
        rule.onNodeWithText("Site B").performTouchInput { longClick() }
        rule.onNodeWithContentDescription("$sort Site B").assertHasClickAction().performClick()
        rule.onNodeWithText(moveTo).performClick()
        val position = rule.onNode(hasImeAction(ImeAction.Done))
        position.performTextReplacement("3")
        position.assert(SemanticsMatcher.expectValue(SemanticsProperties.Error, range))
        rule.onNodeWithText(confirm).assertIsNotEnabled()
        position.performImeAction()
        position.performTextReplacement("1x")
        position.assertTextContains("3")
        position.performTextReplacement("1")
        rule.onNodeWithText(confirm).assertIsEnabled()
        position.performImeAction()
        position.assertDoesNotExist()
        rule.onNodeWithText(save).performClick()
        rule.runOnIdle {
            assertEquals(listOf(listOf(sites[2], sites[1], sites[0])), saves)
            assertEquals(false, shown.value)
        }
    }

    @Test
    fun cancellingInputDiscardsDraftAndReopeningReadsSavedValue() {
        var visible by mutableStateOf(true)
        var saved by mutableStateOf("saved")
        lateinit var cancel: String
        showUi {
            cancel = stringResource(Res.string.common_cancel)
            CouiTextInputDialog(
                visible = visible,
                title = "Edit",
                initialText = saved,
                onDismiss = { visible = false },
                onConfirm = { saved = it },
            )
        }
        rule.onNode(hasSetTextAction()).performTextReplacement("draft")
        rule.onNode(hasSetTextAction()).assertTextEquals("draft")
        rule.onNodeWithText(cancel).performClick()
        rule.onNode(hasSetTextAction()).assertDoesNotExist()
        rule.runOnIdle { visible = true }
        rule.onNode(hasSetTextAction()).assertTextEquals("saved")
        rule.onNodeWithText(cancel).performClick()
        rule.runOnIdle {
            saved = "updated"
            visible = true
        }
        rule.onNode(hasSetTextAction()).assertTextEquals("updated")
    }

    @Test
    fun deletionRetainsMessageThroughExitAndUsesNextRequestOnReopen() {
        val removed = mutableListOf<String>()
        var request by mutableStateOf<CouiDeleteRequest?>(CouiDeleteRequest("Delete", "First") { removed.add("first") })
        lateinit var confirm: String
        showUi {
            confirm = stringResource(Res.string.common_delete)
            CouiDeleteDialog(request, onDismiss = { request = null })
        }
        rule.onNodeWithText("First").assertExists()
        rule.mainClock.autoAdvance = false
        rule.runOnIdle { request = null }
        rule.mainClock.advanceTimeBy(48)
        rule.onNodeWithText("First").assertExists()
        rule.mainClock.autoAdvance = true
        rule.onNodeWithText("First").assertDoesNotExist()
        rule.runOnIdle { request = CouiDeleteRequest("Remove", "Second") { removed.add("second") } }
        rule.onNodeWithText("Second").assertExists()
        rule.onNodeWithText(confirm).performClick()
        rule.runOnIdle { assertEquals(listOf("second"), removed) }
    }
}
