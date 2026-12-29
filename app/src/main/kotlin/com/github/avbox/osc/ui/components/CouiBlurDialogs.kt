package com.github.avbox.osc.ui.components

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.window.DialogProperties
import com.itos.coui.backdrop.CouiBackdrop
import com.itos.coui.dialog.CouiDialogAction
import com.itos.coui.dialog.CouiDialogDefaults
import com.itos.coui.dialog.CouiDialogMaterial
import com.itos.coui.dialog.CouiSingleChoiceItem
import com.itos.coui.dialog.Dialog as CouiDialog
import com.itos.coui.dialog.SingleChoiceDialog as CouiSingleChoiceDialog
import com.itos.coui.menu.ProvideCouiMenuBackdrop
import com.itos.coui.menu.rememberCouiWindowBackdrop
import com.itos.coui.theme.CouiTheme

@Composable
internal fun CouiBlurDialog(
    visible: Boolean,
    title: String,
    message: String = "",
    confirmAction: CouiDialogAction,
    dismissAction: CouiDialogAction? = null,
    onDismissRequest: () -> Unit,
    dismissible: Boolean = true,
    content: @Composable ColumnScope.() -> Unit = {},
) {
    val blur = rememberCouiDialogBlur()
    CouiDialog(
        visible = visible,
        title = title,
        message = message,
        confirmAction = confirmAction,
        dismissAction = dismissAction,
        onDismissRequest = onDismissRequest,
        material = blur?.material,
        backdrop = blur?.backdrop,
        properties = DialogProperties(
            dismissOnBackPress = dismissible,
            dismissOnClickOutside = dismissible,
            usePlatformDefaultWidth = false,
        ),
        content = content,
    )
}

@Composable
internal fun <T : Any> CouiBlurSingleChoiceDialog(
    visible: Boolean,
    title: String,
    items: List<CouiSingleChoiceItem<T>>,
    selectedValue: T,
    onItemSelected: (T) -> Unit,
    onDismissRequest: () -> Unit,
) {
    val blur = rememberCouiDialogBlur()
    CouiSingleChoiceDialog(
        visible = visible,
        title = title,
        items = items,
        selectedValue = selectedValue,
        onItemSelected = onItemSelected,
        onDismissRequest = onDismissRequest,
        material = blur?.material,
        backdrop = blur?.backdrop,
    )
}

private data class CouiDialogBlur(
    val material: CouiDialogMaterial,
    val backdrop: CouiBackdrop,
)

@Composable
private fun rememberCouiDialogBlur(): CouiDialogBlur? {
    val backdrop = rememberCouiWindowBackdrop()
    val dark = CouiTheme.isDark
    val supported = CouiDialogDefaults.isMaterialSupported()
    return remember(backdrop, dark, supported) {
        if (supported && backdrop != null) {
            CouiDialogBlur(
                material = com.itos.coui.sheet.CouiSheetDefaults.material(dark),
                backdrop = backdrop,
            )
        } else {
            null
        }
    }
}

 
@Composable
internal fun CouiWindowBackdropHost(
    overlay: @Composable () -> Unit,
    content: @Composable () -> Unit,
) {
    ProvideCouiMenuBackdrop { windowModifier ->
        Box(modifier = Modifier.fillMaxSize().then(windowModifier)) { content() }
        overlay()
    }
}
