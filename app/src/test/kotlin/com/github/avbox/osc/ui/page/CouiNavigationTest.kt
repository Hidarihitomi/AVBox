package com.github.avbox.osc.ui.page

import android.view.View
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.CompositionLocalProvider
import com.github.avbox.osc.ui.components.LocalTabTopRequests
import com.github.avbox.osc.ui.components.CouiCollapsingListScaffold
import kotlinx.coroutines.flow.MutableSharedFlow
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.avbox.osc.platform.toast.AndroidToast
import com.github.avbox.osc.testing.TestApplication
import com.github.avbox.osc.ui.ComposeTestActivity
import com.github.avbox.osc.ui.components.CouiToastHost
import com.github.avbox.osc.ui.components.CouiTrackList
import com.github.avbox.osc.ui.components.CouiWindowBackdropHost
import com.github.avbox.osc.ui.components.WeekdayRes
import com.github.avbox.osc.ui.navbar.NavMetrics
import com.github.avbox.osc.ui.theme.DefaultGlassConfig
import com.github.avbox.shared.ui.resources.*
import com.itos.coui.backdrop.CouiBackdrop
import com.itos.coui.menu.rememberCouiWindowBackdrop
import com.itos.coui.theme.CouiTheme
import org.jetbrains.compose.resources.stringResource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertSame
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = TestApplication::class)
class CouiNavigationTest {
    @get:Rule val rule = createAndroidComposeRule<ComposeTestActivity>()

    private fun showUi(content: @Composable () -> Unit) {
        rule.setContent { CouiTheme(darkTheme = false, content = content) }
    }

    private fun role(value: Role) = SemanticsMatcher.expectValue(SemanticsProperties.Role, value)

    @Test
    @Config(sdk = [31, 32, 33, 34])
    fun navigationExposesOnlyNamedControlsAndUpdatesSelection() {
        var index by mutableIntStateOf(0)
        var showLive by mutableStateOf(true)
        var liveClicks = 0
        lateinit var labels: List<String>
        lateinit var live: String
        showUi {
            labels = listOf(Res.string.tab_home, Res.string.tab_records, Res.string.tab_following, Res.string.tab_mine)
                .map { stringResource(it) }
            live = stringResource(Res.string.common_live)
            HomeNavigationScaffold(
                glassConfig = DefaultGlassConfig.copy(navbarEnabled = true),
                selectedTabIndex = { index },
                onTabSelected = { index = it },
                showLive = showLive,
                onLive = { liveClicks++ },
            ) { Box(Modifier.fillMaxSize()) }
        }
        rule.onAllNodes(hasClickAction()).assertCountEquals(5)
        rule.onNodeWithText(labels.first()).assert(role(Role.Tab)).assertIsSelected()
        labels.drop(1).forEach { label ->
            rule.onNodeWithContentDescription(label).assert(role(Role.Tab)).assertIsNotSelected()
        }
        rule.onNodeWithContentDescription(live).assert(role(Role.Button)).performClick()
        rule.runOnIdle {
            assertEquals(1, liveClicks)
            assertEquals(0, index)
        }
        rule.onNodeWithContentDescription(labels[2]).performClick()
        rule.onNodeWithText(labels[2]).assertIsSelected()
        rule.onNodeWithContentDescription(labels.first()).assertIsNotSelected()
        rule.runOnIdle { showLive = false }
        rule.onNodeWithContentDescription(live).assertDoesNotExist()
        rule.onAllNodes(hasClickAction()).assertCountEquals(4)
        rule.onNodeWithText(labels[2]).assertIsSelected()
    }

    @Test
    fun doubleTapOnlyTargetsTheTappedTabAndSkipsLive() {
        var selected by mutableIntStateOf(0)
        var live by mutableStateOf(true)
        val taps = mutableListOf<Int>()
        showUi {
            HomeNavigationScaffold(DefaultGlassConfig, { selected }, { selected = it }, live, {}, { taps.add(it) }) {
                Box(Modifier.fillMaxSize())
            }
        }
        rule.onAllNodes(role(Role.Tab))[0].performTouchInput { doubleClick() }
        rule.onNode(role(Role.Button)).performTouchInput { doubleClick() }
        rule.onAllNodes(role(Role.Tab))[2].performTouchInput { doubleClick() }
        rule.runOnIdle {
            assertEquals(listOf(0, 2), taps)
            assertEquals(2, selected)
            live = false
        }
        rule.onAllNodes(role(Role.Tab))[1].performTouchInput { click() }
        rule.onAllNodes(role(Role.Tab))[3].performTouchInput { doubleClick() }
        rule.runOnIdle { assertEquals(listOf(0, 2, 3), taps) }
    }

