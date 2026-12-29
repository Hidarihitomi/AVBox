package com.github.avbox.osc.ui

import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import com.github.avbox.osc.data.settings.ThemeSettingsStore
import com.github.avbox.osc.ui.settings.applyCouiBackground
import com.github.avbox.osc.ui.settings.couiWindowBackground
import com.github.avbox.osc.ui.settings.toUi

internal fun ComponentActivity.enableTransparentEdgeToEdge() {
    enableEdgeToEdge(
        statusBarStyle = SystemBarStyle.auto(
            android.graphics.Color.TRANSPARENT,
            android.graphics.Color.TRANSPARENT,
        ),
        navigationBarStyle = SystemBarStyle.light(
            android.graphics.Color.TRANSPARENT,
            android.graphics.Color.TRANSPARENT,
        ),
    )
    window.applyCouiBackground(ThemeSettingsStore.current.toUi().couiWindowBackground())
}
