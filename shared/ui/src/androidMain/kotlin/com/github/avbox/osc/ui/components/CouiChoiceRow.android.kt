package com.github.avbox.osc.ui.components

import androidx.compose.ui.graphics.lerp
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.itos.coui.effect.couiButtonFeedback
import com.itos.coui.layout.CouiPageDefaults
import com.itos.coui.layout.Divider
import com.itos.coui.layout.Item
import com.itos.coui.radiobutton.RadioButton
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text
import com.itos.coui.theme.CouiTheme

@Composable
fun CouiChoiceRow(
    label: String,
    selected: Boolean,
    divider: Boolean,
    first: Boolean = false,
    last: Boolean = false,
    modifier: Modifier = Modifier,
    multiSelect: Boolean = false,
    summary: (@Composable () -> Unit)? = null,
    onClick: () -> Unit,
) {
    if (divider) Divider(startIndent = 16.dp, endIndent = 16.dp)
    val source = remember { MutableInteractionSource() }
    val top = if (first) 2.dp else 0.dp
    val bottom = if (last) 2.dp else 0.dp
    val input = if (multiSelect) {
        Modifier.toggleable(selected, source, indication = null, role = Role.Checkbox) { onClick() }
    } else {
        Modifier.selectable(selected, source, indication = null, role = Role.RadioButton, onClick = onClick)
    }
    Item(
        contentPadding = PaddingValues(
            start = CouiPageDefaults.rowPadding, end = CouiPageDefaults.rowPadding,
            top = CouiPageDefaults.contentPadding + top, bottom = CouiPageDefaults.contentPadding + bottom,
        ),
        modifier = modifier.defaultMinSize(minHeight = CouiPageDefaults.rowMinHeight + top + bottom)
            .couiButtonFeedback(CouiTheme.isDark, source, enabled = true, list = true)
            .then(input),
        title = {
            Text(
                text = label,
                kind = CouiTextKind.ItemTitle,
                color = lerp(CouiPageDefaults.themeColors().title, CouiTheme.colorScheme.accent, selectionProgress(selected)),
                maxLines = if (multiSelect || summary != null) 2 else Int.MAX_VALUE,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(end = 4.dp),
            )
        },
        summary = summary,
        trailing = { RadioButton(selected = selected) },
    )
}
