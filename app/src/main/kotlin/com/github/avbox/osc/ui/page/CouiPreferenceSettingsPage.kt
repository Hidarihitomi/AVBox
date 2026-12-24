package com.github.avbox.osc.ui.page

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.github.avbox.osc.ui.DetailPlayEntryMode
import com.github.avbox.osc.ui.components.CouiChoiceOptionRow
import com.github.avbox.osc.ui.components.CouiRowDivider
import com.github.avbox.osc.ui.components.CouiSettingsGroup
import com.github.avbox.osc.ui.components.CouiSettingsPageBackground
import com.github.avbox.osc.ui.components.CouiSliderRow
import com.github.avbox.osc.ui.components.CouiSwitchRow
import com.github.avbox.osc.ui.components.CouiSettingsScaffold
import com.github.avbox.osc.ui.components.CouiValueRow
import com.github.avbox.osc.ui.platform.platformSmallestWidthDp
import com.github.avbox.osc.ui.platform.screenOrientationLandscape
import com.github.avbox.osc.ui.settings.DanmuSettingsActions
import com.github.avbox.osc.ui.settings.DanmuSettingsUi
import com.github.avbox.osc.ui.settings.PlaybackSettingsActions
import com.github.avbox.osc.ui.settings.PlaybackSettingsUi
import com.github.avbox.osc.ui.settings.SearchSettingsUi
import com.github.avbox.osc.ui.settings.UiSettingsActions
import com.github.avbox.osc.ui.settings.UiSettingsUi
import com.github.avbox.shared.ui.resources.*
import com.itos.coui.dialog.CouiDialogAction
import com.github.avbox.osc.ui.components.CouiBlurDialog as CouiDialog
import com.itos.coui.textfield.TextField as CouiTextField
import kotlin.math.roundToInt
import org.jetbrains.compose.resources.stringResource

