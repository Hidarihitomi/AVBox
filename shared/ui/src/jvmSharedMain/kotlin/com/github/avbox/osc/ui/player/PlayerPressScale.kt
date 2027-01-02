package com.github.avbox.osc.ui.player

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import com.github.avbox.osc.ui.components.pressScaleValue

class PlayerPressState {

    var pressed by mutableStateOf(false)
        private set

    fun start() {
        pressed = true
    }

    fun stop() {
        pressed = false
    }
}

const val PLAYER_PRESS_SCALE = 0.9f
const val PLAYER_BUTTON_ICON_TAG = "playerButtonIcon"

@Composable
fun Modifier.playerPressEffect(
    onTap: () -> Unit,
    onLongClick: (() -> Unit)? = null,
): Modifier {
    val state = remember { PlayerPressState() }
    val scale = pressScaleValue(state.pressed, PLAYER_PRESS_SCALE)
    val tap by rememberUpdatedState(onTap)
    val longClick by rememberUpdatedState(onLongClick)
    val hasLongClick = onLongClick != null
    return this
        .semantics(mergeDescendants = true) {
            role = Role.Button
            onClick {
                tap()
                true
            }
            if (hasLongClick) {
                this.onLongClick {
                    longClick?.invoke()
                    true
                }
            }
        }
        .pointerInput(hasLongClick) {
            detectTapGestures(
                onPress = {
                    state.start()
                    try {
                        tryAwaitRelease()
                    } finally {
                        state.stop()
                    }
                },
                onTap = { tap() },
                onLongPress = if (hasLongClick) {
                    { longClick?.invoke() }
                } else {
                    null
                },
            )
        }
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
}
