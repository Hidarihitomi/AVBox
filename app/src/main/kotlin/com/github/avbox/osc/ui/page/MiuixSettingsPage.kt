package com.github.avbox.osc.ui.page

import com.github.avbox.osc.ui.theme.isDark

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.avbox.osc.ui.platform.PlatformToast
import com.github.avbox.shared.ui.resources.*
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.WindowDropdownPreference
import top.yukonga.miuix.kmp.window.WindowDialog
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.darkColorScheme
import top.yukonga.miuix.kmp.theme.lightColorScheme

private val MiuixIconPalette = listOf(
    Color(0xFF2E7CF6), Color(0xFF22A06B), Color(0xFFF08A1D),
    Color(0xFF9B5DE5), Color(0xFFE5484D), Color(0xFF0EA5B7),
)

@Composable
fun MiuixSettingsPage(
    ui: SettingsPageUi,
    actions: SettingsPageActions,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    showLive: Boolean = true,
) {
    val dark = com.github.avbox.osc.ui.theme.LocalThemeConfig.current.isDark(com.github.avbox.osc.ui.theme.isSystemDarkTheme())
    MiuixTheme(colors = if (dark) darkColorScheme() else lightColorScheme()) {
        MiuixSettingsContent(ui, actions, contentPadding, showLive)
    }
}

