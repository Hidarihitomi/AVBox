package com.github.avbox.osc.ui.settings

import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import com.github.avbox.osc.ui.components.AppTopBarHost
import com.github.avbox.osc.ui.components.CouiBackButton
import com.github.avbox.osc.ui.components.CouiThemeSwitch
import com.github.avbox.osc.ui.components.CouiToastHost
import com.github.avbox.osc.ui.components.CouiTopBarScaffold
import com.github.avbox.osc.ui.components.LocalAppBackButton
import com.github.avbox.osc.ui.components.LocalGlassControlShadows
import com.github.avbox.osc.ui.components.CouiWindowBackdropHost
import com.github.avbox.osc.ui.components.LocalAppTopBarHost
import com.github.avbox.osc.ui.components.LocalSettingsSwitch
import com.github.avbox.osc.ui.theme.LiquidGlassConfig
import com.github.avbox.osc.ui.theme.LocalDefaultControlAccent
import com.github.avbox.osc.ui.theme.LocalGlassConfig
import com.github.avbox.osc.ui.theme.LocalThemeAccent
import com.github.avbox.osc.ui.theme.LocalThemeConfig
import com.github.avbox.osc.ui.theme.PlatformThemeBars
import com.github.avbox.osc.ui.theme.ThemeAccent
import com.github.avbox.osc.ui.theme.ThemeConfig
import com.github.avbox.osc.ui.theme.isDark
import com.github.avbox.osc.ui.theme.isSystemDarkTheme
import com.github.avbox.osc.util.ThemeSource
import com.itos.coui.theme.CouiTheme

@Composable
internal fun AppThemeHost(
    manageStatusBarIcons: Boolean = true,
    hostToasts: Boolean = true,
    windowBackdrop: Boolean = false,
    sharedControls: Boolean = true,
    content: @Composable () -> Unit,
) {
    val config by ThemeSettingsFlows.theme.collectAsState(initial = ThemeSettingsFlows.currentTheme)
    val glassConfig by ThemeSettingsFlows.glass.collectAsState(initial = ThemeSettingsFlows.currentGlass)
    CouiAppTheme(config, glassConfig, manageStatusBarIcons) {
        val overlay: @Composable () -> Unit = { if (hostToasts) CouiToastHost() }
        val page: @Composable () -> Unit = {
            if (sharedControls) CouiSharedControls(content) else content()
        }
        if (windowBackdrop) {
            CouiWindowBackdropHost(overlay = overlay, content = page)
        } else {
            page()
            overlay()
        }
    }
}

@Composable
internal fun CouiAppTheme(
    config: ThemeConfig,
    glassConfig: LiquidGlassConfig,
    manageStatusBarIcons: Boolean,
    content: @Composable () -> Unit,
) {
    val dark = config.isDark(isSystemDarkTheme())
    val system = systemThemeAccent(dark)
    val palette = remember(config, dark, system) { couiAppColorScheme(config, dark, system) }
    val custom = if (config.source == ThemeSource.CUSTOM) ThemeAccent(palette.accent, palette.onAccent) else null
    if (manageStatusBarIcons) {
        PlatformThemeBars(isDark = dark)
        val window = LocalActivity.current?.window
        if (window != null) {
            LaunchedEffect(window, palette.background) { window.applyCouiBackground(palette.background) }
        }
    }
    val couiTopBarHost = remember {
        AppTopBarHost { title, nav, actions, containerColor, collapseEnabled, startInset, topScrimEnabled, content ->
            CouiTopBarScaffold(
                titleContent = title,
                containerColor = containerColor,
                navigationIcon = nav,
                actions = actions,
                collapseEnabled = collapseEnabled,
                topBarStartInset = startInset,
                topScrimEnabled = topScrimEnabled,
                content = content,
            )
        }
    }
    CompositionLocalProvider(
        LocalThemeConfig provides config,
        LocalGlassConfig provides glassConfig,
        LocalGlassControlShadows provides false,
        LocalDefaultControlAccent provides system,
        LocalThemeAccent provides custom,
        LocalAppTopBarHost provides couiTopBarHost,
        LocalAppBackButton provides { onClick, modifier, overVideo -> CouiBackButton(onClick, modifier, overVideo) },
        LocalSettingsSwitch provides { checked, onChange, modifier, enabled ->
            CouiThemeSwitch(checked, onChange, enabled = enabled, modifier = modifier)
        },
    ) {
        CouiTheme(darkTheme = dark, colorScheme = palette, content = content)
    }
}
