package com.github.avbox.osc.ui.page

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import com.github.avbox.osc.ui.platform.PlatformBackHandler

@Composable
internal fun TabEditBackHandler(editing: Boolean, onExitEdit: () -> Unit) {
    val state by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    PlatformBackHandler(enabled = editing && state == Lifecycle.State.RESUMED, onBack = onExitEdit)
}
