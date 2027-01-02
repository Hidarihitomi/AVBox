package com.github.avbox.osc.ui.page

import com.github.avbox.osc.ui.theme.controlAccent
import com.github.avbox.osc.ui.components.ControlVisibility
import androidx.compose.ui.graphics.lerp
import com.github.avbox.osc.ui.components.selectionProgress
import com.github.avbox.osc.ui.components.platformClickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import com.github.avbox.osc.ui.components.PlatformTextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.dp
import com.github.avbox.osc.ui.components.platformCombinedClickable
import com.github.avbox.osc.ui.components.AVBoxAlertDialog
import com.github.avbox.osc.ui.components.LocalSheetDismiss
import com.github.avbox.osc.ui.components.LocalSheetDismissThen
import com.github.avbox.osc.ui.components.glassTopBarSurface
import com.github.avbox.shared.ui.resources.*
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun Modifier.recordCardClickable(
    editMode: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
): Modifier {
    val clickable = platformCombinedClickable(
        role = if (editMode) Role.Checkbox else Role.Button,
        onClick = onClick,
        onLongClick = onLongClick,
    )
    return if (editMode) clickable.semantics { toggleableState = ToggleableState(selected) } else clickable
}

@Composable
fun SelectCircle(
    selected: Boolean,
    modifier: Modifier = Modifier,
    visible: Boolean = true,
) {
    ControlVisibility(visible, modifier) {
        val accent = controlAccent()
        val progress = selectionProgress(selected)
        Box(
            modifier = Modifier.size(24.dp).clip(CircleShape)
                .background(lerp(Color.Black.copy(alpha = 0.35f), accent.color, progress)),
            contentAlignment = Alignment.Center,
        ) {
            ControlVisibility(selected) {
                Icon(
                    painter = painterResource(Res.drawable.ic_check),
                    contentDescription = null,
                    tint = accent.contentColor,
                    modifier = Modifier.size(14.dp),
                )
            }
        }
    }
}

@Composable
fun ManageActionIcon(
    iconRes: DrawableResource,
    contentDescription: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
) {
    Box(
        modifier = Modifier
            .alpha(0.4f + 0.6f * selectionProgress(enabled))
            .size(40.dp)
            .glassTopBarSurface(CircleShape, MaterialTheme.colorScheme.surfaceBright)
            .platformClickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = contentDescription,
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(22.dp),
        )
    }
}

@Composable
fun ConfirmDeleteDialog(
    title: String,
    text: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AVBoxAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(text) },
        confirmButton = {
            val dismissThen = LocalSheetDismissThen.current
            PlatformTextButton(onClick = { dismissThen { onConfirm(); onDismiss() } }) {
                Text(stringResource(Res.string.common_delete))
            }
        },
        dismissButton = {
            val dismissAnimated = LocalSheetDismiss.current
            PlatformTextButton(onClick = { dismissAnimated() }) { Text(stringResource(Res.string.common_cancel)) }
        },
    )
}
