package com.github.avbox.osc.ui.page

import com.github.avbox.osc.ui.components.SettingValue
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource as androidStringResource
import androidx.compose.ui.unit.dp
import com.github.avbox.osc.R
import com.github.avbox.osc.ui.components.CouiBlurDialog as CouiDialog
import com.github.avbox.osc.ui.components.CouiChoiceMenu
import com.github.avbox.osc.ui.components.CouiCollapsingListScaffold
import com.github.avbox.osc.ui.components.CouiRowDivider
import com.github.avbox.osc.ui.platform.PlatformToast
import com.github.avbox.shared.ui.resources.*
import com.itos.coui.dialog.CouiDialogAction
import com.itos.coui.icon.Icon as CouiIcon
import com.itos.coui.icons.CouiIcons
import com.itos.coui.layout.CouiPageDefaults
import com.itos.coui.layout.Group
import com.itos.coui.layout.Item
import com.itos.coui.scroll.couiVerticalScroll
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text as CouiText
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun CouiSettingsPage(
    ui: SettingsPageUi,
    actions: SettingsPageActions,
    onOpenAbout: () -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    showLive: Boolean = true,
) {
    val layoutDirection = LocalLayoutDirection.current
    val navStart = contentPadding.calculateStartPadding(layoutDirection)
    val navEnd = contentPadding.calculateEndPadding(layoutDirection)
    val navBottom = contentPadding.calculateBottomPadding()
    val pageColors = CouiPageDefaults.themeColors()
    val cacheClearedText = stringResource(Res.string.toast_cache_cleared)
    var showClearCache by remember { mutableStateOf(false) }

    val offLabel = stringResource(Res.string.common_off)
    val liveLabel = stringResource(Res.string.common_live)
    val vodLabel = stringResource(Res.string.common_vod)
    val defaultPageLabel = if (ui.defaultLoadLive) liveLabel else vodLabel
    val dohLabel = ui.dohOptions.getOrNull(ui.dohIndex) ?: offLabel

    val scroll = rememberScrollState()
    CouiCollapsingListScaffold(
        title = stringResource(Res.string.tab_mine),
        scrollState = scroll,
        startInset = navStart,
        endInset = navEnd,
    ) { topPad ->
        Column(
            modifier = Modifier.fillMaxSize()
                .couiVerticalScroll(scroll)
                .padding(start = navStart, end = navEnd, top = topPad, bottom = navBottom + 24.dp),
        ) {
            Group(colors = pageColors) {
                Item(
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 18.dp),
                    title = {
                        CouiText(
                            text = androidStringResource(R.string.app_name),
                            kind = CouiTextKind.TopBar,
                            textAlign = TextAlign.Start,
                        )
                    },
                    summary = {
                        CouiText(
                            text = if (ui.versionName.isBlank()) {
                                stringResource(Res.string.settings_app_tagline)
                            } else {
                                stringResource(Res.string.settings_about_version, ui.versionName)
                            },
                            kind = CouiTextKind.ItemSummary,
                            color = pageColors.summary,
                        )
                    },
                    icon = ui.appIcon?.let { painter -> { AVBoxLogo(painter, 56.dp) } },
                    iconSize = 56.dp,
                    trailing = {
                        CouiIcon(
                            imageVector = CouiIcons.Filled.Next,
                            contentDescription = stringResource(Res.string.settings_about),
                            tint = pageColors.summary,
                        )
                    },
                    onClick = onOpenAbout,
                )
            }

            Group(title = stringResource(Res.string.settings_group_customization), colors = pageColors) {
                CouiSettingRow(
                    iconRes = Res.drawable.ic_settings_api,
                    first = true,
                    title = stringResource(Res.string.settings_config_manage),
                    onClick = actions.openConfigManage,
                )
                CouiRowDivider()
                CouiSettingRow(
                    iconRes = Res.drawable.ic_settings_theme,
                    title = stringResource(Res.string.settings_theme),
                    onClick = actions.openTheme,
                )
                CouiRowDivider()
                CouiSettingRow(
                    iconRes = Res.drawable.ic_settings_play,
                    title = stringResource(Res.string.settings_play),
                    onClick = actions.openPlaySettings,
                )
                CouiRowDivider()
                CouiSettingRow(
                    iconRes = Res.drawable.ic_settings_preference,
                    last = true,
                    title = stringResource(Res.string.settings_preference_title),
                    onClick = actions.openPreference,
                )
            }

            Group(title = stringResource(Res.string.settings_group_general), colors = pageColors) {
                if (showLive) {
                    CouiChoiceSettingRow(
                        iconRes = Res.drawable.ic_settings_start,
                        first = true,
                        title = stringResource(Res.string.settings_default_page),
                        summary = defaultPageLabel,
                        labels = listOf(vodLabel, liveLabel),
                        selectedIndex = if (ui.defaultLoadLive) 1 else 0,
                        onSelected = { actions.setDefaultLoadLive(it == 1) },
                    )
                    CouiRowDivider()
                }
                CouiChoiceSettingRow(
                    iconRes = Res.drawable.ic_settings_history,
                    first = !showLive,
                    title = stringResource(Res.string.settings_history_limit),
                    summary = ui.historyLimitLabel,
                    labels = ui.historyLimitOptions,
                    selectedIndex = ui.historyNumIndex,
                    last = true,
                    onSelected = actions.setHistoryLimit,
                )
            }

            Group(title = stringResource(Res.string.settings_group_storage_network), colors = pageColors) {
                CouiSettingRow(
                    iconRes = Res.drawable.ic_delete,
                    first = true,
                    title = stringResource(Res.string.settings_clear_cache),
                    value = ui.cacheSizeText,
                    onClick = { showClearCache = true },
                )
                CouiRowDivider()
                CouiChoiceSettingRow(
                    iconRes = Res.drawable.ic_settings_doh,
                    last = true,
                    title = stringResource(Res.string.settings_secure_dns),
                    summary = dohLabel,
                    labels = ui.dohOptions,
                    selectedIndex = ui.dohIndex,
                    onSelected = actions.setDohIndex,
                )
            }

            Group(colors = pageColors) {
                CouiSettingRow(
                    iconRes = Res.drawable.ic_settings_about,
                    title = stringResource(Res.string.settings_about),
                    first = true,
                    last = true,
                    onClick = onOpenAbout,
                )
            }
            Spacer(Modifier.height(8.dp))
        }
    }

    CouiDialog(
        visible = showClearCache,
        title = stringResource(Res.string.settings_clear_cache),
        message = stringResource(Res.string.settings_clear_cache_confirm_text),
        confirmAction = CouiDialogAction(
            text = stringResource(Res.string.common_confirm),
            onClick = {
                showClearCache = false
                actions.clearCache { PlatformToast.show(cacheClearedText, true) }
            },
        ),
        dismissAction = CouiDialogAction(
            text = stringResource(Res.string.common_cancel),
            onClick = { showClearCache = false },
        ),
        onDismissRequest = { showClearCache = false },
    )
}

