package com.github.avbox.osc.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.avbox.osc.bean.EpgInfo
import com.github.avbox.osc.bean.LiveChannelGroup
import com.github.avbox.osc.bean.LiveChannelItem
import com.github.avbox.osc.testing.TestApplication
import com.github.avbox.osc.ui.music.MusicPlayerScreen
import com.github.avbox.osc.ui.music.MusicPlayerState
import com.github.avbox.osc.ui.settings.CouiSharedControls
import com.github.avbox.shared.ui.resources.*
import com.itos.coui.theme.CouiTheme
import java.util.Date
import org.jetbrains.compose.resources.stringResource
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [31], application = TestApplication::class)
class CouiPlaybackTest {
    @get:Rule val rule = createAndroidComposeRule<ComposeTestActivity>()

    private var live by mutableStateOf(LivePlayUiState(frame = LivePageFrame(pageState = PageState.READY)))
    private val events = mutableListOf<String>()
    private lateinit var retry: String
    private lateinit var confirm: String
    private lateinit var playPause: String
    private lateinit var guide: String

    private fun showLive() {
        val actions = LivePlayActions(
            page = LivePageActions(
                onRetryLoad = { events.add("retry") },
                onPasswordConfirm = {
                    events.add("confirm=$it")
                    live = live.copy(passwordDialogTarget = null)
                },
                onPasswordDismiss = { live = live.copy(passwordDialogTarget = null) },
            ),
            player = LivePlayerActions(
                videoView = { null },
                onExitFullscreen = {},
                onEpgSheetOpen = { live = live.copy(epg = live.epg.copy(sheetVisible = true)) },
                onSettingsSheetOpen = {},
                onTimeshiftSeek = { events.add("seek=$it") },
                onTimeshiftTogglePlay = { events.add("toggle") },
            ),
            epg = LiveEpgActions(
                onDismiss = { live = live.copy(epg = live.epg.copy(sheetVisible = false)) },
                onRowClicked = {
                    events.add("epg=$it")
                    true
                },
            ),
            list = LiveChannelListActions(
                onToggleGroup = { events.add("group=$it") },
                onSelectChannel = { group, position -> events.add("channel=$group,$position") },
            ),
            settings = LiveSettingsActions(
                onDismiss = {},
                onItemClick = { group, index -> events.add("setting=$group,$index") },
                onItemLongClick = { events.add("remove=$it") },
            ),
        )
        rule.setContent {
            CouiTheme(darkTheme = false) {
                retry = stringResource(Res.string.common_retry)
                confirm = stringResource(Res.string.common_confirm)
                guide = stringResource(Res.string.live_epg)
                playPause = stringResource(Res.string.player_play_pause)
                LiveScreen(live, actions)
            }
        }
    }

