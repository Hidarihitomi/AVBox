package com.github.avbox.osc.ui.player

import com.github.avbox.osc.ui.components.selectionProgress
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.github.avbox.osc.ui.components.ClearFocusOnImeDismiss
import com.itos.coui.textfield.TextField
import com.itos.coui.theme.CouiTheme

@Composable
actual fun SheetInput(
    value: String,
    onValueChange: (String) -> Unit,
    hint: String,
    modifier: Modifier,
    onSubmit: (() -> Unit)?,
) {
    val colors = CouiTheme.colorScheme
    val focus = LocalFocusManager.current
    var focused by remember { mutableStateOf(false) }
    ClearFocusOnImeDismiss(focus, focused)
    val focusProgress = selectionProgress(focused)
    TextField(
        modifier = modifier.clip(CircleShape)
            .background(colors.onSurface.copy(alpha = 0.07f))
            .border(1.dp, colors.accent.copy(alpha = focusProgress), CircleShape)
            .onFocusChanged { focused = it.isFocused },
        value = value,
        onValueChange = onValueChange,
        placeholder = hint,
        textStyle = TextStyle(fontSize = playerTextSize(PlayerDims.TS_26), fontWeight = FontWeight.Medium),
        contentPadding = PaddingValues(horizontal = playerDim(PlayerDims.VS_20)),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = {
            if (onSubmit != null) onSubmit() else focus.clearFocus()
        }),
    )
}