    @Test
    fun doubleTapScrollsOnlyTheTargetGridOrColumnAndSingleTapKeepsPosition() {
        val requests = List(4) { MutableSharedFlow<Unit>(extraBufferCapacity = 1) }
        val grid = LazyGridState(12, 5)
        val column = ScrollState(300)
        var selected by mutableIntStateOf(1)
        showUi {
            HomeNavigationScaffold(DefaultGlassConfig, { selected }, { selected = it }, true, {}, { requests[it].tryEmit(Unit) }) {
                CompositionLocalProvider(LocalTabTopRequests provides requests[1]) {
                    CouiCollapsingListScaffold("Records", scrollState = grid) {
                        LazyVerticalGrid(GridCells.Fixed(2), state = grid) {
                            items(80) { Box(Modifier.height(140.dp)) }
                        }
                    }
                }
                CompositionLocalProvider(LocalTabTopRequests provides requests[3]) {
                    CouiCollapsingListScaffold("Settings", scrollState = column) {
                        Box(Modifier.verticalScroll(column)) { Box(Modifier.height(3000.dp)) }
                    }
                }
            }
        }
        rule.onAllNodes(role(Role.Tab))[1].performTouchInput { doubleClick() }
        rule.runOnIdle {
            assertEquals(0, grid.firstVisibleItemIndex)
            assertEquals(0, grid.firstVisibleItemScrollOffset)
            assertEquals(300, column.value)
        }
        rule.onAllNodes(role(Role.Tab))[3].performTouchInput { click() }
        rule.runOnIdle { assertEquals(300, column.value) }
        rule.onAllNodes(role(Role.Tab))[3].performTouchInput { advanceEventTime(600); doubleClick() }
        rule.runOnIdle { assertEquals(0, column.value) }
    }

    @Test
    fun navigationKeepsItsMarginAboveThreeButtonBar() {
        lateinit var host: View
        var systemBar = 0.dp
        var padding = 0.dp
        rule.runOnUiThread { WindowCompat.setDecorFitsSystemWindows(rule.activity.window, false) }
        showUi {
            host = LocalView.current
            val bars = WindowInsets.navigationBars
            systemBar = with(LocalDensity.current) { bars.getBottom(this).toDp() }
            HomeNavigationScaffold(DefaultGlassConfig, { 0 }, {}, true, {}) {
                padding = it.calculateBottomPadding()
                Box(Modifier.fillMaxSize())
            }
        }
        rule.runOnIdle {
            val inset = with(rule.density) { 48.dp.roundToPx() }
            ViewCompat.dispatchApplyWindowInsets(host, WindowInsetsCompat.Builder()
                .setInsets(WindowInsetsCompat.Type.navigationBars(), Insets.of(0, 0, 0, inset))
                .setVisible(WindowInsetsCompat.Type.navigationBars(), true).build())
        }
        rule.runOnIdle {
            assertEquals(48.dp, systemBar)
            assertEquals(48.dp + NavMetrics.FLOATING_OVERLAY_DP.dp, padding)
        }
    }

    @Test
    @Config(sdk = [32, 34], qualifiers = "w800dp-h400dp-land-mdpi")
    fun landscapeBodyAvoidsSideNavigationAndCutoutsOnce() {
        lateinit var host: View
        var width = 0
        rule.runOnUiThread { WindowCompat.setDecorFitsSystemWindows(rule.activity.window, false) }
        showUi {
            host = LocalView.current
            HomeNavigationScaffold(DefaultGlassConfig, { 0 }, {}, true, {}) {
                Box(Modifier.fillMaxSize().onSizeChanged { width = it.width })
            }
        }
        fun dispatch(left: Int, right: Int) {
            rule.runOnIdle {
                ViewCompat.dispatchApplyWindowInsets(host, WindowInsetsCompat.Builder()
                    .setInsets(WindowInsetsCompat.Type.navigationBars(), Insets.of(0, 0, right, 0))
                    .setVisible(WindowInsetsCompat.Type.navigationBars(), true)
                    .setInsets(WindowInsetsCompat.Type.displayCutout(), Insets.of(left, 0, 0, 0))
                    .build())
            }
        }
        dispatch(0, 0)
        val full = rule.runOnIdle { width }
        dispatch(0, 48)
        rule.runOnIdle { assertEquals(full - 48, width) }
        dispatch(32, 48)
        rule.runOnIdle { assertEquals(full - 80, width) }
        dispatch(0, 0)
        rule.runOnIdle { assertEquals(full, width) }
    }

