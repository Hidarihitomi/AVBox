package com.github.avbox.osc.ui.player

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.github.avbox.osc.player.state.PendingTrackSelection
import com.github.avbox.osc.player.state.SelectDialogState
import com.github.avbox.osc.ui.components.LocalSheetDismissThen
import com.github.avbox.shared.ui.resources.Res
import com.github.avbox.shared.ui.resources.common_confirm
import org.jetbrains.compose.resources.stringResource

typealias TrackChoiceList = @Composable (List<String>, Int, (Int) -> Unit) -> Unit

val LocalTrackChoiceList = androidx.compose.runtime.staticCompositionLocalOf<TrackChoiceList?> { null }

@Composable
fun PlayerSelectDialog(
    dialogState: SelectDialogState,
    onDismiss: () -> Unit,
) {
    val pending = if (dialogState.confirmOnSubmit && LocalPlayerDialogSlideFromEnd.current) {
        remember(dialogState) { PendingTrackSelection(dialogState) }
    } else null
    val trackList = LocalTrackChoiceList.current
    PlayerDialog(
        onDismiss = onDismiss,
        sideHeader = if (pending == null) null else {
            {
                val dismissThen = LocalSheetDismissThen.current
                PlayerSideHeader(dialogState.tip, stringResource(Res.string.common_confirm)) {
                    dismissThen {
                        onDismiss()
                        pending.confirm()
                    }
                }
            }
        },
    ) {
        val dismiss = LocalPlayerSheetDismiss.current
        SheetPanel(width = playerDim(PlayerDims.VS_480)) {
            if (pending != null && trackList != null) {
                trackList(dialogState.items, pending.index, pending::select)
                return@SheetPanel
            }
            if (pending == null) {
                Spacer(Modifier.height(playerDim(PlayerDims.VS_20)))
                SheetTitle(dialogState.tip)
            }
            Spacer(Modifier.height(playerDim(PlayerDims.VS_10)))
            LazyColumn(
                Modifier
                    .padding(horizontal = playerDim(PlayerDims.VS_30))
                    .heightIn(max = playerDim(PlayerDims.VS_410)),
                verticalArrangement = Arrangement.spacedBy(playerDim(PlayerDims.VS_10)),
            ) {
                items(dialogState.items.size) { index ->
                    SelectDialogItem(
                        text = dialogState.items[index],
                        selected = index == (pending?.index ?: dialogState.defaultIndex),
                        onClick = {
                            if (pending != null) {
                                pending.select(index)
                            } else if (index != dialogState.defaultIndex) {
                                dialogState.onSelected(index)
                                dismiss()
                            }
                        },
                    )
                }
            }
            Spacer(Modifier.height(playerDim(PlayerDims.VS_30)))
        }
    }
}

@Composable
private fun SelectDialogItem(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    SheetButton(
        text = text,
        selected = selected,
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
    )
}
