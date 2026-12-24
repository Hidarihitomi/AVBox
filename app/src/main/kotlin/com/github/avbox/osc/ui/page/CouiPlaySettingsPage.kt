package com.github.avbox.osc.ui.page

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxSize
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
import com.github.avbox.osc.player.core.PlayerScale
import com.github.avbox.osc.player.effect.anime4k.Anime4kTier
import com.github.avbox.osc.ui.components.CouiNoteRow
import com.github.avbox.osc.ui.components.CouiChoiceOptionRow
import com.github.avbox.osc.ui.components.CouiRowDivider
import com.github.avbox.osc.ui.components.CouiRowVerticalArrangement
import com.github.avbox.osc.ui.components.CouiSettingsGroup
import com.github.avbox.osc.ui.components.CouiSettingsPageBackground
import com.github.avbox.osc.ui.components.CouiSliderRow
import com.github.avbox.osc.ui.components.CouiSwitchRow
import com.github.avbox.osc.ui.components.CouiSettingsScaffold
import com.github.avbox.osc.ui.platform.PlaySettingsPort
import com.github.avbox.osc.ui.settings.PlaybackSettingsActions
import com.github.avbox.osc.ui.settings.PlaybackSettingsUi
import com.github.avbox.shared.ui.resources.*
import com.itos.coui.dialog.CouiDialogAction
import com.github.avbox.osc.ui.components.CouiBlurDialog as CouiDialog
import kotlin.math.roundToInt
import org.jetbrains.compose.resources.stringResource

private const val CouiDecodeHard = "硬解码" // i18n: keep
private const val CouiDecodeSoft = "软解码" // i18n: keep

