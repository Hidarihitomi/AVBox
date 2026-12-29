package com.github.avbox.osc.ui.preview

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.github.avbox.osc.ui.page.CouiThemeSettingsScreen
import com.github.avbox.osc.ui.settings.CouiAppTheme
import com.github.avbox.osc.ui.settings.ThemeSettingsActions
import com.github.avbox.osc.ui.theme.DefaultGlassConfig
import com.github.avbox.osc.ui.theme.DefaultThemeConfig
import com.github.avbox.osc.util.ThemeMode
import com.github.avbox.osc.util.ThemeSource

@Preview(name = "浅色", showBackground = true) // i18n: keep
@Composable
private fun CouiThemeLightPreview() {
    ThemePreview(ThemeMode.LIGHT)
}

@Preview(name = "深色", showBackground = true) // i18n: keep
@Composable
private fun CouiThemeDarkPreview() {
    ThemePreview(ThemeMode.DARK)
}

@Composable
private fun ThemePreview(mode: Int) {
    val config = DefaultThemeConfig.copy(mode = mode, source = ThemeSource.CUSTOM)
    CouiAppTheme(config, DefaultGlassConfig, manageStatusBarIcons = false) {
        CouiThemeSettingsScreen(config, ThemeSettingsActions(), onNavigateBack = {})
    }
}