    @Test
    fun emptyRetryAndMaskedPasswordSubmitOnlyNonBlankValuesAndClearOnDismiss() {
        live = live.copy(frame = LivePageFrame(pageState = PageState.EMPTY))
        showLive()
        rule.onNodeWithText(retry).performClick()
        rule.runOnIdle { live = live.copy(passwordDialogTarget = 3 to 1) }
        val field = rule.onNode(hasSetTextAction())
        field.assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Password))
        field.performTextReplacement("  ")
        rule.onNodeWithText(confirm).assertIsNotEnabled()
        field.performTextReplacement(" 1234 ")
        field.performImeAction()
        field.assertDoesNotExist()
        rule.runOnIdle {
            assertEquals(listOf("retry", "confirm=1234"), events)
            live = live.copy(passwordDialogTarget = 3 to 1)
        }
        rule.onNodeWithText(confirm).assertIsNotEnabled()
    }

    @Test
    @Config(sdk = [34])
    fun channelPositionAndProgramAvailabilitySurviveOpeningAndClosingTheGuide() {
        val group = LiveChannelGroup().apply {
            groupIndex = 2
            groupName = "Sport"
        }
        val channel = LiveChannelItem().apply {
            channelIndex = 15
            channelName = "Match"
        }
        val past = Date(0)
        val future = Date(4_102_444_800_000L)
        live = live.copy(
            channelList = LiveChannelListUi(
                rows = listOf(LiveListRow(group, null, -1, "g"), LiveListRow(group, channel, 3, "c")),
                playingGroupIndex = 2,
                playingChannelIndex = 15,
                expandedGroups = setOf(2),
            ),
            epg = LiveEpgUi(
                channelName = "Match",
                canCatchup = true,
                epgList = listOf(
                    EpgInfo(past, "Replay", past, "03:00", "04:00", 0),
                    EpgInfo(future, "Upcoming", future, "03:00", "04:00", 1),
                ),
            ),
        )
        showLive()
        rule.onNodeWithText("Sport").performClick()
        rule.onNodeWithText("Match").assertIsSelected().performClick()
        rule.onNodeWithContentDescription(guide).performClick()
        rule.onNodeWithText("Upcoming").assertIsNotEnabled()
        rule.onNodeWithText("Replay").performClick()
        rule.onNodeWithText("Upcoming").assertDoesNotExist()
        rule.runOnIdle { assertEquals(listOf("group=2", "channel=2,3", "epg=0"), events) }
    }

    @Test
    fun timeshiftKeepsPlaybackPositionUnitsAndToggleAction() {
        live = live.copy(
            frame = LivePageFrame(pageState = PageState.READY, fullScreen = true),
            timeshift = LiveTimeshiftUi(position = 2_000, duration = 10_000, isBackState = true),
            overlay = LiveOverlayUi(visible = true),
        )
        showLive()
        rule.onNodeWithContentDescription(playPause).performClick()
        rule.onNode(SemanticsMatcher.keyIsDefined(SemanticsActions.SetProgress))
            .performSemanticsAction(SemanticsActions.SetProgress) { it(6_000f) }
        rule.runOnIdle { assertEquals(listOf("toggle", "seek=6000.0"), events) }
    }

    @Test
    fun liveSettingsDispatchSwitchChoiceAndLongPressToOriginalIndices() {
        live = live.copy(settings = LiveSettingsUi(
            sheetVisible = true,
            groups = listOf(
                LiveSettingsGroupUi(4, "Options", switchRow = true, items = listOf(
                    LiveSettingsItemUi(2, "Auto", checked = true),
                )),
                LiveSettingsGroupUi(6, "History", longPressDelete = true, items = listOf(
                    LiveSettingsItemUi(0, "Default", selected = true),
                    LiveSettingsItemUi(2, "Saved"),
                )),
            ),
        ))
        showLive()
        rule.onNodeWithText("Auto").assertIsOn().performClick()
        rule.onNodeWithText("Default").assertIsSelected().performClick()
        rule.onNodeWithText("Saved").performSemanticsAction(SemanticsActions.OnLongClick)
        rule.runOnIdle { assertEquals(listOf("setting=4,2", "setting=6,0", "remove=1"), events) }
    }

    @Test
    fun darkMusicQueueSelectsSongAndCloses() {
        val music = MusicPlayerState().apply {
            applyMeta("Title", "Artist", "", "", listOf("First", "Second"), 1, "queue")
        }
        lateinit var queue: String
        rule.setContent {
            CouiTheme(darkTheme = true) {
                CouiSharedControls {
                    queue = stringResource(Res.string.music_episodes)
                    MusicPlayerScreen(
                        state = music,
                        onTogglePlay = {}, onPrevious = {}, onNext = {}, onSeek = {},
                        onSelectQueue = { events.add("queue=$it") },
                        onCyclePlayMode = {}, onToggleCollect = {}, onCast = {},
                    )
                }
            }
        }
        rule.onNodeWithContentDescription(queue).performClick()
        rule.onNodeWithText("Second").assertIsSelected()
        rule.onNodeWithText("First").assertIsNotSelected().performClick()
        rule.onNodeWithText("Second").assertDoesNotExist()
        rule.runOnIdle { assertEquals(listOf("queue=0"), events) }
    }
}
