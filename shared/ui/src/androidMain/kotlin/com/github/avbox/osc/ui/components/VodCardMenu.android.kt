package com.github.avbox.osc.ui.components

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.github.avbox.shared.ui.resources.*
import com.itos.coui.layout.Divider
import com.itos.coui.layout.Group
import com.itos.coui.layout.Item
import com.itos.coui.sheet.BottomSheet
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text
import com.itos.coui.theme.CouiTheme
import org.jetbrains.compose.resources.stringResource

@Composable
actual fun VodCardMenu(state: VodCardMenuState, onSearchSimilar: (String) -> Unit) {
    val request = state.menu
    val visible = remember(state) { mutableStateOf(false) }
    var title by remember(state) { mutableStateOf("") }
    var collected by remember(state) { mutableStateOf(false) }
    LaunchedEffect(request) {
        if (request != null) {
            title = request.first.name.orEmpty()
            collected = request.second
        }
        visible.value = request != null
    }
    fun close() {
        visible.value = false
        state.menu = null
    }
    fun select(collect: Boolean) {
        val current = state.menu ?: return
        if (!visible.value || current != request) return
        close()
        if (collect) state.collect(current.first, !current.second) else onSearchSimilar(current.first.name.orEmpty())
    }
    BottomSheet(
        visible = visible,
        onDismissRequest = ::close,
        showDragHandle = true,
        titleContent = {
            Text(text = title.ifBlank { stringResource(Res.string.common_unnamed) }, kind = CouiTextKind.SheetTitle)
        },
    ) {
        Group {
            VodAction(stringResource(if (collected) Res.string.detail_uncollect else Res.string.detail_collect)) { select(true) }
            Divider()
            VodAction(stringResource(Res.string.vodcard_search_similar)) { select(false) }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun VodAction(label: String, onClick: () -> Unit) {
    Item(onClick = onClick) {
        Text(text = label, kind = CouiTextKind.ItemTitle, color = CouiTheme.colorScheme.onSurface)
    }
}
