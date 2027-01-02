package com.github.avbox.osc.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.github.avbox.osc.ui.theme.cardContainer
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import com.github.avbox.osc.player.state.ParamsChoice
import com.github.avbox.osc.player.state.ParamsSheetState
import com.github.avbox.osc.player.state.ParamsTab
import com.github.avbox.osc.ui.components.AVBoxBottomSheet
import com.github.avbox.osc.ui.components.LocalSheetDismissThen
import com.github.avbox.shared.ui.resources.*
import kotlin.math.roundToInt
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun PlayerParamsSheet(
    sheet: ParamsSheetState,
    decodeChoice: ParamsChoice,
    tab: ParamsTab,
    onTabSelected: (ParamsTab) -> Unit,
    osdVisible: Boolean,
    onToggleOsd: () -> Unit,
    slideFromEnd: Boolean,
    onDismiss: () -> Unit,
) {
    AVBoxBottomSheet(
        onDismissRequest = onDismiss,
        slideFromEnd = slideFromEnd,
        title = stringResource(Res.string.player_menu_more),
        // This panel covers live video and white player chrome, not a blurred page.
        containerColor = MaterialTheme.colorScheme.cardContainer,
        isScrollable = false,
    ) {
        // End drawers already apply safe drawing insets around both header and content.
        val insets = if (slideFromEnd) Modifier else Modifier.windowInsetsPadding(
            WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom),
        )
        val margin = playerDim(PlayerDims.VS_30).coerceIn(12.dp, 24.dp)
        BoxWithConstraints(
            Modifier.fillMaxWidth().then(insets).padding(horizontal = margin),
        ) {
            val playbackScroll = rememberScrollState()
            val pictureScroll = rememberScrollState()
            val currentTab = if (sheet.picture == null) ParamsTab.Playback else tab
            val showTabs = sheet.picture != null
            // Never let the fixed controls consume the whole viewport in a short split window.
            val pinTabs = showTabs && maxHeight >= 192.dp
            val pinActions = slideFromEnd && currentTab == ParamsTab.Playback && maxHeight >= 224.dp &&
                (sheet.onSearchDanmu == null || maxWidth >= 280.dp)
            val compact = slideFromEnd && maxWidth >= 280.dp
            val scroll = if (currentTab == ParamsTab.Playback) playbackScroll else pictureScroll
            Column(Modifier.fillMaxWidth()) {
                if (pinTabs) {
                    PlayerParamsTabs(currentTab, onTabSelected)
                    Spacer(Modifier.height(if (compact) 6.dp else 10.dp))
                }
                Column(Modifier.weight(1f, fill = slideFromEnd).fillMaxWidth().verticalScroll(scroll)) {
                    if (showTabs && !pinTabs) {
                        PlayerParamsTabs(currentTab, onTabSelected)
                        Spacer(Modifier.height(10.dp))
                    }
                    when (currentTab) {
                        ParamsTab.Playback -> {
                            PlaybackParams(sheet, decodeChoice, compact)
                            if (!pinActions) PlaybackActions(sheet, osdVisible, onToggleOsd, onDismiss, compact)
                        }
                        ParamsTab.Picture -> sheet.picture?.let { PictureParams(it) }
                    }
                    if (!pinActions) Spacer(Modifier.height(margin))
                }
                if (pinActions) {
                    PlaybackActions(sheet, osdVisible, onToggleOsd, onDismiss, compact)
                    Spacer(Modifier.height(12.dp))
                }
            }
        }
    }
}