@Composable
fun CouiPlaySettingsScreen(
    settings: PlaybackSettingsUi,
    actions: PlaybackSettingsActions,
    musicAutoOpenPage: Boolean,
    onMusicAutoOpenPageChange: (Boolean) -> Unit,
    onNavigateBack: () -> Unit,
) {
    val config = settings
    var showPrewarmWarning by remember { mutableStateOf(false) }
    var sliderPreloadDuration by remember(config.preloadDuration) { mutableStateOf(config.preloadDuration) }
    var sliderCacheSize by remember(config.exoCacheSizeMb) { mutableStateOf(config.exoCacheSizeMb) }

    val listState = rememberScrollState()
    CouiSettingsPageBackground {
        CouiSettingsScaffold(
            title = stringResource(Res.string.settings_play),
            scrollState = listState,
            onNavigateBack = onNavigateBack,
        ) { topPad ->
            val playerTypes = PlaySettingsPort.playerTypes().sortedDescending()
            val currentPlayType = if (playerTypes.contains(config.playType)) config.playType else 2

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(listState)
                    .padding(top = topPad + 8.dp, bottom = 72.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CouiSettingsGroup(title = stringResource(Res.string.settings_group_play_picture)) {
                    CouiChoiceOptionRow(
                        title = stringResource(Res.string.settings_play_kernel),
                        valueText = PlaySettingsPort.playerName(currentPlayType),
                        labels = playerTypes.map { PlaySettingsPort.playerName(it) },
                        selectedIndex = playerTypes.indexOf(currentPlayType),
                        onSelected = { actions.setPlayType(playerTypes[it]) },
                    )
                    CouiRowDivider()
                    CouiChoiceOptionRow(
                        title = stringResource(Res.string.settings_play_render),
                        valueText = PlaySettingsPort.renderName(config.playRender),
                        labels = listOf("SurfaceView", "TextureView"),
                        selectedIndex = 1 - config.playRender,
                        onSelected = { actions.setPlayRender(1 - it) },
                    )
                    CouiRowDivider()
                    val scales = listOf(
                        PlayerScale.DEFAULT to stringResource(Res.string.common_default),
                        PlayerScale.RATIO_16_9 to "16:9",
                        PlayerScale.RATIO_4_3 to "4:3",
                        PlayerScale.MATCH_PARENT to stringResource(Res.string.player_scale_fill),
                        PlayerScale.ORIGINAL to stringResource(Res.string.player_scale_origin),
                        PlayerScale.CENTER_CROP to stringResource(Res.string.player_scale_crop),
                    )
                    CouiChoiceOptionRow(
                        title = stringResource(Res.string.settings_play_scale),
                        valueText = PlaySettingsPort.scaleName(config.playScale),
                        labels = scales.map { it.second },
                        selectedIndex = scales.indexOfFirst { it.first == config.playScale },
                        onSelected = { actions.setPlayScale(scales[it].first) },
                    )
                    CouiRowDivider()
                    val codec = config.exoDecode
                    val decodeLabels = listOf(
                        stringResource(Res.string.player_decode_hard),
                        stringResource(Res.string.player_decode_soft),
                    )
                    CouiChoiceOptionRow(
                        title = stringResource(Res.string.settings_play_decode),
                        valueText = when (codec) {
                            CouiDecodeSoft -> decodeLabels[1]
                            CouiDecodeHard -> decodeLabels[0]
                            else -> codec
                        },
                        enabled = currentPlayType == 2,
                        labels = decodeLabels,
                        selectedIndex = listOf(CouiDecodeHard, CouiDecodeSoft).indexOf(codec),
                        onSelected = { actions.setExoDecode(if (it == 1) CouiDecodeSoft else CouiDecodeHard) },
                    )
                    CouiRowDivider()
                    val tiers = Anime4kTier.entries
                    val tierLabels = tiers.map { stringResource(it.labelRes) }
                    val selectedTier = tiers.indexOfFirst { it.name == config.anime4kTier }.coerceAtLeast(0)
                    CouiChoiceOptionRow(
                        title = stringResource(Res.string.settings_play_anime4k),
                        valueText = tierLabels[selectedTier],
                        enabled = currentPlayType == 2,
                        labels = tierLabels,
                        selectedIndex = selectedTier,
                        onSelected = { actions.setAnime4kTier(tiers[it].name) },
                    )
                }

                CouiSettingsGroup(title = stringResource(Res.string.settings_group_play_behavior)) {
                    CouiSwitchRow(
                        title = stringResource(Res.string.settings_play_kernel_prewarm),
                        subtitle = stringResource(Res.string.settings_play_kernel_prewarm_subtitle),
                        checked = config.kernelPrewarm,
                        onCheckedChange = { checked ->
                            if (checked) {
                                showPrewarmWarning = true
                            } else {
                                actions.setKernelPrewarm(false)
                            }
                        },
                    )
                    CouiRowDivider()
                    CouiSwitchRow(
                        title = stringResource(Res.string.settings_play_tunnel),
                        checked = config.playTunnel,
                        onCheckedChange = actions.setPlayTunnel,
                    )
                    CouiRowDivider()
                    CouiSwitchRow(
                        title = stringResource(Res.string.settings_play_prefer_aac),
                        checked = config.preferAac,
                        onCheckedChange = actions.setPreferAac,
                    )
                    CouiRowDivider()
                    CouiSwitchRow(
                        title = stringResource(Res.string.settings_music_page),
                        subtitle = stringResource(Res.string.settings_music_page_subtitle),
                        checked = musicAutoOpenPage,
                        onCheckedChange = onMusicAutoOpenPageChange,
                    )
                }

                CouiSettingsGroup(title = stringResource(Res.string.settings_group_preload_cache)) {
                    CouiSwitchRow(
                        title = stringResource(Res.string.preload_next_episode),
                        subtitle = stringResource(Res.string.preload_next_episode_subtitle),
                        checked = config.preloadNextEpisode,
                        onCheckedChange = actions.setPreloadNextEpisode,
                    )
                    CouiRowDivider()
                    CouiSliderRow(
                        title = stringResource(Res.string.preload_duration),
                        value = sliderPreloadDuration.toFloat(),
                        valueText = "${sliderPreloadDuration}s",
                        valueRange = 20f..120f,
                        steps = 9,
                        onValueChange = { sliderPreloadDuration = ((it - 20) / 10).roundToInt() * 10 + 20 },
                        onValueChangeFinished = {
                            if (sliderPreloadDuration != config.preloadDuration) {
                                actions.setPreloadDuration(sliderPreloadDuration)
                            }
                        },
                    )
                    CouiRowDivider()
                    CouiSwitchRow(
                        title = stringResource(Res.string.preload_play_cache),
                        subtitle = stringResource(Res.string.preload_play_cache_subtitle),
                        checked = config.playCache,
                        onCheckedChange = actions.setPlayCache,
                    )
                    CouiRowDivider()
                    CouiSliderRow(
                        title = stringResource(Res.string.preload_cache_size),
                        value = sliderCacheSize.toFloat(),
                        valueText = if (sliderCacheSize >= 1024) {
                            "%.3f".format(sliderCacheSize / 1024f).trimEnd('0').trimEnd('.') + "GB"
                        } else {
                            "${sliderCacheSize}MB"
                        },
                        valueRange = 128f..4096f,
                        steps = 30,
                        onValueChange = { sliderCacheSize = ((it - 128) / 128).roundToInt() * 128 + 128 },
                        onValueChangeFinished = {
                            if (sliderCacheSize != config.exoCacheSizeMb) {
                                actions.setExoCacheSizeMb(sliderCacheSize)
                            }
                        },
                    )
                }

            }
        }
    }

    if (showPrewarmWarning) {
        CouiDialog(
            visible = true,
            title = stringResource(Res.string.dialog_kernel_prewarm_title),
            message = stringResource(Res.string.dialog_kernel_prewarm_message),
            confirmAction = CouiDialogAction(
                text = stringResource(Res.string.dialog_kernel_prewarm_confirm),
                onClick = {
                    actions.setKernelPrewarm(true)
                    showPrewarmWarning = false
                },
            ),
            dismissAction = CouiDialogAction(
                text = stringResource(Res.string.dialog_kernel_prewarm_cancel),
                onClick = { showPrewarmWarning = false },
            ),
            onDismissRequest = { showPrewarmWarning = false },
        )
    }
}
