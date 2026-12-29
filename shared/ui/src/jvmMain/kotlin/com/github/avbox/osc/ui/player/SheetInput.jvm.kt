package com.github.avbox.osc.ui.player

import com.github.avbox.osc.ui.theme.cardContainer

import com.github.avbox.osc.ui.components.HoistedBasicTextField
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldDecorator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp

private val ItemShape = RoundedCornerShape(12.dp)
private val FocusStroke = 2.dp

@Composable
actual fun SheetInput(
    value: String,
    onValueChange: (String) -> Unit,
    hint: String,
    modifier: Modifier,
    onSubmit: (() -> Unit)?,
) {
    var focused by remember { mutableStateOf(false) }
    Box(
        modifier = modifier
            .background(MaterialTheme.colorScheme.cardContainer.copy(alpha = 0.92f), ItemShape)
            .border(
                if (focused) FocusStroke else 1.dp,
                if (focused) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.outlineVariant
                },
                ItemShape,
            )
            .padding(horizontal = playerDim(PlayerDims.VS_20), vertical = playerDim(PlayerDims.VS_10)),
        contentAlignment = Alignment.CenterStart,
    ) {
        HoistedBasicTextField(
            value = value,
            onValueChange = onValueChange,
            textStyle = TextStyle(
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = playerTextSize(PlayerDims.TS_26),
                fontWeight = FontWeight.Medium,
            ),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            onKeyboardAction = onSubmit,
            modifier = Modifier
                .fillMaxWidth()
                .onFocusChanged { focused = it.isFocused },
            decorator = TextFieldDecorator { inner ->
                Box {
                    if (value.isEmpty()) {
                        Text(
                            text = hint,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = playerTextSize(PlayerDims.TS_26),
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                        )
                    }
                    inner()
                }
            },
        )
    }
}