@Composable
private fun CouiChoiceSettingRow(
    iconRes: DrawableResource,
    title: String,
    summary: String,
    labels: List<String>,
    selectedIndex: Int,
    first: Boolean = false,
    last: Boolean = false,
    onSelected: (Int) -> Unit,
) {
    CouiChoiceMenu(labels, selectedIndex, onSelected, Modifier.fillMaxWidth()) { open ->
        CouiSettingRow(iconRes, title, value = summary, first = first, last = last, popup = true, onClick = open)
    }
}

@Composable
internal fun CouiSettingRow(
    iconRes: DrawableResource,
    title: String,
    summary: String? = null,
    value: String? = null,
    first: Boolean = false,
    last: Boolean = false,
    popup: Boolean = false,
    onClick: () -> Unit,
) {
    val pageColors = CouiPageDefaults.themeColors()
    val top = if (first) 2.dp else 0.dp
    val bottom = if (last) 2.dp else 0.dp
    Item(
        modifier = Modifier.defaultMinSize(minHeight = 54.dp + top + bottom),
        contentPadding = PaddingValues(
            start = CouiPageDefaults.rowPadding, end = CouiPageDefaults.rowPadding,
            top = CouiPageDefaults.contentPadding + top, bottom = CouiPageDefaults.contentPadding + bottom,
        ),
        title = { CouiText(text = title, kind = CouiTextKind.ItemTitle) },
        summary = summary?.let { description ->
            { CouiText(text = description, kind = CouiTextKind.ItemSummary, color = pageColors.summary) }
        },
        icon = {
            CouiIcon(
                modifier = Modifier.size(CouiPageDefaults.iconSize),
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = pageColors.accent,
            )
        },
        trailing = {
            if (!value.isNullOrEmpty()) {
                SettingValue(
                    text = value,
                    color = pageColors.summary,
                    modifier = Modifier.widthIn(max = 126.dp).padding(start = 8.dp, end = 6.dp),
                    kind = CouiTextKind.ItemValue,
                )
            }
            CouiIcon(
                imageVector = if (popup) CouiIcons.Outlined.Popup else CouiIcons.Filled.Next,
                contentDescription = null,
                tint = pageColors.summary,
            )
        },
        onClick = onClick,
    )
}
