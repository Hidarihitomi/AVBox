package com.github.avbox.osc.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.itos.coui.menu.CouiMenuItem
import com.itos.coui.menu.Menu as CouiMenu
import com.itos.coui.menu.couiMenuAnchor
import com.itos.coui.menu.rememberCouiMenuAnchor

@Composable
internal fun CouiChoiceMenu(
    labels: List<String>,
    selectedIndex: Int,
    onSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
    trigger: @Composable (open: () -> Unit) -> Unit,
) {
    val anchor = rememberCouiMenuAnchor()
    var expanded by remember { mutableStateOf(false) }
    val choices = remember(labels, selectedIndex) {
        labels.mapIndexed { index, label ->
            CouiMenuItem(value = index, text = label, selected = index == selectedIndex)
        }
    }
    Box(modifier.couiMenuAnchor(anchor)) {
        trigger { if (choices.isNotEmpty()) anchor.open { expanded = true } }
        CouiMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            anchor = anchor,
            items = choices,
            onItemClick = { item ->
                expanded = false
                if (item.value != selectedIndex && item.value in labels.indices) onSelected(item.value)
            },
        )
    }
}

@Composable
internal fun CouiChoiceOptionRow(
    title: String,
    valueText: String,
    labels: List<String>,
    selectedIndex: Int,
    enabled: Boolean = true,
    onSelected: (Int) -> Unit,
) {
    if (!enabled) {
        CouiOptionRow(title, valueText, enabled = false, onClick = {})
        return
    }
    CouiChoiceMenu(labels, selectedIndex, onSelected, Modifier.fillMaxWidth()) { open ->
        CouiOptionRow(title, valueText, onClick = open)
    }
}
