package com.github.avbox.osc.ui.page

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.avbox.osc.testing.TestApplication
import com.github.avbox.osc.ui.ComposeTestActivity
import com.github.avbox.osc.ui.DetailFollowState
import com.github.avbox.osc.ui.DetailSchedule
import com.github.avbox.osc.ui.components.CouiFollowReminderSheet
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
class CouiFollowTimeTest {
    @get:Rule val rule = createAndroidComposeRule<ComposeTestActivity>()
    private lateinit var hour: String
    private lateinit var minute: String
    private lateinit var save: String
    private var result: DetailSchedule? = null

    private lateinit var initial: DetailSchedule
    private lateinit var initialDay: String
    private lateinit var dayLabel: String

    private fun show(saved: DetailSchedule? = null) {
        initial = saved ?: DetailSchedule()
        var state by mutableStateOf(DetailFollowState(saved = saved, draft = initial, open = true))
        rule.setContent {
            CouiTheme(darkTheme = false, colorScheme = CouiPresets.Light) {
                CouiWindowBackdropHost(overlay = {}) {
                    initialDay = stringResource(com.github.avbox.osc.ui.components.WeekdayRes[initial.days.min()])
                    dayLabel = stringResource(Res.string.follow_update_day)
                    hour = stringResource(Res.string.follow_hour)
                    minute = stringResource(Res.string.follow_minute)
                    save = stringResource(if (saved == null) Res.string.follow_add else Res.string.follow_save_changes)
                    CouiFollowReminderSheet(
                        state = state,
                        info = null,
                        onChange = { change -> state = state.copy(draft = change(state.draft)) },
                        onSave = { result = state.draft },
                        onDismiss = { state = state.copy(open = false) },
                        onRetry = {},
                    )
                }
            }
        }
    }

    private fun setWheel(label: String, value: Int) {
        rule.onNodeWithContentDescription(label).assertIsDisplayed()
            .performSemanticsAction(SemanticsActions.SetProgress) { check(it(value.toFloat())) }
    }

    @Test
    fun addSupportsIndependentHourAndMinuteWheels() {
        show()
        rule.onNodeWithText("21:00").performClick()
        setWheel(minute, 5)
        setWheel(hour, 8)
        rule.onNodeWithText("08:05").assertExists()
        rule.onNode(hasText(save) and hasClickAction()).performClick()
        rule.runOnIdle { assertEquals(initial.copy(hour = 8, minute = 5), result) }
    }

    @Test
    fun newScheduleShowsLocalWeekdayAndAllowsChangingItBeforeSaving() {
        val before = java.time.LocalDate.now().dayOfWeek.value - 1
        show()
        val day = initial.days.single()
        check(day == before || day == java.time.LocalDate.now().dayOfWeek.value - 1)
        rule.onNodeWithText(initialDay).assertIsDisplayed().performClick()
        val next = (day + 1) % 7
        setWheel(dayLabel, next)
        rule.onNode(hasText(save) and hasClickAction()).performClick()
        rule.runOnIdle { assertEquals(DetailSchedule(setOf(next), 21, 0), result) }
    }

    @Test
    fun scrollingMinutesLeavesHourUntouched() {
        show(DetailSchedule(setOf(2), 14, 20))
        rule.onNodeWithText("14:20").performClick()
        rule.onNodeWithContentDescription(minute).assertIsDisplayed()
        rule.mainClock.autoAdvance = false
        rule.onNodeWithContentDescription(minute).performTouchInput {
            swipe(center.copy(y = height * 0.8f), center.copy(y = height * 0.2f), 650L)
        }
        rule.mainClock.advanceTimeBy(1200L)
        rule.onNode(hasText(save) and hasClickAction()).assertIsEnabled().performClick()
        rule.runOnIdle {
            val saved = requireNotNull(result)
            assertEquals(14, saved.hour)
            check(saved.minute in 0..59 && saved.minute != 20)
        }
    }

    @Test
    fun dayAndWeekCardsRenderTheSavedMinute() {
        val follow = FollowRowModel(1, "cid", "source", "id", "Series", null, "0,1", 8, 0L, 5)
        var day by mutableStateOf<Int?>(0)
        rule.setContent {
            CouiTheme(darkTheme = false, colorScheme = CouiPresets.Light) {
                CouiFollowCard(
                    follow = follow,
                    history = null,
                    totalEpisodes = null,
                    playedPercent = null,
                    editMode = false,
                    selected = false,
                    selectedDay = day,
                    today = 0,
                    onClick = {},
                    onLongClick = {},
                )
            }
        }
        for (selected in listOf(0, 1, null)) {
            rule.runOnIdle { day = selected }
            rule.onNodeWithText("08:05", substring = true).assertIsDisplayed()
        }
    }

    @Test
    fun changingOnlyMinuteEnablesSaveAndKeepsDays() {
        val saved = DetailSchedule(setOf(1, 4), 23, 30)
        show(saved)
        rule.onNodeWithText("23:30").performClick()
        rule.onNode(hasText(save) and hasClickAction()).assertIsNotEnabled()
        setWheel(minute, 59)
        rule.onNodeWithText("23:59").assertExists()
        rule.onNode(hasText(save) and hasClickAction()).assertIsEnabled().performClick()
        rule.runOnIdle { assertEquals(saved.copy(minute = 59), result) }
    }
}
