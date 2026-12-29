package com.github.avbox.osc.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.itos.coui.button.Button
import com.itos.coui.icon.Icon
import com.itos.coui.shape.CouiShape
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text
import com.itos.coui.theme.CouiTheme
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

@Composable
internal actual fun LoadStateBadge(iconRes: DrawableResource) {
    val accent = CouiTheme.colorScheme.accent
    Icon(
        modifier = Modifier
            .size(80.dp)
            .background(accent.copy(alpha = 0.1f), CouiShape(26.dp, 3f))
            .padding(20.dp),
        painter = painterResource(iconRes),
        contentDescription = null,
        tint = accent,
    )
}

@Composable
internal actual fun LoadStateMessage(text: String) {
    Text(
        text = text,
        kind = CouiTextKind.ItemTitle,
        color = CouiTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
    )
}

@Composable
internal actual fun LoadStateRetryButton(text: String, onRetry: () -> Unit) {
    CouiCapsuleButton(onClick = onRetry) {
        Text(text = text, kind = CouiTextKind.Button)
    }
}
