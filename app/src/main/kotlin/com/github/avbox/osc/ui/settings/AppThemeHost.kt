package com.github.avbox.osc.ui.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.github.avbox.osc.ui.theme.AVBoxTheme
import com.github.avbox.osc.ui.theme.LocalDefaultControlAccent
import com.github.avbox.osc.ui.theme.ThemeAccent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.github.avbox.osc.ui.theme.SystemDarkState
import androidx.compose.runtime.remember
import com.github.avbox.osc.ui.components.AppTopBarHost
import com.github.avbox.osc.ui.components.CouiToastHost
import com.github.avbox.osc.ui.components.CouiThemeSwitch
import com.github.avbox.osc.ui.components.CouiTopBarScaffold
import com.github.avbox.osc.ui.components.LocalAppTopBarHost
import com.github.avbox.osc.ui.components.LocalSettingsSwitch
import com.github.avbox.osc.ui.theme.isDark
import com.itos.coui.theme.LocalCouiDarkTheme

@Composable
internal fun AppThemeHost(
    manageStatusBarIcons: Boolean = true,
    hostToasts: Boolean = true,
    content: @Composable () -> Unit,
) {
    val config by ThemeSettingsFlows.theme.collectAsState(initial = ThemeSettingsFlows.currentTheme)
    val glassConfig by ThemeSettingsFlows.glass.collectAsState(initial = ThemeSettingsFlows.currentGlass)
    val dark = config.isDark(SystemDarkState.isDark)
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
    val preset = if (dark) com.itos.coui.theme.CouiPresets.Dark else com.itos.coui.theme.CouiPresets.Light
    val presetAccent = remember(preset.accent) {
        val accent = preset.accent
        ThemeAccent(accent, if (accent.luminance() > 0.179f) Color.Black else Color.White)
    }
    CompositionLocalProvider(
        LocalDefaultControlAccent provides presetAccent,
        LocalCouiDarkTheme provides dark,
        LocalAppTopBarHost provides couiTopBarHost,
        LocalSettingsSwitch provides { checked, onChange, modifier, enabled ->
            CouiThemeSwitch(checked, onChange, enabled = enabled, modifier = modifier)
        },
    ) {
        AVBoxTheme(
            config = config,
            glassConfig = glassConfig,
            manageStatusBarIcons = manageStatusBarIcons,
        ) {
            com.itos.coui.theme.CouiTheme(
                darkTheme = dark,
                colorScheme = preset,
            ) {
                content()
                if (hostToasts) CouiToastHost()
            }
        }
    }
}