@Composable
fun CouiPreferenceSettingsScreen(
    ui: UiSettingsUi,
    uiActions: UiSettingsActions,
    search: SearchSettingsUi,
    danmu: DanmuSettingsUi,
    danmuActions: DanmuSettingsActions,
    playback: PlaybackSettingsUi,
    playbackActions: PlaybackSettingsActions,
    onSearchThreadsChange: (Int) -> Unit,
    onHistoryMergeChange: (Boolean) -> Unit,
    onNavigateBack: () -> Unit,
    languageRow: @Composable () -> Unit = {},
) {
    var sliderSpeed by remember(ui.longPressSpeed) { mutableStateOf(ui.longPressSpeed) }
    var sliderBuffer by remember(playback.bufferTimes) { mutableStateOf(playback.bufferTimes) }
    var sliderThreads by remember(search.searchThreads) { mutableStateOf(search.searchThreads) }
    var danmuApiDialog by remember { mutableStateOf(false) }
    val detailPlayAvailable = platformSmallestWidthDp() < 600 && !screenOrientationLandscape()

    val listState = rememberScrollState()
    CouiSettingsPageBackground {
        CouiSettingsScaffold(
            title = stringResource(Res.string.settings_preference_title),
            scrollState = listState,
            onNavigateBack = onNavigateBack,
        ) { topPad ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(listState)
                    .padding(top = topPad + 8.dp, bottom = 72.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CouiSettingsGroup(title = stringResource(Res.string.settings_group_language_layout)) {
                    languageRow()
                    CouiRowDivider()
                    val columnOptions = listOf(
                        stringResource(Res.string.settings_collect_columns_three),
                        stringResource(Res.string.settings_collect_columns_two),
                    )
                    val columnCounts = listOf(3, 2)
                    CouiChoiceOptionRow(
                        title = stringResource(Res.string.settings_collect_columns),
                        valueText = columnOptions[if (ui.collectColumns == 3) 0 else 1],
                        labels = columnOptions,
                        selectedIndex = columnCounts.indexOf(ui.collectColumns),
                        onSelected = { uiActions.setCollectColumns(columnCounts[it]) },
                    )
                    if (detailPlayAvailable) {
                        CouiRowDivider()
                        val modes = listOf(DetailPlayEntryMode.Fullscreen, DetailPlayEntryMode.Inline)
                        val modeLabels = listOf(
                            stringResource(Res.string.settings_detail_play_fullscreen),
                            stringResource(Res.string.settings_detail_play_inline),
                        )
                        val selected = modes.indexOf(ui.detailPlayEntryMode).coerceAtLeast(0)
                        CouiChoiceOptionRow(
                            title = stringResource(Res.string.settings_detail_play),
                            valueText = modeLabels[selected],
                            labels = modeLabels,
                            selectedIndex = selected,
                            onSelected = { uiActions.setDetailPlayEntryMode(modes[it]) },
                        )
                    }
                }

                CouiSettingsGroup(title = stringResource(Res.string.settings_group_privacy)) {
                    CouiSwitchRow(
                        title = stringResource(Res.string.settings_history_merge),
                        checked = search.historyMerge,
                        onCheckedChange = onHistoryMergeChange,
                    )
                    CouiRowDivider()
                    CouiSwitchRow(
                        title = stringResource(Res.string.settings_incognito),
                        checked = ui.incognito,
                        onCheckedChange = uiActions.setIncognito,
                    )
                    CouiRowDivider()
                    CouiSwitchRow(
                        title = stringResource(Res.string.settings_hide_status_bar),
                        subtitle = stringResource(Res.string.settings_hide_status_bar_subtitle),
                        checked = ui.hideStatusBar,
                        onCheckedChange = uiActions.setHideStatusBar,
                    )
                    CouiRowDivider()
                    CouiSwitchRow(
                        title = stringResource(Res.string.settings_gesture_disable),
                        subtitle = stringResource(Res.string.settings_gesture_disable_subtitle),
                        checked = ui.gestureControlDisabled,
                        onCheckedChange = uiActions.setGestureControlDisabled,
                    )
                    CouiRowDivider()
                    CouiSwitchRow(
                        title = stringResource(Res.string.settings_nav_animation_disable),
                        checked = ui.navAnimationDisabled,
                        onCheckedChange = uiActions.setNavAnimationDisabled,
                    )
                    CouiRowDivider()
                    CouiSwitchRow(
                        title = stringResource(Res.string.settings_nav_live_hidden),
                        checked = ui.navLiveHidden,
                        onCheckedChange = uiActions.setNavLiveHidden,
                    )
                }

                CouiSettingsGroup(title = stringResource(Res.string.settings_group_play_search)) {
                    CouiSwitchRow(
                        title = stringResource(Res.string.settings_auto_switch_line),
                        checked = playback.autoSwitchLine,
                        onCheckedChange = playbackActions.setAutoSwitchLine,
                    )
                    CouiRowDivider()
                    CouiSwitchRow(
                        title = stringResource(Res.string.settings_danmu_switch),
                        checked = danmu.open,
                        onCheckedChange = danmuActions.setOpen,
                    )
                    CouiRowDivider()
                    CouiValueRow(
                        title = stringResource(Res.string.settings_danmu_api),
                        valueText = stringResource(
                            if (danmu.api.isEmpty()) Res.string.common_not_set else Res.string.common_set,
                        ),
                        onClick = { danmuApiDialog = true },
                    )
                    CouiRowDivider()
                    CouiSliderRow(
                        title = stringResource(Res.string.settings_long_press_speed),
                        value = sliderSpeed.toFloat(),
                        valueText = "${sliderSpeed}x",
                        valueRange = 2f..10f,
                        steps = 7,
                        onValueChange = { sliderSpeed = (it - 2).roundToInt() + 2 },
                        onValueChangeFinished = {
                            if (sliderSpeed != ui.longPressSpeed) {
                                uiActions.setLongPressSpeed(sliderSpeed)
                            }
                        },
                    )
                    CouiRowDivider()
                    CouiSliderRow(
                        title = stringResource(Res.string.settings_buffer_time),
                        value = sliderBuffer.toFloat(),
                        valueText = "${sliderBuffer}x",
                        valueRange = 1f..10f,
                        steps = 8,
                        onValueChange = { sliderBuffer = (it - 1).roundToInt() + 1 },
                        onValueChangeFinished = {
                            if (sliderBuffer != playback.bufferTimes) {
                                playbackActions.setBufferTimes(sliderBuffer)
                            }
                        },
                    )
                    CouiRowDivider()
                    CouiSliderRow(
                        title = stringResource(Res.string.settings_search_threads),
                        value = sliderThreads.toFloat(),
                        valueText = "$sliderThreads",
                        valueRange = 16f..64f,
                        steps = 2,
                        onValueChange = { sliderThreads = ((it - 16) / 16).roundToInt() * 16 + 16 },
                        onValueChangeFinished = {
                            if (sliderThreads != search.searchThreads) {
                                onSearchThreadsChange(sliderThreads)
                            }
                        },
                    )
                }

            }
        }
    }

    if (danmuApiDialog) {
        CouiTextInputDialog(
            title = stringResource(Res.string.settings_danmu_api),
            initialText = danmu.api,
            onDismiss = { danmuApiDialog = false },
            onConfirm = { text ->
                danmuActions.setApi(text)
                danmuApiDialog = false
            },
        )
    }
}

@Composable
fun CouiTextInputDialog(
    title: String,
    initialText: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var text by remember { mutableStateOf(initialText) }
    CouiDialog(
        visible = true,
        title = title,
        onDismissRequest = onDismiss,
        confirmAction = CouiDialogAction(
            text = stringResource(Res.string.common_confirm),
            onClick = { onConfirm(text) },
        ),
        dismissAction = CouiDialogAction(
            text = stringResource(Res.string.common_cancel),
            onClick = onDismiss,
        ),
    ) {
        CouiTextField(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp)
                .padding(bottom = 12.dp),
            value = text,
            onValueChange = { text = it },
            minLines = 1,
            maxLines = 3,
        )
    }
}
