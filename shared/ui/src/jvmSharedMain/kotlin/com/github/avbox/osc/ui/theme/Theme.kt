package com.github.avbox.osc.ui.theme

import androidx.compose.material.ripple.RippleAlpha
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.RippleConfiguration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

internal val LocalCardContainerColor = staticCompositionLocalOf<Color?> { null }
val LocalGlobalColorScheme = staticCompositionLocalOf<ColorScheme?> { null }

val LocalThemeConfig = staticCompositionLocalOf { DefaultThemeConfig }
val LocalThemeAccent = staticCompositionLocalOf<ThemeAccent?> { null }
val LocalDefaultControlAccent = staticCompositionLocalOf<ThemeAccent?> { null }

internal fun resolveControlAccent(custom: ThemeAccent?, preset: ThemeAccent?, base: ColorScheme): ThemeAccent =
    custom ?: preset ?: ThemeAccent(base.primary, base.onPrimary)

@Composable
fun controlAccent(): ThemeAccent = resolveControlAccent(
    LocalThemeAccent.current,
    LocalDefaultControlAccent.current,
    LocalGlobalColorScheme.current ?: MaterialTheme.colorScheme,
)

val LocalGlassConfig = staticCompositionLocalOf { DefaultGlassConfig }

@Composable
fun controlColorScheme(base: ColorScheme): ColorScheme {
    val accent = LocalThemeAccent.current ?: LocalDefaultControlAccent.current ?: return base
    val card = base.cardContainer
    return remember(base, accent, card) { base.withControlAccent(accent, card) }
}

@Composable
fun AVBoxTheme(
    config: ThemeConfig = LocalThemeConfig.current,
    glassConfig: LiquidGlassConfig = LocalGlassConfig.current,
    manageStatusBarIcons: Boolean = true,
    content: @Composable () -> Unit,
) {
    val darkTheme = config.isDark(isSystemDarkTheme())
    val platformScheme = platformColorScheme(darkTheme, enabled = true)
    val colorScheme = remember(platformScheme, config.pureBlack, darkTheme) {
        resolveThemeScheme(platformScheme, config, darkTheme)
    }
    val themeAccent = remember(config.source, config.seedArgb, config.style, darkTheme) {
        resolveThemeAccent(config, darkTheme)
    }

    if (manageStatusBarIcons) {
        PlatformThemeBars(isDark = darkTheme)
    }

    CompositionLocalProvider(
        LocalThemeConfig provides config,
        LocalThemeAccent provides themeAccent,
        LocalGlassConfig provides glassConfig,
    ) {
        SharedControlsTheme(colorScheme, content = content)
    }
}

@Composable
fun SharedControlsTheme(
    colorScheme: ColorScheme,
    cardColor: Color? = null,
    useMaterialFeedback: Boolean = true,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(
        LocalCardContainerColor provides cardColor,
        LocalRippleConfiguration provides (if (useMaterialFeedback) rememberRippleConfiguration() else null),
        LocalGlobalColorScheme provides colorScheme,
    ) {
        MaterialTheme(
            colorScheme = controlColorScheme(colorScheme),
            motionScheme = if (useMaterialFeedback) MotionScheme.expressive() else MotionScheme.standard(),
            typography = AVBoxTypography,
            content = content,
        )
    }
}

@Suppress("DEPRECATION")
@Composable
private fun rememberRippleConfiguration(): RippleConfiguration = remember {
    RippleConfiguration(
        rippleAlpha = RippleAlpha(
            hoveredAlpha = 2f * 0.08f,
            focusedAlpha = 2f * 0.10f,
            pressedAlpha = 2f * 0.10f,
            draggedAlpha = 2f * 0.16f,
        ),
    )
}