    @Test
    @Config(sdk = [31, 34])
    fun bootFailureOffersRetryAndExplicitOfflineModeWithoutStaleMessages() {
        var error by mutableStateOf<String?>(null)
        val events = mutableListOf<String>()
        lateinit var retry: String
        lateinit var offline: String
        showUi {
            retry = stringResource(Res.string.common_retry)
            offline = stringResource(Res.string.config_continue_offline)
            CouiWindowBackdropHost(overlay = {}) {
                BootErrorDialog(
                    message = error,
                    onRetry = { events.add("retry"); error = null },
                    onContinueOffline = { events.add("offline"); error = null },
                )
            }
        }
        rule.onNodeWithText(retry).assertDoesNotExist()
        rule.runOnIdle { error = "First failure" }
        rule.onNodeWithText("First failure").assertIsDisplayed()
        rule.onNodeWithText(retry).performClick()
        rule.onNodeWithText(offline).assertDoesNotExist()
        rule.runOnIdle { error = "Second failure" }
        rule.onNodeWithText("First failure").assertDoesNotExist()
        rule.onNodeWithText("Second failure").assertIsDisplayed()
        rule.onNodeWithText(offline).performClick()
        rule.onNodeWithText(retry).assertDoesNotExist()
        rule.runOnIdle { assertEquals(listOf("retry", "offline"), events) }
    }

    @Test
    @Config(sdk = [31, 34], qualifiers = "en-rUS-w320dp-h480dp-port-mdpi")
    fun narrowWeekFiltersKeepSevenDaysOnOneLineAndOneActiveTab() {
        var day by mutableStateOf<Int?>(null)
        lateinit var week: String
        lateinit var labels: List<String>
        showUi {
            week = stringResource(Res.string.following_week)
            labels = WeekdayRes.map { stringResource(it) }
            Box(Modifier.padding(horizontal = 16.dp)) {
                CouiWeekdayFilterBar(emptyList(), today = 2, selectedDay = day, onSelectDay = { day = it })
            }
        }
        rule.onAllNodes(role(Role.Tab)).assertCountEquals(8)
        val first = rule.onNodeWithText(week).assertIsSelected()
        val days = labels.map { rule.onNodeWithText(it).assertIsNotSelected().assertIsDisplayed() }
        val bounds = days.map { it.fetchSemanticsNode().boundsInRoot }
        org.junit.Assert.assertTrue(bounds.first().top >= first.fetchSemanticsNode().boundsInRoot.bottom)
        bounds.zipWithNext().forEach { (left, right) ->
            assertEquals(left.top, right.top, 0f)
            assertEquals(left.width, right.width, 1f)
            org.junit.Assert.assertTrue(left.right <= right.left)
        }
        days.last().performTouchInput { click() }.assertIsSelected()
        first.assertIsNotSelected()
        rule.runOnIdle { assertEquals(6, day) }
        first.performClick().assertIsSelected()
        days.last().assertIsNotSelected()
        rule.runOnIdle { assertEquals(null, day) }
    }

    @Test
    @Config(qualifiers = "zh-rCN-w720dp-h400dp-land-mdpi")
    fun wideWeekFiltersKeepTheWholeColumnTappableOutsideTheHighlight() {
        var day by mutableStateOf<Int?>(null)
        lateinit var labels: List<String>
        showUi {
            labels = WeekdayRes.map { stringResource(it) }
            CouiWeekdayFilterBar(emptyList(), today = 0, selectedDay = day, onSelectDay = { day = it })
        }
        val first = rule.onNodeWithText(labels.first()).assertWidthIsAtLeast(80.dp).assertHeightIsAtLeast(64.dp)
        first.performTouchInput { click(Offset(3f, center.y)) }.assertIsSelected()
        rule.runOnIdle { assertEquals(0, day) }
        val last = rule.onNodeWithText(labels.last()).assertHeightIsAtLeast(64.dp)
        last.performTouchInput { click(Offset(width - 3f, center.y)) }.assertIsSelected()
        first.assertIsNotSelected()
        rule.runOnIdle { assertEquals(6, day) }
    }

