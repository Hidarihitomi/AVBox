package com.github.avbox.osc.ui.page

import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.github.avbox.osc.ui.components.CouiBlurDialog
import com.github.avbox.shared.ui.resources.*
import com.itos.coui.dialog.CouiDialogAction
import org.jetbrains.compose.resources.stringResource

internal data class CouiDeleteRequest(
    val title: String,
    val message: String,
    val onConfirm: () -> Unit,
)

@Composable
internal fun CouiDeleteDialog(request: CouiDeleteRequest?, onDismiss: () -> Unit) {
    var lastTitle by remember { mutableStateOf("") }
    var lastMessage by remember { mutableStateOf("") }
    if (request != null) {
        SideEffect {
            lastTitle = request.title
            lastMessage = request.message
        }
    }
    CouiBlurDialog(
        visible = request != null,
        title = request?.title ?: lastTitle,
        message = request?.message ?: lastMessage,
        confirmAction = CouiDialogAction(
            text = stringResource(Res.string.common_delete),
            onClick = {
                if (request != null) {
                    request.onConfirm()
                    onDismiss()
                }
            },
        ),
        dismissAction = CouiDialogAction(
            text = stringResource(Res.string.common_cancel),
            onClick = onDismiss,
        ),
        onDismissRequest = onDismiss,
    )
}
