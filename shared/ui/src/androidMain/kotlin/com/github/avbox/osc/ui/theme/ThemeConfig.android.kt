package com.github.avbox.osc.ui.theme

import android.content.Context
import android.os.Build
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.ui.graphics.toArgb

fun ThemeConfig.windowSurfaceArgb(context: Context): Int {
    val dark = isDark(SystemDarkState.isDark)
    val scheme = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        else -> null
    }
    return resolveThemeScheme(scheme, this, dark).surface.toArgb()
}
