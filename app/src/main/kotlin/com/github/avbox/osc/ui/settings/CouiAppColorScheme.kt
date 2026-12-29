package com.github.avbox.osc.ui.settings

import android.graphics.drawable.ColorDrawable
import android.view.Window
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.colorResource
import com.github.avbox.osc.ui.theme.SystemDarkState
import com.github.avbox.osc.ui.theme.ThemeAccent
import com.github.avbox.osc.ui.theme.ThemeConfig
import com.github.avbox.osc.ui.theme.isDark
import com.github.avbox.osc.ui.theme.resolveThemeAccent
import com.itos.coui.material3.enhanceHctColor
import com.itos.coui.theme.CouiColorScheme
import com.itos.coui.theme.CouiPresets

// Android 12+ exposes the wallpaper palette independently of the system night mode.
@Composable
internal fun systemThemeAccent(dark: Boolean): ThemeAccent = if (dark) {
    ThemeAccent(colorResource(android.R.color.system_accent1_200), colorResource(android.R.color.system_accent1_800))
} else {
    ThemeAccent(colorResource(android.R.color.system_accent1_600), Color.White)
}

internal fun Window.applyCouiBackground(background: Color) {
    setBackgroundDrawable(ColorDrawable(background.toArgb()))
}

internal fun ThemeConfig.couiWindowBackground(dark: Boolean = isDark(SystemDarkState.isDark)): Color = when {
    !dark -> CouiPresets.Light.background
    pureBlack -> CouiPresets.Dark.background
    else -> CouiPresets.Dark.surface
}

internal fun couiAppColorScheme(
    config: ThemeConfig,
    dark: Boolean,
    systemAccent: ThemeAccent? = null,
): CouiColorScheme {
    val preset = if (dark) CouiPresets.Dark else CouiPresets.Light
    val background = config.couiWindowBackground(dark)
    val accent = resolveThemeAccent(config, dark) ?: systemAccent ?: return preset.copy(background = background)
    // Filled controls use white marks even when the text accent is light.
    val fill = enhanceHctColor(accent.color, tone = if (dark) 49.0 else 45.0)
    return preset.copy(
        background = background,
        accent = accent.color,
        onAccent = accent.contentColor,
        accentOnSurface = accent.color,
        controlAccentOverride = fill,
        checkboxAccent = fill,
        menuCheckboxAccent = fill,
    )
}
