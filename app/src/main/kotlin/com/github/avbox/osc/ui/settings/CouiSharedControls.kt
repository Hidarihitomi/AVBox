package com.github.avbox.osc.ui.settings

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.compositeOver
import com.github.avbox.osc.ui.theme.LocalDefaultControlAccent
import com.github.avbox.osc.ui.theme.LocalThemeAccent
import com.github.avbox.osc.ui.theme.LocalThemeConfig
import com.github.avbox.osc.ui.theme.ThemeAccent
import com.github.avbox.osc.ui.theme.SharedControlsTheme
import com.github.avbox.osc.ui.theme.controlColorScheme
import com.github.avbox.osc.ui.theme.toPureBlack
import com.itos.coui.theme.CouiTheme

@Composable
internal fun CouiSharedControls(content: @Composable () -> Unit) {
    val colors = CouiTheme.colorScheme
    val dark = CouiTheme.isDark
    val black = dark && LocalThemeConfig.current.pureBlack
    val scheme = remember(colors, dark, black) {
        val base = when {
            black -> darkColorScheme().toPureBlack()
            dark -> darkColorScheme()
            else -> lightColorScheme()
        }
        base.copy(
            primary = colors.accent,
            onPrimary = colors.onAccent,
            background = colors.background,
            onBackground = colors.onSurface,
            surface = colors.background,
            onSurface = colors.onSurface,
            onSurfaceVariant = colors.onSurfaceVariant,
            surfaceContainer = colors.background,
            surfaceBright = colors.card.compositeOver(colors.background),
            surfaceTint = if (black) base.surfaceTint else colors.accent,
            outlineVariant = colors.outlineVariant,
        )
    }
    CompositionLocalProvider(LocalContentColor provides colors.onSurface) {
        SharedControlsTheme(
            scheme,
            cardColor = scheme.surfaceBright,
            useMaterialFeedback = false,
            content = content,
        )
    }
}

@Composable
internal fun currentSharedScheme(): ColorScheme = MaterialTheme.colorScheme

// Poster colors can change while a screen is visible. Keep the same composition
// and the user's control accent, including when the detail header forces dark mode.
@Composable
internal fun CouiPosterTheme(
    colorScheme: ColorScheme,
    dark: Boolean,
    content: @Composable () -> Unit,
) {
    val config = LocalThemeConfig.current
    val inherited = CouiTheme.colorScheme
    val parentDark = CouiTheme.isDark
    val system = if (dark == parentDark) null else systemThemeAccent(dark)
    val colors = remember(config, dark, parentDark, inherited, system, colorScheme) {
        val palette = if (dark == parentDark) inherited else couiAppColorScheme(config, dark, system)
        palette.copy(
            background = colorScheme.surface,
            surface = colorScheme.surface,
            onSurface = colorScheme.onSurface,
            onSurfaceVariant = colorScheme.onSurfaceVariant,
            outlineVariant = colorScheme.outlineVariant,
        )
    }
    val accent = ThemeAccent(colors.accent, colors.onAccent)
    CouiTheme(darkTheme = dark, colorScheme = colors) {
        CompositionLocalProvider(
            LocalContentColor provides colors.onSurface,
            LocalDefaultControlAccent provides (system ?: LocalDefaultControlAccent.current),
            LocalThemeAccent provides (if (LocalThemeAccent.current == null) null else accent),
        ) {
            val controls = controlColorScheme(colorScheme)
            // Poster surfaces stay local, but M3 tonal elevation must use the user's
            // control accent too. Pure-black mode deliberately disables that tint.
            MaterialTheme(
                colorScheme = controls.copy(
                    surfaceTint = if (dark && config.pureBlack) androidx.compose.ui.graphics.Color.Black else controls.primary,
                ),
                content = content,
            )
        }
    }
}