    @Test
    @Config(qualifiers = "zh-rCN-w320dp-h480dp-port-mdpi")
    fun weekTotalCountsShowsButDayCountsExcludeWatchedUpdates() {
        val show = FollowRowModel(1, null, null, null, null, null, "0,2", 20, 0L)
        val entries = listOf(
            FollowEntry(show, null, watchedDays = setOf(0)),
            FollowEntry(show.copy(id = 2), null, watchedDays = emptySet()),
        )
        lateinit var weekSummary: String
        lateinit var monday: String
        lateinit var wednesday: String
        showUi {
            weekSummary = stringResource(Res.string.following_section_week, 2)
            monday = stringResource(Res.string.following_day_pending, stringResource(Res.string.weekday_mon), 1)
            wednesday = stringResource(Res.string.following_today_pending, stringResource(Res.string.weekday_wed), 2)
            CouiWeekdayFilterBar(entries, today = 2, selectedDay = 2, onSelectDay = {})
        }
        rule.onNodeWithText(weekSummary).assertIsDisplayed()
        rule.onNodeWithContentDescription(monday).assertIsNotSelected().assert(hasText("1"))
        rule.onNodeWithContentDescription(wednesday).assertIsSelected().assert(hasText("2"))
        rule.onAllNodes(role(Role.Tab) and isSelected()).assertCountEquals(1)
    }

    @Test
    @Config(sdk = [31, 34], qualifiers = "zh-rCN-w320dp-h640dp-port-mdpi")
    fun homeCapsulePlacesSearchOnTheLeftAndSettingsOnTheRight() {
        val actions = mutableListOf<String>()
        lateinit var search: String
        lateinit var settings: String
        showUi {
            search = stringResource(Res.string.common_search)
            settings = stringResource(Res.string.search_settings)
            HomeTopBarActions(onSearch = { actions.add(search) }, onSearchSettings = { actions.add(settings) })
        }
        rule.onAllNodes(hasClickAction()).assertCountEquals(2)
        val left = rule.onNodeWithContentDescription(search).assert(role(Role.Button))
        val right = rule.onNodeWithContentDescription(settings).assert(role(Role.Button))
        val a = left.assertWidthIsEqualTo(40.dp).assertHeightIsEqualTo(40.dp).fetchSemanticsNode().boundsInRoot
        val b = right.assertWidthIsEqualTo(40.dp).assertHeightIsEqualTo(40.dp).fetchSemanticsNode().boundsInRoot
        assertEquals(a.right, b.left, 0f)
        assertEquals(a.top, b.top, 0f)
        left.performTouchInput { click() }
        right.performTouchInput { click() }
        rule.runOnIdle { assertEquals(listOf(search, settings), actions) }
    }

    @Test
    fun trackRowsExposeSingleChoiceAndDispatchOnce() {
        var selected by mutableIntStateOf(1)
        val selections = mutableListOf<Int>()
        showUi {
            CouiTrackList(listOf("Track A", "Track B"), selected) {
                selected = it
                selections.add(it)
            }
        }
        rule.onNodeWithText("Track B").assert(role(Role.RadioButton)).assertIsSelected()
        rule.onNodeWithText("Track A").assertIsNotSelected().performClick().assertIsSelected()
        rule.onNodeWithText("Track B").assertIsNotSelected()
        rule.runOnIdle { assertEquals(listOf(0), selections) }
    }

    @Test
    fun toastSharesPageWindowSourceAndCanBeCancelled() {
        var pageSource: CouiBackdrop? = null
        var toastSource: CouiBackdrop? = null
        showUi {
            CouiWindowBackdropHost(overlay = {
                toastSource = rememberCouiWindowBackdrop()
                CouiToastHost()
            }) {
                pageSource = rememberCouiWindowBackdrop()
                Box(Modifier.fillMaxSize())
            }
        }
        val cancel = rule.runOnIdle {
            assertNotNull(pageSource)
            assertSame(pageSource, toastSource)
            AndroidToast.showCancellable("Notice")
        }
        rule.onNodeWithText("Notice").assertIsDisplayed()
        rule.runOnIdle { cancel() }
        rule.onNodeWithText("Notice").assertDoesNotExist()
    }
}
