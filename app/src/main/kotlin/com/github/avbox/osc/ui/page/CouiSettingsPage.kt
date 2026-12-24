package com.github.avbox.osc.ui.page

import androidx.compose.foundation.layout.padding
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import com.github.avbox.osc.ui.components.CouiCollapsingListScaffold
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.Color
import com.itos.coui.backdrop.drawCouiBackdrop
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.dp
import com.github.avbox.osc.ui.platform.PlatformToast
import com.github.avbox.osc.ui.platform.PlatformNavigator
import androidx.compose.ui.platform.LocalContext
import com.github.avbox.osc.R
import com.github.avbox.shared.ui.resources.*
import com.itos.coui.dialog.CouiDialogAction
import com.github.avbox.osc.ui.components.CouiChoiceMenu
import com.github.avbox.osc.ui.components.CouiBlurDialog as CouiDialog
import com.itos.coui.icons.CouiIcons
import com.itos.coui.icon.Icon as CouiIcon
import com.itos.coui.layout.CouiPageColors
import com.itos.coui.layout.CouiPageDefaults
import com.itos.coui.layout.Divider
import com.itos.coui.layout.Group
import com.itos.coui.layout.Item
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text as CouiText
import com.itos.coui.theme.CouiTheme
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun CouiSettingsPage(
    ui: SettingsPageUi,
    actions: SettingsPageActions,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    showLive: Boolean = true,
) {
    val layoutDirection = LocalLayoutDirection.current
    val context = LocalContext.current
    val navStart = contentPadding.calculateStartPadding(layoutDirection)
    val navEnd = contentPadding.calculateEndPadding(layoutDirection)
    val navBottom = contentPadding.calculateBottomPadding()
    val scheme = CouiTheme.colorScheme

    val themeColors = CouiPageDefaults.themeColors()
    val dark = CouiTheme.isDark
    val pageColors = themeColors.copy(
        background = if (dark) Color.Black else Color(0xFFF0F1F2),
        card = Color.Transparent,
    )
    val cacheClearedText = stringResource(Res.string.toast_cache_cleared)
    var showClearCache by remember { mutableStateOf(false) }
    var showAbout by remember { mutableStateOf(false) }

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
                .verticalScroll(scroll)
                .padding(start = navStart, end = navEnd, top = topPad, bottom = navBottom + 24.dp),
        ) {
        Group(colors = CouiPageDefaults.themeColors()) {
            Item(
                title = { CouiText(text = "AudioVideoBox", kind = CouiTextKind.ItemTitle) },
                summary = {
                    CouiText(
                        text = stringResource(Res.string.settings_app_version) + " " + ui.versionName.ifEmpty { "-" },
                        kind = CouiTextKind.ItemSummary,
                        color = pageColors.summary,
                    )
                },
                icon = {
                    ui.appIcon?.let { painter ->
                        androidx.compose.foundation.Image(
                            painter = painter,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)),
                        )
                    }
                },
                trailing = { CouiIcon(imageVector = CouiIcons.Filled.Next, contentDescription = null, tint = pageColors.summary) },
                onClick = { showAbout = true },
            )
        }

        Group(colors = CouiPageDefaults.themeColors()) {
            CouiSettingRow(
                iconRes = Res.drawable.ic_settings_api,
                title = stringResource(Res.string.settings_config_manage),
                summary = stringResource(Res.string.settings_config_manage_subtitle),
                onClick = actions.openConfigManage,
            )
            CouiRowDivider()
            CouiSettingRow(
                iconRes = Res.drawable.ic_settings_theme,
                title = stringResource(Res.string.settings_theme),
                summary = stringResource(Res.string.settings_theme_subtitle),
                onClick = actions.openTheme,
            )
            CouiRowDivider()
            CouiSettingRow(
                iconRes = Res.drawable.ic_settings_play,
                title = stringResource(Res.string.settings_play),
                summary = stringResource(Res.string.settings_play_subtitle),
                onClick = actions.openPlaySettings,
            )
            CouiRowDivider()
            CouiSettingRow(
                iconRes = Res.drawable.ic_settings_preference,
                title = stringResource(Res.string.settings_preference_title),
                summary = stringResource(Res.string.settings_preference_subtitle),
                onClick = actions.openPreference,
            )
            actions.openLogs?.let { openLogs ->
                CouiRowDivider()
                CouiSettingRow(
                    iconRes = Res.drawable.ic_tab_log,
                    title = stringResource(Res.string.settings_logs_title),
                    summary = stringResource(Res.string.settings_logs_subtitle),
                    onClick = openLogs,
                )
            }
        }

        Group(colors = CouiPageDefaults.themeColors()) {
            if (showLive) {
                CouiChoiceSettingRow(
                    iconRes = Res.drawable.ic_settings_start,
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
                title = stringResource(Res.string.settings_history_limit),
                summary = ui.historyLimitLabel,
                labels = ui.historyLimitOptions,
                selectedIndex = ui.historyNumIndex,
                onSelected = actions.setHistoryLimit,
            )
            CouiRowDivider()
            CouiSettingRow(
                iconRes = Res.drawable.ic_delete,
                title = stringResource(Res.string.settings_clear_cache),
                summary = ui.cacheSizeText,
                onClick = { showClearCache = true },
            )
            CouiRowDivider()
            CouiChoiceSettingRow(
                iconRes = Res.drawable.ic_settings_doh,
                title = "DOH",
                summary = dohLabel,
                labels = ui.dohOptions,
                selectedIndex = ui.dohIndex,
                onSelected = actions.setDohIndex,
            )
        }

        Group(colors = CouiPageDefaults.themeColors()) {
            CouiSettingRow(
                iconRes = Res.drawable.ic_settings_about,
                title = stringResource(Res.string.settings_about),
                summary = stringResource(Res.string.settings_about_subtitle),
                onClick = { showAbout = true },
            )
            CouiRowDivider()
            CouiSettingRow(
                iconRes = Res.drawable.ic_settings_github,
                title = stringResource(Res.string.settings_github),
                summary = stringResource(Res.string.settings_github_subtitle),
                onClick = actions.openGithub,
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

    CouiDialog(
        visible = showAbout,
        title = "AudioVideoBox",
        message = "",
        content = {
            val aboutText = "　　" + stringResource(Res.string.settings_about_fork, com.github.avbox.osc.ui.settings.SettingsLinks.UPSTREAM_NAME).substringBefore("\n\n")
            val upstreamName = com.github.avbox.osc.ui.settings.SettingsLinks.UPSTREAM_NAME
            val annotated = androidx.compose.ui.text.buildAnnotatedString {
                val idx = aboutText.indexOf(upstreamName)
                if (idx >= 0) {
                    append(aboutText.substring(0, idx))
                    pushLink(androidx.compose.ui.text.LinkAnnotation.Url(com.github.avbox.osc.ui.settings.SettingsLinks.UPSTREAM_REPO))
                    pushStyle(androidx.compose.ui.text.SpanStyle(color = androidx.compose.ui.graphics.Color(0xFF3B6BFF), textDecoration = androidx.compose.ui.text.style.TextDecoration.Underline))
                    append(upstreamName)
                    pop(); pop()
                    append(aboutText.substring(idx + upstreamName.length))
                } else append(aboutText)
            }
            androidx.compose.material3.Text(text = annotated, modifier = androidx.compose.ui.Modifier.padding(horizontal = 28.dp, vertical = 8.dp), style = androidx.compose.material3.MaterialTheme.typography.bodyLarge.copy(lineHeight = 28.sp))
        },
        confirmAction = CouiDialogAction(
            text = stringResource(Res.string.common_confirm),
            onClick = { showAbout = false },
        ),
        onDismissRequest = { showAbout = false },
    )

}

@Composable
private fun CouiChoiceSettingRow(
    iconRes: DrawableResource,
    title: String,
    summary: String,
    labels: List<String>,
    selectedIndex: Int,
    onSelected: (Int) -> Unit,
) {
    CouiChoiceMenu(labels, selectedIndex, onSelected, Modifier.fillMaxWidth()) { open ->
        CouiSettingRow(iconRes, title, summary, onClick = open)
    }
}

 
@Composable
private fun CouiRowDivider() {
    Divider(
        startIndent = CouiPageDefaults.rowPadding + CouiPageDefaults.iconSize + CouiPageDefaults.iconSpacing,
        endIndent = CouiPageDefaults.rowPadding,
    )
}

@Composable
private fun CouiSettingRow(
    iconRes: DrawableResource,
    title: String,
    summary: String,
    onClick: () -> Unit,
) {
    val pageColors = CouiPageDefaults.themeColors()
    Item(
        title = { CouiText(text = title, kind = CouiTextKind.ItemTitle) },
        summary = {
            CouiText(
                text = summary,
                kind = CouiTextKind.ItemSummary,
                color = pageColors.summary,
            )
        },
        icon = {
            CouiIcon(
                modifier = Modifier.size(CouiPageDefaults.iconSize),
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = listOf(androidx.compose.ui.graphics.Color(0xFF3B6BFF),androidx.compose.ui.graphics.Color(0xFFFF9F43),androidx.compose.ui.graphics.Color(0xFFD45BFF),androidx.compose.ui.graphics.Color(0xFF18BFA3),androidx.compose.ui.graphics.Color(0xFFFF6B6B),androidx.compose.ui.graphics.Color(0xFF2FA4FF))[kotlin.math.abs(title.hashCode()) % 6],
            )
        },
        trailing = {
            CouiIcon(
                imageVector = CouiIcons.Filled.Next,
                contentDescription = null,
                tint = pageColors.summary,
            )
        },
        onClick = onClick,
    )
}

 
@Composable
private fun BlurGroup(
    backdrop: com.itos.coui.backdrop.CouiBackdrop,
    dark: Boolean,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
    val material = com.itos.coui.sheet.CouiSheetDefaults.material(dark)
    val materialEffect = com.itos.coui.effect.rememberCouiMaterialEffect(
        material.mix, material.blend, material.blendMode,
    )
    Column(modifier = Modifier.fillMaxWidth().padding(top = CouiPageDefaults.groupSpacing)) {
        Column(
            modifier = Modifier.padding(horizontal = CouiPageDefaults.horizontalMargin).fillMaxWidth()
                .drawCouiBackdrop(
                    backdrop = backdrop,
                    shape = { CouiPageDefaults.shape },
                    effects = {
                        renderEffect = materialEffect.asComposeRenderEffect()
                        blur(160f)
                    },
                ),
            content = content,
        )
    }
}
