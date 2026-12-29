package com.github.avbox.osc.ui.components

import androidx.compose.ui.graphics.lerp
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.selected as selectionState
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.itos.coui.icon.Icon
import com.itos.coui.layout.Item
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text
import com.itos.coui.theme.CouiTheme

@Composable
internal actual fun OptionMenuCard(label: String, selected: Boolean, onClick: () -> Unit) {
    val colors = CouiTheme.colorScheme
    Item(
        modifier = Modifier.semantics { selectionState = selected },
        onClick = onClick,
        title = {
            Text(
                text = label,
                kind = CouiTextKind.ItemTitle,
                color = lerp(colors.onSurface, colors.accent, selectionProgress(selected)),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        trailing = {
            ControlVisibility(selected, modifier = Modifier.size(18.dp)) {
                Icon(
                    painter = controlPainter(ControlIcon.Check),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = colors.accent,
                )
            }
        },
    )
}