@Composable
private fun MiuixSettingsContent(
    ui: SettingsPageUi,
    actions: SettingsPageActions,
    contentPadding: PaddingValues,
    showLive: Boolean,
) {
    val navStart = contentPadding.calculateStartPadding(LocalLayoutDirection.current)
    val navBottom = contentPadding.calculateBottomPadding()
    val cacheClearedText = stringResource(Res.string.toast_cache_cleared)
    var showClearCache by remember { mutableStateOf(false) }
    var showAbout by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MiuixTheme.colorScheme.surface)
            .verticalScroll(rememberScrollState())
            .padding(start = navStart, bottom = 16.dp + navBottom),
    ) {
        Text(
            text = stringResource(Res.string.tab_mine),
            fontSize = 34.sp,
            fontWeight = FontWeight.Bold,
            color = MiuixTheme.colorScheme.onSurface,
            modifier = Modifier.padding(start = 20.dp, top = 56.dp, bottom = 8.dp),
        )

        MiuixGroup {
            ArrowPreference(
                title = "AudioVideoBox",
                summary = stringResource(Res.string.settings_app_version) + " " + ui.versionName.ifEmpty { "-" },
                startAction = {
                    ui.appIcon?.let { icon ->
                        Image(
                            painter = icon,
                            contentDescription = null,
                            modifier = Modifier.padding(end = 14.dp).size(56.dp).clip(RoundedCornerShape(14.dp)),
                        )
                    }
                },
                onClick = { showAbout = true },
            )
        }

        MiuixGroup {
            MiuixRow(Res.drawable.ic_settings_api, 0, stringResource(Res.string.settings_config_manage),
                stringResource(Res.string.settings_config_manage_subtitle), actions.openConfigManage)
            MiuixRow(Res.drawable.ic_settings_theme, 3, stringResource(Res.string.settings_theme),
                stringResource(Res.string.settings_theme_subtitle), actions.openTheme)
            MiuixRow(Res.drawable.ic_settings_play, 1, stringResource(Res.string.settings_play),
                stringResource(Res.string.settings_play_subtitle), actions.openPlaySettings)
            MiuixRow(Res.drawable.ic_settings_preference, 5, stringResource(Res.string.settings_preference_title),
                stringResource(Res.string.settings_preference_subtitle), actions.openPreference)
            actions.openLogs?.let { openLogs ->
                MiuixRow(Res.drawable.ic_tab_log, 2, stringResource(Res.string.settings_logs_title),
                    stringResource(Res.string.settings_logs_subtitle), openLogs)
            }
        }

        MiuixGroup {
            if (showLive) {
                MiuixOptionRow(
                    iconRes = Res.drawable.ic_settings_start, paletteIndex = 0,
                    title = stringResource(Res.string.settings_default_page),
                    value = stringResource(if (ui.defaultLoadLive) Res.string.common_live else Res.string.common_vod),
                    options = listOf(stringResource(Res.string.common_vod), stringResource(Res.string.common_live)),
                    selectedIndex = if (ui.defaultLoadLive) 1 else 0,
                    onSelect = { actions.setDefaultLoadLive(it == 1) },
                )
            }
            MiuixOptionRow(
                iconRes = Res.drawable.ic_settings_history, paletteIndex = 5,
                title = stringResource(Res.string.settings_history_limit),
                value = ui.historyLimitLabel,
                options = ui.historyLimitOptions,
                selectedIndex = ui.historyNumIndex,
                onSelect = actions.setHistoryLimit,
            )
            ArrowPreference(
                title = stringResource(Res.string.settings_clear_cache),
                startAction = { MiuixIcon(Res.drawable.ic_delete, 4) },
                endActions = {
                    Text(
                        text = ui.cacheSizeText,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        modifier = Modifier.padding(end = 4.dp),
                    )
                },
                onClick = { showClearCache = true },
            )
            MiuixOptionRow(
                iconRes = Res.drawable.ic_settings_doh, paletteIndex = 1,
                title = "DOH",
                value = ui.dohOptions.getOrNull(ui.dohIndex) ?: stringResource(Res.string.common_off),
                options = ui.dohOptions,
                selectedIndex = ui.dohIndex,
                onSelect = actions.setDohIndex,
            )
        }

        MiuixGroup {
            MiuixRow(Res.drawable.ic_settings_about, 0, stringResource(Res.string.settings_about),
                stringResource(Res.string.settings_about_subtitle)) { showAbout = true }
            MiuixRow(Res.drawable.ic_settings_github, 3, stringResource(Res.string.settings_github),
                stringResource(Res.string.settings_github_subtitle), actions.openGithub)
        }
        Spacer(Modifier.height(8.dp))
    }

    WindowDialog(
        show = showClearCache,
        title = stringResource(Res.string.settings_clear_cache),
        summary = stringResource(Res.string.settings_clear_cache_confirm_text),
        onDismissRequest = { showClearCache = false },
    ) {
        Row {
            TextButton(
                text = stringResource(Res.string.common_cancel),
                onClick = { showClearCache = false },
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.size(12.dp))
            TextButton(
                text = stringResource(Res.string.common_confirm),
                onClick = {
                    showClearCache = false
                    actions.clearCache { PlatformToast.show(cacheClearedText, true) }
                },
                modifier = Modifier.weight(1f),
            )
        }
    }
    WindowDialog(
        show = showAbout,
        title = "AudioVideoBox",
        summary = stringResource(Res.string.settings_app_version) + " " + ui.versionName.ifEmpty { "-" },
        onDismissRequest = { showAbout = false },
    ) {
        TextButton(
            text = stringResource(Res.string.common_confirm),
            onClick = { showAbout = false },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun MiuixGroup(content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
        cornerRadius = 24.dp,
    ) {
        Column { content() }
    }
}

@Composable
private fun MiuixIcon(iconRes: DrawableResource, paletteIndex: Int) {
    Icon(
        painter = painterResource(iconRes),
        contentDescription = null,
        tint = MiuixIconPalette[paletteIndex % MiuixIconPalette.size],
        modifier = Modifier.padding(end = 14.dp).size(26.dp),
    )
}

@Composable
private fun MiuixRow(
    iconRes: DrawableResource,
    paletteIndex: Int,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    ArrowPreference(
        title = title,
        summary = subtitle,
        startAction = { MiuixIcon(iconRes, paletteIndex) },
        onClick = onClick,
    )
}

@Composable
private fun MiuixOptionRow(
    iconRes: DrawableResource,
    paletteIndex: Int,
    title: String,
    value: String,
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
) {
    WindowDropdownPreference(
        items = options,
        selectedIndex = selectedIndex,
        title = title,
        startAction = { MiuixIcon(iconRes, paletteIndex) },
        onSelectedIndexChange = onSelect,
    )
}
