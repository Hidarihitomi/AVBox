package com.github.avbox.osc.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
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
    buttonAnchor: Boolean = false,
    showSelectionCheckmark: Boolean = false,
    trigger: @Composable (open: () -> Unit) -> Unit,
) {
    val anchor = if (buttonAnchor) null else rememberCouiMenuAnchor()
    var expanded by remember { mutableStateOf(false) }
    val dismiss = { expanded = false }
    val select: (Int) -> Unit = { index ->
        dismiss()
        if (index != selectedIndex && index in labels.indices) onSelected(index)
    }
    Box(if (anchor != null) modifier.couiMenuAnchor(anchor) else modifier) {
        trigger {
            if (labels.isNotEmpty()) {
                if (anchor != null) anchor.open { expanded = true } else expanded = true
            }
        }
        if (useCouiOverlayFallback(expanded)) {
            AVBoxOptionMenu(expanded, labels, selectedIndex, onSelect = select, onDismissRequest = dismiss)
        } else {
            val choices = remember(labels, selectedIndex) {
                labels.mapIndexed { index, label ->
                    CouiMenuItem(value = index, text = label, selected = index == selectedIndex)
                }
            }
            CouiMenu(
                expanded = expanded,
                onDismissRequest = dismiss,
                anchor = anchor,
                offset = if (buttonAnchor) DpOffset(0.dp, 4.dp) else DpOffset.Zero,
                items = choices,
                showSelectionCheckmark = showSelectionCheckmark,
                onItemClick = { select(it.value) },
            )
        }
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
