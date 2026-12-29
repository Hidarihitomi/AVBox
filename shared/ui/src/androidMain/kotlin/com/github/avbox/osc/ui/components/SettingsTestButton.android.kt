package com.github.avbox.osc.ui.components

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.itos.coui.button.Button
import com.itos.coui.button.CouiButtonStyle
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text
import com.itos.coui.theme.LocalCouiContentColor

private val TestButtonContentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)

@Composable
actual fun SettingsTestButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier,
    loading: Boolean,
    enabled: Boolean,
) {
    CouiCapsuleButton(
        modifier = modifier,
        onClick = onClick,
        enabled = enabled && !loading,
        style = CouiButtonStyle.Primary,
        contentPadding = TestButtonContentPadding,
    ) {
        if (loading) {
            CouiLoadingIndicator(Modifier.size(16.dp), color = LocalCouiContentColor.current)
            Spacer(Modifier.width(8.dp))
        }
        Text(text = text, kind = CouiTextKind.Button, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}