@Composable
private fun PlaybackParams(sheet: ParamsSheetState, decodeChoice: ParamsChoice, compact: Boolean) {
    ParamsChoiceGroup(Res.string.player_params_player, sheet.player, Res.drawable.player_ic_params_player, compact)
    ParamsGroupDivider(compact)
    ParamsChoiceGroup(Res.string.settings_play_decode, decodeChoice, Res.drawable.player_ic_params_decode, compact)
    ParamsGroupDivider(compact)
    ParamsSliderGroup(Res.string.player_params_speed, sheet.speed, Res.drawable.player_ic_params_speed)
    ParamsGroupDivider(compact)
    ParamsChoiceGroup(Res.string.live_group_scale, sheet.scale, Res.drawable.player_ic_params_scale, inline = false)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlaybackActions(
    sheet: ParamsSheetState,
    osdVisible: Boolean,
    onToggleOsd: () -> Unit,
    onDismiss: () -> Unit,
    compact: Boolean,
) {
    ParamsGroupDivider(compact)
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        maxItemsInEachRow = if (compact) 2 else 1,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        SheetButton(
            text = stringResource(Res.string.player_info),
            iconRes = Res.drawable.ic_settings_about,
            selected = osdVisible,
            onClick = onToggleOsd,
            modifier = Modifier.weight(1f).heightIn(min = 40.dp),
        )
        sheet.onSearchDanmu?.let { onSearch ->
            val dismissThen = LocalSheetDismissThen.current
            SheetButton(
                text = stringResource(Res.string.player_menu_search_danmu),
                iconRes = Res.drawable.player_ic_menu_danmu,
                onClick = {
                    dismissThen {
                        onSearch()
                        onDismiss()
                    }
                },
                modifier = Modifier.weight(1f).heightIn(min = 40.dp),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ParamsChoiceGroup(
    labelRes: StringResource,
    choice: ParamsChoice,
    iconRes: DrawableResource,
    inline: Boolean,
) {
    if (inline && choice.options.size <= 2) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            ParamsLabel(labelRes, iconRes, modifier = Modifier.weight(0.4f))
            ParamsOptions(choice, Modifier.weight(0.6f))
        }
    } else {
        ParamsGroupHeader(labelRes, iconRes)
        ParamsOptions(choice, Modifier.fillMaxWidth())
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ParamsOptions(choice: ParamsChoice, modifier: Modifier) {
    val gap = playerDim(PlayerDims.VS_10).coerceIn(6.dp, 10.dp)
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(gap),
        verticalArrangement = Arrangement.spacedBy(gap),
    ) {
        choice.options.forEachIndexed { index, option ->
            SheetButton(
                text = option,
                selected = index == choice.selected,
                onClick = { choice.onSelect(index) },
                modifier = Modifier.heightIn(min = 32.dp),
                contentPadding = playerDim(PlayerDims.VS_15).coerceIn(8.dp, 16.dp),
            )
        }
    }
}

@Composable
fun ParamsGroupHeader(
    labelRes: StringResource,
    iconRes: DrawableResource? = null,
    valueText: String? = null,
) {
    ParamsLabel(labelRes, iconRes, Modifier.fillMaxWidth(), valueText)
    Spacer(Modifier.height(playerDim(PlayerDims.VS_10)))
}

@Composable
private fun ParamsLabel(
    labelRes: StringResource,
    iconRes: DrawableResource?,
    modifier: Modifier,
    valueText: String? = null,
) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        if (iconRes != null) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(playerDim(PlayerDims.VS_24)),
            )
            Spacer(Modifier.width(playerDim(PlayerDims.VS_10)))
        }
        Text(
            text = stringResource(labelRes),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = playerTextSize(PlayerDims.TS_22),
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f),
        )
        valueText?.let {
            Text(
                text = it,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = playerTextSize(PlayerDims.TS_22),
                fontWeight = FontWeight.Medium,
            )
        }
    }
}

@Composable
fun ParamsGroupDivider(compact: Boolean = false) {
    val gap = if (compact) 4.dp else playerDim(PlayerDims.VS_15)
    Spacer(Modifier.height(gap))
    Spacer(Modifier.fillMaxWidth().height(1.dp).background(MaterialTheme.colorScheme.outlineVariant))
    Spacer(Modifier.height(gap))
}

@Composable
private fun ParamsSliderGroup(
    labelRes: StringResource,
    choice: ParamsChoice,
    iconRes: DrawableResource? = null,
) {
    if (choice.options.isEmpty()) return
    var index by remember(choice) { mutableFloatStateOf(choice.selected.coerceIn(choice.options.indices).toFloat()) }
    val stop = index.roundToInt().coerceIn(choice.options.indices)
    ParamsGroupHeader(labelRes, iconRes, choice.options[stop])
    if (choice.options.size == 1) return
    val label = stringResource(labelRes)
    PlayerParamsSlider(
        value = index,
        steps = choice.options.size - 2,
        valueRange = 0f..choice.options.lastIndex.toFloat(),
        onValueChange = { index = it },
        onValueChangeFinished = { choice.onSelect(index.roundToInt().coerceIn(choice.options.indices)) },
        modifier = Modifier.fillMaxWidth().semantics {
            contentDescription = label
            stateDescription = choice.options[stop]
        },
    )
}

@Composable
private fun ParamsTimeGroup(sheet: ParamsSheetState) {
    ParamsGroupHeader(Res.string.player_params_time, Res.drawable.player_ic_params_time)
    val startActive = sheet.timeStartText.isNotEmpty()
    val endActive = sheet.timeEndText.isNotEmpty()
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(playerDim(PlayerDims.VS_10)),
    ) {
        SheetButton(
            text = timeMarkText(sheet.timeStartText, Res.string.player_time_start, Res.string.player_params_set_start),
            iconRes = Res.drawable.player_ic_params_time_start,
            selected = startActive,
            onClick = sheet.onSetTimeStart,
            modifier = Modifier.weight(1f),
        )
        SheetButton(
            text = timeMarkText(sheet.timeEndText, Res.string.player_time_end, Res.string.player_params_set_end),
            iconRes = Res.drawable.player_ic_params_time_end,
            selected = endActive,
            onClick = sheet.onSetTimeEnd,
            modifier = Modifier.weight(1f),
        )
        SheetActionButton(
            text = stringResource(Res.string.common_clear),
            iconRes = Res.drawable.ic_delete,
            onClick = sheet.onResetTime,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun timeMarkText(time: String, labelRes: StringResource, setRes: StringResource): String =
    if (time.isEmpty()) stringResource(setRes) else "${stringResource(labelRes)} $time"

@Composable
internal expect fun PlayerParamsTabs(tab: ParamsTab, onTabSelected: (ParamsTab) -> Unit)

@Composable
internal expect fun PlayerParamsSlider(
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    modifier: Modifier,
    steps: Int = 0,
    onValueChangeFinished: () -> Unit = {},
)
