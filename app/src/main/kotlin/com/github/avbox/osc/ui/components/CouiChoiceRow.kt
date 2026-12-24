package com.github.avbox.osc.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.itos.coui.layout.Divider
import com.itos.coui.layout.Item
import com.itos.coui.radiobutton.RadioButton
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text
import com.itos.coui.theme.CouiTheme

@Composable
internal fun CouiChoiceRow(label: String, selected: Boolean, divider: Boolean, onClick: () -> Unit) {
    if (divider) Divider(startIndent = 16.dp, endIndent = 16.dp)
    Item(
        onClick = onClick,
        title = {
            Text(
                text = label,
                kind = CouiTextKind.ItemTitle,
                color = if (selected) CouiTheme.colorScheme.accent else couiSettingsColors().title,
            )
        },
        trailing = { RadioButton(selected = selected) },
    )
}

@Composable
internal fun CouiTrackList(labels: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    val state = rememberLazyListState(initialFirstVisibleItemIndex = (selected - 1).coerceAtLeast(0))
    LazyColumn(
        modifier = Modifier.fillMaxWidth().padding(16.dp)
            .clip(RoundedCornerShape(24.dp)).background(couiSettingsColors().card),
        state = state,
    ) {
        items(labels.size) { index ->
            CouiChoiceRow(labels[index], index == selected, index > 0) { onSelect(index) }
        }
    }
}
